package net.arm.client.util;

import net.arm.client.ArmEventClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UniversalEventParser {

    private static final Pattern STRIP_ALL_COLOR_CODES = Pattern.compile("§[0-9a-fk-orxX]");

    private static String lastProcessedCoords = "";
    private static long lastProcessedTime = 0;

    public static void handleChatMessage(String rawText) {
        if (rawText == null || rawText.isEmpty()) return;

        if (!ArmEventClient.config.isEventEnabled || !ArmEventClient.config.isAutoMarkersEnabled) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        ServerInfo serverEntry = client.getCurrentServerEntry();
        if (serverEntry == null || serverEntry.address == null) return;

        String currentServerIp = serverEntry.address.toLowerCase();
        RemoteConfigManager.RemoteRulesConfig remoteConfig = RemoteConfigManager.getRemoteConfig();
        if (remoteConfig == null || remoteConfig.rules == null) return;

        String cleanText = STRIP_ALL_COLOR_CODES.matcher(rawText).replaceAll("");
        String lowerText = cleanText.toLowerCase();

        for (RemoteConfigManager.ServerRule rule : remoteConfig.rules) {
            boolean serverMatches = false;
            for (String keyword : rule.serverKeywords) {
                if (currentServerIp.contains(keyword.toLowerCase())) {
                    serverMatches = true;
                    break;
                }
            }
            if (!serverMatches) continue;

            Pattern pattern = Pattern.compile(rule.regexPattern, Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
            Matcher matcher = pattern.matcher(cleanText);

            if (matcher.find()) {
                String eventName = null;

                if (rule.keywordRules != null && !rule.keywordRules.isEmpty()) {
                    for (RemoteConfigManager.KeywordRule kr : rule.keywordRules) {
                        if (matchesConditions(lowerText, kr.conditions)) {
                            eventName = kr.eventName;
                            break;
                        }
                    }
                }
                else if (rule.nameGroup != -1) {
                    eventName = matcher.group(rule.nameGroup).replaceAll("[\\r\\n]+", " ").trim();
                }

                if (eventName == null || eventName.isEmpty()) {
                    eventName = "Ивент";
                }

                String x = matcher.group(rule.xGroup);
                String y = matcher.group(rule.yGroup);
                String z = matcher.group(rule.zGroup);

                String coordsKey = x + "_" + y + "_" + z;
                long currentTime = System.currentTimeMillis();

                if (coordsKey.equals(lastProcessedCoords) && (currentTime - lastProcessedTime < 5000)) {
                    return;
                }
                lastProcessedCoords = coordsKey;
                lastProcessedTime = currentTime;

                createDynamicMarker(eventName, x, y, z, rule);
                break;
            }
        }
    }

    private static boolean matchesConditions(String lowerText, java.util.List<java.util.List<String>> conditions) {
        for (java.util.List<String> andGroup : conditions) {
            boolean allMatch = true;
            for (String word : andGroup) {
                if (!lowerText.contains(word.toLowerCase())) {
                    allMatch = false;
                    break;
                }
            }
            if (allMatch) return true;
        }
        return false;
    }

    private static void createDynamicMarker(String name, String x, String y, String z, RemoteConfigManager.ServerRule rule) {
        long duration = rule.durationMinutes * 60L * 1000L;
        long expiryTime = System.currentTimeMillis() + duration;

        int color = 0xFFFFFFFF;
        if (rule.colorHex != null) {
            try {
                color = (int) Long.parseLong(rule.colorHex, 16);
            } catch (NumberFormatException e) {
                System.err.println("[UniversalEvent-Error] Неверный формат hex цвета: " + rule.colorHex);
            }
        }

        try {
            ArmEventClient.config.markers.add(new ArmEventClient.Marker(name, x, y, z, color, expiryTime));
            ArmEventClient.saveConfig();
        } catch (Exception e) {
            System.err.println("[UniversalEvent-Error] Не удалось сохранить авто-метку: " + e.getMessage());
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            String prefix = rule.chatPrefix != null ? rule.chatPrefix : "§a[Event]";
            client.player.sendMessage(Text.literal(prefix + " Авто-метка: " + name + " [" + x + " " + y + " " + z + "] успешно добавлена!"), false);
        }
    }
}
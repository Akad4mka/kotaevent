package net.arm.client.util;

import net.arm.client.ArmEventClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ReallyWorldEventParser {

    private static final Pattern STRIP_ALL_COLOR_CODES = Pattern.compile("§[0-9a-fk-orxX]");

    private static final Pattern COORDS_PATTERN = Pattern.compile("(-?\\d+)\\s+(-?\\d+)\\s+(-?\\d+)");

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

        String ip = serverEntry.address.toLowerCase();
        if (!ip.contains("reallyworld") && !ip.contains("rw.")) {
            return;
        }

        String cleanText = STRIP_ALL_COLOR_CODES.matcher(rawText).replaceAll("");

        String eventName = null;
        String lowerText = cleanText.toLowerCase();

        if (lowerText.contains("ограбление") && lowerText.contains("шахт") && lowerText.contains("дворф")) {
            eventName = "Шахта Дворфов";
        } else if (lowerText.contains("битва с боссом") || (lowerText.contains("босс") && lowerText.contains("появился"))) {
            eventName = "Битва с Боссом";
        } else if (lowerText.contains("защита особняка") || lowerText.contains("особняк")) {
            eventName = "Защита Особняка";
        } else if (lowerText.contains("захват талисмана") || lowerText.contains("талисман")) {
            eventName = "Захват Талисмана";
        } else if (lowerText.contains("состязание")) {
            eventName = "Состязание";
        } else if (lowerText.contains("айрдроп") || lowerText.contains("аирдроп")) {
            eventName = "Айрдроп";
        }

        if (eventName == null) return;

        Matcher coordsMatcher = COORDS_PATTERN.matcher(cleanText);
        if (coordsMatcher.find()) {
            String x = coordsMatcher.group(1);
            String y = coordsMatcher.group(2);
            String z = coordsMatcher.group(3);

            String coordsKey = x + "_" + y + "_" + z;
            long currentTime = System.currentTimeMillis();

            if (coordsKey.equals(lastProcessedCoords) && (currentTime - lastProcessedTime < 5000)) {
                return;
            }
            lastProcessedCoords = coordsKey;
            lastProcessedTime = currentTime;

            createReallyWorldMarker(eventName, x, y, z);
        }
    }

    private static void createReallyWorldMarker(String name, String x, String y, String z) {
        long duration = 30L * 60L * 1000L;
        long expiryTime = System.currentTimeMillis() + duration;

        int goldColor = 0xFFFFAA00;

        try {
            ArmEventClient.config.markers.add(new ArmEventClient.Marker(name, x, y, z, goldColor, expiryTime));
            ArmEventClient.saveConfig();
        } catch (Exception e) {
            System.err.println("[ReallyWorld-Error] Не удалось сохранить авто-метку: " + e.getMessage());
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.sendMessage(Text.literal("§6[KotaEvents] Авто-метка: " + name + " [" + x + " " + y + " " + z + "] успешно добавлена!"), false);
        }
    }
}
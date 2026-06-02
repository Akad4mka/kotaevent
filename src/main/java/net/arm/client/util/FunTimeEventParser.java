package net.arm.client.util;

import net.arm.client.ArmEventClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FunTimeEventParser {

    private static final Pattern STRIP_ALL_COLOR_CODES = Pattern.compile("§[0-9a-fk-orxX]");

    private static final Pattern NEW_FUNTIME_EVENT_PATTERN = Pattern.compile(
            "(.+?)\\s*Появился\\s+на\\s+координатах\\s*\\[\\s*(-?\\d+)\\s+(-?\\d+)\\s+(-?\\d+)\\s*\\]",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static String lastProcessedCoords = "";
    private static long lastProcessedTime = 0;

    public static void handleChatMessage(String rawText) {
        if (rawText == null || rawText.isEmpty()) return;

        if (!ArmEventClient.config.isEventEnabled || !ArmEventClient.config.isAutoMarkersEnabled) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        ServerInfo serverEntry = client.getCurrentServerEntry();

        if (serverEntry == null || serverEntry.address == null ||
                !serverEntry.address.toLowerCase().contains("funtime")) {
            return;
        }

        String cleanText = STRIP_ALL_COLOR_CODES.matcher(rawText).replaceAll("").trim();

        Matcher matcher = NEW_FUNTIME_EVENT_PATTERN.matcher(cleanText);
        if (matcher.find()) {
            String eventName = matcher.group(1).replaceAll("[\\r\\n]+", " ").trim();

            if (eventName.isEmpty()) {
                eventName = "Ивент";
            }

            String x = matcher.group(2);
            String y = matcher.group(3);
            String z = matcher.group(4);

            String coordsKey = x + "_" + y + "_" + z;
            long currentTime = System.currentTimeMillis();

            if (coordsKey.equals(lastProcessedCoords) && (currentTime - lastProcessedTime < 5000)) {
                return;
            }
            lastProcessedCoords = coordsKey;
            lastProcessedTime = currentTime;

            createFunTimeMarker(eventName, x, y, z);
        }
    }

    private static void createFunTimeMarker(String name, String x, String y, String z) {
        long duration = 30L * 60L * 1000L;
        long expiryTime = System.currentTimeMillis() + duration;
        int redColor = 0xFFFF0000;

        try {
            ArmEventClient.config.markers.add(new ArmEventClient.Marker(name, x, y, z, redColor, expiryTime));
            ArmEventClient.saveConfig();
        } catch (Exception e) {
            System.err.println("[FunTime-Error] Не удалось сохранить авто-метку: " + e.getMessage());
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.sendMessage(Text.literal("§c[KotaEvent] Авто-метка: " + name + " [" + x + " " + y + " " + z + "] успешно добавлена!"), false);
        }
    }
}
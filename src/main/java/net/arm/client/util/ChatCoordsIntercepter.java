package net.arm.client.util;

import net.arm.client.ArmEventClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChatCoordsIntercepter {

    private static final Pattern STRICT_COORDS_PATTERN = Pattern.compile(
            "(-?\\d+)(?:\\s*,?\\s*)(?:(-?\\d+)|([~*]))?(?:\\s*,?\\s*)(-?\\d+)",
            Pattern.CASE_INSENSITIVE
    );

    public static Text modifyMessage(Text message) {
        if (message == null) return null;

        if (!ArmEventClient.config.isEventEnabled) {
            return message;
        }

        String rawText = message.getString();
        Matcher matcher = STRICT_COORDS_PATTERN.matcher(rawText);

        if (!matcher.find()) {
            return message;
        }

        MutableText result = Text.empty();
        int lastIndex = 0;
        matcher.reset();

        MinecraftClient client = MinecraftClient.getInstance();

        while (matcher.find()) {
            if (matcher.start() > lastIndex) {
                result.append(Text.literal(rawText.substring(lastIndex, matcher.start())));
            }

            String origMatch = matcher.group();
            String groupX = matcher.group(1);
            String groupYNum = matcher.group(2);
            String groupYSym = matcher.group(3);
            String groupZ = matcher.group(4);

            String cleanX = groupX;
            String cleanY;
            String cleanZ;

            if (groupYNum != null || groupYSym != null) {
                cleanZ = groupZ;
                if (groupYNum != null) {
                    cleanY = groupYNum;
                } else {
                    cleanY = (client.player != null) ? String.valueOf((int) client.player.getY()) : "70";
                }
            } else {
                cleanZ = groupZ;
                cleanY = (client.player != null) ? String.valueOf((int) client.player.getY()) : "70";
            }

            String command = String.format("/kotaevent add \"Чат-Метка\" %s %s %s", cleanX, cleanY, cleanZ);

            Style style = Style.EMPTY
                    .withColor(0xFF00E3D1)
                    .withUnderline(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal("§bСоздать метку?")));

            MutableText clickableCoords = Text.literal(origMatch).setStyle(style);
            result.append(clickableCoords);

            lastIndex = matcher.end();
        }

        if (lastIndex < rawText.length()) {
            result.append(Text.literal(rawText.substring(lastIndex)));
        }

        return result;
    }
}
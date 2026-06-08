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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ChatCoordsIntercepter {

    private static final Pattern STRICT_COORDS_PATTERN = Pattern.compile(
            "(?<!\\w)(-?\\d+)[\\s,]+(?:(-?\\d+|[~*])[\\s,]+)?(-?\\d+)(?!\\w)",
            Pattern.CASE_INSENSITIVE
    );

    private static class CoordMatch {
        final int start;
        final int end;
        final String command;

        CoordMatch(int start, int end, String command) {
            this.start = start;
            this.end = end;
            this.command = command;
        }
    }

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

        List<CoordMatch> matches = new ArrayList<>();
        matcher.reset();

        MinecraftClient client = MinecraftClient.getInstance();

        while (matcher.find()) {
            String cleanX = matcher.group(1);
            String groupY = matcher.group(2);
            String cleanZ = matcher.group(3);

            String cleanY;
            if (groupY != null) {
                if (groupY.equals("~") || groupY.equals("*")) {
                    cleanY = (client.player != null) ? String.valueOf((int) client.player.getY()) : "70";
                } else {
                    cleanY = groupY;
                }
            } else {
                cleanY = (client.player != null) ? String.valueOf((int) client.player.getY()) : "70";
            }

            String command = String.format("/kotaevent add \"Чат-Метка\" %s %s %s", cleanX, cleanY, cleanZ);
            matches.add(new CoordMatch(matcher.start(), matcher.end(), command));
        }

        MutableText result = Text.empty();
        int[] globalIndex = {0};

        message.visit((style, part) -> {
            int len = part.length();
            int partStart = globalIndex[0];
            int currentLocalIdx = 0;

            while (currentLocalIdx < len) {
                int currentGlobalIdx = partStart + currentLocalIdx;

                CoordMatch activeMatch = null;
                for (CoordMatch m : matches) {
                    if (currentGlobalIdx >= m.start && currentGlobalIdx < m.end) {
                        activeMatch = m;
                        break;
                    }
                }

                if (activeMatch != null) {
                    int localMatchEnd = Math.min(len, activeMatch.end - partStart);
                    String sub = part.substring(currentLocalIdx, localMatchEnd);

                    Style coordStyle = style
                            .withColor(0xFF00E3D1)
                            .withUnderline(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, activeMatch.command))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal("§bСоздать метку?")));

                    result.append(Text.literal(sub).setStyle(coordStyle));
                    currentLocalIdx = localMatchEnd;
                } else {
                    int nextMatchStart = len;
                    for (CoordMatch m : matches) {
                        if (m.start > currentGlobalIdx) {
                            int relativeStart = m.start - partStart;
                            if (relativeStart < nextMatchStart) {
                                nextMatchStart = relativeStart;
                            }
                        }
                    }
                    String sub = part.substring(currentLocalIdx, nextMatchStart);
                    result.append(Text.literal(sub).setStyle(style));
                    currentLocalIdx = nextMatchStart;
                }
            }

            globalIndex[0] += len;
            return Optional.empty();
        }, Style.EMPTY);

        return result;
    }
}
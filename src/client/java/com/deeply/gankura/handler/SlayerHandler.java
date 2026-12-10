package com.deeply.gankura.handler;

import com.deeply.gankura.data.ModConfig;
import com.deeply.gankura.data.ModConstants;
import com.deeply.gankura.util.NotificationUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.Optional;
import java.util.regex.Matcher;

public class SlayerHandler {

    public static void handleMessage(Component message, String unformattedMsg, Minecraft client) {
        Matcher bossMatcher = ModConstants.SLAYER_BOSS_SPAWN_PATTERN.matcher(unformattedMsg);
        if (bossMatcher.matches()) {
            if (ModConfig.Combat.enableSlayerBossSpawnTitle) {
                MutableComponent title = Component.literal("SLAYER BOSS!")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
                MutableComponent subtitle = extractStyledName(message, unformattedMsg, bossMatcher);
                client.execute(() -> NotificationUtils.showTitle(client, title, subtitle));
            }
            return;
        }

        Matcher minibossMatcher = ModConstants.SLAYER_MINIBOSS_SPAWN_PATTERN.matcher(unformattedMsg);
        if (minibossMatcher.matches()) {
            if (ModConfig.Combat.enableSlayerMinibossSpawnTitle) {
                MutableComponent title = Component.literal("MINIBOSS!")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                MutableComponent subtitle = extractStyledName(message, unformattedMsg, minibossMatcher);
                client.execute(() -> NotificationUtils.showTitle(client, title, subtitle));
            }
        }
    }

    private static MutableComponent extractStyledName(Component message, String unformattedMsg, Matcher matcher) {
        int start = matcher.start(1);
        int end = matcher.end(1);
        while (start < end && Character.isWhitespace(unformattedMsg.charAt(start))) start++;
        while (end > start && Character.isWhitespace(unformattedMsg.charAt(end - 1))) end--;

        MutableComponent styled = sliceStyled(message, start, end);
        if (!styled.getString().isEmpty()) return styled;
        return Component.literal(matcher.group(1).trim()).withStyle(ChatFormatting.YELLOW);
    }

    // チャット Component から [start, end) の可視文字範囲を元の色のまま切り出す。
    // Component の Style と文字列内の § コードのどちらで色が付いていても引き継ぐ
    private static MutableComponent sliceStyled(Component message, int start, int end) {
        MutableComponent result = Component.empty();
        int[] cursor = {0};

        message.visit((style, part) -> {
            if (cursor[0] >= end) return Optional.of(Boolean.TRUE);

            Style currentStyle = style;
            StringBuilder buf = new StringBuilder();
            int len = part.length();
            for (int i = 0; i < len; i++) {
                char c = part.charAt(i);
                if (c == '§' && i + 1 < len) {
                    ChatFormatting fmt = ChatFormatting.getByCode(part.charAt(i + 1));
                    if (fmt != null) {
                        if (!buf.isEmpty()) {
                            result.append(Component.literal(buf.toString()).withStyle(currentStyle));
                            buf.setLength(0);
                        }
                        currentStyle = fmt == ChatFormatting.RESET ? Style.EMPTY : currentStyle.applyFormat(fmt);
                        i++;
                        continue;
                    }
                }
                int pos = cursor[0]++;
                if (pos >= start && pos < end) {
                    buf.append(c);
                }
            }
            if (!buf.isEmpty()) {
                result.append(Component.literal(buf.toString()).withStyle(currentStyle));
            }
            return cursor[0] >= end ? Optional.of(Boolean.TRUE) : Optional.empty();
        }, Style.EMPTY);

        return result;
    }
}

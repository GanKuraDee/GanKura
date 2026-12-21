package com.deeply.gankura.handler;

import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.MobVisual;
import com.deeply.gankura.data.ModConfig;
import com.deeply.gankura.data.ModConstants;
import com.deeply.gankura.data.SlayerLootStore;
import com.deeply.gankura.data.SlayerRareDropTier;
import com.deeply.gankura.util.NotificationUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.Optional;
import java.util.regex.Matcher;

public class SlayerHandler {

    // クエスト完了や Auto-Slayer 切替でサイドバーから Slayer Quest が一瞬消えた直後のドロップを拾う猶予
    private static final long RECENT_QUEST_GRACE_MS = 10_000L;

    public static void handleMessage(Component message, String unformattedMsg, Minecraft client) {
        Matcher bossMatcher = ModConstants.SLAYER_BOSS_SPAWN_PATTERN.matcher(unformattedMsg);
        if (bossMatcher.matches()) {
            if (ModConfig.Combat.Slayer.enableSlayerBossSpawnTitle) {
                MutableComponent title = Component.literal("SLAYER BOSS!")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
                MutableComponent subtitle = extractStyledName(message, unformattedMsg, bossMatcher);
                client.execute(() -> NotificationUtils.showTitle(client, title, subtitle));
            }
            return;
        }

        Matcher minibossMatcher = ModConstants.SLAYER_MINIBOSS_SPAWN_PATTERN.matcher(unformattedMsg);
        if (minibossMatcher.matches()) {
            if (ModConfig.Combat.Slayer.enableSlayerMinibossSpawnTitle) {
                MutableComponent title = Component.literal("MINIBOSS!")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                MutableComponent subtitle = extractStyledName(message, unformattedMsg, minibossMatcher);
                client.execute(() -> NotificationUtils.showTitle(client, title, subtitle));
            }
            return;
        }

        if (!GameState.Server.isSkyblock()) return;

        Matcher dropMatcher = ModConstants.SLAYER_RARE_DROP_PATTERN.matcher(unformattedMsg);
        if (dropMatcher.matches()) {
            // 通常モブ等も "VERY RARE DROP!" を出すため、スレイヤークエスト中または完了直後のみ扱う
            MobVisual.SlayerType slayerType = GameState.Slayer.sidebarQuest;
            if (slayerType == null
                    && GameState.Slayer.lastQuest != null
                    && GameState.Slayer.lastQuestSeenAt > 0
                    && System.currentTimeMillis() - GameState.Slayer.lastQuestSeenAt <= RECENT_QUEST_GRACE_MS) {
                slayerType = GameState.Slayer.lastQuest;
            }
            if (slayerType == null) return;

            MutableComponent itemComponent = extractStyledGroup(message, unformattedMsg, dropMatcher, 2, ChatFormatting.GOLD);
            int count = SlayerLootStore.recordDrop(slayerType, itemComponent);

            if (!ModConfig.Combat.Slayer.enableSlayerDropAlerts) return;
            SlayerRareDropTier tier = SlayerRareDropTier.fromChatHeader(dropMatcher.group(1));
            if (tier == null || !isTracked(tier)) return;

            if (client.player != null) {
                MutableComponent chatMsg = Component.empty()
                        .append(client.player.getDisplayName())
                        .append(Component.literal(" has obtained ").withStyle(ChatFormatting.YELLOW))
                        .append(NotificationUtils.deepCopy(itemComponent))
                        .append(Component.literal("!").withStyle(ChatFormatting.YELLOW));
                if (count > 0) {
                    chatMsg.append(Component.literal(" (#" + count + ")").withStyle(ChatFormatting.GRAY));
                }
                NotificationUtils.sendSystemChatNextTick(chatMsg);
            }

            MutableComponent title = extractStyledGroup(message, unformattedMsg, dropMatcher, 1, ChatFormatting.LIGHT_PURPLE);
            Component subtitle = count > 0 ? NotificationUtils.dropSubtitle(itemComponent, count) : itemComponent;
            client.execute(() -> NotificationUtils.queueCustomDropAlert(client, title, subtitle, true));
        }
    }

    private static boolean isTracked(SlayerRareDropTier tier) {
        SlayerRareDropTier[] tracked = ModConfig.Combat.Slayer.trackedSlayerDrops;
        if (tracked == null) return false;
        for (SlayerRareDropTier entry : tracked) {
            if (entry == tier) return true;
        }
        return false;
    }

    private static MutableComponent extractStyledName(Component message, String unformattedMsg, Matcher matcher) {
        return extractStyledGroup(message, unformattedMsg, matcher, 1, ChatFormatting.YELLOW);
    }

    private static MutableComponent extractStyledGroup(Component message, String unformattedMsg,
                                                       Matcher matcher, int group, ChatFormatting fallbackColor) {
        int start = matcher.start(group);
        int end = matcher.end(group);
        while (start < end && Character.isWhitespace(unformattedMsg.charAt(start))) start++;
        while (end > start && Character.isWhitespace(unformattedMsg.charAt(end - 1))) end--;

        MutableComponent styled = sliceStyled(message, start, end);
        if (!styled.getString().isEmpty()) return styled;
        return Component.literal(matcher.group(group).trim()).withStyle(fallbackColor);
    }

    // チャット Component から [start, end) の可視文字範囲を元の色のまま切り出す。
    // Component の Style と文字列内の § コードのどちらで色が付いていても引き継ぐ
    private static MutableComponent sliceStyled(Component message, int start, int end) {
        MutableComponent result = Component.empty();
        int[] cursor = {0};

        message.visitWithoutResult((style, part) -> {
            if (cursor[0] >= end) return FormattedText.STOP_ITERATION;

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
            return cursor[0] >= end ? FormattedText.STOP_ITERATION : Optional.empty();
        }, Style.EMPTY);

        return result;
    }
}

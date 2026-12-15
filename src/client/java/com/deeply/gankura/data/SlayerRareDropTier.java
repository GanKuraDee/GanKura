package com.deeply.gankura.data;

import java.util.List;

/**
 * Slayer ボスのレアドロップ通知対象ティア。
 * 設定画面のドラッグリスト(Add/ゴミ箱)で選択する。
 * ドラッグリストは toString() を表示に使うため、ラベルには Hypixel チャットと同じ色コードを入れている。
 */
public enum SlayerRareDropTier {
    VERY_RARE("§5Very Rare", "VERY RARE DROP!"),
    CRAZY_RARE("§dCrazy Rare", "CRAZY RARE DROP!"),
    INSANE("§cInsane", "INSANE DROP!");

    private final String label;
    private final String chatHeader;

    SlayerRareDropTier(String label, String chatHeader) {
        this.label = label;
        this.chatHeader = chatHeader;
    }

    public String label() {
        return label;
    }

    public static SlayerRareDropTier fromChatHeader(String header) {
        if (header == null) return null;
        String trimmed = header.trim();
        for (SlayerRareDropTier tier : values()) {
            if (tier.chatHeader.equalsIgnoreCase(trimmed)) return tier;
        }
        return null;
    }

    public static List<SlayerRareDropTier> defaults() {
        return List.of(values());
    }

    @Override
    public String toString() {
        return label;
    }
}

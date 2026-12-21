package com.deeply.gankura.data;

import com.deeply.gankura.util.ScoreboardUtils;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Slayer ボスからのレアドロップをスレイヤー種別ごとに記録・永続化するストア。
 * チャットで検出したアイテム名と色をそのまま順次追加していく。
 */
public final class SlayerLootStore {

    private static final Logger LOGGER = LoggerFactory.getLogger("SlayerLootStore");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("gankura")
            .resolve("slayer_loot.json");
    private static final String BUCKET_OTHER = "OTHER";
    // "2x Foul Flesh" のような個数接頭辞を分離して同一アイテムへ合算する
    private static final Pattern QUANTITY_PREFIX = Pattern.compile("^(\\d+)x\\s+(.+)$");
    private static final Pattern LEGACY_QUANTITY_PREFIX = Pattern.compile("^((?:§[0-9a-fk-orA-FK-OR])*)(\\d+)x\\s+(.*)$");

    public static final class DropEntry {
        public final String key;
        public String display;
        public int count;

        public DropEntry(String key, String display, int count) {
            this.key = key;
            this.display = display;
            this.count = count;
        }
    }

    private static final Map<String, List<DropEntry>> DROPS_BY_BUCKET = new LinkedHashMap<>();

    private SlayerLootStore() {
    }

    public static synchronized void load() {
        DROPS_BY_BUCKET.clear();
        if (!Files.exists(FILE)) return;

        try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (!(parsed instanceof JsonObject root)) return;

            for (Map.Entry<String, JsonElement> bucket : root.entrySet()) {
                if (!(bucket.getValue() instanceof JsonArray arr)) continue;
                List<DropEntry> entries = new ArrayList<>();
                for (JsonElement elem : arr) {
                    if (!(elem instanceof JsonObject obj)) continue;
                    String key = obj.has("key") ? obj.get("key").getAsString() : "";
                    String display = obj.has("display") ? obj.get("display").getAsString() : key;
                    int count = obj.has("count") ? Math.max(0, obj.get("count").getAsInt()) : 0;
                    if (!key.isBlank() && count > 0) {
                        entries.add(new DropEntry(key, display, count));
                    }
                }
                if (!entries.isEmpty()) {
                    DROPS_BY_BUCKET.put(bucket.getKey(), entries);
                }
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load slayer_loot.json", e);
        }
    }

    public static synchronized void save() {
        try {
            Files.createDirectories(FILE.getParent());
            JsonObject root = new JsonObject();
            for (Map.Entry<String, List<DropEntry>> bucket : DROPS_BY_BUCKET.entrySet()) {
                JsonArray arr = new JsonArray();
                for (DropEntry entry : bucket.getValue()) {
                    JsonObject obj = new JsonObject();
                    obj.addProperty("key", entry.key);
                    obj.addProperty("display", entry.display);
                    obj.addProperty("count", entry.count);
                    arr.add(obj);
                }
                if (!arr.isEmpty()) {
                    root.add(bucket.getKey(), arr);
                }
            }
            try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to save slayer_loot.json", e);
        }
    }

    /**
     * チャットから切り出した色付きアイテム Component を記録し、更新後の累計取得数を返す。
     * 先頭に "2x " のような個数があれば合算し、同じアイテム名は既存の行へ加算する。
     */
    public static synchronized int recordDrop(MobVisual.SlayerType slayerType, Component styledItem) {
        if (styledItem == null) return 0;
        String plain = stripLegacy(styledItem.getString()).trim();
        if (plain.isEmpty()) return 0;

        int quantity = 1;
        String key = plain;
        String display = toLegacyString(styledItem).trim();

        Matcher qtyMatcher = QUANTITY_PREFIX.matcher(plain);
        if (qtyMatcher.matches()) {
            try {
                quantity = Math.max(1, Integer.parseInt(qtyMatcher.group(1)));
                key = qtyMatcher.group(2).trim();
                display = stripQuantityPrefixFromLegacy(display, qtyMatcher.group(1));
            } catch (NumberFormatException ignored) {
                quantity = 1;
                key = plain;
            }
        }

        if (key.isEmpty()) return 0;
        if (display.isEmpty()) display = "§f" + key;

        String bucketKey = bucketKey(slayerType);
        List<DropEntry> list = DROPS_BY_BUCKET.computeIfAbsent(bucketKey, k -> new ArrayList<>());
        for (DropEntry entry : list) {
            if (entry.key.equalsIgnoreCase(key)) {
                entry.count += quantity;
                if (!display.isEmpty()) {
                    entry.display = display;
                }
                save();
                return entry.count;
            }
        }

        list.add(new DropEntry(key, display, quantity));
        save();
        return quantity;
    }

    public static synchronized List<DropEntry> entriesFor(MobVisual.SlayerType slayerType) {
        List<DropEntry> list = DROPS_BY_BUCKET.get(bucketKey(slayerType));
        if (list == null || list.isEmpty()) return Collections.emptyList();
        return List.copyOf(list);
    }

    private static String bucketKey(MobVisual.SlayerType slayerType) {
        return slayerType != null ? slayerType.name() : BUCKET_OTHER;
    }

    private static String stripLegacy(String text) {
        return ScoreboardUtils.stripColor(text);
    }

    /** レガシー色コード付き文字列の先頭から "2x " だけを、直後の色コードを保ったまま取り除く */
    private static String stripQuantityPrefixFromLegacy(String legacy, String digits) {
        Matcher m = LEGACY_QUANTITY_PREFIX.matcher(legacy);
        if (!m.matches() || !digits.equals(m.group(2))) return legacy;
        String leadingColors = m.group(1);
        String rest = m.group(3);
        // 残り側がすでに色コードで始まっていればそのまま、そうでなければ先頭の色を引き継ぐ
        if (rest.startsWith("§")) return rest;
        return leadingColors + rest;
    }

    /** Component の Style と色情報を、HUD 描画用のレガシー § コード文字列へ変換する */
    public static String toLegacyString(Component component) {
        StringBuilder sb = new StringBuilder();
        String[] lastCodes = {""};

        component.visitWithoutResult((style, part) -> {
            if (part.isEmpty()) return Optional.empty();
            String codes = styleToLegacyCodes(style);
            if (!codes.equals(lastCodes[0])) {
                if (!codes.isEmpty()) {
                    sb.append(codes);
                } else if (!lastCodes[0].isEmpty()) {
                    sb.append("§r");
                }
                lastCodes[0] = codes;
            }
            sb.append(part);
            return Optional.empty();
        }, Style.EMPTY);

        return sb.toString();
    }

    private static String styleToLegacyCodes(Style style) {
        if (style == null || style.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        TextColor color = style.getColor();
        if (color != null) {
            ChatFormatting fmt = nearestLegacyColor(color);
            if (fmt != null) sb.append(fmt);
        }
        if (style.isBold()) sb.append("§l");
        if (style.isItalic()) sb.append("§o");
        if (style.isUnderlined()) sb.append("§n");
        if (style.isStrikethrough()) sb.append("§m");
        if (style.isObfuscated()) sb.append("§k");
        return sb.toString();
    }

    private static ChatFormatting nearestLegacyColor(TextColor color) {
        int rgb = color.getValue();
        ChatFormatting best = null;
        int bestDist = Integer.MAX_VALUE;
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;

        for (ChatFormatting fmt : ChatFormatting.values()) {
            TextColor tc = TextColor.fromLegacyFormat(fmt);
            if (tc == null) continue;
            int fRgb = tc.getValue();
            if (fRgb == rgb) return fmt;
            int dr = r - ((fRgb >> 16) & 0xFF);
            int dg = g - ((fRgb >> 8) & 0xFF);
            int db = b - (fRgb & 0xFF);
            int dist = dr * dr + dg * dg + db * db;
            if (dist < bestDist) {
                bestDist = dist;
                best = fmt;
            }
        }
        return best;
    }
}

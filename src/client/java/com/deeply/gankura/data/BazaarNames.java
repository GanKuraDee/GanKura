package com.deeply.gankura.data;

import com.deeply.gankura.util.EnchantedBookId;
import com.deeply.gankura.util.JsonFetch;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 表示名から SkyBlock の ID を引く。
 *
 * Bazaar の注文画面に並ぶ品から ID が読めなかったときの控え。
 * 名前しか手掛かりが無いので、Hypixel が配っている品の一覧で引き当てる。
 * ID が読める品では一度も使われないので、必要になってから取りに行く
 */
public final class BazaarNames {

    private static final Logger LOGGER = LoggerFactory.getLogger("GanKura/BazaarNames");

    private static final String ITEMS_URL = "https://api.hypixel.net/v2/resources/skyblock/items";

    private static final long RETRY_COOLDOWN_MS = 60_000;

    private static volatile Map<String, String> idsByName = Map.of();
    private static volatile boolean loaded = false;
    private static volatile long lastAttempt = 0;
    private static volatile boolean lastFailed = false;
    private static final AtomicBoolean fetching = new AtomicBoolean();

    private BazaarNames() {
    }

    /** 分からなければ null。初めて聞かれたときは、裏で一覧を取りに行く */
    public static String idOf(String displayName) {
        prefetch();

        String id = idsByName.get(displayName);
        // エンチャント本は一覧に載っていないので、名前から組み立てる
        return id != null ? id : EnchantedBookId.of(displayName);
    }

    /**
     * 一覧を先に取りに行かせる。
     *
     * 取りに行くのは裏なので、聞かれたその場では間に合わない。
     * 一度に多くの品を引くときは、その前にここで頼んでおく。
     * 取得済みなら何もしないので、何度呼んでも構わない
     */
    public static void prefetch() {
        if (!loaded && System.currentTimeMillis() - lastAttempt >= RETRY_COOLDOWN_MS
                && fetching.compareAndSet(false, true)) {
            lastAttempt = System.currentTimeMillis();
            JsonFetch.run(BazaarNames::fetch);
        }
    }

    private static void fetch() {
        try (JsonReader reader = JsonFetch.open(ITEMS_URL)) {
            if (reader == null) throw new IOException(ITEMS_URL + " is gone");

            idsByName = read(reader);
            loaded = true;
            lastFailed = false;
        } catch (Exception e) {
            if (!lastFailed) LOGGER.warn("Could not read the item names: {}", e.toString());
            lastFailed = true;
        } finally {
            fetching.set(false);
        }
    }

    private static Map<String, String> read(JsonReader reader) throws IOException {
        Map<String, String> names = new HashMap<>();

        reader.beginObject();
        while (reader.hasNext()) {
            if (!reader.nextName().equals("items")) {
                reader.skipValue();
                continue;
            }

            reader.beginArray();
            while (reader.hasNext()) {
                readItem(reader, names);
            }
            reader.endArray();
        }
        reader.endObject();

        return names;
    }

    private static void readItem(JsonReader reader, Map<String, String> names) throws IOException {
        String id = null;
        String name = null;

        reader.beginObject();
        while (reader.hasNext()) {
            switch (reader.nextName()) {
                case "id" -> {
                    if (reader.peek() == JsonToken.STRING) id = reader.nextString();
                    else reader.skipValue();
                }
                case "name" -> {
                    if (reader.peek() == JsonToken.STRING) name = reader.nextString();
                    else reader.skipValue();
                }
                default -> reader.skipValue();
            }
        }
        reader.endObject();

        if (id != null && name != null) names.put(name.trim(), id);
    }
}

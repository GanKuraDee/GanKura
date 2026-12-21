package com.deeply.gankura.data;

import com.deeply.gankura.util.JsonFetch;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * シャードの名前から、Bazaar での ID を引く。
 *
 * シャードは中身が違っても custom_data の ID がどれも "ATTRIBUTE_SHARD" で、
 * 名前しか手掛かりが無い。
 * "Snoozle" が "SHARD_SNOOZLE" のように綴りどおりとは限らず
 * ("Bogged" は "SHARD_SEA_ARCHER")、決め打ちでは当てられないので、
 * NotEnoughUpdates が集めている対応表を使う
 */
public final class AttributeShards {

    private static final Logger LOGGER = LoggerFactory.getLogger("GanKura/AttributeShards");

    private static final String SHARDS_URL =
            "https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/constants/attribute_shards.json";

    private static final long RETRY_COOLDOWN_MS = 60_000;

    private static volatile Map<String, String> idsByName = Map.of();
    private static volatile boolean loaded = false;
    private static volatile long lastAttempt = 0;
    private static volatile boolean lastFailed = false;
    private static final AtomicBoolean fetching = new AtomicBoolean();
    private static final AtomicInteger revision = new AtomicInteger();

    private AttributeShards() {
    }

    /** 対応表の更新番号。取得が完了すると増える */
    public static int revision() {
        return revision.get();
    }

    /** 分からなければ null。初めて聞かれたときは、裏で対応表を取りに行く */
    public static String idOf(String shardName) {
        if (!loaded && System.currentTimeMillis() - lastAttempt >= RETRY_COOLDOWN_MS
                && fetching.compareAndSet(false, true)) {
            lastAttempt = System.currentTimeMillis();
            JsonFetch.run(AttributeShards::fetch);
        }

        return idsByName.get(shardName);
    }

    private static void fetch() {
        try (JsonReader reader = JsonFetch.open(SHARDS_URL)) {
            if (reader == null) throw new IOException(SHARDS_URL + " is gone");

            idsByName = read(reader);
            loaded = true;
            lastFailed = false;
            revision.incrementAndGet();
        } catch (Exception e) {
            if (!lastFailed) LOGGER.warn("Could not read the shard names: {}", e.toString());
            lastFailed = true;
        } finally {
            fetching.set(false);
        }
    }

    private static Map<String, String> read(JsonReader reader) throws IOException {
        Map<String, String> names = new HashMap<>();

        reader.beginObject();
        while (reader.hasNext()) {
            if (!reader.nextName().equals("attributes")) {
                reader.skipValue();
                continue;
            }

            reader.beginArray();
            while (reader.hasNext()) {
                readShard(reader, names);
            }
            reader.endArray();
        }
        reader.endObject();

        return names;
    }

    private static void readShard(JsonReader reader, Map<String, String> names) throws IOException {
        String id = null;
        String name = null;

        reader.beginObject();
        while (reader.hasNext()) {
            switch (reader.nextName()) {
                case "bazaarName" -> {
                    if (reader.peek() == JsonToken.STRING) id = reader.nextString();
                    else reader.skipValue();
                }
                case "displayName" -> {
                    if (reader.peek() == JsonToken.STRING) name = reader.nextString();
                    else reader.skipValue();
                }
                default -> reader.skipValue();
            }
        }
        reader.endObject();

        // Bazaar で売られていないシャードは、対応表でも ID が空になっている
        if (id != null && !id.isEmpty() && name != null) names.put(name.trim(), id);
    }
}

package com.deeply.gankura.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * モブごとの Highlight / Tracer / Nameplate の個別設定。
 *
 * ResourcefulConfig は Map を扱えず、編集も専用画面 ({@link com.deeply.gankura.gui.MobVisualsScreen}) で行うため、
 * {@link InventoryButtonStore} と同様に自前の JSON ({@code config/gankura/mob_visuals.json}) に保存する。
 */
public final class MobVisualStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(ModConstants.LOGGER_NAME);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final class Flags {
        public boolean highlight;
        public boolean tracer;
        public boolean nameplate;

        public Flags() {
        }

        public Flags(boolean highlight, boolean tracer, boolean nameplate) {
            this.highlight = highlight;
            this.tracer = tracer;
            this.nameplate = nameplate;
        }

        public boolean any() {
            return highlight || tracer || nameplate;
        }

        public boolean all() {
            return highlight && tracer && nameplate;
        }
    }

    /** キーは {@link MobVisual#storageKey()} (例: "TheEnd.ZEALOT") */
    private static final Map<String, Flags> ENTRIES = new LinkedHashMap<>();

    /** 起動時に既存の mob_visuals.json を読み込んだか。読み込み済みなら旧 targets* からの自動移行を行わない */
    private static boolean loadedFromFile = false;

    private MobVisualStore() {
    }

    private static File file() {
        File dir = new File(FabricLoader.getInstance().getConfigDir().toFile(), "gankura");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "mob_visuals.json");
    }

    public static void load() {
        ENTRIES.clear();
        loadedFromFile = false;

        File file = file();
        if (!file.exists()) return;

        try (FileReader reader = new FileReader(file)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            if (root != null) {
                read(root);
            }
            loadedFromFile = true;
        } catch (Exception e) {
            LOGGER.warn("Failed to read mob_visuals.json, starting with empty mob visual flags", e);
        }
    }

    private static void read(JsonObject root) {
        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            if (!entry.getValue().isJsonObject()) continue;
            JsonObject obj = entry.getValue().getAsJsonObject();
            boolean hl = boolOrFalse(obj, "highlight");
            boolean tr = boolOrFalse(obj, "tracer");
            boolean np = boolOrFalse(obj, "nameplate");
            if (hl || tr || np) {
                ENTRIES.put(entry.getKey(), new Flags(hl, tr, np));
            }
        }
    }

    private static boolean boolOrFalse(JsonObject obj, String key) {
        JsonElement el = obj.get(key);
        return el != null && el.isJsonPrimitive() && el.getAsJsonPrimitive().isBoolean() && el.getAsBoolean();
    }

    public static void save() {
        JsonObject root = new JsonObject();
        for (Map.Entry<String, Flags> entry : ENTRIES.entrySet()) {
            Flags f = entry.getValue();
            if (f == null || !f.any()) continue;
            JsonObject obj = new JsonObject();
            obj.addProperty("highlight", f.highlight);
            obj.addProperty("tracer", f.tracer);
            obj.addProperty("nameplate", f.nameplate);
            root.add(entry.getKey(), obj);
        }

        try (FileWriter writer = new FileWriter(file())) {
            GSON.toJson(root, writer);
        } catch (Exception e) {
            LOGGER.error("Failed to save mob_visuals.json", e);
        }
    }

    /**
     * 旧設定の {@code targets*} 配列群からモブ個別設定へ自動移行する。
     * 既に {@code mob_visuals.json} が存在する場合は上書きしない。
     * 旧リストに入っていたモブは Highlight / Tracer / Nameplate の3つ全てを ON にする。
     */
    static void importLegacyTargets(JsonObject mobVisualsJson) {
        if (mobVisualsJson == null || loadedFromFile) return;

        int migrated = 0;
        for (MobVisual.Category category : MobVisual.Category.values()) {
            JsonElement element = mobVisualsJson.get(category.legacyConfigKey());
            if (!(element instanceof JsonArray array)) continue;

            for (JsonElement item : array) {
                if (!item.isJsonPrimitive()) continue;
                MobVisual mob = category.findByEnumName(item.getAsString());
                if (mob == null) continue;
                ENTRIES.put(mob.storageKey(), new Flags(true, true, true));
                migrated++;
            }
        }

        if (migrated > 0) {
            loadedFromFile = true;
            save();
            LOGGER.info("Migrated {} mob visual targets to mob_visuals.json", migrated);
        }
    }

    public static boolean highlight(MobVisual mob) {
        Flags f = ENTRIES.get(mob.storageKey());
        return f != null && f.highlight;
    }

    public static boolean tracer(MobVisual mob) {
        Flags f = ENTRIES.get(mob.storageKey());
        return f != null && f.tracer;
    }

    public static boolean nameplate(MobVisual mob) {
        Flags f = ENTRIES.get(mob.storageKey());
        return f != null && f.nameplate;
    }

    public static boolean anyFlagEnabled(MobVisual mob) {
        Flags f = ENTRIES.get(mob.storageKey());
        return f != null && f.any();
    }

    public static boolean allFlagsEnabled(MobVisual mob) {
        Flags f = ENTRIES.get(mob.storageKey());
        return f != null && f.all();
    }

    public static void setHighlight(MobVisual mob, boolean value) {
        Flags f = getOrCreate(mob);
        f.highlight = value;
        pruneIfEmpty(mob, f);
    }

    public static void setTracer(MobVisual mob, boolean value) {
        Flags f = getOrCreate(mob);
        f.tracer = value;
        pruneIfEmpty(mob, f);
    }

    public static void setNameplate(MobVisual mob, boolean value) {
        Flags f = getOrCreate(mob);
        f.nameplate = value;
        pruneIfEmpty(mob, f);
    }

    public static void setAll(MobVisual mob, boolean value) {
        if (value) {
            ENTRIES.put(mob.storageKey(), new Flags(true, true, true));
        } else {
            ENTRIES.remove(mob.storageKey());
        }
    }

    public static void setAll(Collection<? extends MobVisual> mobs, boolean value) {
        for (MobVisual mob : mobs) {
            setAll(mob, value);
        }
    }

    public static void setHighlightAll(Collection<? extends MobVisual> mobs, boolean value) {
        for (MobVisual mob : mobs) {
            setHighlight(mob, value);
        }
    }

    public static void setTracerAll(Collection<? extends MobVisual> mobs, boolean value) {
        for (MobVisual mob : mobs) {
            setTracer(mob, value);
        }
    }

    public static void setNameplateAll(Collection<? extends MobVisual> mobs, boolean value) {
        for (MobVisual mob : mobs) {
            setNameplate(mob, value);
        }
    }

    private static Flags getOrCreate(MobVisual mob) {
        return ENTRIES.computeIfAbsent(mob.storageKey(), k -> new Flags());
    }

    private static void pruneIfEmpty(MobVisual mob, Flags f) {
        if (!f.any()) {
            ENTRIES.remove(mob.storageKey());
        }
    }
}

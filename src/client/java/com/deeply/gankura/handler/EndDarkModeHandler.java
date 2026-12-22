package com.deeply.gankura.handler;

import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.ModConfig;
import com.deeply.gankura.util.ScoreboardUtils;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The End にいる間だけ周囲のブロックを暗くするダークモード制御。
 *
 * 実際の着色は {@link com.deeply.gankura.mixin.EndDarkModeModelMixin} と
 * {@link com.deeply.gankura.render.DarkBlockStateModel}（および Vanilla フォールバックの
 * {@link com.deeply.gankura.mixin.EndDarkModeBlockColorsMixin}）が行う。
 * エリアや設定値が変わったときに {@code levelExtractor.allChanged()}（F3+A 相当）で
 * チャンクを安全に組み直す。
 */
public final class EndDarkModeHandler {

    private static final int NO_TINT = 0xFFFFFFFF;
    private static final int SLIDER_DEBOUNCE_TICKS = 3;
    // ワールド切替直後、新ワールドのサイドバー / TabList が届くまでの最大待機 tick
    private static final int AWAIT_LOCATION_MAX_TICKS = 20;

    private static final Set<String> END_SIDEBAR_AREAS = Set.of(
            "the end",
            "dragon's nest",
            "void sepulture",
            "zealot bruiser hideout"
    );

    // 視認性を落とさないよう、目印・機能ブロック・流体・光源小物などは除外する
    private static final Set<Block> EXCLUDED = identitySet(
            Blocks.AIR, Blocks.CAVE_AIR, Blocks.VOID_AIR,
            Blocks.WATER, Blocks.LAVA,
            Blocks.DRAGON_EGG,
            Blocks.BEACON,
            Blocks.END_PORTAL, Blocks.END_GATEWAY,
            Blocks.PLAYER_HEAD, Blocks.PLAYER_WALL_HEAD,
            Blocks.CHEST, Blocks.ENDER_CHEST, Blocks.TRAPPED_CHEST,
            Blocks.FIRE, Blocks.SOUL_FIRE,
            Blocks.TORCH, Blocks.WALL_TORCH,
            Blocks.SOUL_TORCH, Blocks.SOUL_WALL_TORCH
    );

    // 黄色みの強い End Stone / Sandstone 系。青みを少し足して乗算することで
    // 泥色にならず、Dark Mode リソースパック風の落ち着いたダークグレーにする
    private static final Set<Block> WARM_END_BLOCKS = identitySet(
            Blocks.END_STONE,
            Blocks.END_STONE_BRICKS,
            Blocks.END_STONE_BRICK_SLAB,
            Blocks.END_STONE_BRICK_STAIRS,
            Blocks.END_STONE_BRICK_WALL,
            Blocks.END_PORTAL_FRAME,
            Blocks.SANDSTONE,
            Blocks.SANDSTONE_SLAB,
            Blocks.SANDSTONE_STAIRS,
            Blocks.SANDSTONE_WALL,
            Blocks.CHISELED_SANDSTONE,
            Blocks.CUT_SANDSTONE,
            Blocks.CUT_SANDSTONE_SLAB,
            Blocks.SMOOTH_SANDSTONE,
            Blocks.SMOOTH_SANDSTONE_SLAB,
            Blocks.SMOOTH_SANDSTONE_STAIRS,
            Blocks.SAND
    );

    // もともと暗い黒曜石・岩盤・黒系ブロック。潰れて真っ黒にならないよう暗化を控えめにする
    private static final Set<Block> ALREADY_DARK_BLOCKS = identitySet(
            Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN,
            Blocks.BEDROCK,
            Blocks.COAL_BLOCK, Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE,
            Blocks.CONCRETE.black(), Blocks.CONCRETE_POWDER.black(),
            Blocks.DYED_TERRACOTTA.black(), Blocks.WOOL.black(), Blocks.CARPET.black(),
            Blocks.STAINED_GLASS.black(), Blocks.STAINED_GLASS_PANE.black(),
            Blocks.BLACKSTONE, Blocks.BLACKSTONE_SLAB, Blocks.BLACKSTONE_STAIRS, Blocks.BLACKSTONE_WALL,
            Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_SLAB, Blocks.POLISHED_BLACKSTONE_STAIRS,
            Blocks.POLISHED_BLACKSTONE_WALL, Blocks.POLISHED_BLACKSTONE_BRICKS,
            Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS,
            Blocks.POLISHED_BLACKSTONE_BRICK_WALL, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS,
            Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.GILDED_BLACKSTONE,
            Blocks.BASALT, Blocks.POLISHED_BASALT, Blocks.SMOOTH_BASALT,
            Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE,
            Blocks.COBBLED_DEEPSLATE_SLAB, Blocks.COBBLED_DEEPSLATE_STAIRS, Blocks.COBBLED_DEEPSLATE_WALL,
            Blocks.POLISHED_DEEPSLATE, Blocks.POLISHED_DEEPSLATE_SLAB,
            Blocks.POLISHED_DEEPSLATE_STAIRS, Blocks.POLISHED_DEEPSLATE_WALL,
            Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICK_SLAB,
            Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.DEEPSLATE_BRICK_WALL,
            Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_SLAB,
            Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_WALL,
            Blocks.NETHER_BRICKS, Blocks.NETHER_BRICK_SLAB,
            Blocks.NETHER_BRICK_STAIRS, Blocks.NETHER_BRICK_WALL, Blocks.NETHER_BRICK_FENCE
    );

    // チャンク構築はワーカースレッドで走るため volatile で公開する
    private static volatile boolean active;
    private static volatile int warmTint = computeWarmTint(65);
    private static volatile int darkBlockTint = computeDarkBlockTint(65);
    private static volatile int otherTint = computeOtherTint(65);

    private static final BlockTintSource WARM_TINT_SOURCE = state -> active ? warmTint : NO_TINT;
    private static final BlockTintSource DARK_TINT_SOURCE = state -> active ? darkBlockTint : NO_TINT;
    private static final BlockTintSource OTHER_TINT_SOURCE = state -> active ? otherTint : NO_TINT;

    private static int appliedDarkness = 65;
    private static int pendingDarkness = -1;
    private static int sliderDebounceTicks = 0;
    private static int awaitingLocationTicks = 0;
    private static String mapAtWorldChange = null;

    private EndDarkModeHandler() {
    }

    public static void register() {
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> {
            int nowDarkness = Math.clamp(ModConfig.Combat.TheEnd.endDarkModeDarkness, 20, 85);
            appliedDarkness = nowDarkness;
            pendingDarkness = -1;
            sliderDebounceTicks = 0;
            recomputeTints(nowDarkness);

            if (!ModConfig.Combat.TheEnd.enableEndDarkMode || level == null) {
                active = false;
                awaitingLocationTicks = 0;
                mapAtWorldChange = null;
                return;
            }

            // ワールド切替直後は旧島の GameState.Server.map が一瞬残っている場合がある。
            // 新ワールドのサイドバー / バイオーム / TabList が届いた瞬間に切り替える
            awaitingLocationTicks = AWAIT_LOCATION_MAX_TICKS;
            mapAtWorldChange = GameState.Server.map;
            if (level.dimension() == Level.END && (GameState.Server.isSkyblock() || isHypixelServer(client))) {
                active = true;
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(EndDarkModeHandler::tick);
    }

    /** 今、The End ダークモードを適用するか */
    public static boolean active() {
        return active;
    }

    /** ダークモードの対象ブロックか */
    public static boolean shouldDarken(Block block) {
        return block != null && !EXCLUDED.contains(block);
    }

    /** ブロック種別に応じた乗算色 (ARGB)。非アクティブ時は白 (0xFFFFFFFF) */
    public static int tintFor(Block block) {
        if (!active || !shouldDarken(block)) return NO_TINT;
        if (WARM_END_BLOCKS.contains(block)) return warmTint;
        if (ALREADY_DARK_BLOCKS.contains(block)) return darkBlockTint;
        return otherTint;
    }

    /** Vanilla BlockColors フォールバック用の TintSource */
    public static BlockTintSource tintSourceFor(Block block) {
        if (WARM_END_BLOCKS.contains(block)) return WARM_TINT_SOURCE;
        if (ALREADY_DARK_BLOCKS.contains(block)) return DARK_TINT_SOURCE;
        return OTHER_TINT_SOURCE;
    }

    private static void tick(Minecraft client) {
        if (awaitingLocationTicks > 0) {
            if (mapAtWorldChange != null && !mapAtWorldChange.equals(GameState.Server.map)) {
                awaitingLocationTicks = 0;
            } else {
                awaitingLocationTicks--;
            }
        }

        boolean nowActive = shouldBeActive(client, client.level);
        int nowDarkness = Math.clamp(ModConfig.Combat.TheEnd.endDarkModeDarkness, 20, 85);

        if (nowActive != active) {
            active = nowActive;
            appliedDarkness = nowDarkness;
            pendingDarkness = -1;
            sliderDebounceTicks = 0;
            recomputeTints(nowDarkness);
            rebuildChunks(client);
            return;
        }

        if (!active) return;

        // スライダーを動かしている最中に毎フレーム全チャンクを再構築すると重くなるため、数 tick だけまとめる
        if (nowDarkness != appliedDarkness) {
            if (nowDarkness != pendingDarkness) {
                pendingDarkness = nowDarkness;
                sliderDebounceTicks = SLIDER_DEBOUNCE_TICKS;
            } else if (--sliderDebounceTicks <= 0) {
                appliedDarkness = nowDarkness;
                pendingDarkness = -1;
                recomputeTints(nowDarkness);
                rebuildChunks(client);
            }
        } else {
            pendingDarkness = -1;
            sliderDebounceTicks = 0;
        }
    }

    /**
     * The End 在籍判定。
     * 1. サイドバーの ⏣ 行（TabList より早く届くため遅延が最小）
     * 2. ワールド切替直後でサイドバー未着の間はバイオーム（Biomes.THE_END）で先行判定
     * 3. TabList 由来の GameState.Server.isTheEnd() を最終的な確定判定として使う
     */
    private static boolean shouldBeActive(Minecraft client, ClientLevel level) {
        if (!ModConfig.Combat.TheEnd.enableEndDarkMode || level == null) return false;

        boolean onHypixelOrSkyblock = GameState.Server.isSkyblock() || isHypixelServer(client);
        if (!onHypixelOrSkyblock) return false;

        // 1. サイドバーの ⏣ 行があれば最優先で即判定する（新ワールドの Scoreboard なので確実）
        String sidebarArea = readSidebarArea(client);
        if (sidebarArea != null) {
            awaitingLocationTicks = 0;
            if (!GameState.Server.isSkyblock()) return false;
            return END_SIDEBAR_AREAS.contains(sidebarArea);
        }

        // 2. ワールド切替直後（サイドバー・TabList 未着）はバイオームで先行判定する
        if (awaitingLocationTicks > 0) {
            if (level.dimension() == Level.END) return true;
            if (client.player != null) {
                BlockPos pos = client.player.blockPosition();
                if (level.hasChunkAt(pos)) {
                    return level.getBiome(pos).is(Biomes.THE_END);
                }
            }
            return active;
        }

        // 3. 通常時は TabList 由来の判定を使う
        return GameState.Server.isSkyblock() && GameState.Server.isTheEnd();
    }

    private static String readSidebarArea(Minecraft client) {
        List<String> lines = ScoreboardUtils.getSidebarLines(client);
        for (String raw : lines) {
            String plain = ScoreboardUtils.stripColor(raw);
            int idx = plain.indexOf('⏣');
            if (idx >= 0) {
                String area = plain.substring(idx + 1).trim();
                if (!area.isEmpty()) return area.toLowerCase(Locale.ROOT);
            }
        }
        return null;
    }

    private static boolean isHypixelServer(Minecraft client) {
        ServerData data = client.getCurrentServer();
        return data != null && data.ip != null && data.ip.toLowerCase(Locale.ROOT).contains("hypixel");
    }

    private static void recomputeTints(int darknessPercent) {
        warmTint = computeWarmTint(darknessPercent);
        darkBlockTint = computeDarkBlockTint(darknessPercent);
        otherTint = computeOtherTint(darknessPercent);
    }

    private static int computeWarmTint(int darknessPercent) {
        double base = 1.0 - (darknessPercent / 100.0);
        int r = toByte(base * 0.88);
        int g = toByte(base * 0.88);
        int b = toByte(Math.min(1.0, base * 1.24));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int computeDarkBlockTint(int darknessPercent) {
        double brightness = 1.0 - (darknessPercent / 100.0) * 0.30;
        int v = toByte(brightness);
        return 0xFF000000 | (v << 16) | (v << 8) | v;
    }

    private static int computeOtherTint(int darknessPercent) {
        double brightness = 1.0 - (darknessPercent / 100.0) * 0.78;
        int v = toByte(brightness);
        return 0xFF000000 | (v << 16) | (v << 8) | v;
    }

    private static int toByte(double factor) {
        return Math.clamp((int) Math.round(factor * 255.0), 0, 255);
    }

    // F3+A と同じ経路でチャンクを丸ごと再構築する（Sodium / Vanilla どちらでも安全）
    private static void rebuildChunks(Minecraft client) {
        if (client.level == null) return;
        client.levelExtractor.allChanged();
    }

    private static Set<Block> identitySet(Block... blocks) {
        Set<Block> set = Collections.newSetFromMap(new IdentityHashMap<>(blocks.length * 2));
        Collections.addAll(set, blocks);
        return set;
    }
}

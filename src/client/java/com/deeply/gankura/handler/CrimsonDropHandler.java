package com.deeply.gankura.handler;

import com.deeply.gankura.data.CrimsonRareDrop;
import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.ModConfig;
import com.deeply.gankura.util.NotificationUtils;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class CrimsonDropHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger("CrimsonDropHandler");
    private static int scanDurationTicks = 0;
    private static final int MAX_SCAN_DURATION = 1200;
    // 同じボスから複数ドロップしたときに全件拾えるよう、1件目で打ち切らず検出済み UUID で重複を防ぐ
    private static final int MAX_SEEN_UUIDS = 256;
    private static final Set<UUID> seenArmorStands = new LinkedHashSet<>();

    // 撃破メッセージ "{BOSS} DOWN!" の検知に使うボス名。
    // リスポーンタイマーはドロップの設定と無関係に動かす必要があるため、ドロップ一覧とは別に持つ
    private static final List<String> BOSS_NAMES = List.of(
        "MAGMA BOSS", "ASHFANG", "BARBARIAN DUKE X", "BLADESOUL", "MAGE OUTLAW"
    );

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> scan(client));
    }

    public static void reset() {
        scanDurationTicks = 0;
        seenArmorStands.clear();
    }

    // Magma Boss は 2 分、その他は 2 分のリスポーンタイマー
    private static final long RESPAWN_MAGMA_BOSS_MS = 2 * 60 * 1000L;
    private static final long RESPAWN_DEFAULT_MS    = 2 * 60 * 1000L;

    // NetworkHandler から呼ばれる。"{BOSS} DOWN!" を検知してスキャン開始 & タイマーセット
    public static void handleMessage(String unformattedMsg) {
        for (String boss : BOSS_NAMES) {
            if (unformattedMsg.contains(boss + " DOWN!")) {
                setRespawnTimer(boss);
                GameState.CrimsonDrop.killedBoss = boss;
                GameState.CrimsonDrop.isScanning = true;
                GameState.CrimsonDrop.hasShownAlert = false;
                scanDurationTicks = 0;
                return;
            }
        }
    }

    private static void setRespawnTimer(String boss) {
        long duration = "MAGMA BOSS".equals(boss) ? RESPAWN_MAGMA_BOSS_MS : RESPAWN_DEFAULT_MS;
        long endTime = System.currentTimeMillis() + duration;
        switch (boss) {
            case "BARBARIAN DUKE X" -> GameState.BarbarianDukeX.respawnEndTime = endTime;
            case "BLADESOUL"        -> GameState.Bladesoul.respawnEndTime       = endTime;
            case "MAGE OUTLAW"      -> GameState.MageOutlaw.respawnEndTime      = endTime;
            case "ASHFANG"          -> GameState.Ashfang.respawnEndTime         = endTime;
            case "MAGMA BOSS"       -> GameState.MagmaBoss.respawnEndTime       = endTime;
        }
    }

    private static void scan(Minecraft client) {
        if (!GameState.CrimsonDrop.isScanning) {
            scanDurationTicks = 0;
            return;
        }

        boolean isCrimsonIsle = GameState.Server.isCrimsonIsle();
        if (!isCrimsonIsle) return;

        if (client.level == null || client.player == null) return;

        scanDurationTicks++;
        if (scanDurationTicks > MAX_SCAN_DURATION) {
            GameState.CrimsonDrop.isScanning = false;
            scanDurationTicks = 0;
            return;
        }

        String killedBoss = GameState.CrimsonDrop.killedBoss;
        List<CrimsonRareDrop> trackedNameDrops = nameMatchedDrops(killedBoss);
        AABB scanBox = client.player.getBoundingBox().inflate(30.0);

        for (Entity entity : client.level.getEntitiesOfClass(ArmorStand.class, scanBox, e -> true)) {
            if (!(entity instanceof ArmorStand armorStand)) continue;
            if (!armorStand.hasCustomName()) continue;
            if (seenArmorStands.contains(armorStand.getUUID())) continue;
            Component customName = armorStand.getCustomName();
            if (customName == null) continue;

            String nameStr = customName.getString();

            // Magma Cube Pet: "[Lvl 1] Magma Cube" に完全一致した場合のみ、色で Epic/Legendary を判別
            if (nameStr.equals("[Lvl 1] Magma Cube")) {
                if (isTracked(CrimsonRareDrop.LEGENDARY_MAGMA_CUBE_PET, killedBoss)
                        && hasColor(customName, ChatFormatting.GOLD)) {
                    rememberArmorStand(armorStand.getUUID());
                    CrimsonRareDrop.LEGENDARY_MAGMA_CUBE_PET.increment();
                    Component itemName = NotificationUtils.petDropText("LEGENDARY", ChatFormatting.GOLD, "Magma Cube");
                    notifyDrop(client, itemName, CrimsonRareDrop.LEGENDARY_MAGMA_CUBE_PET.count());
                    continue;
                } else if (isTracked(CrimsonRareDrop.EPIC_MAGMA_CUBE_PET, killedBoss)
                        && hasColor(customName, ChatFormatting.DARK_PURPLE)) {
                    rememberArmorStand(armorStand.getUUID());
                    CrimsonRareDrop.EPIC_MAGMA_CUBE_PET.increment();
                    Component itemName = NotificationUtils.petDropText("EPIC", ChatFormatting.DARK_PURPLE, "Magma Cube");
                    notifyDrop(client, itemName, CrimsonRareDrop.EPIC_MAGMA_CUBE_PET.count());
                    continue;
                }
            }

            // アイテム名による判定。"Hot Kuudra Key" が "Kuudra Key" に埋もれないよう、
            // 長い名前から順に照合する
            for (CrimsonRareDrop drop : trackedNameDrops) {
                if (nameStr.contains(drop.itemName())) {
                    rememberArmorStand(armorStand.getUUID());
                    drop.increment();
                    notifyDrop(client, Component.literal(drop.label()), drop.count());
                    break;
                }
            }
        }
    }

    private static void rememberArmorStand(UUID uuid) {
        if (seenArmorStands.size() >= MAX_SEEN_UUIDS) {
            Iterator<UUID> it = seenArmorStands.iterator();
            if (it.hasNext()) {
                it.next();
                it.remove();
            }
        }
        seenArmorStands.add(uuid);
    }

    // 設定画面のドラッグリストで有効になっていて、かつ撃破したボスのドロップになりうるものだけを返す
    private static List<CrimsonRareDrop> nameMatchedDrops(String killedBoss) {
        return java.util.Arrays.stream(ModConfig.Combat.CrimsonIsle.trackedCrimsonDrops)
                .filter(drop -> drop.itemName() != null)
                .filter(drop -> drop.matchesBoss(killedBoss))
                .sorted(Comparator.comparingInt((CrimsonRareDrop drop) -> drop.itemName().length()).reversed())
                .toList();
    }

    private static boolean isTracked(CrimsonRareDrop drop, String killedBoss) {
        return drop.matchesBoss(killedBoss) && java.util.Arrays.asList(ModConfig.Combat.CrimsonIsle.trackedCrimsonDrops).contains(drop);
    }

    private static boolean hasColor(Component text, ChatFormatting targetFormatting) {
        TextColor targetColor = TextColor.fromLegacyFormat(targetFormatting);
        if (targetColor == null) return false;
        int targetRgb = targetColor.getValue();
        TextColor selfColor = text.getStyle().getColor();
        if (selfColor != null && selfColor.getValue() == targetRgb) return true;
        for (Component sibling : text.getSiblings()) {
            if (hasColor(sibling, targetFormatting)) return true;
        }
        return false;
    }

    private static void notifyDrop(Minecraft client, Component itemName, int count) {
        GameState.CrimsonDrop.hasShownAlert = true;
        LOGGER.info("Crimson Drop Detected: " + itemName.getString());

        if (!ModConfig.Combat.CrimsonIsle.enableCrimsonDropAlerts) return;

        NotificationUtils.queueDropAlert(client, itemName, count);

        Component playerName = client.player.getDisplayName();
        MutableComponent chatMsg = Component.empty()
                .append(playerName)
                .append(Component.literal(" has obtained ").withStyle(ChatFormatting.YELLOW))
                .append(itemName)
                .append(Component.literal("!").withStyle(ChatFormatting.YELLOW))
                // Loot Tracker で数えて何個目か。タイトルの "#2" と同じ数
                .append(Component.literal(" (#" + count + ")").withStyle(ChatFormatting.GRAY));
        NotificationUtils.sendSystemChat(client, chatMsg);
    }
}

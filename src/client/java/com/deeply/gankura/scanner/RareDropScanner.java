package com.deeply.gankura.scanner;

import com.deeply.gankura.data.DragonRareDrop;
import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.GolemRareDrop;
import com.deeply.gankura.data.LootStats;
import com.deeply.gankura.data.ModConfig;
import com.deeply.gankura.data.ModConstants;
import com.deeply.gankura.util.NotificationUtils;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.ChatFormatting;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class RareDropScanner {
    private static final Logger LOGGER = LoggerFactory.getLogger("RareDropScanner");

    private static int scanDurationTicks = 0;
    private static final int MAX_SCAN_DURATION = 1200; // 60秒間スキャン
    // 同じボスから複数ドロップしたときに全件拾えるよう、1件目で打ち切らず検出済み UUID で重複を防ぐ
    private static final int MAX_SEEN_UUIDS = 256;
    private static final Set<UUID> seenArmorStands = new HashSet<>();

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> scan(client));
    }

    public static void startScan() {
        GameState.Player.isLootScanning = true;
        GameState.Player.hasShownDropAlert = false;
        scanDurationTicks = 0;
    }

    public static void reset() {
        scanDurationTicks = 0;
        seenArmorStands.clear();
    }

    private static void scan(Minecraft client) {
        if (!GameState.Player.isLootScanning) {
            scanDurationTicks = 0;
            return;
        }

        if (!GameState.Server.isTheEnd()) return;

        if (client.level == null || client.player == null) return;

        scanDurationTicks++;
        if (scanDurationTicks > MAX_SCAN_DURATION) {
            GameState.Player.isLootScanning = false;
            scanDurationTicks = 0;
            return;
        }

        // プレイヤー周囲30ブロック以内のArmorStandのみスキャン
        // Yarn: expand -> Mojang: inflate
        AABB scanBox = client.player.getBoundingBox().inflate(30.0);
        for (ArmorStand armorStand : client.level.getEntitiesOfClass(ArmorStand.class, scanBox, e -> true)) {
            if (!armorStand.hasCustomName()) continue;
            if (seenArmorStands.contains(armorStand.getUUID())) continue;

            Component customName = armorStand.getCustomName();
            if (customName == null) continue;

            String nameString = customName.getString();

            // 1. Tier Boost Core (金)
            if (isTracked(GolemRareDrop.TIER_BOOST_CORE)
                    && ModConstants.containsIgnoreCase(nameString, "Tier Boost Core") && hasColor(customName, ChatFormatting.GOLD)) {
                rememberArmorStand(armorStand.getUUID());
                LootStats.addTierBoostCore();
                notifyDrop(client, Component.literal(GolemRareDrop.TIER_BOOST_CORE.label()),
                        GolemRareDrop.TIER_BOOST_CORE.count(), ModConfig.Combat.TheEnd.enableDropAlerts);
            }

            // 2. Protection VII (End Stone Protector / Epic)
            else if (isTracked(GolemRareDrop.PROTECTION_VII)
                    && ModConstants.containsIgnoreCase(nameString, "Protection VII")) {
                rememberArmorStand(armorStand.getUUID());
                LootStats.addProtectionViiBook();
                notifyDrop(client, Component.literal(GolemRareDrop.PROTECTION_VII.label()),
                        GolemRareDrop.PROTECTION_VII.count(), ModConfig.Combat.TheEnd.enableDropAlerts);
            }

            // 3. [Lvl 1] Golem (Legendary / Epic)
            else if (ModConstants.containsIgnoreCase(nameString, "[Lvl 1] Golem")) {
                if (isTracked(GolemRareDrop.LEGENDARY_GOLEM_PET) && hasColor(customName, ChatFormatting.GOLD)) {
                    rememberArmorStand(armorStand.getUUID());
                    LootStats.addLegendaryGolemPet();
                    MutableComponent itemText = NotificationUtils.petDropText("LEGENDARY", ChatFormatting.GOLD, "Golem");
                    notifyDrop(client, itemText, GolemRareDrop.LEGENDARY_GOLEM_PET.count(),
                            ModConfig.Combat.TheEnd.enableDropAlerts);
                }
                else if (isTracked(GolemRareDrop.EPIC_GOLEM_PET) && hasColor(customName, ChatFormatting.DARK_PURPLE)) {
                    rememberArmorStand(armorStand.getUUID());
                    LootStats.addEpicGolemPet();
                    MutableComponent itemText = NotificationUtils.petDropText("EPIC", ChatFormatting.DARK_PURPLE, "Golem");
                    notifyDrop(client, itemText, GolemRareDrop.EPIC_GOLEM_PET.count(),
                            ModConfig.Combat.TheEnd.enableDropAlerts);
                }
            }

            // 4. [Lvl 1] Ender Dragon (Legendary / Epic)
            else if (ModConstants.containsIgnoreCase(nameString, "[Lvl 1] Ender Dragon")) {
                if (isTracked(DragonRareDrop.LEGENDARY_DRAGON_PET) && hasColor(customName, ChatFormatting.GOLD)) {
                    rememberArmorStand(armorStand.getUUID());
                    LootStats.addLegendaryDragonPet();
                    MutableComponent dragonText = NotificationUtils.petDropText("LEGENDARY", ChatFormatting.GOLD, "Ender Dragon");
                    notifyDrop(client, dragonText, DragonRareDrop.LEGENDARY_DRAGON_PET.count(),
                            ModConfig.Combat.TheEnd.enableDragonDropAlerts);
                }
                else if (isTracked(DragonRareDrop.EPIC_DRAGON_PET) && hasColor(customName, ChatFormatting.DARK_PURPLE)) {
                    rememberArmorStand(armorStand.getUUID());
                    LootStats.addEpicDragonPet();
                    MutableComponent dragonText = NotificationUtils.petDropText("EPIC", ChatFormatting.DARK_PURPLE, "Ender Dragon");
                    notifyDrop(client, dragonText, DragonRareDrop.EPIC_DRAGON_PET.count(),
                            ModConfig.Combat.TheEnd.enableDragonDropAlerts);
                }
            }

            // 5. Power VII (Superior Dragon / Epic)
            else if (isTracked(DragonRareDrop.POWER_VII)
                    && ModConstants.containsIgnoreCase(nameString, "Power VII")) {
                rememberArmorStand(armorStand.getUUID());
                LootStats.addPowerViiBook();
                notifyDrop(client, Component.literal(DragonRareDrop.POWER_VII.label()),
                        DragonRareDrop.POWER_VII.count(), ModConfig.Combat.TheEnd.enableDragonDropAlerts);
            }
        }
    }

    private static void rememberArmorStand(UUID uuid) {
        if (seenArmorStands.size() >= MAX_SEEN_UUIDS) {
            seenArmorStands.clear();
        }
        seenArmorStands.add(uuid);
    }

    // 設定画面のドラッグリストから外されたドロップはスキャンしない
    private static boolean isTracked(GolemRareDrop drop) {
        return java.util.Arrays.asList(ModConfig.Combat.TheEnd.trackedGolemDrops).contains(drop);
    }

    private static boolean isTracked(DragonRareDrop drop) {
        return java.util.Arrays.asList(ModConfig.Combat.TheEnd.trackedDragonDrops).contains(drop);
    }

    private static void notifyDrop(Minecraft client, Component itemText, int count, boolean isAlertEnabled) {
        if (isAlertEnabled) {
            NotificationUtils.queueDropAlert(client, itemText, count);

            Component playerName = client.player.getDisplayName();
            MutableComponent chatMsg = Component.empty()
                    .append(playerName)
                    .append(Component.literal(" has obtained ").withStyle(ChatFormatting.YELLOW))
                    .append(itemText)
                    .append(Component.literal("!").withStyle(ChatFormatting.YELLOW))
                    // Loot Tracker で数えて何個目か。タイトルの "#2" と同じ数
                    .append(Component.literal(" (#" + count + ")").withStyle(ChatFormatting.GRAY));

            NotificationUtils.sendSystemChat(client, chatMsg);
        }
        GameState.Player.hasShownDropAlert = true;
        LOGGER.info("Rare Drop Detected: " + itemText.getString());
    }

    private static boolean hasColor(Component text, ChatFormatting targetFormatting) {
        TextColor targetColor = TextColor.fromLegacyFormat(targetFormatting);
        if (targetColor == null) return false;

        TextColor selfColor = text.getStyle().getColor();
        if (selfColor != null && selfColor.equals(targetColor)) {
            return true;
        }

        for (Component sibling : text.getSiblings()) {
            if (hasColor(sibling, targetFormatting)) {
                return true;
            }
        }

        return false;
    }
}
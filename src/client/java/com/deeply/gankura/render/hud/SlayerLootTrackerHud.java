package com.deeply.gankura.render.hud;

import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.MobVisual;
import com.deeply.gankura.data.ModConfig;
import com.deeply.gankura.data.SlayerLootStore;
import com.deeply.gankura.render.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/**
 * Slayer ボスのレアドロップを、チャットから検出したアイテム名と色のまま順次追加表示する HUD。
 */
public class SlayerLootTrackerHud extends HudElement {

    public SlayerLootTrackerHud() {
        super("slayer_loot_tracker", 10, 120, 1.0f, 170, 56,
                () -> ModConfig.Combat.Slayer.showSlayerLootTrackerHud,
                SlayerLootTrackerHud::isVisibleInGame);
    }

    private static boolean isVisibleInGame() {
        if (!GameState.Server.isSkyblock()) return false;
        if (ModConfig.Combat.Slayer.slayerLootTrackerOnlyInQuest) {
            return GameState.Slayer.sidebarQuest != null;
        }
        return true;
    }

    @Override
    public void renderElement(GuiGraphicsExtractor graphics, boolean isPreview) {
        Font font = Minecraft.getInstance().font;

        if (isPreview) {
            text(graphics, font, "§c§lSlayer Loot Tracker", 0, 0, 0xFFFFFFFF, true);
            text(graphics, font, "§6Primordial Eye§f: §f1", 0, 12, 0xFFFFFFFF, true);
            text(graphics, font, "§6Shriveled Wasp§f: §f3", 0, 24, 0xFFFFFFFF, true);
            text(graphics, font, "§5Tarantula Talisman§f: §f2", 0, 36, 0xFFFFFFFF, true);
            return;
        }

        MobVisual.SlayerType slayerType = GameState.Slayer.sidebarQuest != null
                ? GameState.Slayer.sidebarQuest
                : GameState.Slayer.lastQuest;
        String header = slayerType != null
                ? "§c§l" + slayerType.displayName() + " Loot Tracker"
                : "§c§lSlayer Loot Tracker";
        text(graphics, font, header, 0, 0, 0xFFFFFFFF, true);

        List<SlayerLootStore.DropEntry> entries = SlayerLootStore.entriesFor(slayerType);
        int y = 12;
        if (entries.isEmpty()) {
            text(graphics, font, "§8No drops yet", 0, y, 0xFFFFFFFF, true);
            return;
        }

        for (SlayerLootStore.DropEntry entry : entries) {
            text(graphics, font, entry.display + "§f: §f" + entry.count, 0, y, 0xFFFFFFFF, true);
            y += 12;
        }
    }
}

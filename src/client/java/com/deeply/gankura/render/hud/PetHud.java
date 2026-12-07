package com.deeply.gankura.render.hud;

import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.ModConfig;
import com.deeply.gankura.render.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor; // 26.1.2仕様

public class PetHud extends HudElement {
    public PetHud() {
        super("pet", 10, 10, 1.0f, 200, 34, () -> ModConfig.GeneralHud.showPetHud, () -> true);
    }

    @Override
    public void renderElement(GuiGraphicsExtractor graphics, boolean isPreview) {
        // Minecraft.getInstance().font を使用
        Font font = Minecraft.getInstance().font;

        // プレビュー時はダミー、それ以外はGameStateから取得
        String petText = isPreview
                ? "§7[Pet Lvl] §fPet Name"
                : (GameState.Player.activePetName != null ? GameState.Player.activePetName : "§7None");

        // GuiGraphicsExtractor のメソッド: text(Font, String, x, y, color, shadow)
        text(graphics, font, "§e§lActive Pet", 0, 0, 0xFFFFFFFF, true);

        // 案内文は2行あるので、改行で分けて順に描く
        int y = 12;
        for (String line : petText.split("\n")) {
            text(graphics, font, line, 0, y, 0xFFFFFFFF, true);
            y += 10;
        }
    }
}
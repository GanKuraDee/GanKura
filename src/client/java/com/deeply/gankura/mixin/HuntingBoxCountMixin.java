package com.deeply.gankura.mixin;

import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.ModConfig;
import com.deeply.gankura.util.TierText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hunting Box に並ぶシャードへ、今の所持数を添える。
 *
 * 所持数はロアの "Owned: 72 Shards" にしか書かれておらず、
 * 1つずつカーソルを合わせないと分からない。
 * アイテムの個数と同じ右下の隅に出して、一覧のまま見比べられるようにする。
 * 26.4: スロット描画は SlotWidget#extractWidgetRenderState へ移動した
 */
@Mixin(SlotWidget.class)
public class HuntingBoxCountMixin {

    @Shadow @Final private Slot slot;

    // 題は "(1/7) Hunting Box" のようにページ数が頭に付く
    @Unique
    private static final String MENU_TITLE = "Hunting Box";

    // 数字を置く位置。アイテムの個数と同じ、右下の隅
    @Unique
    private static final int COUNT_RIGHT = 17;
    @Unique
    private static final int COUNT_BOTTOM = 9;
    @Unique
    private static final int COUNT_COLOR = 0xFFFFFF55;

    // 4桁を超えると枠からはみ出して読めないので、そこから先は丸める
    @Unique
    private static final int SHORTEN_FROM = 10000;
    @Unique
    private static final int THOUSAND = 1000;

    // 数字は読めないと意味が無いので、アイテムを描いた後に重ねる
    @Inject(method = "extractWidgetRenderState", at = @At("TAIL"))
    private void gankura$markShardsOwned(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!this.slot.isActive()) return;
        if (!ModConfig.Interface.enableHuntingBoxTweaks || !ModConfig.Interface.showShardsOwned) return;
        if (!GameState.Server.isSkyblock()) return;

        Minecraft client = Minecraft.getInstance();
        Screen screen = client.gui.screen();
        if (screen == null || !screen.getTitle().getString().contains(MENU_TITLE)) return;

        Integer owned = TierText.shardsOwned(this.slot.getItem());
        if (owned == null) return;

        AbstractWidget widget = (AbstractWidget) (Object) this;
        int x = widget.getX() + 1;
        int y = widget.getY() + 1;
        Font font = client.font;
        String text = gankura$shorten(owned);

        graphics.text(font, text, x + COUNT_RIGHT - font.width(text), y + COUNT_BOTTOM,
                COUNT_COLOR);
    }

    @Unique
    private static String gankura$shorten(int owned) {
        if (owned < SHORTEN_FROM) return String.valueOf(owned);
        return owned / THOUSAND + "k";
    }
}

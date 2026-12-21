package com.deeply.gankura.mixin;

import com.deeply.gankura.handler.AuctionHandler;
import com.deeply.gankura.handler.BazaarOrderHandler;
import com.deeply.gankura.handler.CommissionHandler;
import com.deeply.gankura.handler.DnaAnalyzerHandler;
import com.deeply.gankura.handler.FarmingContestHandler;
import com.deeply.gankura.handler.VisitorHandler;
import com.deeply.gankura.util.HighlightColor;
import net.minecraft.client.Minecraft;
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
 * Bazaar に出している注文と、Auction House に出している品、
 * それに終わっている依頼と、来客に渡せるかどうか、
 * コンテストの褒美を受け取ったかどうかの枠を塗る。
 *
 * 何色に塗るかは {@link BazaarOrderHandler} と {@link AuctionHandler}、
 * {@link CommissionHandler}、{@link VisitorHandler}、
 * {@link DnaAnalyzerHandler}、
 * {@link FarmingContestHandler} が決める。
 * 26.4: スロット描画は SlotWidget#extractWidgetRenderState へ移動した
 */
@Mixin(SlotWidget.class)
public class SlotHighlightMixin {

    @Shadow @Final private Slot slot;

    @Unique
    private static final int SLOT_SIZE = 16;

    // アイテムより先に塗る。後から重ねると品が透けて見づらくなるので、下に敷く
    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void gankura$markOwnOffers(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!this.slot.isActive()) return;

        Screen screen = Minecraft.getInstance().gui.screen();
        if (screen == null) return;
        String title = screen.getTitle().getString();

        Integer color = null;
        if (BazaarOrderHandler.inOrderMenu(title)) {
            color = BazaarOrderHandler.colorFor(this.slot);
        } else if (AuctionHandler.inManageMenu(title)) {
            color = AuctionHandler.colorFor(this.slot);
        } else if (CommissionHandler.inMenu(title)) {
            color = CommissionHandler.colorFor(this.slot);
        } else if (FarmingContestHandler.inMenu(title)) {
            color = FarmingContestHandler.colorFor(this.slot);
        } else if (DnaAnalyzerHandler.inMenu(title)) {
            color = DnaAnalyzerHandler.colorFor(this.slot);
        } else {
            // 来客の画面は題が来客の名前なので、題では見分けられない。中身から見る
            color = VisitorHandler.colorFor(this.slot);
        }
        if (color == null) return;

        AbstractWidget widget = (AbstractWidget) (Object) this;
        int x = widget.getX() + 1;
        int y = widget.getY() + 1;
        graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, HighlightColor.tint(color));
    }
}

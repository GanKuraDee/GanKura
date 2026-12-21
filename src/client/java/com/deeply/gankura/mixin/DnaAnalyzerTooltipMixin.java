package com.deeply.gankura.mixin;

import com.deeply.gankura.handler.DnaAnalyzerHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * DNA Analyzer の盤の上では、品の説明を出さない。
 *
 * どの枠も同じ説明しか持たないうえ、
 * 塗って示している隣の枠を覆い隠してしまう。
 * 26.4: スロットのツールチップ描画は AbstractContainerScreen#extractTooltip から
 * SlotWidget#extractTooltipForNextRenderPass へ移動した
 */
@Mixin(SlotWidget.class)
public class DnaAnalyzerTooltipMixin {

    @Shadow @Final private Slot slot;

    @Inject(method = "extractTooltipForNextRenderPass", at = @At("HEAD"), cancellable = true)
    private void gankura$hideDnaAnalyzerTooltip(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Screen screen = Minecraft.getInstance().gui.screen();
        if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) return;
        if (!DnaAnalyzerHandler.inMenu(screen.getTitle().getString())) return;

        // 枠が持つ番号は器ごとの通し番号で、持ち物側とぶつかる。器の並びから引き直す
        int slotId = containerScreen.getMenu().slots.indexOf(this.slot);
        if (!DnaAnalyzerHandler.hidesTooltip(slotId)) return;

        ci.cancel();
    }
}

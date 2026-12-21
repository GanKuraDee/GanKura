package com.deeply.gankura.mixin;

import com.deeply.gankura.render.HudRenderer;
// 26.2: extractRenderState は Gui から Hud へ移動。26.4: DeltaTracker は graphics.deltaTracker() から取得
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class HudRenderMixin {

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void onExtractRenderState(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        HudRenderer.render(graphics, graphics.deltaTracker());
    }
}
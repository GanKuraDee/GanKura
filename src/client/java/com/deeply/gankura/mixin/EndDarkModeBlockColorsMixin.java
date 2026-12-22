package com.deeply.gankura.mixin;

import com.deeply.gankura.handler.EndDarkModeHandler;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * The End ダークモード用に、未登録ブロックへ {@code BlockTintSource} を登録する。
 *
 * 主に Indigo を無効にした純 Vanilla 描画（{@code ModelBlockRenderer}）および
 * ブロック破壊・走行パーティクル（{@code TerrainParticle}）の色合わせに使用される。
 * The End 以外では {@code 0xFFFFFFFF} を返すため通常の見た目には影響しない。
 */
@Mixin(BlockColors.class)
public class EndDarkModeBlockColorsMixin {

    @Inject(method = "createDefault", at = @At("RETURN"))
    private static void gankura$registerEndDarkModeTints(CallbackInfoReturnable<BlockColors> cir) {
        BlockColors colors = cir.getReturnValue();
        if (colors == null) return;

        for (Block block : BuiltInRegistries.BLOCK) {
            if (!EndDarkModeHandler.shouldDarken(block)) continue;
            if (!colors.getTintSources(block.defaultBlockState()).isEmpty()) continue;
            colors.register(List.of(EndDarkModeHandler.tintSourceFor(block)), block);
        }
    }
}

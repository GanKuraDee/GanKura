package com.deeply.gankura.mixin;

import com.deeply.gankura.handler.EndDarkModeHandler;
import com.deeply.gankura.render.DarkBlockStateModel;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.ConcurrentHashMap;

/**
 * The End ダークモードが有効な間だけ、対象ブロックのモデルを
 * {@link DarkBlockStateModel} でラップして返す。
 *
 * チャンク構築時に Sodium / Vanilla (Indigo) の両方がここを経由する。
 * リソースパック再読み込みで新しい {@link BlockStateModelSet} が作られるとキャッシュも自動で破棄される。
 */
@Mixin(BlockStateModelSet.class)
public class EndDarkModeModelMixin {

    @Unique
    private final ConcurrentHashMap<BlockState, BlockStateModel> gankura$darkModelCache = new ConcurrentHashMap<>();

    @Inject(method = "get", at = @At("RETURN"), cancellable = true)
    private void gankura$wrapForEndDarkMode(BlockState state, CallbackInfoReturnable<BlockStateModel> cir) {
        if (!EndDarkModeHandler.active()) return;
        if (state == null || !EndDarkModeHandler.shouldDarken(state.getBlock())) return;

        BlockStateModel original = cir.getReturnValue();
        if (original == null) return;

        cir.setReturnValue(gankura$darkModelCache.computeIfAbsent(state, k -> new DarkBlockStateModel(original)));
    }
}

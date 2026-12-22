package com.deeply.gankura.render;

import com.deeply.gankura.handler.EndDarkModeHandler;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * The End ダークモード用の {@link BlockStateModel} ラッパー。
 *
 * <ul>
 *   <li>Sodium および Vanilla + Fabric API (Indigo) は {@link #emitQuads} を経由するため、
 *       {@link QuadEmitter} の {@code QuadTransform} で頂点色にダーク乗算色を掛ける。</li>
 *   <li>Indigo を無効にした純 Vanilla の {@code ModelBlockRenderer} は {@link #collectParts} を経由するため、
 *       未着色の {@link BakedQuad} に {@code tintIndex = 0} を付けたラッパーを返し、
 *       {@link com.deeply.gankura.mixin.EndDarkModeBlockColorsMixin} の {@code BlockTintSource} 側で乗算する。</li>
 * </ul>
 * どちらの経路でも乗算は 1 回だけ適用され、二重に暗くなることはない。
 */
public final class DarkBlockStateModel implements BlockStateModel {

    private final BlockStateModel delegate;
    private final ConcurrentHashMap<BlockStateModelPart, BlockStateModelPart> partCache = new ConcurrentHashMap<>();

    public DarkBlockStateModel(BlockStateModel delegate) {
        this.delegate = delegate;
    }

    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter blockView, BlockPos pos,
                          BlockState state, RandomSource random, Predicate<@Nullable Direction> cullTest) {
        int tint = EndDarkModeHandler.tintFor(state.getBlock());
        if (tint == 0xFFFFFFFF) {
            delegate.emitQuads(emitter, blockView, pos, state, random, cullTest);
            return;
        }
        emitter.pushTransform(quad -> {
            quad.multiplyColor(tint);
            return true;
        });
        try {
            delegate.emitQuads(emitter, blockView, pos, state, random, cullTest);
        } finally {
            emitter.popTransform();
        }
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
        List<BlockStateModelPart> raw = new ArrayList<>();
        delegate.collectParts(random, raw);
        for (BlockStateModelPart part : raw) {
            output.add(partCache.computeIfAbsent(part, DarkPart::new));
        }
    }

    @Override
    public Material.Baked particleMaterial() {
        return delegate.particleMaterial();
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter blockView, BlockPos pos, BlockState state) {
        return delegate.particleMaterial(blockView, pos, state);
    }

    @Override
    public int materialFlags() {
        return delegate.materialFlags();
    }

    @Override
    public int materialFlags(BlockAndTintGetter blockView, BlockPos pos, BlockState state, RandomSource random) {
        return delegate.materialFlags(blockView, pos, state, random);
    }

    private static final class DarkPart implements BlockStateModelPart {
        private static final int NULL_DIR_INDEX = 6;

        private final BlockStateModelPart delegate;
        @SuppressWarnings("unchecked")
        private final List<BakedQuad>[] cachedQuads = new List[7];

        private DarkPart(BlockStateModelPart delegate) {
            this.delegate = delegate;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable Direction direction) {
            int idx = direction == null ? NULL_DIR_INDEX : direction.ordinal();
            List<BakedQuad> cached = cachedQuads[idx];
            if (cached != null) return cached;

            List<BakedQuad> source = delegate.getQuads(direction);
            if (source.isEmpty()) {
                cachedQuads[idx] = List.of();
                return List.of();
            }

            List<BakedQuad> wrapped = new ArrayList<>(source.size());
            for (BakedQuad quad : source) {
                BakedQuad.MaterialInfo info = quad.materialInfo();
                if (info.tintIndex() == -1) {
                    BakedQuad.MaterialInfo tintedInfo = new BakedQuad.MaterialInfo(
                            info.sprite(),
                            info.layer(),
                            info.itemRenderType(),
                            info.itemGlintRenderType(),
                            info.itemGlintSpecialRenderType(),
                            0,
                            info.shadeDirectionOverride(),
                            info.lightEmission()
                    );
                    wrapped.add(new BakedQuad(
                            quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                            quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
                            quad.direction(), tintedInfo
                    ));
                } else {
                    wrapped.add(quad);
                }
            }
            List<BakedQuad> immutable = List.copyOf(wrapped);
            cachedQuads[idx] = immutable;
            return immutable;
        }

        @Override
        public boolean useAmbientOcclusion() {
            return delegate.useAmbientOcclusion();
        }

        @Override
        public Material.Baked particleMaterial() {
            return delegate.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return delegate.materialFlags();
        }
    }
}

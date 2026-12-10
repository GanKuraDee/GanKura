package com.deeply.gankura.scanner;

import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.ModConstants;
import com.mojang.authlib.properties.Property;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class GolemLocationScanner {

    // Stage 1 (Y=5) から Stage 5 (Y=9) までのスカル高さのオフセット上限
    private static final int MAX_STAGE_Y_OFFSET = 4;

    // ワールド上の End Stone Protector 像の頭スカルのスキンテクスチャハッシュ
    private static final String GOLEM_HEAD_TEXTURE =
            "a4e23d23e06f517326570bd0182333b56d410af3e86bad3dfd6eca3a7698473f";

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            scan(client);
        });
    }

    private static void scan(Minecraft client) {
        if (client.level == null || client.player == null) return;

        // エリアチェック
        if (!GameState.Server.isTheEnd()) return;

        String stage = GameState.Golem.stage;

        // Stage 1〜5 以外 (Resting / スキャン中) なら場所リセット
        if (GameState.Golem.isScanning || !ModConstants.isGolemActiveStage(stage)) {
            if (!"None".equals(GameState.Player.locationName)) {
                GameState.Player.locationName = "None";
                GameState.Player.locationPos = null;
            }
            return;
        }

        // 既に特定済みの場合は維持 (リセット防止)
        if (!"None".equals(GameState.Player.locationName)) return;

        // タブリストのステージ更新とブロック変化のタイミング差を吸収するため、Stage 1〜5 の Y=5〜9 をまとめて確認する
        for (ModConstants.GolemSpot spot : ModConstants.GOLEM_SPOTS) {
            if (!client.level.isLoaded(spot.pos())) continue;

            for (int yOffset = 0; yOffset <= MAX_STAGE_Y_OFFSET; yOffset++) {
                BlockPos targetPos = spot.pos().above(yOffset);
                if (isGolemHeadSkull(client.level, targetPos)) {
                    GameState.Player.locationName = spot.name();
                    // ステージに依存しない描画基準として、Stage 1 時点のスカル座標 (x, 5, z) を保持する
                    GameState.Player.locationPos = spot.pos();
                    return;
                }
            }
        }
    }

    // 他のバグヘッドを誤検出しないよう、プレイヤーヘッドかつ Golem 像のスキンテクスチャ一致で判定する
    private static boolean isGolemHeadSkull(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.PLAYER_HEAD) && !state.is(Blocks.PLAYER_WALL_HEAD)) return false;
        if (!(level.getBlockEntity(pos) instanceof SkullBlockEntity skull)) return false;

        ResolvableProfile profile = skull.getOwnerProfile();
        if (profile == null) return false;

        for (Property property : profile.partialProfile().properties().get("textures")) {
            if (property == null) continue;
            if (decodeSkinTexture(property.value()).contains(GOLEM_HEAD_TEXTURE)) return true;
        }
        return false;
    }

    private static String decodeSkinTexture(String value) {
        try {
            return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return "";
        }
    }
}

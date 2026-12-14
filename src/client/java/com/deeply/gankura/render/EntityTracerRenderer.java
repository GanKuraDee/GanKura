package com.deeply.gankura.render;

import com.deeply.gankura.data.GameState;
import com.deeply.gankura.handler.HotspotAreaHandler;
import com.deeply.gankura.handler.HotspotRadarHandler;
import com.deeply.gankura.handler.MineshaftHandler;
import com.deeply.gankura.handler.PestVacuumHandler;
import com.deeply.gankura.scanner.CorpseScanner;
import com.deeply.gankura.data.ModConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.LineGizmo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

// 対象と色は tick 側(EntityHighlightManager)で決まっているので、ここでは線を引くだけ。
// Highlight とは独立した集合を見るため、Highlight を切っていても Tracer 単独で使える
public class EntityTracerRenderer {

    public static void emitGizmos(Minecraft client, float partialTicks) {
        if (client.player == null) return;
        if (!GameState.Server.isSkyblock()) return;

        // Stage 1〜5 の End Stone Protector は、まだ湧いていないので指す相手のエンティティが無い。
        // 代わりにワールド上へ出しているテキストと同じ位置・同じ色で線を引く
        WorldTextRenderer.GolemAnchor golem = ModConfig.Combat.TheEnd.showGolemWorldLocation_Tracer
                ? WorldTextRenderer.golemAnchor()
                : null;
        boolean hasHotspot = ModConfig.Fishing.showHotspotTracer
                && HotspotRadarHandler.guess() != null;
        // 見つけた Hotspot への線。ウェイポイントと同じ場所を指す
        List<HotspotAreaHandler.Found> foundSpots = ModConfig.Fishing.showHotspotFoundTracer
                ? HotspotAreaHandler.found()
                : List.of();
        // 凍った死体への線。ウェイポイントと同じ場所を、同じ鍵の色で指す
        List<CorpseScanner.Corpse> corpses = ModConfig.Mining.showCorpseTracer
                ? CorpseScanner.corpses()
                : List.of();
        // 湧いた Glacite Mineshaft のポータル文字列への線
        Vec3 mineshaftPortal = ModConfig.Mining.showMineshaftPortalTracer
                ? MineshaftHandler.portalTarget()
                : null;
        // Vacuum から割り出した害虫の居場所への線。ウェイポイントと同じ場所を指す
        Vec3 pest = ModConfig.Farming.Garden.showPestVacuumTracer
                ? PestVacuumHandler.guess()
                : null;
        if (EntityHighlightManager.tracerEntities.isEmpty() && golem == null
                && !hasHotspot && foundSpots.isEmpty() && pest == null
                && corpses.isEmpty() && mineshaftPortal == null) return;

        // 三人称ではカメラがプレイヤーの後方へ離れるため、カメラ位置を始点にすると
        // 線が背後から伸びているように見えるので、その場合だけプレイヤーの目の位置を使う。
        //
        // 一人称ではカメラ位置をそのまま始点にする。しゃがみ中のカメラは
        // 目の高さへ毎フレーム少しずつ近づく形で補間されており、getEyePosition() の
        // 高さとは一致しない。その差がそのまま線の向きのずれになるため、
        // カメラを基準にすることで始点を画面中央に固定する。
        // 始点がカメラ原点と重なって線が見えなくなる分だけ視線方向へずらす
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 basePos = camera.isDetached() ? client.player.getEyePosition(partialTicks) : camera.position();
        Vec3 startPos = basePos.add(client.player.getViewVector(partialTicks).scale(0.2));

        // Hotspot Radar の推測地点も、指す相手のエンティティが無いので位置で線を引く
        Vec3 hotspot = ModConfig.Fishing.showHotspotTracer
                ? HotspotRadarHandler.guess()
                : null;
        if (hotspot != null) {
            GizmoProperties hotspotProps = Gizmos.addGizmo(
                new LineGizmo(startPos, hotspot.add(0, 1.5, 0), WorldTextRenderer.HOTSPOT_COLOR, 4.0f)
            );
            hotspotProps.setAlwaysOnTop();
        }

        for (CorpseScanner.Corpse corpse : corpses) {
            GizmoProperties corpseProps = Gizmos.addGizmo(
                new LineGizmo(startPos, WorldTextRenderer.labelPos(corpse.pos()), corpse.argb(), 4.0f)
            );
            corpseProps.setAlwaysOnTop();
        }

        if (mineshaftPortal != null) {
            GizmoProperties portalProps = Gizmos.addGizmo(
                new LineGizmo(startPos, mineshaftPortal, MineshaftHandler.PORTAL_TRACER_COLOR, 4.0f)
            );
            portalProps.setAlwaysOnTop();
        }

        if (pest != null) {
            GizmoProperties pestProps = Gizmos.addGizmo(
                new LineGizmo(startPos, pest.add(0, 1.5, 0), WorldTextRenderer.pestGuessArgb(), 4.0f)
            );
            pestProps.setAlwaysOnTop();
        }

        for (HotspotAreaHandler.Found spot : foundSpots) {
            GizmoProperties foundProps = Gizmos.addGizmo(
                new LineGizmo(startPos, spot.center().add(0, 1.5, 0), spot.perk().argb(), 4.0f)
            );
            foundProps.setAlwaysOnTop();
        }

        if (golem != null) {
            GizmoProperties golemProps = Gizmos.addGizmo(
                new LineGizmo(startPos, WorldTextRenderer.labelPos(golem.pos()), golem.argb(), 4.0f)
            );
            golemProps.setAlwaysOnTop();
        }

        for (Map.Entry<Entity, Integer> entry : EntityHighlightManager.tracerEntities.entrySet()) {
            Entity entity = entry.getKey();
            if (EntityHighlightManager.isDeadForVisual(entity)) continue;

            Vec3 entityCenter = entity.getPosition(partialTicks).add(0, EntityHighlightManager.renderAnchorHeight(entity), 0);
            GizmoProperties props = Gizmos.addGizmo(
                new LineGizmo(startPos, entityCenter, entry.getValue(), 4.0f)
            );
            props.setAlwaysOnTop();
        }
    }
}

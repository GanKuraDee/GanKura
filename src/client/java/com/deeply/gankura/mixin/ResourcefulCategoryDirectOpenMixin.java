package com.deeply.gankura.mixin;

import com.deeply.gankura.data.ModConfig;
import com.deeply.gankura.gui.InventoryButtonEditorScreen;
import com.deeply.gankura.gui.MobVisualsScreen;
import com.deeply.gankura.gui.WaypointScreen;
import com.deeply.gankura.render.HudEditorScreen;
import com.teamresourceful.resourcefulconfig.api.types.ResourcefulConfig;
import com.teamresourceful.resourcefulconfig.api.types.ResourcefulConfigCategory;
import com.teamresourceful.resourcefulconfig.client.ConfigScreen;
import com.teamresourceful.resourcefulconfig.client.components.categories.CategoryItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * GanKura の設定画面で専用画面のみを持つカテゴリ（Edit HUD Locations / Mob Visuals /
 * Custom Waypoints / Inventory Buttons）をクリックしたとき、中間の「Open」ボタン画面を挟まず
 * 1 クリックで直接専用画面を開く。閉じたときは元の設定画面 (this.screen) に戻る。
 */
@Mixin(CategoryItem.class)
public class ResourcefulCategoryDirectOpenMixin {

    @Shadow(remap = false)
    @Final
    private ConfigScreen screen;

    @Shadow(remap = false)
    @Final
    private ResourcefulConfig config;

    @Inject(method = "onClick", at = @At("HEAD"), cancellable = true)
    private void gankura$openDedicatedScreenDirectly(MouseButtonEvent event, boolean doubleClick, CallbackInfo ci) {
        if (!(this.config instanceof ResourcefulConfigCategory category)) return;
        if (category.parent() == null || !ModConfig.CONFIG_ID.equals(category.parent().id())) return;

        Screen target = switch (category.id()) {
            case "gui" -> new HudEditorScreen(this.screen);
            case "mobVisuals" -> new MobVisualsScreen(this.screen);
            case "waypoints" -> new WaypointScreen(this.screen);
            case "inventoryButtons" -> new InventoryButtonEditorScreen(this.screen);
            default -> null;
        };
        if (target == null) return;

        Minecraft.getInstance().gui.setScreen(target);
        ci.cancel();
    }
}

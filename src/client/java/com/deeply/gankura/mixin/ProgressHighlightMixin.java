package com.deeply.gankura.mixin;

import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.ModConfig;
import com.deeply.gankura.util.AttributeMenu;
import com.deeply.gankura.util.BestiaryMenu;
import com.deeply.gankura.util.HeartMenu;
import com.deeply.gankura.util.HighlightColor;
import com.deeply.gankura.util.TierText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Bestiary と Attribute の枠を、達成状況で塗り分ける。
 *
 * どれが埋まっていて、どれが残っているかを、1つずつ開かずに見分けられるようにする。
 * 判定はロアの進み具合の行から取る。
 * 26.4: スロット描画は SlotWidget#extractWidgetRenderState へ移動した
 */
@Mixin(SlotWidget.class)
public class ProgressHighlightMixin {

    @Shadow @Final private Slot slot;

    // 打ち止めの印。"Attribute Level: 10 (MAX!)" のように添えられる
    @Unique
    private static final String MAX_MARK = "MAX";

    // 濃さは設定で決まるので、ここでは色味だけを持つ
    @Unique
    private static final int MAXED_COLOR = 0x55FF55;
    @Unique
    private static final int UNFINISHED_COLOR = 0xFF5555;
    // 今出しているペット。達成状況とは別の話なので、色も分けておく
    @Unique
    private static final int ACTIVE_PET_COLOR = 0x55FFFF;

    @Unique
    private static final int SLOT_SIZE = 16;

    // ティアの数字を置く位置。アイテムの個数と同じ、右下の隅
    @Unique
    private static final int TIER_RIGHT = 17;
    @Unique
    private static final int TIER_BOTTOM = 9;
    @Unique
    private static final int TIER_COLOR = 0xFFFFFFFF;

    // アイテムより先に塗る。後から重ねると品が透けて見づらくなるので、下に敷く
    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void gankura$markProgress(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!this.slot.isActive()) return;
        if (!GameState.Server.isSkyblock()) return;

        Integer color = gankura$colorFor(this.slot.getItem());
        if (color == null) return;

        AbstractWidget widget = (AbstractWidget) (Object) this;
        int x = widget.getX() + 1;
        int y = widget.getY() + 1;
        graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, HighlightColor.tint(color));
    }

    // 数字の方は読めないと困るので、アイテムを描いた後に重ねる
    @Inject(method = "extractWidgetRenderState", at = @At("TAIL"))
    private void gankura$markTier(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!this.slot.isActive()) return;
        if (!GameState.Server.isSkyblock()) return;

        AbstractWidget widget = (AbstractWidget) (Object) this;
        gankura$drawTier(graphics, this.slot, widget.getX() + 1, widget.getY() + 1);
    }

    // 今のティアを、アイテムの個数と同じ右下の隅に出す
    @Unique
    private void gankura$drawTier(GuiGraphicsExtractor graphics, Slot slot, int x, int y) {
        ItemStack stack = slot.getItem();

        Integer tier = null;
        boolean hideMaxed = false;
        boolean maxed = false;

        if (ModConfig.Interface.enableAttributeMenuTweaks && ModConfig.Interface.showAttributeTier && AttributeMenu.isOpen()) {
            tier = TierText.attributeTier(stack);
            hideMaxed = ModConfig.Interface.hideMaxedAttributeTier;
            maxed = TierText.isMaxed(stack);
        }
        if (tier == null && ModConfig.Interface.enableBestiaryMenuTweaks && ModConfig.Interface.showBestiaryTier
                && BestiaryMenu.isOpen()) {
            tier = TierText.bestiaryTier(stack);
            hideMaxed = ModConfig.Interface.hideMaxedBestiaryTier;
            maxed = TierText.isMaxed(stack);
        }
        if (tier == null && ModConfig.Interface.enableHeartMenuTweaks && ModConfig.Interface.showHeartLevel
                && HeartMenu.isOpen()) {
            tier = TierText.heartLevel(stack);
        }
        if (tier == null && ModConfig.Interface.enablePetTweaks && ModConfig.Interface.showPetLevel) {
            tier = TierText.petLevel(stack);
            hideMaxed = ModConfig.Interface.hideMaxedPetLevel;
            maxed = TierText.isPetMaxed(stack);
        }
        if (tier == null) return;

        // 打ち止めのものは色で分かるので、数字まで出さない選び方もできる
        if (hideMaxed && maxed) return;

        Font font = Minecraft.getInstance().font;
        String text = String.valueOf(tier);

        graphics.text(font, text, x + TIER_RIGHT - font.width(text), y + TIER_BOTTOM,
                TIER_COLOR);
    }

    /**
     * その枠に塗る色。対象でなければ null。
     *
     * Attribute はロアの書き方が Bestiary と違うので、別々に見る。
     * Bestiary の方は他の画面にも似た文面があり得るので、
     * Bestiary の画面を開いているときだけ塗る
     */
    @Unique
    private Integer gankura$colorFor(ItemStack stack) {
        if (stack.isEmpty()) return null;

        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) return null;

        boolean bestiary = ModConfig.Interface.enableBestiaryMenuTweaks && ModConfig.Interface.highlightBestiaryProgress
                && BestiaryMenu.isOpen();

        // "to unlock!" は Heart of the Forest など他の画面にもある文面なので、
        // Attribute の画面を開いているときだけ見る
        boolean attribute = ModConfig.Interface.enableAttributeMenuTweaks && ModConfig.Interface.highlightAttributeProgress
                && AttributeMenu.isOpen();

        boolean activePet = ModConfig.Interface.enablePetTweaks && ModConfig.Interface.highlightActivePet;

        // 入り切りは1つの行で決まるので、行を回さずにここで見る
        if (ModConfig.Interface.enableHeartMenuTweaks && ModConfig.Interface.highlightHeartStatus && HeartMenu.isOpen()) {
            Boolean enabled = TierText.heartEnabled(stack);
            if (enabled != null) return enabled ? MAXED_COLOR : UNFINISHED_COLOR;
        }

        for (Component line : lore.lines()) {
            String text = line.getString();

            if (activePet && text.contains(TierText.PET_DESPAWN)) return ACTIVE_PET_COLOR;

            if (attribute) {
                if (TierText.ATTRIBUTE_LEVEL.matcher(text).find()) {
                    return text.contains(MAX_MARK) ? MAXED_COLOR : UNFINISHED_COLOR;
                }
                if (text.contains(TierText.ATTRIBUTE_UNLOCK)) return UNFINISHED_COLOR;
            }

            if (bestiary) {
                if (text.contains(TierText.BESTIARY_LOCKED)) return UNFINISHED_COLOR;
                if (TierText.BESTIARY_PROGRESS.matcher(text).find()) {
                    return text.contains(MAX_MARK) ? MAXED_COLOR : UNFINISHED_COLOR;
                }
            }
        }
        return null;
    }
}

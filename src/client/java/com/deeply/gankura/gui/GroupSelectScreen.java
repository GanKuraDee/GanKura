package com.deeply.gankura.gui;

import com.deeply.gankura.waypoint.Waypoint;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;

/**
 * GanKura 独自デザインのウェイポイント移動先グループ選択モーダル。
 */
public class GroupSelectScreen extends Screen {

    private static final int ITEM_H = 22;
    private static final int ITEM_GAP = 3;
    private static final int ITEM_STEP = ITEM_H + ITEM_GAP;

    private final Screen parent;
    private final List<String> groups;
    private final String current;
    private final Consumer<String> onSelect;

    private final GanKuraUi.Viewport viewport = new GanKuraUi.Viewport();

    private int winX, winY, winW, winH;
    private int closeBtnX, closeBtnY;
    private int listX, listY, listW, listH;
    private int cancelX, cancelY, cancelW;
    private int scroll = 0;

    public GroupSelectScreen(Screen parent, List<String> groups, String current, Consumer<String> onSelect) {
        super(Component.literal("Move to Group"));
        this.parent = parent;
        this.groups = groups;
        this.current = current;
        this.onSelect = onSelect;
    }

    @Override
    protected void init() {
        winW = 248;
        int contentH = Math.max(ITEM_H, groups.size() * ITEM_STEP - ITEM_GAP);
        listH = Math.min(contentH, 180);
        winH = GanKuraUi.HEADER_H + 10 + listH + 10 + 20 + 10;
        viewport.update(width, height, winW, winH, 8);
        winX = 0;
        winY = 0;

        closeBtnX = winX + winW - 24;
        closeBtnY = winY + 6;

        listX = winX + 12;
        listY = winY + GanKuraUi.HEADER_H + 10;
        listW = winW - 24;

        cancelW = 84;
        cancelX = winX + (winW - cancelW) / 2;
        cancelY = listY + listH + 10;

        scroll = Math.clamp(scroll, 0, maxScroll());
    }

    private int maxScroll() {
        int contentH = groups.size() * ITEM_STEP - ITEM_GAP;
        return Math.max(0, contentH - listH);
    }

    private static String label(String group) {
        return group.equals(Waypoint.DEFAULT_GROUP) ? "Default" : group;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // フルスクリーン背景は extractRenderState 冒頭で Viewport の外側に描画する
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        GanKuraUi.drawBackdrop(graphics, width, height);
        int vx = viewport.toVirtualXi(mouseX);
        int vy = viewport.toVirtualYi(mouseY);

        viewport.push(graphics);
        GanKuraUi.drawWindowShell(graphics, winX, winY, winW, winH, 0);
        GanKuraUi.drawHeaderTitle(graphics, font, winX, winY, "Move to Group");
        GanKuraUi.drawCloseButton(graphics, closeBtnX, closeBtnY, vx, vy);

        int itemW = maxScroll() > 0 ? listW - 6 : listW;
        graphics.enableScissor(listX, listY, listX + itemW, listY + listH);
        for (int i = 0; i < groups.size(); i++) {
            String g = groups.get(i);
            int y = listY + i * ITEM_STEP - scroll;
            if (y + ITEM_H < listY || y > listY + listH) continue;

            boolean isCurrent = g.equals(current);
            boolean hover = !isCurrent
                    && vy >= listY && vy < listY + listH
                    && GanKuraUi.inside(vx, vy, listX, y, itemW, ITEM_H);
            if (hover) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
            }

            int bg = isCurrent ? GanKuraUi.CARD_ACTIVE : (hover ? GanKuraUi.CARD_HOVER : GanKuraUi.CARD_BG);
            int border = isCurrent ? GanKuraUi.BRAND_STEEL : (hover ? GanKuraUi.BRAND_ICE : GanKuraUi.BORDER_SUBTLE);
            GanKuraUi.fillRounded(graphics, listX, y, itemW, ITEM_H, bg);
            GanKuraUi.outlineRounded(graphics, listX, y, itemW, ITEM_H, border);

            if (isCurrent) {
                graphics.fill(listX + 1, y + 3, listX + 3, y + ITEM_H - 3, GanKuraUi.BRAND_ICE);
                String tag = "Current";
                int tagW = font.width(tag);
                String fitted = GanKuraUi.elide(font, label(g), itemW - tagW - 22);
                graphics.text(font, Component.literal(fitted), listX + 8, y + 7, GanKuraUi.TEXT_SECONDARY, false);
                graphics.text(font, Component.literal(tag), listX + itemW - tagW - 7, y + 7, GanKuraUi.BRAND_ICE, false);
            } else {
                String fitted = GanKuraUi.elide(font, label(g), itemW - 16);
                graphics.text(font, Component.literal(fitted), listX + 8, y + 7,
                        hover ? GanKuraUi.TEXT_PRIMARY : 0xFFE2E8F0, false);
            }
        }
        graphics.disableScissor();

        int max = maxScroll();
        if (max > 0) {
            int trackX = listX + listW - 3;
            int barH = Math.max(16, listH * listH / (listH + max));
            int barY = listY + (listH - barH) * scroll / max;
            graphics.fill(trackX, listY, trackX + 2, listY + listH, 0xFF121826);
            graphics.fill(trackX, barY, trackX + 2, barY + barH, GanKuraUi.BRAND_STEEL);
        }

        GanKuraUi.drawActionPill(graphics, font, cancelX, cancelY, cancelW, 18,
                "Cancel", GanKuraUi.TEXT_SECONDARY, false, true, vx, vy);

        super.extractRenderState(graphics, vx, vy, partialTick);
        viewport.pop(graphics);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        MouseButtonEvent vEvent = viewport.toVirtual(event);
        if (vEvent.input() != InputConstants.MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(vEvent, doubleClick);
        }
        double mouseX = vEvent.x();
        double mouseY = vEvent.y();

        if (GanKuraUi.inside(mouseX, mouseY, closeBtnX, closeBtnY, 18, 18)
                || GanKuraUi.inside(mouseX, mouseY, cancelX, cancelY, cancelW, 18)) {
            GanKuraUi.playClick(minecraft);
            onClose();
            return true;
        }

        int itemW = maxScroll() > 0 ? listW - 6 : listW;
        if (GanKuraUi.inside(mouseX, mouseY, listX, listY, itemW, listH)) {
            int idx = (int) (mouseY - listY + scroll) / ITEM_STEP;
            if (idx >= 0 && idx < groups.size()) {
                int top = listY + idx * ITEM_STEP - scroll;
                String selected = groups.get(idx);
                if (mouseY <= top + ITEM_H && !selected.equals(current)) {
                    GanKuraUi.playClick(minecraft);
                    onSelect.accept(selected);
                    onClose();
                    return true;
                }
            }
        }

        return super.mouseClicked(vEvent, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double vx = viewport.toVirtualX(mouseX);
        double vy = viewport.toVirtualY(mouseY);
        int max = maxScroll();
        if (max > 0 && scrollY != 0.0D && GanKuraUi.inside(vx, vy, listX, listY, listW, listH)) {
            scroll = Math.clamp(scroll + (int) (-Math.signum(scrollY) * ITEM_STEP), 0, max);
            return true;
        }
        return super.mouseScrolled(vx, vy, scrollX, scrollY);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.gui.setScreen(parent);
            return;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

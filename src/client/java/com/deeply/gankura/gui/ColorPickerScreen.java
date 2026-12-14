package com.deeply.gankura.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * GanKura 独自デザインのカラーピッカー画面。
 * SV 面・色相バー・カスタム塗りつぶし不透明度スライダー・HEX 入力・プリセット見本を備える。
 */
public class ColorPickerScreen extends Screen {

    @FunctionalInterface
    public interface Result {
        void apply(int rgb, int fillAlpha);
    }

    private static final int HUE_WIDTH = 16;
    private static final int SWATCH_SIZE = 18;
    private static final int SWATCH_GAP = 3;
    private static final int INVALID_COLOR = 0xFFFF6B6B;

    private final Screen parent;
    private final Result result;

    private float hue;
    private float saturation;
    private float brightness;
    private int fillAlpha;

    private final GanKuraUi.Viewport viewport = new GanKuraUi.Viewport();

    private int winX, winY, winW, winH;
    private int closeBtnX, closeBtnY;
    private int fieldX, fieldY, fieldW, fieldH;
    private int hueX;
    private int sliderX, sliderY, sliderW, sliderTrackX, sliderTrackW;
    private int hexX, hexY, hexW;
    private int previewX, previewY, previewW;
    private int swatchesX, swatchesY, swatchesPerRow;
    private int applyX, cancelX, footerBtnY, footerBtnW;

    private EditBox hexBox;
    private boolean hexInvalid;
    private boolean draggingField;
    private boolean draggingHue;
    private boolean draggingAlpha;
    private boolean updatingHex;

    public ColorPickerScreen(Screen parent, int rgb, int fillAlpha, Result result) {
        super(Component.literal("Pick Color"));
        this.parent = parent;
        this.result = result;
        this.fillAlpha = Math.clamp(fillAlpha, 0, 255);
        setColor(rgb);
    }

    private void setColor(int rgb) {
        float[] hsv = toHsv(rgb);
        hue = hsv[0];
        saturation = hsv[1];
        brightness = hsv[2];
    }

    private int rgb() {
        return Mth.hsvToRgb(hue, saturation, brightness) & 0xFFFFFF;
    }

    @Override
    protected void init() {
        int contentW = 224;
        swatchesPerRow = Math.max(1, (contentW + SWATCH_GAP) / (SWATCH_SIZE + SWATCH_GAP));
        int swatchRows = (ColorPalette.colors().size() + swatchesPerRow - 1) / swatchesPerRow;
        int swatchesH = swatchRows * (SWATCH_SIZE + SWATCH_GAP) - SWATCH_GAP;

        fieldH = 104;
        winW = contentW + 24;
        winH = GanKuraUi.HEADER_H + 10 + fieldH + 8 + 18 + 6 + 18 + 14 + swatchesH + 10 + 20 + 10;
        viewport.update(width, height, winW, winH, 8);
        winX = 0;
        winY = 0;

        closeBtnX = winX + winW - 24;
        closeBtnY = winY + 6;

        int innerX = winX + 12;
        fieldX = innerX;
        fieldY = winY + GanKuraUi.HEADER_H + 10;
        fieldW = contentW - 8 - HUE_WIDTH;
        hueX = fieldX + fieldW + 8;

        sliderX = innerX;
        sliderY = fieldY + fieldH + 8;
        sliderW = contentW;
        sliderTrackX = sliderX + 46;
        sliderTrackW = Math.max(40, sliderW - 46 - 34);

        hexX = innerX;
        hexY = sliderY + 24;
        hexW = Math.min(76, contentW / 2 - 4);
        previewX = hexX + hexW + 6;
        previewY = hexY;
        previewW = contentW - hexW - 6;

        swatchesX = innerX;
        swatchesY = hexY + 32;

        footerBtnY = swatchesY + swatchesH + 10;
        footerBtnW = (contentW - 6) / 2;
        applyX = innerX;
        cancelX = innerX + footerBtnW + 6;

        hexBox = new EditBox(font, hexX + 5, hexY + 5, hexW - 10, 12, Component.literal("Hex"));
        hexBox.setBordered(false);
        hexBox.setMaxLength(7);
        hexBox.setTextColor(GanKuraUi.TEXT_PRIMARY);
        hexBox.setValue(ColorPalette.toHex(rgb()));
        hexBox.setResponder(text -> {
            if (updatingHex) return;
            Integer color = ColorPalette.parse(text);
            if (color == null) {
                hexInvalid = true;
                hexBox.setTextColor(INVALID_COLOR);
            } else {
                hexInvalid = false;
                hexBox.setTextColor(GanKuraUi.TEXT_PRIMARY);
                setColor(color);
            }
        });
        addRenderableWidget(hexBox);
    }

    private void refreshHex() {
        if (hexBox != null) {
            updatingHex = true;
            hexInvalid = false;
            hexBox.setValue(ColorPalette.toHex(rgb()));
            hexBox.setTextColor(GanKuraUi.TEXT_PRIMARY);
            updatingHex = false;
        }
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
        GanKuraUi.drawHeaderTitle(graphics, font, winX, winY, "Pick Color");
        GanKuraUi.drawCloseButton(graphics, closeBtnX, closeBtnY, vx, vy);

        drawSaturationValueField(graphics, vx, vy);
        drawHueBar(graphics, vx, vy);
        drawAlphaSlider(graphics, vx, vy);
        drawHexAndPreview(graphics);
        drawSwatches(graphics, vx, vy);

        GanKuraUi.drawActionPill(graphics, font, applyX, footerBtnY, footerBtnW, 18,
                "Apply", GanKuraUi.BRAND_ICE, true, true, vx, vy);
        GanKuraUi.drawActionPill(graphics, font, cancelX, footerBtnY, footerBtnW, 18,
                "Cancel", GanKuraUi.TEXT_SECONDARY, false, true, vx, vy);

        super.extractRenderState(graphics, vx, vy, partialTick);
        viewport.pop(graphics);
    }

    private void drawSaturationValueField(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (GanKuraUi.inside(mouseX, mouseY, fieldX, fieldY, fieldW, fieldH) || draggingField) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
        }

        for (int i = 0; i < fieldW; i++) {
            float colSat = (float) i / Math.max(1, fieldW - 1);
            int top = 0xFF000000 | Mth.hsvToRgb(hue, colSat, 1.0F);
            graphics.fillGradient(fieldX + i, fieldY, fieldX + i + 1, fieldY + fieldH, top, 0xFF000000);
        }
        graphics.outline(fieldX - 1, fieldY - 1, fieldW + 2, fieldH + 2, GanKuraUi.BORDER_STRONG);

        int mx = fieldX + Math.round(saturation * (fieldW - 1));
        int my = fieldY + Math.round((1.0F - brightness) * (fieldH - 1));
        graphics.outline(mx - 4, my - 4, 9, 9, 0xFF000000);
        graphics.outline(mx - 3, my - 3, 7, 7, 0xFFFFFFFF);
    }

    private void drawHueBar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (GanKuraUi.inside(mouseX, mouseY, hueX, fieldY, HUE_WIDTH, fieldH) || draggingHue) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
        }

        int segments = 6;
        for (int i = 0; i < segments; i++) {
            int top = 0xFF000000 | Mth.hsvToRgb((float) i / segments, 1.0F, 1.0F);
            int bottom = 0xFF000000 | Mth.hsvToRgb((float) (i + 1) / segments, 1.0F, 1.0F);
            int y0 = fieldY + fieldH * i / segments;
            int y1 = fieldY + fieldH * (i + 1) / segments;
            graphics.fillGradient(hueX, y0, hueX + HUE_WIDTH, y1, top, bottom);
        }
        graphics.outline(hueX - 1, fieldY - 1, HUE_WIDTH + 2, fieldH + 2, GanKuraUi.BORDER_STRONG);

        int my = fieldY + Math.round(hue * (fieldH - 1));
        graphics.fill(hueX - 2, my - 1, hueX + HUE_WIDTH + 2, my + 2, 0xFF000000);
        graphics.fill(hueX - 1, my, hueX + HUE_WIDTH + 1, my + 1, 0xFFFFFFFF);
    }

    private void drawAlphaSlider(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        boolean hovered = GanKuraUi.inside(mouseX, mouseY, sliderX, sliderY, sliderW, 18) || draggingAlpha;
        if (hovered) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
        }

        GanKuraUi.fillRounded(graphics, sliderX, sliderY, sliderW, 18, GanKuraUi.INPUT_BG);
        GanKuraUi.outlineRounded(graphics, sliderX, sliderY, sliderW, 18,
                draggingAlpha ? GanKuraUi.BRAND_ICE : (hovered ? GanKuraUi.BRAND_STEEL : GanKuraUi.BORDER_SUBTLE));

        graphics.text(font, Component.literal("Opacity"), sliderX + 6, sliderY + 5, GanKuraUi.TEXT_SECONDARY, false);

        float ratio = fillAlpha / 255.0F;
        int trackY = sliderY + 8;
        int fillW = Math.round(sliderTrackW * ratio);
        int accent = 0xFF000000 | rgb();
        graphics.fill(sliderTrackX, trackY, sliderTrackX + sliderTrackW, trackY + 2, 0xFF232E45);
        if (fillW > 0) {
            graphics.fill(sliderTrackX, trackY, sliderTrackX + fillW, trackY + 2, accent);
        }

        int knobX = sliderTrackX + fillW - 3;
        GanKuraUi.fillRounded(graphics, knobX, sliderY + 5, 6, 8, draggingAlpha ? 0xFFFFFFFF : GanKuraUi.BRAND_ICE);

        String pct = Math.round(ratio * 100.0F) + "%";
        int pctW = font.width(pct);
        graphics.text(font, Component.literal(pct), sliderX + sliderW - pctW - 6, sliderY + 5,
                GanKuraUi.TEXT_PRIMARY, false);
    }

    private void drawHexAndPreview(GuiGraphicsExtractor graphics) {
        boolean hexFocused = getFocused() == hexBox;
        GanKuraUi.fillRounded(graphics, hexX, hexY, hexW, 18, GanKuraUi.INPUT_BG);
        GanKuraUi.outlineRounded(graphics, hexX, hexY, hexW, 18,
                hexInvalid ? GanKuraUi.ACCENT_RED : (hexFocused ? GanKuraUi.BRAND_ICE : GanKuraUi.BORDER_SUBTLE));

        // 明暗2分割の下地＋半透明塗りつぶしプレビュー
        int half = previewW / 2;
        graphics.fill(previewX + 1, previewY + 1, previewX + half, previewY + 17, 0xFFD8DEE9);
        graphics.fill(previewX + half, previewY + 1, previewX + previewW - 1, previewY + 17, 0xFF1F2430);
        graphics.fill(previewX + 1, previewY + 1, previewX + previewW - 1, previewY + 17, (fillAlpha << 24) | rgb());
        GanKuraUi.outlineRounded(graphics, previewX, previewY, previewW, 18, 0xFF000000 | rgb());
    }

    private void drawSwatches(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, Component.literal("PRESETS"), swatchesX, swatchesY - 10, GanKuraUi.TEXT_MUTED, false);

        List<Integer> colors = ColorPalette.colors();
        int currentRgb = rgb();
        for (int i = 0; i < colors.size(); i++) {
            int x = swatchesX + (i % swatchesPerRow) * (SWATCH_SIZE + SWATCH_GAP);
            int y = swatchesY + (i / swatchesPerRow) * (SWATCH_SIZE + SWATCH_GAP);
            int c = colors.get(i);
            boolean hover = GanKuraUi.inside(mouseX, mouseY, x, y, SWATCH_SIZE, SWATCH_SIZE);
            if (hover) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
            }
            GanKuraUi.fillRounded(graphics, x, y, SWATCH_SIZE, SWATCH_SIZE, 0xFF000000 | c);
            int border = (hover || c == currentRgb) ? 0xFFFFFFFF : GanKuraUi.BORDER_SUBTLE;
            GanKuraUi.outlineRounded(graphics, x, y, SWATCH_SIZE, SWATCH_SIZE, border);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        MouseButtonEvent vEvent = viewport.toVirtual(event);
        double mouseX = vEvent.x();
        double mouseY = vEvent.y();

        if (vEvent.input() != InputConstants.MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(vEvent, doubleClick);
        }

        if (GanKuraUi.inside(mouseX, mouseY, closeBtnX, closeBtnY, 18, 18)
                || GanKuraUi.inside(mouseX, mouseY, cancelX, footerBtnY, footerBtnW, 18)) {
            GanKuraUi.playClick(minecraft);
            onClose();
            return true;
        }

        if (GanKuraUi.inside(mouseX, mouseY, applyX, footerBtnY, footerBtnW, 18)) {
            GanKuraUi.playClick(minecraft);
            result.apply(rgb(), fillAlpha);
            onClose();
            return true;
        }

        if (GanKuraUi.inside(mouseX, mouseY, hexX, hexY, hexW, 18)) {
            setFocused(hexBox);
            hexBox.mouseClicked(vEvent, doubleClick);
            return true;
        }
        setFocused(null);

        if (GanKuraUi.inside(mouseX, mouseY, fieldX, fieldY, fieldW, fieldH)) {
            draggingField = true;
            pickFromField(mouseX, mouseY);
            return true;
        }
        if (GanKuraUi.inside(mouseX, mouseY, hueX, fieldY, HUE_WIDTH, fieldH)) {
            draggingHue = true;
            pickFromHueBar(mouseY);
            return true;
        }
        if (GanKuraUi.inside(mouseX, mouseY, sliderX, sliderY, sliderW, 18)) {
            draggingAlpha = true;
            pickAlpha(mouseX);
            return true;
        }

        int swatch = swatchAt(mouseX, mouseY);
        if (swatch >= 0) {
            GanKuraUi.playClick(minecraft);
            setColor(ColorPalette.colors().get(swatch));
            refreshHex();
            return true;
        }

        return super.mouseClicked(vEvent, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        MouseButtonEvent vEvent = viewport.toVirtual(event);
        if (draggingField) {
            pickFromField(vEvent.x(), vEvent.y());
            return true;
        }
        if (draggingHue) {
            pickFromHueBar(vEvent.y());
            return true;
        }
        if (draggingAlpha) {
            pickAlpha(vEvent.x());
            return true;
        }
        return super.mouseDragged(vEvent, dragX / viewport.scale, dragY / viewport.scale);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingField = false;
        draggingHue = false;
        draggingAlpha = false;
        return super.mouseReleased(viewport.toVirtual(event));
    }

    private void pickFromField(double mouseX, double mouseY) {
        saturation = Math.clamp((float) (mouseX - fieldX) / Math.max(1, fieldW - 1), 0.0F, 1.0F);
        brightness = 1.0F - Math.clamp((float) (mouseY - fieldY) / Math.max(1, fieldH - 1), 0.0F, 1.0F);
        refreshHex();
    }

    private void pickFromHueBar(double mouseY) {
        hue = Math.clamp((float) (mouseY - fieldY) / Math.max(1, fieldH - 1), 0.0F, 1.0F);
        refreshHex();
    }

    private void pickAlpha(double mouseX) {
        float ratio = Math.clamp((float) (mouseX - sliderTrackX) / Math.max(1, sliderTrackW), 0.0F, 1.0F);
        fillAlpha = Math.round(ratio * 255.0F);
    }

    private int swatchAt(double mouseX, double mouseY) {
        int cell = SWATCH_SIZE + SWATCH_GAP;
        int col = (int) (mouseX - swatchesX) / cell;
        int row = (int) (mouseY - swatchesY) / cell;
        if (mouseX < swatchesX || mouseY < swatchesY || col >= swatchesPerRow) return -1;
        if ((int) (mouseX - swatchesX) % cell >= SWATCH_SIZE || (int) (mouseY - swatchesY) % cell >= SWATCH_SIZE) {
            return -1;
        }
        int idx = row * swatchesPerRow + col;
        return idx < ColorPalette.colors().size() ? idx : -1;
    }

    private static float[] toHsv(int rgb) {
        float red = ((rgb >> 16) & 0xFF) / 255.0F;
        float green = ((rgb >> 8) & 0xFF) / 255.0F;
        float blue = (rgb & 0xFF) / 255.0F;
        float max = Math.max(red, Math.max(green, blue));
        float min = Math.min(red, Math.min(green, blue));
        float delta = max - min;

        float h = 0.0F;
        if (delta > 0.0F) {
            if (max == red) h = ((green - blue) / delta) % 6.0F;
            else if (max == green) h = (blue - red) / delta + 2.0F;
            else h = (red - green) / delta + 4.0F;
            h /= 6.0F;
            if (h < 0.0F) h += 1.0F;
        }
        return new float[]{h, max == 0.0F ? 0.0F : delta / max, max};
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

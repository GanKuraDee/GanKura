package com.deeply.gankura.gui;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/**
 * GanKura 独自 UI 画面で共有する配色・描画プリミティブ・ホバーツールチップ制御。
 * チャットプレフィックス (#8290BF -> #A7DAE4) と統一したダークグラス調のスタイルを提供する。
 */
public final class GanKuraUi {

    // ブランドカラー
    public static final int BRAND_START_RGB = 0x8290BF;
    public static final int BRAND_END_RGB = 0xA7DAE4;
    public static final int BRAND_STEEL = 0xFF3E4C70;
    public static final int BRAND_ICE = 0xFFA7DAE4;
    public static final int BRAND_PERIWINKLE = 0xFF8290BF;

    // サーフェス・枠・文字
    public static final int BACKDROP_TOP = 0x9E060912;
    public static final int BACKDROP_BOTTOM = 0xCC0A0F1C;
    public static final int SHADOW_COLOR = 0x66000000;
    public static final int WINDOW_BG = 0xF20D111C;
    public static final int HEADER_BG = 0xF5111726;
    public static final int SIDEBAR_BG = 0xF2090D16;
    public static final int CARD_BG = 0xFF131A29;
    public static final int CARD_HOVER = 0xFF1B2438;
    public static final int CARD_ACTIVE = 0xFF172236;
    public static final int INPUT_BG = 0xFF0A0E18;
    public static final int BORDER_SUBTLE = 0xFF1D263B;
    public static final int BORDER_STRONG = 0xFF2D3B59;

    public static final int TEXT_PRIMARY = 0xFFF1F5F9;
    public static final int TEXT_SECONDARY = 0xFF94A3B8;
    public static final int TEXT_MUTED = 0xFF5A6B89;
    public static final int TEXT_DISABLED = 0xFFF87171;

    // 機能アクセントカラー
    public static final int ACCENT_GREEN = 0xFF4ADE80;
    public static final int ACCENT_CYAN = 0xFF7DD3FC;
    public static final int ACCENT_VIOLET = 0xFFC084FC;
    public static final int ACCENT_AMBER = 0xFFFBBF24;
    public static final int ACCENT_RED = 0xFFEF4444;
    public static final int TRACK_OFF = 0xFF1C2436;
    public static final int KNOB_ON = 0xFFFFFFFF;
    public static final int KNOB_OFF = 0xFF64748B;

    public static final int HEADER_H = 28;
    public static final int SWITCH_W = 28;
    public static final int SWITCH_H = 13;
    public static final long TOOLTIP_DELAY_MS = 500L;

    private GanKuraUi() {
    }

    public static void drawBackdrop(GuiGraphicsExtractor graphics, int width, int height) {
        graphics.fillGradient(0, 0, width, height, BACKDROP_TOP, BACKDROP_BOTTOM);
    }

    /** 角丸ダークグラスウィンドウの土台・ヘッダー・トップブランド帯を描く */
    public static void drawWindowShell(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int sidebarW) {
        fillRounded(graphics, x + 3, y + 4, w, h, SHADOW_COLOR);
        fillRounded(graphics, x, y, w, h, WINDOW_BG);

        if (sidebarW > 0) {
            graphics.fill(x + 1, y + HEADER_H, x + sidebarW, y + h - 1, SIDEBAR_BG);
            graphics.fill(x + sidebarW, y + HEADER_H, x + sidebarW + 1, y + h - 1, BORDER_SUBTLE);
        }

        graphics.fill(x + 1, y + 2, x + w - 1, y + HEADER_H, HEADER_BG);
        graphics.fill(x + 1, y + HEADER_H, x + w - 1, y + HEADER_H + 1, BORDER_SUBTLE);

        outlineRounded(graphics, x, y, w, h, BORDER_STRONG);
        drawBrandAccentBar(graphics, x + 2, y + 1, w - 4, 2);
    }

    /** ヘッダー左のダイヤ紋章＋ブランド見出しを描く。戻り値は見出し右端のX座標 */
    public static int drawHeaderTitle(GuiGraphicsExtractor graphics, Font font, int winX, int winY, String subtitle) {
        int dx = winX + 10;
        int dy = winY + 12;
        graphics.fill(dx + 2, dy, dx + 4, dy + 6, BRAND_ICE);
        graphics.fill(dx, dy + 2, dx + 6, dy + 4, BRAND_PERIWINKLE);
        graphics.fill(dx + 2, dy + 2, dx + 4, dy + 4, 0xFFFFFFFF);

        MutableComponent titleComp = gradientText("GanKura", BRAND_START_RGB, BRAND_END_RGB, true)
                .append(Component.literal("  ·  ").withStyle(Style.EMPTY.withColor(BRAND_STEEL)))
                .append(Component.literal(subtitle).withStyle(Style.EMPTY.withColor(TEXT_PRIMARY)));
        int textX = winX + 21;
        graphics.text(font, titleComp, textX, winY + 11, TEXT_PRIMARY);
        return textX + font.width(titleComp);
    }

    public static void drawBadge(GuiGraphicsExtractor graphics, Font font, int x, int y, String text, boolean active) {
        int w = font.width(text) + 8;
        fillRounded(graphics, x, y, w, 13, active ? 0xFF16273B : 0xFF131A29);
        outlineRounded(graphics, x, y, w, 13, active ? BRAND_STEEL : BORDER_SUBTLE);
        graphics.text(font, Component.literal(text), x + 4, y + 3, active ? BRAND_ICE : TEXT_MUTED, false);
    }

    public static void drawCloseButton(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y, 18, 18);
        if (hover) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            fillRounded(graphics, x, y, 18, 18, 0xFF5C1D24);
            outlineRounded(graphics, x, y, 18, 18, ACCENT_RED);
        } else {
            fillRounded(graphics, x, y, 18, 18, 0xFF151C2C);
            outlineRounded(graphics, x, y, 18, 18, BORDER_SUBTLE);
        }
        drawCloseIcon(graphics, x + 6, y + 6, hover ? 0xFFFCA5A5 : TEXT_SECONDARY);
    }

    public static void drawCloseIcon(GuiGraphicsExtractor graphics, int x, int y, int color) {
        for (int i = 0; i < 6; i++) {
            graphics.fill(x + i, y + i, x + i + 1, y + i + 1, color);
            graphics.fill(x + 5 - i, y + i, x + 6 - i, y + i + 1, color);
        }
    }

    /** ステータスドット付きトグルチップ */
    public static boolean drawToggleChip(GuiGraphicsExtractor graphics, Font font, int x, int y, int w, int h,
                                         String label, boolean enabled, int accent, int mouseX, int mouseY) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        if (hovered) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
        }

        int bg = enabled ? blendDark(accent, hovered ? 0.28F : 0.20F) : (hovered ? 0xFF182133 : INPUT_BG);
        int border = enabled ? blendDark(accent, hovered ? 0.85F : 0.65F) : (hovered ? BRAND_STEEL : BORDER_SUBTLE);

        fillRounded(graphics, x, y, w, h, bg);
        outlineRounded(graphics, x, y, w, h, border);

        int dotX = x + 6;
        int dotY = y + (h - 4) / 2;
        graphics.fill(dotX, dotY, dotX + 4, dotY + 4, enabled ? accent : TEXT_MUTED);

        String text = elide(font, label, w - 16);
        graphics.text(font, Component.literal(text), x + 13, y + (h - 8) / 2,
                enabled ? TEXT_PRIMARY : TEXT_SECONDARY, false);
        return hovered;
    }

    /** 角丸アクションボタン (アクセント色付き) */
    public static boolean drawActionPill(GuiGraphicsExtractor graphics, Font font, int x, int y, int w, int h,
                                         String label, int accent, boolean active, boolean enabled,
                                         int mouseX, int mouseY) {
        boolean hovered = enabled && inside(mouseX, mouseY, x, y, w, h);
        if (hovered) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
        }

        int bg;
        int border;
        int textCol;
        if (!enabled) {
            bg = 0xFF101521;
            border = BORDER_SUBTLE;
            textCol = TEXT_MUTED;
        } else if (active) {
            bg = blendDark(accent, hovered ? 0.36F : 0.26F);
            border = blendDark(accent, 0.85F);
            textCol = TEXT_PRIMARY;
        } else {
            bg = hovered ? blendDark(accent, 0.24F) : 0xFF141C2E;
            border = hovered ? blendDark(accent, 0.80F) : BORDER_STRONG;
            textCol = hovered ? accent : TEXT_PRIMARY;
        }

        fillRounded(graphics, x, y, w, h, bg);
        outlineRounded(graphics, x, y, w, h, border);
        graphics.centeredText(font, Component.literal(label), x + w / 2, y + (h - 8) / 2, textCol);
        return hovered;
    }

    /** スライド式トグルスイッチ */
    public static boolean drawSwitch(GuiGraphicsExtractor graphics, int x, int y, boolean on, int accent, boolean hovered) {
        if (hovered) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
        }

        int trackBg = on ? blendDark(accent, hovered ? 0.60F : 0.48F) : (hovered ? 0xFF232F46 : TRACK_OFF);
        int trackBorder = on ? accent : (hovered ? BRAND_STEEL : BORDER_STRONG);

        fillRounded(graphics, x, y, SWITCH_W, SWITCH_H, trackBg);
        outlineRounded(graphics, x, y, SWITCH_W, SWITCH_H, trackBorder);

        int knobSize = SWITCH_H - 4;
        int knobX = on ? (x + SWITCH_W - knobSize - 2) : (x + 2);
        fillRounded(graphics, knobX, y + 2, knobSize, knobSize, on ? KNOB_ON : KNOB_OFF);
        return hovered;
    }

    public static void drawBrandAccentBar(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        int segments = 24;
        for (int i = 0; i < segments; i++) {
            int sx0 = x + w * i / segments;
            int sx1 = x + w * (i + 1) / segments;
            float ratio = (float) i / (segments - 1);
            int color = 0xFF000000 | lerpRgb(BRAND_START_RGB, BRAND_END_RGB, ratio);
            graphics.fill(sx0, y, sx1, y + h, color);
        }
    }

    public static void fillRounded(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
        if (w <= 2 || h <= 2) {
            graphics.fill(x, y, x + w, y + h, color);
            return;
        }
        graphics.fill(x + 1, y, x + w - 1, y + h, color);
        graphics.fill(x, y + 1, x + 1, y + h - 1, color);
        graphics.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static void outlineRounded(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
        if (w <= 2 || h <= 2) return;
        graphics.fill(x + 1, y, x + w - 1, y + 1, color);
        graphics.fill(x + 1, y + h - 1, x + w - 1, y + h, color);
        graphics.fill(x, y + 1, x + 1, y + h - 1, color);
        graphics.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static MutableComponent gradientText(String text, int startRgb, int endRgb, boolean bold) {
        MutableComponent comp = Component.empty();
        int len = text.length();
        for (int i = 0; i < len; i++) {
            float ratio = len <= 1 ? 0.0F : (float) i / (len - 1);
            Style style = Style.EMPTY.withColor(lerpRgb(startRgb, endRgb, ratio));
            if (bold) style = style.withBold(true);
            comp.append(Component.literal(String.valueOf(text.charAt(i))).withStyle(style));
        }
        return comp;
    }

    public static int lerpRgb(int from, int to, float ratio) {
        int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * ratio);
        int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * ratio);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * ratio);
        return (r << 16) | (g << 8) | b;
    }

    public static int blendDark(int accentArgb, float amount) {
        int baseRgb = 0x0D111C;
        int accentRgb = accentArgb & 0xFFFFFF;
        return 0xFF000000 | lerpRgb(baseRgb, accentRgb, Math.clamp(amount, 0.0F, 1.0F));
    }

    public static String elide(Font font, String text, int maxWidth) {
        if (maxWidth <= 0) return "";
        if (font.width(text) <= maxWidth) return text;
        int dots = font.width("...");
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - dots)) + "...";
    }

    public static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    public static void playClick(Minecraft minecraft) {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    public static void drawTooltip(GuiGraphicsExtractor graphics, Font font, String text, int mouseX, int mouseY,
                                   int screenW) {
        int padX = 6;
        int padY = 4;
        int maxTextW = Math.max(80, screenW - 12 - padX * 2);
        List<String> lines = wrapLines(font, text, maxTextW);
        int maxLineW = 0;
        for (String line : lines) {
            maxLineW = Math.max(maxLineW, font.width(line));
        }
        int lineStep = 10;
        int tw = maxLineW + padX * 2;
        int th = lines.size() * lineStep - 2 + padY * 2;
        int tx = mouseX + 10;
        int ty = mouseY - th - 4;

        if (tx + tw > screenW - 6) tx = screenW - tw - 6;
        if (tx < 6) tx = 6;
        if (ty < 6) ty = mouseY + 14;

        fillRounded(graphics, tx + 2, ty + 2, tw, th, 0x66000000);
        fillRounded(graphics, tx, ty, tw, th, 0xF50A0F1A);
        outlineRounded(graphics, tx, ty, tw, th, BRAND_STEEL);
        for (int i = 0; i < lines.size(); i++) {
            graphics.text(font, Component.literal(lines.get(i)), tx + padX, ty + padY + i * lineStep, TEXT_PRIMARY, false);
        }
    }

    private static List<String> wrapLines(Font font, String text, int maxWidth) {
        List<String> result = new ArrayList<>();
        if (text == null || text.isEmpty() || font.width(text) <= maxWidth) {
            result.add(text == null ? "" : text);
            return result;
        }
        String[] words = text.split(" ");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            if (current.isEmpty()) {
                current.append(word);
            } else if (font.width(current + " " + word) <= maxWidth) {
                current.append(' ').append(word);
            } else {
                result.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }
        if (!current.isEmpty()) {
            result.add(current.toString());
        }
        return result;
    }

    /** 一定時間同じツールチップをホバーし続けたときだけ表示するヘルパー */
    public static final class TooltipTracker {
        private String pending;
        private String hovered;
        private long hoveredSince;

        public void beginFrame() {
            pending = null;
        }

        public void offer(String text) {
            if (text != null) pending = text;
        }

        public void render(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY, int screenW) {
            if (pending == null) {
                hovered = null;
                hoveredSince = 0L;
                return;
            }
            long now = System.currentTimeMillis();
            if (!pending.equals(hovered)) {
                hovered = pending;
                hoveredSince = now;
            } else if (now - hoveredSince >= TOOLTIP_DELAY_MS) {
                drawTooltip(graphics, font, pending, mouseX, mouseY, screenW);
            }
        }
    }

    /**
     * 大きな GUI スケール (4 / 5 など) や狭いウィンドウでも画面からはみ出さないよう、
     * 基準解像度 (baseW x baseH) のレイアウトを画面内に収まる比率へ自動縮小・中央配置するヘルパー。
     * 画面に収まっている間は等倍 (scale = 1.0F) のまま描画する。
     */
    public static final class Viewport {
        public int virtualW;
        public int virtualH;
        public float scale = 1.0F;
        public float originX;
        public float originY;

        public void update(int screenW, int screenH, int baseW, int baseH, int margin) {
            this.virtualW = baseW;
            this.virtualH = baseH;
            float availW = Math.max(64.0F, screenW - margin * 2.0F);
            float availH = Math.max(64.0F, screenH - margin * 2.0F);
            this.scale = Math.clamp(Math.min(1.0F, Math.min(availW / baseW, availH / baseH)), 0.25F, 1.0F);
            this.originX = Math.round((screenW - baseW * scale) * 0.5F);
            this.originY = Math.round((screenH - baseH * scale) * 0.5F);
        }

        public double toVirtualX(double screenX) {
            return (screenX - originX) / scale;
        }

        public double toVirtualY(double screenY) {
            return (screenY - originY) / scale;
        }

        public int toVirtualXi(int screenX) {
            return (int) Math.floor(toVirtualX(screenX));
        }

        public int toVirtualYi(int screenY) {
            return (int) Math.floor(toVirtualY(screenY));
        }

        public MouseButtonEvent toVirtual(MouseButtonEvent event) {
            return new MouseButtonEvent(toVirtualX(event.x()), toVirtualY(event.y()), event.buttonInfo());
        }

        public void push(GuiGraphicsExtractor graphics) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(originX, originY);
            if (scale != 1.0F) {
                graphics.pose().scale(scale, scale);
            }
        }

        public void pop(GuiGraphicsExtractor graphics) {
            graphics.pose().popMatrix();
        }
    }
}

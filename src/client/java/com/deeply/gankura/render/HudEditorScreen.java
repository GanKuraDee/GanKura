package com.deeply.gankura.render;

import com.deeply.gankura.data.HudCategory;
import com.deeply.gankura.data.HudConfig;
import com.deeply.gankura.gui.GanKuraUi;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * GanKura 独自デザインの HUD 配置・サイズ編集画面。
 * スリムな1行ドックに現在のカテゴリのみを表示し、クリックで全カテゴリ一覧を展開して切り替えられる。
 * ドラッグ時の自動スナップ（Shift で無効化）・矢印キーによる 1px 微調整・右クリックでの倍率リセットに対応。
 */
public class HudEditorScreen extends Screen {

    // ホイールで縮められる下限。ホイール1段ぶん
    private static final float MIN_SCALE = 0.1f;
    // ドラッグ時に画面中央や他 HUD の端へ吸い付くしきい値 (px)
    private static final int SNAP_THRESHOLD = 4;
    private static final int SNAP_GUIDE_COLOR = 0xAA7DD3FC;

    private static final int DOCK_H = 28;
    private static final int DOCK_PAD_X = 8;
    private static final int BTN_H = 16;
    private static final int MENU_ITEM_H = 18;
    private static final int MENU_ITEM_GAP = 2;
    private static final int MENU_ITEM_STEP = MENU_ITEM_H + MENU_ITEM_GAP;
    private static final int CONFIRM_W = 248;
    private static final int CONFIRM_H = 100;

    // null は「すべて表示」
    private HudCategory selectedCategory = null;
    private boolean dockAtTop = false;
    private boolean categoryDropdownOpen = false;
    private boolean confirmResetOpen = false;

    private HudElement draggingElement = null;
    private HudElement selectedElement = null;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;
    private int snapGuideX = -1;
    private int snapGuideY = -1;
    private boolean scrollRegistered = false;

    // ドックとボタンのジオメトリ (ドック自身の仮想座標系で管理し、狭い画面では全体縮小する)
    private float dockScale = 1.0F;
    private float dockOriginX = 0.0F;
    private float dockOriginY = 0.0F;
    private int dockX, dockY, dockW;
    private int btnY;
    private int brandX, brandW;
    private int catBtnX, catBtnW;
    private int flipX, flipW;
    private int resetX, resetW;
    private int doneX, doneW;

    private final Screen parent;
    private final List<HudCategory> allCategories = new ArrayList<>();
    private final GanKuraUi.Viewport confirmViewport = new GanKuraUi.Viewport();

    public HudEditorScreen() {
        this(null);
    }

    public HudEditorScreen(Screen parent) {
        super(Component.literal("GanKura HUD Editor"));
        this.parent = parent;
        allCategories.add(null);
        allCategories.addAll(List.of(HudCategory.values()));
    }

    @Override
    protected void init() {
        super.init();
        computeDockLayout();

        // Minecraft 26.1.x では Screen に mouseScrolled がないため Fabric API で登録する
        if (!scrollRegistered) {
            scrollRegistered = true;
            ScreenMouseEvents.beforeMouseScroll(this).register((screen, mouseX, mouseY, h, v) -> {
                if (confirmResetOpen || isInsideDockOrDropdown(mouseX, mouseY)) return;

                float scroll = (float) v * 0.1f;
                for (HudElement element : HudConfig.ELEMENTS) {
                    if (isEditable(element) && element.isHovering(mouseX, mouseY, this.width, this.height)) {
                        // 上限は設けない。0 以下になると消えたり裏返ったりして掴めなくなるので、下限だけ残す。
                        // 0.1 ずつ足し引きすると端数が溜まるので、0.1 刻みに丸める
                        float next = Math.round((element.scale + scroll) * 10) / 10f;
                        element.scale = Math.max(MIN_SCALE, next);
                        break;
                    }
                }
            });
        }
    }

    private void computeDockLayout() {
        MutableComponent brand = GanKuraUi.gradientText("GanKura", GanKuraUi.BRAND_START_RGB, GanKuraUi.BRAND_END_RGB, true);
        brandW = font.width(brand);

        catBtnW = 112;
        flipW = 18;
        resetW = Math.max(66, font.width(resetLabel()) + 14);
        doneW = 46;

        int contentW = brandW + 8 + catBtnW + 6 + flipW + 4 + resetW + 4 + doneW;
        dockW = contentW + DOCK_PAD_X * 2;

        float availW = Math.max(64.0F, this.width - 16.0F);
        float availH = Math.max(64.0F, this.height - 16.0F);
        float totalH = DOCK_H + 3 + menuH();
        dockScale = Math.clamp(Math.min(1.0F, Math.min(availW / dockW, availH / totalH)), 0.35F, 1.0F);

        dockOriginX = Math.round((this.width - dockW * dockScale) * 0.5F);
        dockOriginY = dockAtTop ? 8.0F : Math.round(this.height - 8.0F - DOCK_H * dockScale);

        dockX = 0;
        dockY = 0;
        btnY = 6;
        brandX = DOCK_PAD_X;
        catBtnX = brandX + brandW + 8;
        flipX = catBtnX + catBtnW + 6;
        resetX = flipX + flipW + 4;
        doneX = resetX + resetW + 4;
        confirmViewport.update(this.width, this.height, CONFIRM_W, CONFIRM_H, 8);
    }

    private double toDockX(double screenX) {
        return (screenX - dockOriginX) / dockScale;
    }

    private double toDockY(double screenY) {
        return (screenY - dockOriginY) / dockScale;
    }

    private int toDockXi(int screenX) {
        return (int) Math.floor(toDockX(screenX));
    }

    private int toDockYi(int screenY) {
        return (int) Math.floor(toDockY(screenY));
    }

    private String categoryLabel(HudCategory cat) {
        return cat == null ? "All" : cat.label();
    }

    private String resetLabel() {
        return selectedCategory == null ? "Reset All" : "Reset " + selectedCategory.label();
    }

    private int countEnabledInCategory(HudCategory cat) {
        int count = 0;
        for (HudElement element : HudConfig.ELEMENTS) {
            if (!element.isEnabled()) continue;
            if (cat == null || element.category == cat) count++;
        }
        return count;
    }

    private int menuW() {
        return Math.max(catBtnW, 134);
    }

    private int menuH() {
        return allCategories.size() * MENU_ITEM_STEP - MENU_ITEM_GAP + 8;
    }

    private int menuX() {
        return Math.clamp(catBtnX, 0, Math.max(0, dockW - menuW()));
    }

    private int menuY() {
        return dockAtTop ? (DOCK_H + 3) : -(menuH() + 3);
    }

    private boolean isInsideDockOrDropdown(double mouseX, double mouseY) {
        double dx = toDockX(mouseX);
        double dy = toDockY(mouseY);
        if (GanKuraUi.inside(dx, dy, dockX, dockY, dockW, DOCK_H)) return true;
        return categoryDropdownOpen && GanKuraUi.inside(dx, dy, menuX(), menuY(), menuW(), menuH());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        // 背景の半透明暗幕
        graphics.fill(0, 0, this.width, this.height, 0x99050810);

        boolean mouseOverUi = confirmResetOpen || (draggingElement == null && isInsideDockOrDropdown(mouseX, mouseY));

        // ドラッグ中のスナップ補助線 (HUD 要素の背面に描く)
        if (draggingElement != null) {
            if (snapGuideX >= 0) {
                graphics.fill(snapGuideX, 0, snapGuideX + 1, this.height, SNAP_GUIDE_COLOR);
            }
            if (snapGuideY >= 0) {
                graphics.fill(0, snapGuideY, this.width, snapGuideY + 1, SNAP_GUIDE_COLOR);
            }
        }

        for (HudElement element : HudConfig.ELEMENTS) {
            if (!isEditable(element)) continue;

            boolean isDraggingThis = (draggingElement == element);
            boolean isSelectedThis = (selectedElement == element);
            boolean isHovering = !mouseOverUi && element.isHovering(mouseX, mouseY, this.width, this.height);
            if (isHovering || isDraggingThis) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
            }

            int drawX = element.renderX(this.width);
            int drawY = element.renderY(this.height);

            // 枠は直前フレームの計測結果を使う(初回だけ固定サイズ)
            int boxX = drawX + element.hitOffsetX();
            int boxY = drawY + element.hitOffsetY();
            int boxW = element.hitWidth();
            int boxH = element.hitHeight();

            int boxFill = isDraggingThis ? 0x66223B59
                    : (isHovering || isSelectedThis ? 0x5518283E : 0x440B0F1A);
            int boxOutline = (isDraggingThis || isSelectedThis) ? GanKuraUi.BRAND_ICE
                    : (isHovering ? GanKuraUi.BRAND_PERIWINKLE : 0x663E4C70);
            graphics.fill(boxX, boxY, boxX + boxW, boxY + boxH, boxFill);
            graphics.outline(boxX, boxY, boxW, boxH, boxOutline);

            graphics.pose().pushMatrix();
            graphics.pose().translate((float) drawX, (float) drawY);
            graphics.pose().scale(element.scale, element.scale);

            // プレビューは固定文字列なので、ここで測った範囲がそのまま選択範囲になる
            element.beginMeasure();
            element.renderElement(graphics, true);
            element.endMeasure();

            graphics.pose().popMatrix();

            // ホバー・選択・ドラッグ中は現在の倍率バッジを小さく表示
            if (isHovering || isDraggingThis || isSelectedThis) {
                String scaleTag = String.format(Locale.ROOT, "%.1fx", element.scale);
                int tagW = font.width(scaleTag) + 6;
                int tagX = Math.clamp(boxX + boxW - tagW, 4, this.width - tagW - 4);
                int tagY = boxY >= 14 ? boxY - 12 : boxY + boxH + 2;
                GanKuraUi.fillRounded(graphics, tagX, tagY, tagW, 11, 0xE60D111C);
                GanKuraUi.outlineRounded(graphics, tagX, tagY, tagW, 11, GanKuraUi.BRAND_STEEL);
                graphics.text(font, Component.literal(scaleTag), tagX + 3, tagY + 2, GanKuraUi.BRAND_ICE, false);
            }
        }

        int dockMouseX = confirmResetOpen ? -1000 : toDockXi(mouseX);
        int dockMouseY = confirmResetOpen ? -1000 : toDockYi(mouseY);
        graphics.pose().pushMatrix();
        graphics.pose().translate(dockOriginX, dockOriginY);
        if (dockScale != 1.0F) {
            graphics.pose().scale(dockScale, dockScale);
        }
        drawDock(graphics, dockMouseX, dockMouseY);
        if (categoryDropdownOpen && !confirmResetOpen) {
            drawCategoryDropdown(graphics, dockMouseX, dockMouseY);
        }
        graphics.pose().popMatrix();

        super.extractRenderState(graphics);

        if (confirmResetOpen) {
            drawResetConfirmModal(graphics, mouseX, mouseY);
        }
    }

    private void drawDock(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        GanKuraUi.fillRounded(graphics, dockX + 2, dockY + 3, dockW, DOCK_H, GanKuraUi.SHADOW_COLOR);
        GanKuraUi.fillRounded(graphics, dockX, dockY, dockW, DOCK_H, GanKuraUi.WINDOW_BG);
        GanKuraUi.outlineRounded(graphics, dockX, dockY, dockW, DOCK_H, GanKuraUi.BORDER_STRONG);
        GanKuraUi.drawBrandAccentBar(graphics, dockX + 2, dockY + 1, dockW - 4, 2);

        // ブランド名 (横幅に余裕があるとき表示)
        if (brandX + brandW + 4 <= catBtnX) {
            MutableComponent brand = GanKuraUi.gradientText("GanKura", GanKuraUi.BRAND_START_RGB, GanKuraUi.BRAND_END_RGB, true);
            graphics.text(font, brand, brandX, btnY + 4, GanKuraUi.TEXT_PRIMARY);
        }

        // 現在カテゴリのみを表示するドロップダウンボタン (クリックで一覧を展開)
        boolean catHover = GanKuraUi.inside(mouseX, mouseY, catBtnX, btnY, catBtnW, BTN_H);
        if (catHover) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
        }
        int catBg = categoryDropdownOpen ? GanKuraUi.CARD_ACTIVE
                : (catHover ? GanKuraUi.CARD_HOVER : GanKuraUi.INPUT_BG);
        int catBorder = categoryDropdownOpen ? GanKuraUi.BRAND_ICE
                : (catHover ? GanKuraUi.BRAND_STEEL : GanKuraUi.BORDER_STRONG);
        GanKuraUi.fillRounded(graphics, catBtnX, btnY, catBtnW, BTN_H, catBg);
        GanKuraUi.outlineRounded(graphics, catBtnX, btnY, catBtnW, BTN_H, catBorder);

        int activeCount = countEnabledInCategory(selectedCategory);
        graphics.fill(catBtnX + 6, btnY + 6, catBtnX + 9, btnY + 9,
                activeCount > 0 ? GanKuraUi.BRAND_ICE : GanKuraUi.TEXT_MUTED);

        String caret = categoryDropdownOpen ? (dockAtTop ? "▲" : "▼") : (dockAtTop ? "▼" : "▲");
        int caretW = font.width(caret);
        String countStr = "(" + activeCount + ")";
        int countW = font.width(countStr);
        String label = GanKuraUi.elide(font, categoryLabel(selectedCategory), catBtnW - 13 - countW - caretW - 12);

        graphics.text(font, Component.literal(label), catBtnX + 13, btnY + 4, GanKuraUi.TEXT_PRIMARY, false);
        graphics.text(font, Component.literal(countStr),
                catBtnX + catBtnW - caretW - countW - 9, btnY + 4,
                activeCount > 0 ? GanKuraUi.BRAND_ICE : GanKuraUi.TEXT_MUTED, false);
        graphics.text(font, Component.literal(caret),
                catBtnX + catBtnW - caretW - 5, btnY + 4,
                categoryDropdownOpen ? GanKuraUi.BRAND_ICE : GanKuraUi.TEXT_SECONDARY, false);

        GanKuraUi.drawActionPill(graphics, font, flipX, btnY, flipW, BTN_H,
                dockAtTop ? "▼" : "▲", GanKuraUi.BRAND_ICE, false, true, mouseX, mouseY);
        GanKuraUi.drawActionPill(graphics, font, resetX, btnY, resetW, BTN_H,
                resetLabel(), GanKuraUi.ACCENT_RED, false, true, mouseX, mouseY);
        GanKuraUi.drawActionPill(graphics, font, doneX, btnY, doneW, BTN_H,
                "Done", GanKuraUi.BRAND_ICE, true, true, mouseX, mouseY);
    }

    private void drawResetConfirmModal(GuiGraphicsExtractor graphics, int screenMouseX, int screenMouseY) {
        graphics.fill(0, 0, this.width, this.height, 0x9904070E);

        int vx = confirmViewport.toVirtualXi(screenMouseX);
        int vy = confirmViewport.toVirtualYi(screenMouseY);
        confirmViewport.push(graphics);
        try {
            GanKuraUi.drawWindowShell(graphics, 0, 0, CONFIRM_W, CONFIRM_H, 0);
            GanKuraUi.drawHeaderTitle(graphics, font, 0, 0, "Confirm Reset");
            GanKuraUi.drawCloseButton(graphics, CONFIRM_W - 24, 5, vx, vy);

            String line1 = selectedCategory == null
                    ? "Reset all HUD positions and scales?"
                    : "Reset " + selectedCategory.label() + " HUD positions and scales?";
            String line2 = "Positions and scales will return to default.";
            graphics.centeredText(font, Component.literal(line1), CONFIRM_W / 2, 41, GanKuraUi.TEXT_PRIMARY);
            graphics.centeredText(font, Component.literal(line2), CONFIRM_W / 2, 54, GanKuraUi.TEXT_SECONDARY);

            int btnW = 78;
            int btnH = 18;
            int gap = 10;
            int startX = (CONFIRM_W - (btnW * 2 + gap)) / 2;
            int actionY = CONFIRM_H - btnH - 10;

            GanKuraUi.drawActionPill(graphics, font, startX, actionY, btnW, btnH,
                    "Cancel", GanKuraUi.BRAND_ICE, false, true, vx, vy);
            GanKuraUi.drawActionPill(graphics, font, startX + btnW + gap, actionY, btnW, btnH,
                    "Reset", GanKuraUi.ACCENT_RED, true, true, vx, vy);
        } finally {
            confirmViewport.pop(graphics);
        }
    }

    private void drawCategoryDropdown(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int mx = menuX();
        int my = menuY();
        int mw = menuW();
        int mh = menuH();

        GanKuraUi.fillRounded(graphics, mx + 2, my + 3, mw, mh, GanKuraUi.SHADOW_COLOR);
        GanKuraUi.fillRounded(graphics, mx, my, mw, mh, 0xFA0E1320);
        GanKuraUi.outlineRounded(graphics, mx, my, mw, mh, GanKuraUi.BRAND_ICE);

        int itemX = mx + 4;
        int itemW = mw - 8;
        int innerY = my + 4;

        for (int i = 0; i < allCategories.size(); i++) {
            HudCategory cat = allCategories.get(i);
            int y = innerY + i * MENU_ITEM_STEP;
            boolean selected = cat == selectedCategory;
            boolean hovered = GanKuraUi.inside(mouseX, mouseY, itemX, y, itemW, MENU_ITEM_H);
            int enabledCount = countEnabledInCategory(cat);

            if (hovered) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
            }

            if (selected) {
                GanKuraUi.fillRounded(graphics, itemX, y, itemW, MENU_ITEM_H, GanKuraUi.CARD_ACTIVE);
                graphics.fill(itemX, y + 3, itemX + 2, y + MENU_ITEM_H - 3, GanKuraUi.BRAND_ICE);
            } else if (hovered) {
                GanKuraUi.fillRounded(graphics, itemX, y, itemW, MENU_ITEM_H, GanKuraUi.CARD_HOVER);
            }

            int dotCol = enabledCount > 0 ? (selected ? GanKuraUi.BRAND_ICE : GanKuraUi.ACCENT_GREEN) : 0xFF28334A;
            graphics.fill(itemX + 6, y + 7, itemX + 9, y + 10, dotCol);

            String countStr = Integer.toString(enabledCount);
            int countW = font.width(countStr);
            String label = GanKuraUi.elide(font, categoryLabel(cat), itemW - 14 - countW - 10);
            int textCol = selected ? GanKuraUi.TEXT_PRIMARY
                    : (enabledCount > 0 ? (hovered ? 0xFFE2E8F0 : GanKuraUi.TEXT_SECONDARY) : GanKuraUi.TEXT_MUTED);

            graphics.text(font, Component.literal(label), itemX + 13, y + 5, textCol, false);
            graphics.text(font, Component.literal(countStr), itemX + itemW - countW - 5, y + 5,
                    enabledCount > 0 ? GanKuraUi.BRAND_ICE : GanKuraUi.TEXT_MUTED, false);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();

        // リセット確認モーダルが開いているときは最優先で処理
        if (confirmResetOpen) {
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                double vx = confirmViewport.toVirtualX(mouseX);
                double vy = confirmViewport.toVirtualY(mouseY);
                int btnW = 78;
                int btnH = 18;
                int gap = 10;
                int startX = (CONFIRM_W - (btnW * 2 + gap)) / 2;
                int actionY = CONFIRM_H - btnH - 10;

                if (GanKuraUi.inside(vx, vy, startX + btnW + gap, actionY, btnW, btnH)) {
                    HudConfig.resetToDefault(selectedCategory);
                    confirmResetOpen = false;
                    GanKuraUi.playClick(minecraft);
                    return true;
                }
                if (GanKuraUi.inside(vx, vy, startX, actionY, btnW, btnH)
                        || GanKuraUi.inside(vx, vy, CONFIRM_W - 24, 5, 18, 18)
                        || !GanKuraUi.inside(vx, vy, 0, 0, CONFIRM_W, CONFIRM_H)) {
                    confirmResetOpen = false;
                    GanKuraUi.playClick(minecraft);
                    return true;
                }
            }
            return true;
        }

        double dockMouseX = toDockX(mouseX);
        double dockMouseY = toDockY(mouseY);

        // ドロップダウンが開いているときは最優先でクリックを処理
        if (categoryDropdownOpen) {
            int mx = menuX();
            int my = menuY();
            int mw = menuW();
            int mh = menuH();
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && GanKuraUi.inside(dockMouseX, dockMouseY, mx, my, mw, mh)) {
                int innerY = my + 4;
                int idx = (int) (dockMouseY - innerY) / MENU_ITEM_STEP;
                if (idx >= 0 && idx < allCategories.size()) {
                    int top = innerY + idx * MENU_ITEM_STEP;
                    if (dockMouseY <= top + MENU_ITEM_H) {
                        HudCategory picked = allCategories.get(idx);
                        categoryDropdownOpen = false;
                        if (picked != selectedCategory) {
                            selectedCategory = picked;
                            if (selectedElement != null && !isEditable(selectedElement)) {
                                selectedElement = null;
                            }
                            computeDockLayout();
                        }
                        GanKuraUi.playClick(minecraft);
                        return true;
                    }
                }
                return true;
            }
            categoryDropdownOpen = false;
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT
                    && GanKuraUi.inside(dockMouseX, dockMouseY, catBtnX, btnY, catBtnW, BTN_H)) {
                GanKuraUi.playClick(minecraft);
                return true;
            }
        }

        // 右クリックで該当 HUD の倍率だけデフォルトへ戻す
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT
                && !GanKuraUi.inside(dockMouseX, dockMouseY, dockX, dockY, dockW, DOCK_H)) {
            for (HudElement element : HudConfig.ELEMENTS) {
                if (isEditable(element) && element.isHovering(mouseX, mouseY, this.width, this.height)) {
                    element.scale = element.defaultScale;
                    selectedElement = element;
                    GanKuraUi.playClick(minecraft);
                    return true;
                }
            }
        }

        // ボタンの番号は数字で比べない。26.3 で入力が SDL に変わり、左ボタンが 0 から 1 になった
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            // 1. ドック内のクリックを優先処理
            if (GanKuraUi.inside(dockMouseX, dockMouseY, dockX, dockY, dockW, DOCK_H)) {
                if (GanKuraUi.inside(dockMouseX, dockMouseY, catBtnX, btnY, catBtnW, BTN_H)) {
                    categoryDropdownOpen = !categoryDropdownOpen;
                    GanKuraUi.playClick(minecraft);
                    return true;
                }
                if (GanKuraUi.inside(dockMouseX, dockMouseY, flipX, btnY, flipW, BTN_H)) {
                    dockAtTop = !dockAtTop;
                    categoryDropdownOpen = false;
                    computeDockLayout();
                    GanKuraUi.playClick(minecraft);
                    return true;
                }
                if (GanKuraUi.inside(dockMouseX, dockMouseY, resetX, btnY, resetW, BTN_H)) {
                    categoryDropdownOpen = false;
                    confirmResetOpen = true;
                    draggingElement = null;
                    GanKuraUi.playClick(minecraft);
                    return true;
                }
                if (GanKuraUi.inside(dockMouseX, dockMouseY, doneX, btnY, doneW, BTN_H)) {
                    GanKuraUi.playClick(minecraft);
                    onClose();
                    return true;
                }
                return true;
            }

            // 2. HUD 要素のドラッグ開始
            for (HudElement element : HudConfig.ELEMENTS) {
                if (isEditable(element) && element.isHovering(mouseX, mouseY, this.width, this.height)) {
                    draggingElement = element;
                    selectedElement = element;
                    snapGuideX = -1;
                    snapGuideY = -1;
                    // 画面外に出ていたHUDは寄せた位置から掴めるよう、描画位置を基準にオフセットを取る
                    dragOffsetX = (int) mouseX - element.renderX(this.width);
                    dragOffsetY = (int) mouseY - element.renderY(this.height);
                    return true;
                }
            }
            selectedElement = null;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingElement != null) {
            draggingElement = null;
            snapGuideX = -1;
            snapGuideY = -1;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (confirmResetOpen) return true;
        if (draggingElement != null) {
            int rawX = draggingElement.clampX((int) event.x() - dragOffsetX, this.width);
            int rawY = draggingElement.clampY((int) event.y() - dragOffsetY, this.height);

            if (event.hasShiftDown()) {
                draggingElement.x = rawX;
                draggingElement.y = rawY;
                snapGuideX = -1;
                snapGuideY = -1;
            } else {
                applySnapping(draggingElement, rawX, rawY);
            }
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (confirmResetOpen) {
            if (event.isEscape()) {
                confirmResetOpen = false;
                GanKuraUi.playClick(minecraft);
            }
            return true;
        }
        if (categoryDropdownOpen && event.isEscape()) {
            categoryDropdownOpen = false;
            return true;
        }
        if (selectedElement != null && isEditable(selectedElement)) {
            int step = event.hasShiftDown() ? 5 : 1;
            int key = event.key();
            if (key == InputConstants.KEY_LEFT) {
                selectedElement.x = selectedElement.clampX(selectedElement.renderX(this.width) - step, this.width);
                return true;
            }
            if (key == InputConstants.KEY_RIGHT) {
                selectedElement.x = selectedElement.clampX(selectedElement.renderX(this.width) + step, this.width);
                return true;
            }
            if (key == InputConstants.KEY_UP) {
                selectedElement.y = selectedElement.clampY(selectedElement.renderY(this.height) - step, this.height);
                return true;
            }
            if (key == InputConstants.KEY_DOWN) {
                selectedElement.y = selectedElement.clampY(selectedElement.renderY(this.height) + step, this.height);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    /** ドラッグ中の HUD を画面中央や他の表示中 HUD の端へ自動スナップし、ガイド線座標を更新する */
    private void applySnapping(HudElement target, int rawX, int rawY) {
        int offX = target.hitOffsetX();
        int offY = target.hitOffsetY();
        int w = target.hitWidth();
        int h = target.hitHeight();

        int left = rawX + offX;
        int right = left + w;
        int centerX = left + w / 2;

        int top = rawY + offY;
        int bottom = top + h;
        int centerY = top + h / 2;

        int bestDx = SNAP_THRESHOLD + 1;
        int snappedX = rawX;
        int guideX = -1;

        int bestDy = SNAP_THRESHOLD + 1;
        int snappedY = rawY;
        int guideY = -1;

        // 画面中央スナップ
        int screenCenterX = this.width / 2;
        if (Math.abs(centerX - screenCenterX) < bestDx) {
            bestDx = Math.abs(centerX - screenCenterX);
            snappedX = rawX + (screenCenterX - centerX);
            guideX = screenCenterX;
        }
        int screenCenterY = this.height / 2;
        if (Math.abs(centerY - screenCenterY) < bestDy) {
            bestDy = Math.abs(centerY - screenCenterY);
            snappedY = rawY + (screenCenterY - centerY);
            guideY = screenCenterY;
        }

        // 他 HUD との端・中央スナップ
        for (HudElement other : HudConfig.ELEMENTS) {
            if (other == target || !isEditable(other)) continue;

            int oLeft = other.renderX(this.width) + other.hitOffsetX();
            int oRight = oLeft + other.hitWidth();
            int oCenterX = oLeft + other.hitWidth() / 2;

            int oTop = other.renderY(this.height) + other.hitOffsetY();
            int oBottom = oTop + other.hitHeight();
            int oCenterY = oTop + other.hitHeight() / 2;

            int[] xTargets = {oLeft, oRight, oCenterX};
            int[] xEdges = {left, right, centerX};
            for (int xt : xTargets) {
                for (int xe : xEdges) {
                    int dist = Math.abs(xe - xt);
                    if (dist < bestDx) {
                        bestDx = dist;
                        snappedX = rawX + (xt - xe);
                        guideX = xt;
                    }
                }
            }

            int[] yTargets = {oTop, oBottom, oCenterY};
            int[] yEdges = {top, bottom, centerY};
            for (int yt : yTargets) {
                for (int ye : yEdges) {
                    int dist = Math.abs(ye - yt);
                    if (dist < bestDy) {
                        bestDy = dist;
                        snappedY = rawY + (yt - ye);
                        guideY = yt;
                    }
                }
            }
        }

        target.x = target.clampX(snappedX, this.width);
        target.y = target.clampY(snappedY, this.height);
        snapGuideX = bestDx <= SNAP_THRESHOLD ? guideX : -1;
        snapGuideY = bestDy <= SNAP_THRESHOLD ? guideY : -1;
    }

    // 移動画面で触れるHUDか。絞り込み中はそのカテゴリのものだけを扱う
    private boolean isEditable(HudElement element) {
        if (!element.isEnabled()) return false;
        return selectedCategory == null || element.category == selectedCategory;
    }

    @Override
    public void onClose() {
        HudConfig.save();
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

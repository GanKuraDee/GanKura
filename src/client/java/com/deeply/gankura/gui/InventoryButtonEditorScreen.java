package com.deeply.gankura.gui;

import com.deeply.gankura.data.ButtonClickType;
import com.deeply.gankura.data.InventoryButton;
import com.deeply.gankura.data.InventoryButtonStore;
import com.deeply.gankura.data.ModConfig;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * GanKura 独自デザインの Inventory Buttons 編集画面。
 *
 * 左: プリセット保存・読み込み / 中央: 持ち物画面まわりのスロット配置 / 右: 選択スロットの詳細編集
 * の 3 カラム構成とし、ポップアップがスロットを覆い隠さないようにした。
 * 大きい GUI スケール (4 / 5 等) でも GanKuraUi.Viewport により自動で画面内に収まる。
 */
public class InventoryButtonEditorScreen extends Screen {

    private static final int BASE_WIN_W = 580;
    private static final int BASE_WIN_H = 344;
    private static final int SIDEBAR_W = 136;
    private static final int CANVAS_X = SIDEBAR_W + 1;
    private static final int CANVAS_W = 251;
    private static final int INSPECTOR_X = CANVAS_X + CANVAS_W + 1;
    private static final int INSPECTOR_W = BASE_WIN_W - INSPECTOR_X;

    private static final int BUTTON_SIZE = InventoryButtonTexture.BUTTON_SIZE;
    private static final int INVENTORY_WIDTH = InventoryButtonTexture.INVENTORY_WIDTH;
    private static final int INVENTORY_HEIGHT = InventoryButtonTexture.INVENTORY_HEIGHT;

    // 左サイドバー (Presets)
    private static final int PRESET_BOX_X = 8;
    private static final int PRESET_BOX_Y = 50;
    private static final int PRESET_BOX_W = SIDEBAR_W - 16;
    private static final int PRESET_BOX_H = 18;
    private static final int SAVE_BTN_Y = 72;
    private static final int SAVE_BTN_H = 17;
    private static final int PRESET_LIST_X = 6;
    private static final int PRESET_LIST_Y = 100;
    private static final int PRESET_LIST_W = SIDEBAR_W - 12;
    private static final int PRESET_LIST_H = 216;
    private static final int PRESET_ROW_H = 16;
    private static final int PRESET_ROW_STEP = 18;

    // 中央キャンバス (Global Settings + Slot Layout)
    private static final int STAGE_X = CANVAS_X + 9;
    private static final int STAGE_W = CANVAS_W - 18;
    private static final int GLOBAL_Y = 35;
    private static final int GLOBAL_H = 44;
    private static final int GLOBAL_PAD_X = 5;
    private static final int GLOBAL_INNER_X = STAGE_X + GLOBAL_PAD_X;
    private static final int GLOBAL_INNER_W = STAGE_W - GLOBAL_PAD_X * 2;
    private static final int GLOBAL_ROW1_Y = GLOBAL_Y + 5;
    private static final int GLOBAL_ROW2_Y = GLOBAL_Y + 24;
    private static final int GLOBAL_CHIP_H = 15;
    private static final int ENABLE_BTN_W = 66;
    private static final int DUNGEON_BTN_X = GLOBAL_INNER_X + ENABLE_BTN_W + 6;
    private static final int DUNGEON_BTN_W = GLOBAL_INNER_W - ENABLE_BTN_W - 6;
    private static final int DELAY_BOX_W = 132;
    private static final int CLICK_SEG_X = GLOBAL_INNER_X + DELAY_BOX_W + 6;
    private static final int CLICK_SEG_W = GLOBAL_INNER_W - DELAY_BOX_W - 6;
    private static final int CLICK_PRESS_W = 38;
    private static final int DELAY_TRACK_X = GLOBAL_INNER_X + 34;
    private static final int DELAY_TRACK_W = 52;
    private static final int MAX_TOOLTIP_DELAY = 1500;
    private static final int TOOLTIP_DELAY_STEP = 50;

    private static final int STAGE_Y = 85;
    private static final int STAGE_H = 235;
    private static final int INV_LEFT = STAGE_X + (STAGE_W - INVENTORY_WIDTH) / 2;
    private static final int INV_TOP = STAGE_Y + (STAGE_H - INVENTORY_HEIGHT) / 2;

    // 右インスペクター (Slot Inspector)
    private static final int INSP_PAD = 10;
    private static final int INSP_INNER_X = INSPECTOR_X + INSP_PAD;
    private static final int INSP_INNER_W = INSPECTOR_W - INSP_PAD * 2;
    private static final int CLEAR_BTN_W = 40;
    private static final int CLEAR_BTN_H = 15;
    private static final int CLEAR_BTN_X = INSP_INNER_X + INSP_INNER_W - CLEAR_BTN_W;
    private static final int CLEAR_BTN_Y = 34;

    private static final int CMD_LABEL_Y = 54;
    private static final int CMD_BOX_Y = 65;
    private static final int BG_LABEL_Y = 89;
    private static final int BG_ROW_Y = 100;
    private static final int BG_STEP = 24;
    private static final int TYPE_LABEL_Y = 125;
    private static final int TYPE_ROW_Y = 136;
    private static final int TYPE_BTN_H = 18;
    private static final int TYPE_GAP = 5;
    private static final int ICON_LABEL_Y = 161;
    private static final int ICON_BOX_Y = 172;
    private static final int GRID_TRAY_Y = 195;
    private static final int GRID_TRAY_H = 139;
    private static final int GRID_PAD_X = 6;
    private static final int GRID_PAD_Y = 4;
    private static final int GRID_COLUMNS = 7;
    private static final int GRID_CELL = 20;
    private static final int GRID_STEP = 22;
    private static final int INPUT_H = 18;

    private static final int INACTIVE_TINT = 0x80FFFFFF;
    private static final int OPAQUE = 0xFFFFFFFF;
    private static final long STATUS_MILLIS = 3200L;

    private final Screen parent;
    private final GanKuraUi.Viewport viewport = new GanKuraUi.Viewport();
    private final GanKuraUi.TooltipTracker tooltip = new GanKuraUi.TooltipTracker();

    private InventoryButton editing;
    private InventoryButtonIcons.IconType iconType = InventoryButtonIcons.IconType.ITEM;
    private final List<String> searchedIcons = new ArrayList<>();
    private int iconScroll;
    private int presetScroll;
    private boolean draggingDelaySlider;

    private EditBox nameBox;
    private EditBox commandBox;
    private EditBox iconBox;
    private String savedNameDraft = "";
    private String iconQueryDraft = "";

    private Component status;
    private boolean statusError;
    private long statusUntil;

    private int closeBtnX;
    private int closeBtnY;

    public InventoryButtonEditorScreen(Screen parent) {
        super(Component.literal("Inventory Buttons"));
        this.parent = parent;
    }

    private static List<InventoryButton> buttons() {
        return InventoryButtonStore.buttons();
    }

    @Override
    protected void init() {
        viewport.update(width, height, BASE_WIN_W, BASE_WIN_H, 8);
        closeBtnX = BASE_WIN_W - 24;
        closeBtnY = 5;

        nameBox = new EditBox(font, PRESET_BOX_X + 5, PRESET_BOX_Y + 5, PRESET_BOX_W - 10, 11,
                Component.literal("Preset name"));
        nameBox.setBordered(false);
        nameBox.setMaxLength(24);
        nameBox.setTextColor(GanKuraUi.TEXT_PRIMARY);
        nameBox.setHint(Component.literal("Preset name...").withStyle(Style.EMPTY.withColor(GanKuraUi.TEXT_MUTED)));
        nameBox.setValue(savedNameDraft);
        nameBox.setResponder(v -> savedNameDraft = v);
        addRenderableWidget(nameBox);

        commandBox = new EditBox(font, INSP_INNER_X + 5, CMD_BOX_Y + 5, INSP_INNER_W - 10, 11,
                Component.literal("Command"));
        commandBox.setBordered(false);
        commandBox.setMaxLength(256);
        commandBox.setTextColor(GanKuraUi.TEXT_PRIMARY);
        commandBox.setHint(Component.literal("/warp hub").withStyle(Style.EMPTY.withColor(GanKuraUi.TEXT_MUTED)));
        commandBox.setResponder(value -> {
            if (editing != null) editing.command = value;
        });
        addRenderableWidget(commandBox);

        iconBox = new EditBox(font, INSP_INNER_X + 5, ICON_BOX_Y + 5, INSP_INNER_W - 10, 11,
                Component.literal("Icon"));
        iconBox.setBordered(false);
        iconBox.setMaxLength(64);
        iconBox.setTextColor(GanKuraUi.TEXT_PRIMARY);
        iconBox.setHint(Component.literal("Search icons...").withStyle(Style.EMPTY.withColor(GanKuraUi.TEXT_MUTED)));
        iconBox.setResponder(value -> {
            iconQueryDraft = value;
            search();
        });
        addRenderableWidget(iconBox);

        if (editing != null && buttons().contains(editing)) {
            syncInspectorBoxes(true);
        } else {
            select(null);
        }
    }

    // -------------------------------------------------- 選択

    private void select(InventoryButton button) {
        editing = button;
        if (button == null) {
            commandBox.visible = false;
            iconBox.visible = false;
            if (getFocused() == commandBox || getFocused() == iconBox) {
                setFocused(null);
            }
            return;
        }

        iconQueryDraft = "";
        iconScroll = 0;
        syncInspectorBoxes(false);
    }

    private void syncInspectorBoxes(boolean keepQuery) {
        commandBox.visible = true;
        iconBox.visible = true;
        commandBox.setValue(editing.commandOrEmpty());
        iconBox.setValue(keepQuery ? iconQueryDraft : "");
        search();
    }

    private int buttonX(InventoryButton button) {
        return INV_LEFT + button.x + (button.anchorRight ? INVENTORY_WIDTH : 0);
    }

    private int buttonY(InventoryButton button) {
        return INV_TOP + button.y + (button.anchorBottom ? INVENTORY_HEIGHT : 0);
    }

    private int countActiveButtons() {
        int count = 0;
        for (InventoryButton button : buttons()) {
            if (button != null && button.isActive()) count++;
        }
        return count;
    }

    // -------------------------------------------------- 描画

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // 背景は extractRenderState 側でフルスクリーン暗幕＋Viewport 変換付きウィンドウを描く
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        tooltip.beginFrame();
        GanKuraUi.drawBackdrop(graphics, width, height);

        int vx = viewport.toVirtualXi(mouseX);
        int vy = viewport.toVirtualYi(mouseY);

        viewport.push(graphics);
        try {
            GanKuraUi.drawWindowShell(graphics, 0, 0, BASE_WIN_W, BASE_WIN_H, SIDEBAR_W);
            graphics.fill(INSPECTOR_X - 1, GanKuraUi.HEADER_H + 1, INSPECTOR_X, BASE_WIN_H - 1, GanKuraUi.BORDER_SUBTLE);
            graphics.fill(INSPECTOR_X, GanKuraUi.HEADER_H + 1, BASE_WIN_W - 1, BASE_WIN_H - 1, 0xCC0A0F1A);

            drawHeader(graphics, vx, vy);
            drawPresetsSidebar(graphics, vx, vy);
            drawSlotCanvas(graphics, vx, vy);
            drawInspector(graphics, vx, vy);

            // EditBox (nameBox / commandBox / iconBox) はカスタム入力枠の上に重ねて描画
            super.extractRenderState(graphics, vx, vy, partialTick);

            tooltip.render(graphics, font, vx, vy, BASE_WIN_W);
        } finally {
            viewport.pop(graphics);
        }
    }

    private void drawHeader(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int titleRight = GanKuraUi.drawHeaderTitle(graphics, font, 0, 0, "Inventory Buttons");
        int active = countActiveButtons();
        boolean enabled = ModConfig.InventoryButtons.enableInventoryButtons;
        GanKuraUi.drawBadge(graphics, font, titleRight + 8, 7,
                enabled ? (active + " active") : "Disabled", enabled && active > 0);

        if (status != null && System.currentTimeMillis() < statusUntil) {
            String msg = status.getString();
            int pillW = Math.min(200, font.width(msg) + 12);
            int pillX = closeBtnX - pillW - 8;
            int bg = statusError ? 0xFF3B151D : 0xFF132935;
            int border = statusError ? GanKuraUi.ACCENT_RED : GanKuraUi.BRAND_ICE;
            int textCol = statusError ? 0xFFFCA5A5 : GanKuraUi.BRAND_ICE;
            GanKuraUi.fillRounded(graphics, pillX, 7, pillW, 14, bg);
            GanKuraUi.outlineRounded(graphics, pillX, 7, pillW, 14, border);
            graphics.text(font, Component.literal(GanKuraUi.elide(font, msg, pillW - 10)),
                    pillX + 5, 10, textCol, false);
        }

        GanKuraUi.drawCloseButton(graphics, closeBtnX, closeBtnY, mouseX, mouseY);
    }

    private void drawPresetsSidebar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, Component.literal("PRESETS").withStyle(ChatFormatting.BOLD),
                10, 37, GanKuraUi.TEXT_MUTED, false);

        String savedCount = InventoryButtonPresets.saved().size() + "/" + InventoryButtonPresets.MAX_SAVED;
        int scW = font.width(savedCount);
        graphics.text(font, Component.literal(savedCount), SIDEBAR_W - 10 - scW, 37,
                GanKuraUi.TEXT_SECONDARY, false);

        drawInputFrame(graphics, PRESET_BOX_X, PRESET_BOX_Y, PRESET_BOX_W, PRESET_BOX_H, nameBox.isFocused());

        if (GanKuraUi.drawActionPill(graphics, font, PRESET_BOX_X, SAVE_BTN_Y, PRESET_BOX_W, SAVE_BTN_H,
                "Save Preset", GanKuraUi.BRAND_ICE, true, true, mouseX, mouseY)) {
            tooltip.offer("Save the current button layout as a preset.");
        }

        graphics.fill(8, 94, SIDEBAR_W - 8, 95, GanKuraUi.BORDER_SUBTLE);

        Map<String, List<InventoryButton>> presets = InventoryButtonPresets.presets();
        int maxPScroll = maxPresetScroll(presets.size());
        presetScroll = Math.clamp(presetScroll, 0, maxPScroll);

        graphics.enableScissor(PRESET_LIST_X, PRESET_LIST_Y,
                PRESET_LIST_X + PRESET_LIST_W, PRESET_LIST_Y + PRESET_LIST_H);

        int idx = 0;
        for (String name : presets.keySet()) {
            int rowY = PRESET_LIST_Y + idx * PRESET_ROW_STEP - presetScroll;
            idx++;
            if (rowY + PRESET_ROW_H < PRESET_LIST_Y || rowY > PRESET_LIST_Y + PRESET_LIST_H) continue;

            boolean builtIn = InventoryButtonPresets.isBuiltIn(name);
            int rowW = maxPScroll > 0 ? PRESET_LIST_W - 5 : PRESET_LIST_W;
            boolean inListBounds = mouseY >= PRESET_LIST_Y && mouseY < PRESET_LIST_Y + PRESET_LIST_H;
            boolean rowHover = inListBounds && GanKuraUi.inside(mouseX, mouseY, PRESET_LIST_X, rowY, rowW, PRESET_ROW_H);

            int delX = PRESET_LIST_X + rowW - 15;
            boolean delHover = !builtIn && inListBounds && GanKuraUi.inside(mouseX, mouseY, delX, rowY + 1, 14, 14);

            if (rowHover) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
                GanKuraUi.fillRounded(graphics, PRESET_LIST_X, rowY, rowW, PRESET_ROW_H, GanKuraUi.CARD_HOVER);
            }

            int dotCol = builtIn ? GanKuraUi.BRAND_STEEL : GanKuraUi.BRAND_ICE;
            graphics.fill(PRESET_LIST_X + 5, rowY + 6, PRESET_LIST_X + 8, rowY + 9, dotCol);

            int rightReserve = builtIn ? font.width("Default") + 6 : 18;
            String label = GanKuraUi.elide(font, name, rowW - 14 - rightReserve);
            int nameCol = builtIn ? GanKuraUi.TEXT_SECONDARY
                    : (rowHover ? GanKuraUi.TEXT_PRIMARY : 0xFFD6E0F0);
            graphics.text(font, Component.literal(label), PRESET_LIST_X + 12, rowY + 4, nameCol, false);

            if (builtIn) {
                int tw = font.width("Default");
                graphics.text(font, Component.literal("Default"), PRESET_LIST_X + rowW - tw - 4, rowY + 4,
                        GanKuraUi.TEXT_MUTED, false);
                if (rowHover) {
                    tooltip.offer("Click to load \"" + name + "\" (clears all buttons).");
                }
            } else {
                if (rowHover) {
                    int delBg = delHover ? 0xFF5C1D24 : 0x00000000;
                    if (delBg != 0) GanKuraUi.fillRounded(graphics, delX, rowY + 1, 14, 14, delBg);
                    graphics.centeredText(font, Component.literal("×"), delX + 7, rowY + 4,
                            delHover ? 0xFFFCA5A5 : GanKuraUi.TEXT_MUTED);
                    tooltip.offer(delHover ? "Delete preset \"" + name + "\"."
                            : "Click to load \"" + name + "\" · Right-click to delete.");
                }
            }
        }

        graphics.disableScissor();

        if (maxPScroll > 0) {
            int trackX = PRESET_LIST_X + PRESET_LIST_W - 3;
            int thumbH = Math.max(16, PRESET_LIST_H * PRESET_LIST_H / (PRESET_LIST_H + maxPScroll));
            int thumbY = PRESET_LIST_Y + (PRESET_LIST_H - thumbH) * presetScroll / maxPScroll;
            graphics.fill(trackX, PRESET_LIST_Y, trackX + 2, PRESET_LIST_Y + PRESET_LIST_H, 0x331D263B);
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, GanKuraUi.BRAND_STEEL);
        }

        graphics.centeredText(font, Component.literal("Click: load · R-Click: del"),
                SIDEBAR_W / 2, BASE_WIN_H - 16, GanKuraUi.TEXT_MUTED);
    }

    private void drawSlotCanvas(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        drawGlobalSettingsCard(graphics, mouseX, mouseY);

        GanKuraUi.fillRounded(graphics, STAGE_X, STAGE_Y, STAGE_W, STAGE_H, GanKuraUi.CARD_BG);
        GanKuraUi.outlineRounded(graphics, STAGE_X, STAGE_Y, STAGE_W, STAGE_H, GanKuraUi.BORDER_SUBTLE);

        // 持ち物画面プレビューのドロップシャドウ＋土台
        GanKuraUi.fillRounded(graphics, INV_LEFT + 2, INV_TOP + 3, INVENTORY_WIDTH, INVENTORY_HEIGHT, 0x55000000);
        InventoryButtonTexture.drawInventory(graphics, INV_LEFT, INV_TOP);

        for (InventoryButton button : buttons()) {
            if (button == null) continue;

            int x = buttonX(button);
            int y = buttonY(button);
            boolean active = button.isActive();
            boolean selected = button == editing;
            boolean hovered = GanKuraUi.inside(mouseX, mouseY, x, y, BUTTON_SIZE, BUTTON_SIZE);

            if (hovered) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
                tooltip.offer(active ? button.commandOrEmpty() : "Empty slot — click to configure");
            }

            InventoryButtonTexture.drawButton(graphics, button.backgroundIndex, x, y,
                    active ? OPAQUE : INACTIVE_TINT);

            if (active) {
                InventoryButtonIcons.render(graphics, button.iconOrEmpty(), x + 1, y + 1);
            } else {
                graphics.text(font, Component.literal("+"), x + 6, y + 5,
                        hovered || selected ? GanKuraUi.TEXT_PRIMARY : 0xFF94A3B8, false);
            }

            if (selected) {
                graphics.outline(x - 2, y - 2, BUTTON_SIZE + 4, BUTTON_SIZE + 4, 0x88A7DAE4);
                graphics.outline(x - 1, y - 1, BUTTON_SIZE + 2, BUTTON_SIZE + 2, GanKuraUi.BRAND_ICE);
            } else if (hovered) {
                graphics.outline(x - 1, y - 1, BUTTON_SIZE + 2, BUTTON_SIZE + 2, GanKuraUi.BRAND_PERIWINKLE);
            }
        }

        int canvasCenterX = CANVAS_X + CANVAS_W / 2;
        if (editing != null && editing.isActive()) {
            String cmdPreview = GanKuraUi.elide(font, editing.commandOrEmpty(), STAGE_W - 8);
            graphics.centeredText(font, Component.literal(cmdPreview), canvasCenterX, BASE_WIN_H - 16, GanKuraUi.BRAND_ICE);
        } else {
            graphics.centeredText(font, Component.literal("Click any slot around the inventory to edit"),
                    canvasCenterX, BASE_WIN_H - 16, GanKuraUi.TEXT_MUTED);
        }
    }

    private void drawGlobalSettingsCard(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        GanKuraUi.fillRounded(graphics, STAGE_X, GLOBAL_Y, STAGE_W, GLOBAL_H, GanKuraUi.CARD_BG);
        GanKuraUi.outlineRounded(graphics, STAGE_X, GLOBAL_Y, STAGE_W, GLOBAL_H, GanKuraUi.BORDER_SUBTLE);

        if (GanKuraUi.drawToggleChip(graphics, font, GLOBAL_INNER_X, GLOBAL_ROW1_Y, ENABLE_BTN_W, GLOBAL_CHIP_H,
                "Enabled", ModConfig.InventoryButtons.enableInventoryButtons, GanKuraUi.ACCENT_GREEN, mouseX, mouseY)) {
            tooltip.offer("Show or hide Inventory Buttons around inventory menus.");
        }
        if (GanKuraUi.drawToggleChip(graphics, font, DUNGEON_BTN_X, GLOBAL_ROW1_Y, DUNGEON_BTN_W, GLOBAL_CHIP_H,
                "Hide in Dungeons", ModConfig.InventoryButtons.hideInDungeonMenus, GanKuraUi.ACCENT_AMBER, mouseX, mouseY)) {
            tooltip.offer("Hide Inventory Buttons inside Dungeon puzzle menus.");
        }

        // Tooltip Delay スライダー
        boolean sliderHover = GanKuraUi.inside(mouseX, mouseY, GLOBAL_INNER_X, GLOBAL_ROW2_Y, DELAY_BOX_W, GLOBAL_CHIP_H);
        if (sliderHover || draggingDelaySlider) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            if (!draggingDelaySlider) {
                tooltip.offer("Milliseconds the cursor must rest on a button before showing its command.");
            }
        }
        GanKuraUi.fillRounded(graphics, GLOBAL_INNER_X, GLOBAL_ROW2_Y, DELAY_BOX_W, GLOBAL_CHIP_H, GanKuraUi.INPUT_BG);
        GanKuraUi.outlineRounded(graphics, GLOBAL_INNER_X, GLOBAL_ROW2_Y, DELAY_BOX_W, GLOBAL_CHIP_H,
                (sliderHover || draggingDelaySlider) ? GanKuraUi.BRAND_STEEL : GanKuraUi.BORDER_SUBTLE);

        graphics.text(font, Component.literal("Delay"), GLOBAL_INNER_X + 4, GLOBAL_ROW2_Y + 4,
                GanKuraUi.TEXT_SECONDARY, false);

        int delay = Math.clamp(ModConfig.InventoryButtons.tooltipDelay, 0, MAX_TOOLTIP_DELAY);
        float ratio = (float) delay / MAX_TOOLTIP_DELAY;
        int trackY = GLOBAL_ROW2_Y + 6;
        int fillW = Math.round(DELAY_TRACK_W * ratio);
        graphics.fill(DELAY_TRACK_X, trackY, DELAY_TRACK_X + DELAY_TRACK_W, trackY + 3, GanKuraUi.TRACK_OFF);
        if (fillW > 0) {
            graphics.fill(DELAY_TRACK_X, trackY, DELAY_TRACK_X + fillW, trackY + 3, GanKuraUi.ACCENT_VIOLET);
        }
        int knobX = DELAY_TRACK_X + Math.clamp(fillW - 2, 0, DELAY_TRACK_W - 4);
        GanKuraUi.fillRounded(graphics, knobX, GLOBAL_ROW2_Y + 3, 4, 9,
                (sliderHover || draggingDelaySlider) ? 0xFFFFFFFF : GanKuraUi.ACCENT_VIOLET);

        String valStr = delay + "ms";
        graphics.text(font, Component.literal(valStr),
                GLOBAL_INNER_X + DELAY_BOX_W - font.width(valStr) - 4, GLOBAL_ROW2_Y + 4,
                GanKuraUi.TEXT_PRIMARY, false);

        // Click Type セグメント切替 (Press / Release)
        boolean pressSelected = ModConfig.InventoryButtons.clickType == ButtonClickType.MOUSE_DOWN;
        boolean segHover = GanKuraUi.inside(mouseX, mouseY, CLICK_SEG_X, GLOBAL_ROW2_Y, CLICK_SEG_W, GLOBAL_CHIP_H);
        if (segHover) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            tooltip.offer("When a button runs its command: on mouse press or release.");
        }
        GanKuraUi.fillRounded(graphics, CLICK_SEG_X, GLOBAL_ROW2_Y, CLICK_SEG_W, GLOBAL_CHIP_H, GanKuraUi.INPUT_BG);
        GanKuraUi.outlineRounded(graphics, CLICK_SEG_X, GLOBAL_ROW2_Y, CLICK_SEG_W, GLOBAL_CHIP_H,
                segHover ? GanKuraUi.BRAND_STEEL : GanKuraUi.BORDER_SUBTLE);

        int relX = CLICK_SEG_X + CLICK_PRESS_W;
        int relW = CLICK_SEG_W - CLICK_PRESS_W;
        int activeX = pressSelected ? (CLICK_SEG_X + 1) : relX;
        int activeW = pressSelected ? (CLICK_PRESS_W - 1) : (relW - 1);
        GanKuraUi.fillRounded(graphics, activeX, GLOBAL_ROW2_Y + 1, activeW, GLOBAL_CHIP_H - 2,
                GanKuraUi.blendDark(GanKuraUi.ACCENT_CYAN, 0.28f));

        graphics.centeredText(font, Component.literal("Press"), CLICK_SEG_X + CLICK_PRESS_W / 2, GLOBAL_ROW2_Y + 4,
                pressSelected ? GanKuraUi.ACCENT_CYAN : GanKuraUi.TEXT_MUTED);
        graphics.centeredText(font, Component.literal("Release"), relX + relW / 2, GLOBAL_ROW2_Y + 4,
                !pressSelected ? GanKuraUi.ACCENT_CYAN : GanKuraUi.TEXT_MUTED);
    }

    private void updateDelayFromMouse(double vx) {
        float ratio = (float) Math.clamp((vx - DELAY_TRACK_X) / DELAY_TRACK_W, 0.0, 1.0);
        int raw = Math.round(ratio * MAX_TOOLTIP_DELAY);
        int snapped = Math.round((float) raw / TOOLTIP_DELAY_STEP) * TOOLTIP_DELAY_STEP;
        ModConfig.InventoryButtons.tooltipDelay = Math.clamp(snapped, 0, MAX_TOOLTIP_DELAY);
    }

    private void drawInspector(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (editing == null) {
            int cardY = 114;
            int cardH = 104;
            GanKuraUi.fillRounded(graphics, INSP_INNER_X, cardY, INSP_INNER_W, cardH, GanKuraUi.CARD_BG);
            GanKuraUi.outlineRounded(graphics, INSP_INNER_X, cardY, INSP_INNER_W, cardH, GanKuraUi.BORDER_SUBTLE);

            int cx = INSP_INNER_X + INSP_INNER_W / 2;
            graphics.centeredText(font, Component.literal("No Slot Selected").withStyle(ChatFormatting.BOLD),
                    cx, cardY + 20, GanKuraUi.TEXT_PRIMARY);
            graphics.centeredText(font, Component.literal("Click any slot around the"),
                    cx, cardY + 38, GanKuraUi.TEXT_SECONDARY);
            graphics.centeredText(font, Component.literal("inventory to edit it."),
                    cx, cardY + 50, GanKuraUi.TEXT_SECONDARY);

            InventoryButton firstActive = findFirstActive();
            if (firstActive != null) {
                int btnW = 112;
                int btnX = cx - btnW / 2;
                int btnY = cardY + cardH - 28;
                GanKuraUi.drawActionPill(graphics, font, btnX, btnY, btnW, 18,
                        "Edit First Active", GanKuraUi.BRAND_ICE, false, true, mouseX, mouseY);
            }
            return;
        }

        // ヘッダー行: SLOT INSPECTOR + 状態ドット + Clear ボタン
        graphics.text(font, Component.literal("SLOT INSPECTOR").withStyle(ChatFormatting.BOLD),
                INSP_INNER_X, 37, GanKuraUi.TEXT_PRIMARY, false);
        int dotX = INSP_INNER_X + font.width(Component.literal("SLOT INSPECTOR").withStyle(ChatFormatting.BOLD)) + 5;
        graphics.fill(dotX, 39, dotX + 4, 43, editing.isActive() ? GanKuraUi.ACCENT_GREEN : GanKuraUi.TEXT_MUTED);

        if (GanKuraUi.drawActionPill(graphics, font, CLEAR_BTN_X, CLEAR_BTN_Y, CLEAR_BTN_W, CLEAR_BTN_H,
                "Clear", GanKuraUi.ACCENT_RED, false, editing.isActive() || !editing.iconOrEmpty().isEmpty(),
                mouseX, mouseY)) {
            tooltip.offer("Clear this slot's command and icon.");
        }

        // Command
        graphics.text(font, Component.literal("COMMAND"), INSP_INNER_X, CMD_LABEL_Y, GanKuraUi.TEXT_MUTED, false);
        drawInputFrame(graphics, INSP_INNER_X, CMD_BOX_Y, INSP_INNER_W, INPUT_H, commandBox.isFocused());

        // Background
        graphics.text(font, Component.literal("BACKGROUND"), INSP_INNER_X, BG_LABEL_Y, GanKuraUi.TEXT_MUTED, false);
        for (int i = 0; i < InventoryButtonTexture.BACKGROUND_TYPES; i++) {
            int sx = INSP_INNER_X + i * BG_STEP;
            boolean selected = i == editing.backgroundIndex;
            boolean hovered = GanKuraUi.inside(mouseX, mouseY, sx - 1, BG_ROW_Y - 1, BUTTON_SIZE + 2, BUTTON_SIZE + 2);
            if (hovered) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
                tooltip.offer("Frame style " + (i + 1));
            }
            if (selected) {
                GanKuraUi.fillRounded(graphics, sx - 2, BG_ROW_Y - 2, BUTTON_SIZE + 4, BUTTON_SIZE + 4, 0x33A7DAE4);
                GanKuraUi.outlineRounded(graphics, sx - 2, BG_ROW_Y - 2, BUTTON_SIZE + 4, BUTTON_SIZE + 4, GanKuraUi.BRAND_ICE);
            } else if (hovered) {
                GanKuraUi.outlineRounded(graphics, sx - 1, BG_ROW_Y - 1, BUTTON_SIZE + 2, BUTTON_SIZE + 2, GanKuraUi.BRAND_PERIWINKLE);
            }
            InventoryButtonTexture.drawSwatch(graphics, i, sx, BG_ROW_Y);
        }

        // Icon Type
        graphics.text(font, Component.literal("ICON TYPE"), INSP_INNER_X, TYPE_LABEL_Y, GanKuraUi.TEXT_MUTED, false);
        InventoryButtonIcons.IconType[] types = InventoryButtonIcons.IconType.values();
        int tabW = (INSP_INNER_W - TYPE_GAP * (types.length - 1)) / types.length;
        for (int i = 0; i < types.length; i++) {
            int tx = INSP_INNER_X + i * (tabW + TYPE_GAP);
            boolean active = types[i] == iconType;
            boolean hovered = GanKuraUi.inside(mouseX, mouseY, tx, TYPE_ROW_Y, tabW, TYPE_BTN_H);
            if (hovered) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
            }
            int bg = active ? GanKuraUi.CARD_ACTIVE : (hovered ? GanKuraUi.CARD_HOVER : GanKuraUi.INPUT_BG);
            int border = active ? GanKuraUi.BRAND_ICE : (hovered ? GanKuraUi.BRAND_STEEL : GanKuraUi.BORDER_STRONG);
            GanKuraUi.fillRounded(graphics, tx, TYPE_ROW_Y, tabW, TYPE_BTN_H, bg);
            GanKuraUi.outlineRounded(graphics, tx, TYPE_ROW_Y, tabW, TYPE_BTN_H, border);
            graphics.centeredText(font, Component.literal(iconTypeLabel(types[i])),
                    tx + tabW / 2, TYPE_ROW_Y + 5,
                    active ? GanKuraUi.BRAND_ICE : (hovered ? GanKuraUi.TEXT_PRIMARY : GanKuraUi.TEXT_SECONDARY));
        }

        // Icon Selector
        graphics.text(font, Component.literal("ICON"), INSP_INNER_X, ICON_LABEL_Y, GanKuraUi.TEXT_MUTED, false);
        String countText = Integer.toString(searchedIcons.size());
        graphics.text(font, Component.literal(countText),
                INSP_INNER_X + INSP_INNER_W - font.width(countText), ICON_LABEL_Y, GanKuraUi.TEXT_MUTED, false);

        drawInputFrame(graphics, INSP_INNER_X, ICON_BOX_Y, INSP_INNER_W, INPUT_H, iconBox.isFocused());
        drawIconGrid(graphics, mouseX, mouseY);
    }

    private void drawIconGrid(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        GanKuraUi.fillRounded(graphics, INSP_INNER_X, GRID_TRAY_Y, INSP_INNER_W, GRID_TRAY_H, GanKuraUi.INPUT_BG);
        GanKuraUi.outlineRounded(graphics, INSP_INNER_X, GRID_TRAY_Y, INSP_INNER_W, GRID_TRAY_H, GanKuraUi.BORDER_SUBTLE);

        int innerTop = GRID_TRAY_Y + GRID_PAD_Y;
        int innerBottom = GRID_TRAY_Y + GRID_TRAY_H - GRID_PAD_Y;
        int innerH = innerBottom - innerTop;

        int max = maxIconScroll();
        iconScroll = Math.clamp(iconScroll, 0, max);

        if (searchedIcons.isEmpty()) {
            graphics.centeredText(font, Component.literal("No matching icons"),
                    INSP_INNER_X + INSP_INNER_W / 2, GRID_TRAY_Y + GRID_TRAY_H / 2 - 4, GanKuraUi.TEXT_MUTED);
            return;
        }

        String currentResolved = editing != null ? InventoryButtonIcons.resolve(editing.iconOrEmpty()) : "";

        graphics.enableScissor(INSP_INNER_X + 1, innerTop, INSP_INNER_X + INSP_INNER_W - 1, innerBottom);

        int firstRow = Math.max(0, iconScroll / GRID_STEP);
        int visibleRows = innerH / GRID_STEP + 2;
        int startIndex = firstRow * GRID_COLUMNS;
        int endIndex = Math.min(searchedIcons.size(), (firstRow + visibleRows) * GRID_COLUMNS);
        boolean inTray = mouseY >= innerTop && mouseY < innerBottom;

        for (int i = startIndex; i < endIndex; i++) {
            int col = i % GRID_COLUMNS;
            int row = i / GRID_COLUMNS;
            int cx = INSP_INNER_X + GRID_PAD_X + col * GRID_STEP;
            int cy = innerTop + row * GRID_STEP - iconScroll;

            String iconId = searchedIcons.get(i);
            boolean selected = !currentResolved.isEmpty() && currentResolved.equals(InventoryButtonIcons.resolve(iconId));
            boolean hovered = inTray && GanKuraUi.inside(mouseX, mouseY, cx, cy, GRID_CELL, GRID_CELL);

            if (hovered) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
            }

            int tileBg = selected ? GanKuraUi.CARD_ACTIVE : (hovered ? GanKuraUi.CARD_HOVER : 0xFF101624);
            GanKuraUi.fillRounded(graphics, cx, cy, GRID_CELL, GRID_CELL, tileBg);
            if (selected) {
                GanKuraUi.outlineRounded(graphics, cx, cy, GRID_CELL, GRID_CELL, GanKuraUi.BRAND_ICE);
            } else if (hovered) {
                GanKuraUi.outlineRounded(graphics, cx, cy, GRID_CELL, GRID_CELL, GanKuraUi.BRAND_STEEL);
            }

            InventoryButtonIcons.render(graphics, iconId, cx + 2, cy + 2);
        }

        graphics.disableScissor();

        if (max > 0) {
            int trackX = INSP_INNER_X + INSP_INNER_W - 6;
            int thumbH = Math.max(14, innerH * innerH / (innerH + max));
            int thumbY = innerTop + (innerH - thumbH) * iconScroll / max;
            graphics.fill(trackX, innerTop, trackX + 2, innerBottom, 0x331D263B);
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, GanKuraUi.BRAND_STEEL);
        }
    }

    private void drawInputFrame(GuiGraphicsExtractor graphics, int x, int y, int w, int h, boolean focused) {
        GanKuraUi.fillRounded(graphics, x, y, w, h, GanKuraUi.INPUT_BG);
        GanKuraUi.outlineRounded(graphics, x, y, w, h, focused ? GanKuraUi.BRAND_ICE : GanKuraUi.BORDER_STRONG);
    }

    private static String iconTypeLabel(InventoryButtonIcons.IconType type) {
        return switch (type) {
            case ITEM -> "Item";
            case SKULL -> "Head";
            case EXTRA -> "Extra";
        };
    }

    private int maxIconScroll() {
        if (searchedIcons.isEmpty()) return 0;
        int innerH = GRID_TRAY_H - GRID_PAD_Y * 2;
        int rows = (searchedIcons.size() + GRID_COLUMNS - 1) / GRID_COLUMNS;
        return Math.max(0, rows * GRID_STEP - innerH - 2);
    }

    private int maxPresetScroll(int count) {
        int contentH = count * PRESET_ROW_STEP;
        return Math.max(0, contentH - PRESET_LIST_H);
    }

    private InventoryButton findFirstActive() {
        for (InventoryButton b : buttons()) {
            if (b != null && b.isActive()) return b;
        }
        return null;
    }

    // -------------------------------------------------- 操作

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        MouseButtonEvent virtualEvent = viewport.toVirtual(event);
        double vx = virtualEvent.x();
        double vy = virtualEvent.y();
        int btn = event.button();

        if (btn == InputConstants.MOUSE_BUTTON_LEFT && GanKuraUi.inside(vx, vy, closeBtnX, closeBtnY, 18, 18)) {
            GanKuraUi.playClick(minecraft);
            onClose();
            return true;
        }

        // Save Preset ボタン
        if (btn == InputConstants.MOUSE_BUTTON_LEFT
                && GanKuraUi.inside(vx, vy, PRESET_BOX_X, SAVE_BTN_Y, PRESET_BOX_W, SAVE_BTN_H)) {
            GanKuraUi.playClick(minecraft);
            savePreset();
            return true;
        }

        // テキスト入力枠のクリック (パディング部分を押しても確実にフォーカスが入るようにする)
        if (btn == InputConstants.MOUSE_BUTTON_LEFT) {
            if (GanKuraUi.inside(vx, vy, PRESET_BOX_X, PRESET_BOX_Y, PRESET_BOX_W, PRESET_BOX_H)) {
                nameBox.mouseClicked(virtualEvent, doubleClick);
                setFocused(nameBox);
                return true;
            }
            if (editing != null && GanKuraUi.inside(vx, vy, INSP_INNER_X, CMD_BOX_Y, INSP_INNER_W, INPUT_H)) {
                commandBox.mouseClicked(virtualEvent, doubleClick);
                setFocused(commandBox);
                return true;
            }
            if (editing != null && GanKuraUi.inside(vx, vy, INSP_INNER_X, ICON_BOX_Y, INSP_INNER_W, INPUT_H)) {
                iconBox.mouseClicked(virtualEvent, doubleClick);
                setFocused(iconBox);
                return true;
            }
        }

        if (super.mouseClicked(virtualEvent, doubleClick)) return true;

        // 左サイドバー: プリセット一覧
        if (GanKuraUi.inside(vx, vy, PRESET_LIST_X, PRESET_LIST_Y, PRESET_LIST_W, PRESET_LIST_H)) {
            if (clickPreset(vx, vy, btn)) return true;
        }

        // 中央上部のグローバル設定カード
        if (btn == InputConstants.MOUSE_BUTTON_LEFT
                && GanKuraUi.inside(vx, vy, STAGE_X, GLOBAL_Y, STAGE_W, GLOBAL_H)) {
            setFocused(null);
            if (GanKuraUi.inside(vx, vy, GLOBAL_INNER_X, GLOBAL_ROW1_Y, ENABLE_BTN_W, GLOBAL_CHIP_H)) {
                ModConfig.InventoryButtons.enableInventoryButtons = !ModConfig.InventoryButtons.enableInventoryButtons;
                GanKuraUi.playClick(minecraft);
                return true;
            }
            if (GanKuraUi.inside(vx, vy, DUNGEON_BTN_X, GLOBAL_ROW1_Y, DUNGEON_BTN_W, GLOBAL_CHIP_H)) {
                ModConfig.InventoryButtons.hideInDungeonMenus = !ModConfig.InventoryButtons.hideInDungeonMenus;
                GanKuraUi.playClick(minecraft);
                return true;
            }
            if (GanKuraUi.inside(vx, vy, GLOBAL_INNER_X, GLOBAL_ROW2_Y, DELAY_BOX_W, GLOBAL_CHIP_H)) {
                draggingDelaySlider = true;
                updateDelayFromMouse(vx);
                GanKuraUi.playClick(minecraft);
                return true;
            }
            if (GanKuraUi.inside(vx, vy, CLICK_SEG_X, GLOBAL_ROW2_Y, CLICK_SEG_W, GLOBAL_CHIP_H)) {
                ModConfig.InventoryButtons.clickType = vx < CLICK_SEG_X + CLICK_PRESS_W
                        ? ButtonClickType.MOUSE_DOWN
                        : ButtonClickType.MOUSE_UP;
                GanKuraUi.playClick(minecraft);
                return true;
            }
            return true;
        }

        // 中央キャンバス: インベントリ周囲のスロット選択
        if (btn == InputConstants.MOUSE_BUTTON_LEFT) {
            for (InventoryButton button : buttons()) {
                if (button == null) continue;
                int x = buttonX(button);
                int y = buttonY(button);
                if (!GanKuraUi.inside(vx, vy, x, y, BUTTON_SIZE, BUTTON_SIZE)) continue;

                setFocused(null);
                select(editing == button ? null : button);
                GanKuraUi.playClick(minecraft);
                return true;
            }
        }

        // 右インスペクター
        if (btn == InputConstants.MOUSE_BUTTON_LEFT && vx >= INSPECTOR_X && vx < BASE_WIN_W && vy >= GanKuraUi.HEADER_H) {
            setFocused(null);
            if (clickInspector(vx, vy)) return true;
            return true;
        }

        setFocused(null);
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingDelaySlider) {
            updateDelayFromMouse(viewport.toVirtualX(event.x()));
            return true;
        }
        return super.mouseDragged(viewport.toVirtual(event), dx / viewport.scale, dy / viewport.scale);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingDelaySlider) {
            draggingDelaySlider = false;
            return true;
        }
        return super.mouseReleased(viewport.toVirtual(event));
    }

    private boolean clickInspector(double vx, double vy) {
        if (editing == null) {
            InventoryButton firstActive = findFirstActive();
            if (firstActive != null) {
                int cx = INSP_INNER_X + INSP_INNER_W / 2;
                int btnW = 112;
                int btnX = cx - btnW / 2;
                int btnY = 114 + 104 - 28;
                if (GanKuraUi.inside(vx, vy, btnX, btnY, btnW, 18)) {
                    select(firstActive);
                    GanKuraUi.playClick(minecraft);
                    return true;
                }
            }
            return false;
        }

        // Clear ボタン
        if ((editing.isActive() || !editing.iconOrEmpty().isEmpty())
                && GanKuraUi.inside(vx, vy, CLEAR_BTN_X, CLEAR_BTN_Y, CLEAR_BTN_W, CLEAR_BTN_H)) {
            editing.command = "";
            editing.icon = "";
            commandBox.setValue("");
            GanKuraUi.playClick(minecraft);
            return true;
        }

        // Background style swatches
        if (vy >= BG_ROW_Y - 1 && vy <= BG_ROW_Y + BUTTON_SIZE + 1) {
            for (int i = 0; i < InventoryButtonTexture.BACKGROUND_TYPES; i++) {
                int sx = INSP_INNER_X + i * BG_STEP;
                if (vx >= sx - 1 && vx <= sx + BUTTON_SIZE + 1) {
                    editing.backgroundIndex = i;
                    GanKuraUi.playClick(minecraft);
                    return true;
                }
            }
        }

        // Icon Type tabs
        if (vy >= TYPE_ROW_Y && vy <= TYPE_ROW_Y + TYPE_BTN_H) {
            InventoryButtonIcons.IconType[] types = InventoryButtonIcons.IconType.values();
            int tabW = (INSP_INNER_W - TYPE_GAP * (types.length - 1)) / types.length;
            for (int i = 0; i < types.length; i++) {
                int tx = INSP_INNER_X + i * (tabW + TYPE_GAP);
                if (vx >= tx && vx <= tx + tabW) {
                    if (types[i] != iconType) {
                        iconType = types[i];
                        iconScroll = 0;
                        search();
                    }
                    GanKuraUi.playClick(minecraft);
                    return true;
                }
            }
        }

        // Icon grid
        int innerTop = GRID_TRAY_Y + GRID_PAD_Y;
        int innerBottom = GRID_TRAY_Y + GRID_TRAY_H - GRID_PAD_Y;
        if (vy >= innerTop && vy < innerBottom && vx >= INSP_INNER_X && vx < INSP_INNER_X + INSP_INNER_W) {
            int localX = (int) (vx - (INSP_INNER_X + GRID_PAD_X));
            int localY = (int) (vy - innerTop) + iconScroll;
            if (localX >= 0 && localY >= 0) {
                int col = localX / GRID_STEP;
                int row = localY / GRID_STEP;
                if (col < GRID_COLUMNS && (localX % GRID_STEP) < GRID_CELL && (localY % GRID_STEP) < GRID_CELL) {
                    int idx = row * GRID_COLUMNS + col;
                    if (idx >= 0 && idx < searchedIcons.size()) {
                        editing.icon = searchedIcons.get(idx);
                        GanKuraUi.playClick(minecraft);
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private boolean clickPreset(double vx, double vy, int mouseButton) {
        Map<String, List<InventoryButton>> presets = InventoryButtonPresets.presets();
        int maxPScroll = maxPresetScroll(presets.size());
        int rowW = maxPScroll > 0 ? PRESET_LIST_W - 5 : PRESET_LIST_W;

        int idx = 0;
        for (Map.Entry<String, List<InventoryButton>> preset : presets.entrySet()) {
            int rowY = PRESET_LIST_Y + idx * PRESET_ROW_STEP - presetScroll;
            idx++;
            if (!GanKuraUi.inside(vx, vy, PRESET_LIST_X, rowY, rowW, PRESET_ROW_H)) continue;

            String name = preset.getKey();
            boolean builtIn = InventoryButtonPresets.isBuiltIn(name);
            int delX = PRESET_LIST_X + rowW - 15;
            boolean clickedDeleteBtn = !builtIn && mouseButton == InputConstants.MOUSE_BUTTON_LEFT
                    && GanKuraUi.inside(vx, vy, delX, rowY + 1, 14, 14);

            if (mouseButton == InputConstants.MOUSE_BUTTON_RIGHT || clickedDeleteBtn) {
                if (InventoryButtonPresets.delete(name)) {
                    setStatus(Component.literal("Deleted " + name + "."), false);
                } else {
                    setStatus(Component.literal("Default preset cannot be deleted."), true);
                }
                GanKuraUi.playClick(minecraft);
                return true;
            }

            if (mouseButton == InputConstants.MOUSE_BUTTON_LEFT) {
                replaceButtons(InventoryButtonPresets.copyOf(preset.getValue()));
                setStatus(Component.literal("Loaded " + name + "."), false);
                GanKuraUi.playClick(minecraft);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double vx = viewport.toVirtualX(mouseX);
        double vy = viewport.toVirtualY(mouseY);
        if (scrollY == 0) return false;

        if (GanKuraUi.inside(vx, vy, PRESET_LIST_X, PRESET_LIST_Y, PRESET_LIST_W, PRESET_LIST_H)) {
            int max = maxPresetScroll(InventoryButtonPresets.presets().size());
            if (max > 0) {
                presetScroll = Math.clamp(presetScroll - (int) Math.signum(scrollY) * PRESET_ROW_STEP, 0, max);
                return true;
            }
        }

        if (editing != null && GanKuraUi.inside(vx, vy, INSP_INNER_X, GRID_TRAY_Y, INSP_INNER_W, GRID_TRAY_H)) {
            int max = maxIconScroll();
            if (max > 0) {
                iconScroll = Math.clamp(iconScroll - (int) Math.signum(scrollY) * GRID_STEP, 0, max);
                return true;
            }
        }

        return super.mouseScrolled(vx, vy, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isConfirmation() && nameBox != null && nameBox.isFocused()) {
            GanKuraUi.playClick(minecraft);
            savePreset();
            return true;
        }
        return super.keyPressed(event);
    }

    // -------------------------------------------------- 一覧と受け渡し

    private void search() {
        searchedIcons.clear();
        searchedIcons.addAll(InventoryButtonIcons.search(iconType, iconBox == null ? "" : iconBox.getValue()));
        iconScroll = Math.clamp(iconScroll, 0, maxIconScroll());
    }

    private void replaceButtons(List<InventoryButton> buttons) {
        InventoryButtonStore.buttons().clear();
        InventoryButtonStore.buttons().addAll(buttons);
        select(null);
    }

    private void savePreset() {
        String name = nameBox.getValue().trim();
        if (name.isEmpty()) name = InventoryButtonPresets.nextName();

        String problem = InventoryButtonPresets.save(name, buttons());
        if (problem != null) {
            setStatus(Component.literal(problem), true);
            return;
        }

        savedNameDraft = "";
        nameBox.setValue("");
        setStatus(Component.literal("Saved " + name + "."), false);
    }

    private void setStatus(Component message, boolean error) {
        status = message;
        statusError = error;
        statusUntil = System.currentTimeMillis() + STATUS_MILLIS;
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
    public void removed() {
        ModConfig.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

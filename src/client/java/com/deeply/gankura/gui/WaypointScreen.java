package com.deeply.gankura.gui;

import com.deeply.gankura.waypoint.HighlightStyle;
import com.deeply.gankura.waypoint.Waypoint;
import com.deeply.gankura.waypoint.WaypointData;
import com.deeply.gankura.waypoint.WaypointManager;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;

/**
 * GanKura 独自デザインの Custom Waypoints 管理画面。
 * 左サイドバーでエリアを一覧選択し、右ペインで全体設定・グループ操作・ウェイポイント編集を行う。
 */
public class WaypointScreen extends Screen {

    private static final int GLOBAL_CARD_H = 26;
    private static final int GROUP_CARD_H = 26;
    private static final int COL_HEADER_H = 14;
    private static final int FOOTER_H = 26;
    private static final int SIDE_ITEM_H = 18;
    private static final int SIDE_ITEM_GAP = 2;
    private static final int SIDE_ITEM_STEP = SIDE_ITEM_H + SIDE_ITEM_GAP;
    private static final int ROW_H = 24;
    private static final int ROW_GAP = 3;
    private static final int ROW_STEP = ROW_H + ROW_GAP;
    private static final int INVALID_COLOR = 0xFFFF6B6B;
    private static final int BASE_WIN_W = 580;
    private static final int BASE_WIN_H = 344;

    private enum GroupEdit {
        NONE, CREATE, RENAME, CONFIRM_REMOVE
    }

    private record RowWidgets(
            Waypoint waypoint,
            int y,
            EditBox nameBox,
            EditBox xBox,
            EditBox yBox,
            EditBox zBox,
            boolean[] coordInvalid
    ) {
    }

    private final Screen parent;
    private String area;
    private String group = Waypoint.DEFAULT_GROUP;
    private int page = 0;
    private int sidebarScroll = 0;
    private boolean groupDropdownOpen = false;
    private int groupDropdownScroll = 0;

    private GroupEdit groupEdit = GroupEdit.NONE;
    private String editedGroupName = "";
    private Component status;

    private final GanKuraUi.Viewport viewport = new GanKuraUi.Viewport();

    // ジオメトリ (仮想座標 0..BASE_WIN_W, 0..BASE_WIN_H)
    private int winX, winY, winW, winH;
    private int closeBtnX, closeBtnY;
    private int sideX, sideY, sideW, sideH;
    private int sideListY, sideListH, currentAreaBtnY;
    private int mainX, mainY, mainW, mainH;
    private int innerX, innerW;

    private int globalCardY;
    private int renderChipX, distChipX, namesChipX, globalChipY, globalChipW;

    private int groupCardY;
    private int grpAddX, grpRenX, grpDelX, grpToggleX, grpToggleW, grpBtnY;
    private int grpBoxX, grpBoxW;
    private int grpConfirmX, grpConfirmW, grpCancelX, grpCancelW;

    private static final int GRP_MENU_ITEM_H = 18;
    private static final int GRP_MENU_ITEM_GAP = 2;
    private static final int GRP_MENU_ITEM_STEP = GRP_MENU_ITEM_H + GRP_MENU_ITEM_GAP;
    private static final int GRP_MENU_MAX_H = 148;

    private int colHeaderY, listY, listH, rowsPerPage;
    private int footerY;
    private int addPosX, addPosW, addEmptyX, addEmptyW, pagePrevX, pageNextX, footerBtnY;

    // 1行の中の列位置・幅
    private int colNameX, colNameW;
    private int colXX, colYX, colZX, coordW, coordYW;
    private int colSwatchX, colSwatchW;
    private int colStyleX, colStyleW;
    private int colMoveX, colMoveW;
    private int colToggleX;
    private int colDeleteX, colDeleteW;

    private EditBox groupNameBox;
    private final List<RowWidgets> rowWidgets = new ArrayList<>();
    private final GanKuraUi.TooltipTracker tooltip = new GanKuraUi.TooltipTracker();

    public WaypointScreen(Screen parent) {
        this(parent, WaypointManager.currentArea());
    }

    public WaypointScreen(Screen parent, String area) {
        super(Component.literal("Custom Waypoints"));
        this.parent = parent;
        this.area = area;
    }

    private List<Waypoint> allWaypoints() {
        return WaypointManager.getInstance().waypointsForEditing(area);
    }

    private List<Waypoint> shownWaypoints() {
        return allWaypoints().stream().filter(wp -> wp.getGroup().equals(group)).toList();
    }

    private List<String> areaChoices() {
        List<String> areas = new ArrayList<>(WaypointManager.getInstance().areaNames());
        for (String candidate : List.of(WaypointManager.currentArea(), area)) {
            if (!areas.contains(candidate)) areas.add(candidate);
        }
        return areas;
    }

    private int pageCount(int count) {
        return Math.max(1, (count + rowsPerPage - 1) / rowsPerPage);
    }

    private int maxSidebarScroll() {
        int contentH = areaChoices().size() * SIDE_ITEM_STEP - SIDE_ITEM_GAP;
        return Math.max(0, contentH - sideListH);
    }

    private void ensureAreaVisibleInSidebar() {
        int idx = areaChoices().indexOf(area);
        if (idx < 0) return;
        int top = idx * SIDE_ITEM_STEP;
        int bottom = top + SIDE_ITEM_H;
        if (top < sidebarScroll) sidebarScroll = top;
        else if (bottom > sidebarScroll + sideListH) sidebarScroll = bottom - sideListH;
        sidebarScroll = Math.clamp(sidebarScroll, 0, maxSidebarScroll());
    }

    @Override
    protected void init() {
        computeLayout();
        rebuildPageWidgets();
        ensureAreaVisibleInSidebar();
    }

    private void computeLayout() {
        viewport.update(width, height, BASE_WIN_W, BASE_WIN_H, 8);
        winW = BASE_WIN_W;
        winH = BASE_WIN_H;
        winX = 0;
        winY = 0;

        closeBtnX = winX + winW - 24;
        closeBtnY = winY + 6;

        sideW = 134;
        sideX = winX;
        sideY = winY + GanKuraUi.HEADER_H;
        sideH = winH - GanKuraUi.HEADER_H;
        sideListY = sideY + 18;
        currentAreaBtnY = sideY + sideH - 24;
        sideListH = Math.max(20, currentAreaBtnY - sideListY - 6);

        mainX = winX + sideW;
        mainY = winY + GanKuraUi.HEADER_H;
        mainW = winW - sideW;
        mainH = winH - GanKuraUi.HEADER_H;

        innerX = mainX + 10;
        innerW = mainW - 20;

        // Global Render Controls (Render / Distance / Names)
        globalCardY = mainY + 8;
        globalChipY = globalCardY + 5;
        int chipGap = 5;
        globalChipW = (innerW - 12 - chipGap * 2) / 3;
        renderChipX = innerX + 6;
        distChipX = renderChipX + globalChipW + chipGap;
        namesChipX = distChipX + globalChipW + chipGap;

        // Group Bar (左: クリックで直接選べるグループタブ群、右: +/✎/×/Visible)
        groupCardY = globalCardY + GLOBAL_CARD_H + 5;
        grpBtnY = groupCardY + 5;
        grpToggleW = 68;
        grpToggleX = innerX + innerW - 6 - grpToggleW;
        grpDelX = grpToggleX - 5 - 16;
        grpRenX = grpDelX - 3 - 16;
        grpAddX = grpRenX - 3 - 16;
        grpBoxX = innerX + 6;
        grpBoxW = Math.max(60, grpAddX - grpBoxX - 6);

        grpCancelW = 48;
        grpConfirmW = 54;
        grpCancelX = innerX + innerW - 6 - grpCancelW;
        grpConfirmX = grpCancelX - 4 - grpConfirmW;

        // Footer
        footerY = winY + winH - FOOTER_H - 4;
        footerBtnY = footerY + 4;
        addPosW = innerW < 340 ? 86 : 114;
        addEmptyW = innerW < 340 ? 64 : 78;
        addPosX = innerX;
        addEmptyX = addPosX + addPosW + 5;
        pageNextX = innerX + innerW - 18;
        pagePrevX = pageNextX - 52;

        // Waypoint list area
        colHeaderY = groupCardY + GROUP_CARD_H + 6;
        listY = colHeaderY + COL_HEADER_H;
        listH = Math.max(ROW_H, footerY - 6 - listY);
        rowsPerPage = Math.max(1, (listH + ROW_GAP) / ROW_STEP);

        // Columns inside each row (right-aligned fixed controls, remaining width -> Name)
        boolean compact = innerW < 350;
        int g = compact ? 3 : 4;
        coordW = compact ? 28 : 34;
        coordYW = compact ? 24 : 28;
        colSwatchW = compact ? 20 : 26;
        colStyleW = compact ? 32 : 38;
        colMoveW = 16;
        colDeleteW = 16;

        int right = innerX + innerW - 5;
        colDeleteX = right - colDeleteW;
        colToggleX = colDeleteX - g - GanKuraUi.SWITCH_W;
        colMoveX = colToggleX - g - colMoveW;
        colStyleX = colMoveX - g - colStyleW;
        colSwatchX = colStyleX - g - colSwatchW;
        colZX = colSwatchX - g - coordW;
        colYX = colZX - g - coordYW;
        colXX = colYX - g - coordW;
        colNameX = innerX + 8;
        colNameW = Math.max(48, colXX - g - colNameX);
    }

    private void rebuildPageWidgets() {
        clearWidgets();
        rowWidgets.clear();
        groupNameBox = null;

        if (groupEdit == GroupEdit.CREATE || groupEdit == GroupEdit.RENAME) {
            int boxW = Math.max(60, grpConfirmX - grpBoxX - 6);
            groupNameBox = new EditBox(font, grpBoxX + 5, grpBtnY + 4, boxW - 10, 12,
                    Component.literal("Group name"));
            groupNameBox.setBordered(false);
            groupNameBox.setMaxLength(64);
            groupNameBox.setTextColor(GanKuraUi.TEXT_PRIMARY);
            groupNameBox.setHint(Component.literal("Enter group name...")
                    .withStyle(Style.EMPTY.withColor(GanKuraUi.TEXT_MUTED)));
            groupNameBox.setValue(editedGroupName);
            groupNameBox.setResponder(v -> editedGroupName = v);
            addRenderableWidget(groupNameBox);
            setInitialFocus(groupNameBox);
        }

        List<Waypoint> waypoints = shownWaypoints();
        int totalPages = pageCount(waypoints.size());
        page = Math.clamp(page, 0, totalPages - 1);

        int firstIndex = page * rowsPerPage;
        for (int row = 0; row < rowsPerPage && firstIndex + row < waypoints.size(); row++) {
            Waypoint wp = waypoints.get(firstIndex + row);
            int rowY = listY + row * ROW_STEP;
            rowWidgets.add(createRowWidgets(wp, rowY));
        }
    }

    private RowWidgets createRowWidgets(Waypoint waypoint, int rowY) {
        int inputTextY = rowY + 8;
        boolean[] invalid = new boolean[3];

        EditBox nameBox = new EditBox(font, colNameX + 4, inputTextY, colNameW - 8, 12, Component.literal("Name"));
        nameBox.setBordered(false);
        nameBox.setMaxLength(64);
        nameBox.setTextColor(GanKuraUi.TEXT_PRIMARY);
        nameBox.setValue(waypoint.getName());
        nameBox.setResponder(waypoint::setName);
        addRenderableWidget(nameBox);

        EditBox xBox = createCoordBox(colXX, inputTextY, coordW, waypoint, Axis.X, invalid, 0);
        EditBox yBox = createCoordBox(colYX, inputTextY, coordYW, waypoint, Axis.Y, invalid, 1);
        EditBox zBox = createCoordBox(colZX, inputTextY, coordW, waypoint, Axis.Z, invalid, 2);

        return new RowWidgets(waypoint, rowY, nameBox, xBox, yBox, zBox, invalid);
    }

    private EditBox createCoordBox(int boxX, int textY, int boxW, Waypoint waypoint, Axis axis,
                                   boolean[] invalidFlags, int idx) {
        EditBox box = new EditBox(font, boxX + 3, textY, boxW - 6, 12, Component.literal(axis.name()));
        box.setBordered(false);
        box.setMaxLength(8);
        box.setTextColor(GanKuraUi.TEXT_PRIMARY);
        box.setValue(Integer.toString(axis.get(waypoint)));
        box.setResponder(text -> {
            int value;
            try {
                value = Integer.parseInt(text.trim());
            } catch (NumberFormatException e) {
                invalidFlags[idx] = true;
                box.setTextColor(INVALID_COLOR);
                return;
            }
            if (isTaken(waypoint, axis, value)) {
                invalidFlags[idx] = true;
                box.setTextColor(INVALID_COLOR);
                status = Component.literal("That block already has a waypoint.");
                return;
            }
            invalidFlags[idx] = false;
            axis.set(waypoint, value);
            box.setTextColor(GanKuraUi.TEXT_PRIMARY);
            status = null;
        });
        addRenderableWidget(box);
        return box;
    }

    private boolean isTaken(Waypoint waypoint, Axis axis, int value) {
        int x = axis == Axis.X ? value : waypoint.getX();
        int y = axis == Axis.Y ? value : waypoint.getY();
        int z = axis == Axis.Z ? value : waypoint.getZ();
        Waypoint existing = WaypointManager.getInstance().findAt(area, x, y, z);
        return existing != null && existing != waypoint;
    }

    private enum Axis {
        X, Y, Z;

        int get(Waypoint wp) {
            return switch (this) {
                case X -> wp.getX();
                case Y -> wp.getY();
                case Z -> wp.getZ();
            };
        }

        void set(Waypoint wp, int value) {
            switch (this) {
                case X -> wp.setX(value);
                case Y -> wp.setY(value);
                case Z -> wp.setZ(value);
            }
        }
    }

    // -------------------------------------------------- 描画

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // フルスクリーン背景は extractRenderState 冒頭で Viewport の外側に描画する
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        GanKuraUi.drawBackdrop(graphics, width, height);
        tooltip.beginFrame();

        int vx = viewport.toVirtualXi(mouseX);
        int vy = viewport.toVirtualYi(mouseY);

        viewport.push(graphics);

        // 1. ウィンドウ本体
        GanKuraUi.drawWindowShell(graphics, winX, winY, winW, winH, sideW);

        // 2. ヘッダー
        int titleRight = GanKuraUi.drawHeaderTitle(graphics, font, winX, winY, "Custom Waypoints");
        int totalWaypoints = countTotalWaypoints();
        String totalBadge = totalWaypoints + (totalWaypoints == 1 ? " point" : " points");
        if (titleRight + 8 + font.width(totalBadge) + 8 < closeBtnX - 6) {
            GanKuraUi.drawBadge(graphics, font, titleRight + 8, winY + 9, totalBadge, totalWaypoints > 0);
        }
        GanKuraUi.drawCloseButton(graphics, closeBtnX, closeBtnY, vx, vy);

        // 3. 左サイドバー・右ペイン各カード
        drawSidebar(graphics, vx, vy);
        drawGlobalCard(graphics, vx, vy);
        drawGroupCard(graphics, vx, vy);
        drawColumnHeaders(graphics);
        drawWaypointRows(graphics, vx, vy);
        drawFooter(graphics, vx, vy);

        // 4. EditBox ウィジェット本体を枠の上に描画
        super.extractRenderState(graphics, vx, vy, partialTick);

        // 5. グループドロップダウン (EditBox より最前面に出す)
        if (groupDropdownOpen && groupEdit == GroupEdit.NONE) {
            drawGroupDropdownMenu(graphics, vx, vy);
        }

        // 6. ステータス警告 (重複座標など)
        if (status != null) {
            drawStatusBanner(graphics);
        }

        // 7. 遅延ツールチップ
        tooltip.render(graphics, font, vx, vy, winW);

        viewport.pop(graphics);
    }

    private void drawSidebar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, Component.literal("AREAS").withStyle(ChatFormatting.BOLD),
                sideX + 9, sideY + 6, GanKuraUi.TEXT_MUTED, false);

        List<String> areas = areaChoices();
        int itemX = sideX + 6;
        int itemW = sideW - 14;

        graphics.enableScissor(sideX + 1, sideListY, sideX + sideW - 1, sideListY + sideListH);
        for (int i = 0; i < areas.size(); i++) {
            String candidate = areas.get(i);
            int itemY = sideListY + i * SIDE_ITEM_STEP - sidebarScroll;
            if (itemY + SIDE_ITEM_H < sideListY || itemY > sideListY + sideListH) continue;

            boolean selected = candidate.equals(area);
            boolean hovered = GanKuraUi.inside(mouseX, mouseY, itemX, itemY, itemW, SIDE_ITEM_H)
                    && mouseY >= sideListY && mouseY < sideListY + sideListH;
            if (hovered) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
            }

            if (selected) {
                GanKuraUi.fillRounded(graphics, itemX, itemY, itemW, SIDE_ITEM_H, GanKuraUi.CARD_ACTIVE);
                graphics.fill(itemX, itemY + 3, itemX + 2, itemY + SIDE_ITEM_H - 3, GanKuraUi.BRAND_ICE);
            } else if (hovered) {
                GanKuraUi.fillRounded(graphics, itemX, itemY, itemW, SIDE_ITEM_H, GanKuraUi.CARD_HOVER);
            }

            int count = WaypointManager.getInstance().waypoints(candidate).size();
            String countStr = Integer.toString(count);
            int countW = font.width(countStr);
            String label = GanKuraUi.elide(font, candidate, itemW - countW - 16);

            graphics.text(font, Component.literal(label), itemX + 6, itemY + 5,
                    selected ? GanKuraUi.TEXT_PRIMARY : (hovered ? 0xFFE2E8F0 : GanKuraUi.TEXT_SECONDARY), false);
            graphics.text(font, Component.literal(countStr), itemX + itemW - countW - 4, itemY + 5,
                    count > 0 ? GanKuraUi.BRAND_ICE : GanKuraUi.TEXT_MUTED, false);
        }
        graphics.disableScissor();

        int maxSide = maxSidebarScroll();
        if (maxSide > 0) {
            int trackX = sideX + sideW - 5;
            int barH = Math.max(14, sideListH * sideListH / (sideListH + maxSide));
            int barY = sideListY + (sideListH - barH) * sidebarScroll / maxSide;
            graphics.fill(trackX, sideListY, trackX + 2, sideListY + sideListH, 0xFF131A29);
            graphics.fill(trackX, barY, trackX + 2, barY + barH, GanKuraUi.BRAND_STEEL);
        }

        // Current Area ボタン
        int btnX = sideX + 6;
        int btnW = sideW - 12;
        boolean curHover = GanKuraUi.inside(mouseX, mouseY, btnX, currentAreaBtnY, btnW, 18);
        if (curHover) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            tooltip.offer("Switch to the area you are currently in.");
        }
        GanKuraUi.fillRounded(graphics, btnX, currentAreaBtnY, btnW, 18, curHover ? 0xFF1D2C44 : 0xFF141E30);
        GanKuraUi.outlineRounded(graphics, btnX, currentAreaBtnY, btnW, 18,
                curHover ? GanKuraUi.BRAND_ICE : GanKuraUi.BRAND_STEEL);
        graphics.centeredText(font, Component.literal("Current Area"), btnX + btnW / 2, currentAreaBtnY + 5,
                curHover ? GanKuraUi.BRAND_ICE : GanKuraUi.TEXT_PRIMARY);
    }

    private void drawGlobalCard(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        WaypointData data = WaypointManager.getInstance().data();
        GanKuraUi.fillRounded(graphics, innerX, globalCardY, innerW, GLOBAL_CARD_H, GanKuraUi.CARD_BG);
        GanKuraUi.outlineRounded(graphics, innerX, globalCardY, innerW, GLOBAL_CARD_H, GanKuraUi.BORDER_SUBTLE);

        if (GanKuraUi.drawToggleChip(graphics, font, renderChipX, globalChipY, globalChipW, 16,
                "Render", data.enabled, GanKuraUi.ACCENT_GREEN, mouseX, mouseY)) {
            tooltip.offer("Master switch for rendering custom waypoints.");
        }
        if (GanKuraUi.drawToggleChip(graphics, font, distChipX, globalChipY, globalChipW, 16,
                "Distance", data.showDistance, GanKuraUi.ACCENT_CYAN, mouseX, mouseY)) {
            tooltip.offer("Show distance in blocks on waypoint labels.");
        }
        if (GanKuraUi.drawToggleChip(graphics, font, namesChipX, globalChipY, globalChipW, 16,
                "Names", data.showNames, GanKuraUi.ACCENT_VIOLET, mouseX, mouseY)) {
            tooltip.offer("Show waypoint names in the world.");
        }
    }

    private void drawGroupCard(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (groupEdit == GroupEdit.CONFIRM_REMOVE) {
            GanKuraUi.fillRounded(graphics, innerX, groupCardY, innerW, GROUP_CARD_H, 0xFF28151C);
            GanKuraUi.outlineRounded(graphics, innerX, groupCardY, innerW, GROUP_CARD_H, GanKuraUi.ACCENT_RED);

            int count = WaypointManager.getInstance().waypointsOfGroup(area, group).size();
            String msg = "Remove \"" + group + "\"? (" + count + " -> Default)";
            int maxW = grpConfirmX - (innerX + 8) - 6;
            graphics.text(font, Component.literal(GanKuraUi.elide(font, msg, maxW)),
                    innerX + 8, groupCardY + 9, 0xFFFCA5A5, false);

            GanKuraUi.drawActionPill(graphics, font, grpConfirmX, grpBtnY, grpConfirmW, 16,
                    "Remove", GanKuraUi.ACCENT_RED, true, true, mouseX, mouseY);
            GanKuraUi.drawActionPill(graphics, font, grpCancelX, grpBtnY, grpCancelW, 16,
                    "Cancel", GanKuraUi.TEXT_SECONDARY, false, true, mouseX, mouseY);
            return;
        }

        GanKuraUi.fillRounded(graphics, innerX, groupCardY, innerW, GROUP_CARD_H, GanKuraUi.CARD_BG);
        GanKuraUi.outlineRounded(graphics, innerX, groupCardY, innerW, GROUP_CARD_H, GanKuraUi.BORDER_SUBTLE);

        if (groupEdit == GroupEdit.CREATE || groupEdit == GroupEdit.RENAME) {
            int boxW = Math.max(60, grpConfirmX - grpBoxX - 6);
            boolean focused = getFocused() == groupNameBox;
            GanKuraUi.fillRounded(graphics, grpBoxX, grpBtnY, boxW, 16, GanKuraUi.INPUT_BG);
            GanKuraUi.outlineRounded(graphics, grpBoxX, grpBtnY, boxW, 16,
                    focused ? GanKuraUi.BRAND_ICE : GanKuraUi.BRAND_STEEL);

            GanKuraUi.drawActionPill(graphics, font, grpConfirmX, grpBtnY, grpConfirmW, 16,
                    groupEdit == GroupEdit.RENAME ? "Rename" : "Create",
                    GanKuraUi.BRAND_ICE, true, true, mouseX, mouseY);
            GanKuraUi.drawActionPill(graphics, font, grpCancelX, grpBtnY, grpCancelW, 16,
                    "Cancel", GanKuraUi.TEXT_SECONDARY, false, true, mouseX, mouseY);
            return;
        }

        WaypointManager manager = WaypointManager.getInstance();
        boolean isCustom = !group.equals(Waypoint.DEFAULT_GROUP);
        boolean grpOn = manager.isGroupEnabled(area, group);
        String groupLabel = isCustom ? group : "Default";
        int wpCount = manager.waypointsOfGroup(area, group).size();

        // 現在のグループのみを表示するドロップダウンボタン (クリックで一覧を展開)
        boolean btnHover = GanKuraUi.inside(mouseX, mouseY, grpBoxX, grpBtnY, grpBoxW, 16);
        if (btnHover) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            tooltip.offer("Click to choose a group");
        }
        int btnBg = groupDropdownOpen ? GanKuraUi.CARD_ACTIVE
                : (btnHover ? GanKuraUi.CARD_HOVER : GanKuraUi.INPUT_BG);
        int btnBorder = groupDropdownOpen ? GanKuraUi.BRAND_ICE
                : (btnHover ? GanKuraUi.BRAND_STEEL : GanKuraUi.BORDER_SUBTLE);
        GanKuraUi.fillRounded(graphics, grpBoxX, grpBtnY, grpBoxW, 16, btnBg);
        GanKuraUi.outlineRounded(graphics, grpBoxX, grpBtnY, grpBoxW, 16, btnBorder);

        int dotCol = grpOn ? GanKuraUi.ACCENT_GREEN : GanKuraUi.TEXT_MUTED;
        graphics.fill(grpBoxX + 6, grpBtnY + 6, grpBoxX + 9, grpBtnY + 9, dotCol);

        String caret = groupDropdownOpen ? "▲" : "▼";
        int caretW = font.width(caret);
        String countText = "(" + wpCount + ")";
        int countW = font.width(countText);
        int nameX = grpBoxX + 13;
        int maxNameW = grpBoxW - 13 - countW - caretW - 14;
        String fittedName = GanKuraUi.elide(font, groupLabel, maxNameW);

        graphics.text(font, Component.literal(fittedName), nameX, grpBtnY + 4, GanKuraUi.TEXT_PRIMARY, false);
        graphics.text(font, Component.literal(countText),
                grpBoxX + grpBoxW - caretW - countW - 10, grpBtnY + 4,
                wpCount > 0 ? GanKuraUi.BRAND_ICE : GanKuraUi.TEXT_MUTED, false);
        graphics.text(font, Component.literal(caret),
                grpBoxX + grpBoxW - caretW - 5, grpBtnY + 4,
                groupDropdownOpen ? GanKuraUi.BRAND_ICE : GanKuraUi.TEXT_SECONDARY, false);

        if (GanKuraUi.drawActionPill(graphics, font, grpAddX, grpBtnY, 16, 16,
                "+", GanKuraUi.ACCENT_GREEN, false, true, mouseX, mouseY)) {
            tooltip.offer("Create a new group");
        }
        if (GanKuraUi.drawActionPill(graphics, font, grpRenX, grpBtnY, 16, 16,
                "✎", GanKuraUi.ACCENT_AMBER, false, isCustom, mouseX, mouseY)) {
            tooltip.offer("Rename this group");
        }
        if (GanKuraUi.drawActionPill(graphics, font, grpDelX, grpBtnY, 16, 16,
                "×", GanKuraUi.ACCENT_RED, false, isCustom, mouseX, mouseY)) {
            tooltip.offer("Remove this group (waypoints move to Default)");
        }

        if (GanKuraUi.drawToggleChip(graphics, font, grpToggleX, grpBtnY, grpToggleW, 16,
                grpOn ? "Visible" : "Hidden", grpOn, GanKuraUi.ACCENT_GREEN, mouseX, mouseY)) {
            tooltip.offer("Show or hide all waypoints in this group.");
        }
    }

    private int groupDropdownMenuX() {
        return grpBoxX;
    }

    private int groupDropdownMenuY() {
        return grpBtnY + 18;
    }

    private int groupDropdownMenuW() {
        return Math.max(grpBoxW, 150);
    }

    private int groupDropdownMenuH(int groupCount) {
        int contentH = Math.max(GRP_MENU_ITEM_H, groupCount * GRP_MENU_ITEM_STEP - GRP_MENU_ITEM_GAP);
        int availH = Math.max(GRP_MENU_ITEM_H + 8, (winY + winH - 10) - groupDropdownMenuY() - 8);
        return Math.min(contentH, Math.min(GRP_MENU_MAX_H, availH)) + 8;
    }

    private int maxGroupDropdownScroll(int groupCount, int innerH) {
        int contentH = groupCount * GRP_MENU_ITEM_STEP - GRP_MENU_ITEM_GAP;
        return Math.max(0, contentH - innerH);
    }

    private void drawGroupDropdownMenu(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        WaypointManager manager = WaypointManager.getInstance();
        List<String> groups = manager.groups(area);
        int mx = groupDropdownMenuX();
        int my = groupDropdownMenuY();
        int mw = groupDropdownMenuW();
        int mh = groupDropdownMenuH(groups.size());
        int innerY = my + 4;
        int innerH = mh - 8;
        int maxScroll = maxGroupDropdownScroll(groups.size(), innerH);
        groupDropdownScroll = Math.clamp(groupDropdownScroll, 0, maxScroll);

        GanKuraUi.fillRounded(graphics, mx + 2, my + 3, mw, mh, GanKuraUi.SHADOW_COLOR);
        GanKuraUi.fillRounded(graphics, mx, my, mw, mh, 0xFA0E1320);
        GanKuraUi.outlineRounded(graphics, mx, my, mw, mh, GanKuraUi.BRAND_ICE);

        int itemX = mx + 4;
        int itemW = mw - (maxScroll > 0 ? 12 : 8);

        graphics.enableScissor(mx + 1, innerY, mx + mw - 1, innerY + innerH);
        for (int i = 0; i < groups.size(); i++) {
            String g = groups.get(i);
            int y = innerY + i * GRP_MENU_ITEM_STEP - groupDropdownScroll;
            if (y + GRP_MENU_ITEM_H < innerY || y > innerY + innerH) continue;

            boolean selected = g.equals(group);
            boolean visible = manager.isGroupEnabled(area, g);
            boolean hovered = mouseY >= innerY && mouseY < innerY + innerH
                    && GanKuraUi.inside(mouseX, mouseY, itemX, y, itemW, GRP_MENU_ITEM_H);
            if (hovered) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
                tooltip.offer("Left-click: select · Right-click: toggle visibility");
            }

            if (selected) {
                GanKuraUi.fillRounded(graphics, itemX, y, itemW, GRP_MENU_ITEM_H, GanKuraUi.CARD_ACTIVE);
                graphics.fill(itemX, y + 3, itemX + 2, y + GRP_MENU_ITEM_H - 3, GanKuraUi.BRAND_ICE);
            } else if (hovered) {
                GanKuraUi.fillRounded(graphics, itemX, y, itemW, GRP_MENU_ITEM_H, GanKuraUi.CARD_HOVER);
            }

            int dotCol = !visible ? GanKuraUi.TEXT_MUTED
                    : (selected ? GanKuraUi.BRAND_ICE : GanKuraUi.ACCENT_GREEN);
            graphics.fill(itemX + 6, y + 7, itemX + 9, y + 10, dotCol);

            int count = manager.waypointsOfGroup(area, g).size();
            String countStr = Integer.toString(count);
            int countW = font.width(countStr);
            String label = g.equals(Waypoint.DEFAULT_GROUP) ? "Default" : g;
            String fitted = GanKuraUi.elide(font, label, itemW - 14 - countW - 10);

            int textCol = selected ? GanKuraUi.TEXT_PRIMARY
                    : (visible ? (hovered ? 0xFFE2E8F0 : GanKuraUi.TEXT_SECONDARY) : GanKuraUi.TEXT_MUTED);
            graphics.text(font, Component.literal(fitted), itemX + 13, y + 5, textCol, false);
            graphics.text(font, Component.literal(countStr), itemX + itemW - countW - 5, y + 5,
                    selected ? GanKuraUi.BRAND_ICE : GanKuraUi.TEXT_MUTED, false);
        }
        graphics.disableScissor();

        if (maxScroll > 0) {
            int trackX = mx + mw - 5;
            int barH = Math.max(14, innerH * innerH / (innerH + maxScroll));
            int barY = innerY + (innerH - barH) * groupDropdownScroll / maxScroll;
            graphics.fill(trackX, innerY, trackX + 2, innerY + innerH, 0xFF131A29);
            graphics.fill(trackX, barY, trackX + 2, barY + barH, GanKuraUi.BRAND_STEEL);
        }
    }

    private void drawColumnHeaders(GuiGraphicsExtractor graphics) {
        int y = colHeaderY + 2;
        graphics.text(font, Component.literal("NAME"), colNameX + 2, y, GanKuraUi.TEXT_MUTED, false);
        graphics.centeredText(font, Component.literal("X"), colXX + coordW / 2, y, GanKuraUi.TEXT_MUTED);
        graphics.centeredText(font, Component.literal("Y"), colYX + coordYW / 2, y, GanKuraUi.TEXT_MUTED);
        graphics.centeredText(font, Component.literal("Z"), colZX + coordW / 2, y, GanKuraUi.TEXT_MUTED);
        graphics.centeredText(font, Component.literal("CLR"), colSwatchX + colSwatchW / 2, y, GanKuraUi.TEXT_MUTED);
        graphics.centeredText(font, Component.literal("STYLE"), colStyleX + colStyleW / 2, y, GanKuraUi.TEXT_MUTED);
        graphics.centeredText(font, Component.literal("ON"), colToggleX + GanKuraUi.SWITCH_W / 2, y, GanKuraUi.TEXT_MUTED);
    }

    private void drawWaypointRows(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (rowWidgets.isEmpty()) {
            int emptyH = Math.min(54, listH);
            GanKuraUi.fillRounded(graphics, innerX, listY, innerW, emptyH, GanKuraUi.CARD_BG);
            GanKuraUi.outlineRounded(graphics, innerX, listY, innerW, emptyH, GanKuraUi.BORDER_SUBTLE);
            graphics.centeredText(font, Component.literal("No waypoints in this group yet."),
                    innerX + innerW / 2, listY + emptyH / 2 - 9, GanKuraUi.TEXT_SECONDARY);
            graphics.centeredText(font, Component.literal("Use \"+ At My Position\" or \"+ Empty\" below."),
                    innerX + innerW / 2, listY + emptyH / 2 + 3, GanKuraUi.TEXT_MUTED);
            return;
        }

        for (RowWidgets rw : rowWidgets) {
            Waypoint wp = rw.waypoint();
            int rowY = rw.y();
            boolean rowHover = GanKuraUi.inside(mouseX, mouseY, innerX, rowY, innerW, ROW_H);

            GanKuraUi.fillRounded(graphics, innerX, rowY, innerW, ROW_H,
                    rowHover ? GanKuraUi.CARD_HOVER : GanKuraUi.CARD_BG);
            GanKuraUi.outlineRounded(graphics, innerX, rowY, innerW, ROW_H,
                    rowHover ? GanKuraUi.BRAND_STEEL : GanKuraUi.BORDER_SUBTLE);

            // 左端のウェイポイント固有色バー
            int wpColor = 0xFF000000 | (wp.getColor() & 0xFFFFFF);
            graphics.fill(innerX + 1, rowY + 3, innerX + 4, rowY + ROW_H - 3, wpColor);

            // 入力フィールドのダークグラス枠 (Name / X / Y / Z)
            int fieldY = rowY + 4;
            drawInputFrame(graphics, colNameX, fieldY, colNameW, 16, getFocused() == rw.nameBox(), false);
            drawInputFrame(graphics, colXX, fieldY, coordW, 16, getFocused() == rw.xBox(), rw.coordInvalid()[0]);
            drawInputFrame(graphics, colYX, fieldY, coordYW, 16, getFocused() == rw.yBox(), rw.coordInvalid()[1]);
            drawInputFrame(graphics, colZX, fieldY, coordW, 16, getFocused() == rw.zBox(), rw.coordInvalid()[2]);

            // カラースウォッチ (白/黒の二分割下地 + 半透明塗りつぶし + 実色枠)
            boolean swatchHover = GanKuraUi.inside(mouseX, mouseY, colSwatchX, fieldY, colSwatchW, 16);
            if (swatchHover) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
                tooltip.offer("Change waypoint color and fill opacity.");
            }
            int half = colSwatchW / 2;
            graphics.fill(colSwatchX + 1, fieldY + 1, colSwatchX + half, fieldY + 15, 0xFFD8DEE9);
            graphics.fill(colSwatchX + half, fieldY + 1, colSwatchX + colSwatchW - 1, fieldY + 15, 0xFF1F2430);
            int fillColor = (Math.clamp(wp.getFillAlpha(), 0, 255) << 24) | (wp.getColor() & 0xFFFFFF);
            graphics.fill(colSwatchX + 1, fieldY + 1, colSwatchX + colSwatchW - 1, fieldY + 15, fillColor);
            GanKuraUi.outlineRounded(graphics, colSwatchX, fieldY, colSwatchW, 16,
                    swatchHover ? 0xFFFFFFFF : wpColor);

            // スタイル切替ピル (Both / Line / Fill)
            String styleText = compactStyleLabel(wp.getStyle());
            if (GanKuraUi.drawActionPill(graphics, font, colStyleX, fieldY, colStyleW, 16,
                    styleText, GanKuraUi.BRAND_ICE, false, true, mouseX, mouseY)) {
                tooltip.offer("Style: " + wp.getStyle().displayName() + " (click to cycle)");
            }

            // グループ移動ボタン
            if (GanKuraUi.drawActionPill(graphics, font, colMoveX, fieldY, colMoveW, 16,
                    "⇄", GanKuraUi.ACCENT_VIOLET, false, true, mouseX, mouseY)) {
                tooltip.offer("Move waypoint to another group.");
            }

            // 有効トグルスイッチ
            int swY = rowY + (ROW_H - GanKuraUi.SWITCH_H) / 2;
            boolean swHover = GanKuraUi.inside(mouseX, mouseY, colToggleX, swY, GanKuraUi.SWITCH_W, GanKuraUi.SWITCH_H);
            if (GanKuraUi.drawSwitch(graphics, colToggleX, swY, wp.isEnabled(), GanKuraUi.ACCENT_GREEN, swHover)) {
                tooltip.offer(wp.isEnabled() ? "Disable this waypoint." : "Enable this waypoint.");
            }

            // 削除ボタン
            boolean delHover = GanKuraUi.inside(mouseX, mouseY, colDeleteX, fieldY, colDeleteW, 16);
            if (delHover) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
                tooltip.offer("Delete this waypoint.");
            }
            GanKuraUi.fillRounded(graphics, colDeleteX, fieldY, colDeleteW, 16,
                    delHover ? 0xFF5C1D24 : 0xFF151C2C);
            GanKuraUi.outlineRounded(graphics, colDeleteX, fieldY, colDeleteW, 16,
                    delHover ? GanKuraUi.ACCENT_RED : GanKuraUi.BORDER_SUBTLE);
            GanKuraUi.drawCloseIcon(graphics, colDeleteX + 5, fieldY + 5,
                    delHover ? 0xFFFCA5A5 : GanKuraUi.TEXT_MUTED);
        }
    }

    private void drawInputFrame(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                                boolean focused, boolean invalid) {
        GanKuraUi.fillRounded(graphics, x, y, w, h, GanKuraUi.INPUT_BG);
        int border = invalid ? GanKuraUi.ACCENT_RED
                : (focused ? GanKuraUi.BRAND_ICE : GanKuraUi.BORDER_SUBTLE);
        GanKuraUi.outlineRounded(graphics, x, y, w, h, border);
    }

    private void drawFooter(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.fill(innerX, footerY, innerX + innerW, footerY + 1, GanKuraUi.BORDER_SUBTLE);

        if (GanKuraUi.drawActionPill(graphics, font, addPosX, footerBtnY, addPosW, 18,
                "+ At My Position", GanKuraUi.BRAND_ICE, true, true, mouseX, mouseY)) {
            tooltip.offer("Add a waypoint at your current block coordinates.");
        }
        if (GanKuraUi.drawActionPill(graphics, font, addEmptyX, footerBtnY, addEmptyW, 18,
                "+ Empty", GanKuraUi.TEXT_SECONDARY, false, true, mouseX, mouseY)) {
            tooltip.offer("Add a waypoint at (0, 0, 0).");
        }

        int totalPages = pageCount(shownWaypoints().size());
        if (totalPages > 1) {
            GanKuraUi.drawActionPill(graphics, font, pagePrevX, footerBtnY, 18, 18,
                    "<", GanKuraUi.BRAND_ICE, false, true, mouseX, mouseY);
            graphics.centeredText(font, Component.literal((page + 1) + "/" + totalPages),
                    (pagePrevX + 18 + pageNextX) / 2, footerBtnY + 5, GanKuraUi.TEXT_PRIMARY);
            GanKuraUi.drawActionPill(graphics, font, pageNextX, footerBtnY, 18, 18,
                    ">", GanKuraUi.BRAND_ICE, false, true, mouseX, mouseY);
        }
    }

    private void drawStatusBanner(GuiGraphicsExtractor graphics) {
        String text = status.getString();
        int bw = font.width(text) + 14;
        int bx = innerX + (innerW - bw) / 2;
        int by = footerY - 19;
        GanKuraUi.fillRounded(graphics, bx, by, bw, 16, 0xF03B151D);
        GanKuraUi.outlineRounded(graphics, bx, by, bw, 16, GanKuraUi.ACCENT_RED);
        graphics.centeredText(font, status, bx + bw / 2, by + 4, 0xFFFCA5A5);
    }

    private static String compactStyleLabel(HighlightStyle style) {
        return switch (style) {
            case BOTH -> "Both";
            case OUTLINE -> "Line";
            case FILL -> "Fill";
        };
    }

    private int countTotalWaypoints() {
        int total = 0;
        WaypointManager manager = WaypointManager.getInstance();
        for (String a : manager.areaNames()) {
            total += manager.waypoints(a).size();
        }
        return total;
    }

    // -------------------------------------------------- 操作

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        MouseButtonEvent vEvent = viewport.toVirtual(event);
        double mouseX = vEvent.x();
        double mouseY = vEvent.y();

        // グループドロップダウンが開いているときは最優先でクリックを処理する
        if (groupDropdownOpen && groupEdit == GroupEdit.NONE) {
            WaypointManager manager = WaypointManager.getInstance();
            List<String> groups = manager.groups(area);
            int mx = groupDropdownMenuX();
            int my = groupDropdownMenuY();
            int mw = groupDropdownMenuW();
            int mh = groupDropdownMenuH(groups.size());

            if (GanKuraUi.inside(mouseX, mouseY, mx, my, mw, mh)) {
                int innerY = my + 4;
                int innerH = mh - 8;
                if (mouseY >= innerY && mouseY < innerY + innerH) {
                    int idx = (int) (mouseY - innerY + groupDropdownScroll) / GRP_MENU_ITEM_STEP;
                    if (idx >= 0 && idx < groups.size()) {
                        int top = innerY + idx * GRP_MENU_ITEM_STEP - groupDropdownScroll;
                        if (mouseY <= top + GRP_MENU_ITEM_H) {
                            String clicked = groups.get(idx);
                            if (vEvent.input() == InputConstants.MOUSE_BUTTON_RIGHT) {
                                manager.setGroupEnabled(area, clicked, !manager.isGroupEnabled(area, clicked));
                                GanKuraUi.playClick(minecraft);
                                return true;
                            }
                            if (vEvent.input() == InputConstants.MOUSE_BUTTON_LEFT) {
                                GanKuraUi.playClick(minecraft);
                                groupDropdownOpen = false;
                                if (!clicked.equals(group)) {
                                    selectGroup(clicked);
                                }
                                return true;
                            }
                        }
                    }
                }
                return true;
            }

            // ドロップダウンボタン自体の再クリックまたは外側クリックで閉じる
            groupDropdownOpen = false;
            if (vEvent.input() == InputConstants.MOUSE_BUTTON_LEFT
                    && GanKuraUi.inside(mouseX, mouseY, grpBoxX, grpBtnY, grpBoxW, 16)) {
                GanKuraUi.playClick(minecraft);
                return true;
            }
        }

        if (vEvent.input() != InputConstants.MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(vEvent, doubleClick);
        }

        // 閉じるボタン
        if (GanKuraUi.inside(mouseX, mouseY, closeBtnX, closeBtnY, 18, 18)) {
            GanKuraUi.playClick(minecraft);
            onClose();
            return true;
        }

        // グループ名入力欄のクリック
        if ((groupEdit == GroupEdit.CREATE || groupEdit == GroupEdit.RENAME) && groupNameBox != null) {
            int boxW = Math.max(60, grpConfirmX - grpBoxX - 6);
            if (GanKuraUi.inside(mouseX, mouseY, grpBoxX, grpBtnY, boxW, 16)) {
                setFocused(groupNameBox);
                groupNameBox.mouseClicked(vEvent, doubleClick);
                return true;
            }
        }

        // 各行の EditBox 枠内クリック
        for (RowWidgets rw : rowWidgets) {
            int fieldY = rw.y() + 4;
            if (GanKuraUi.inside(mouseX, mouseY, colNameX, fieldY, colNameW, 16)) {
                setFocused(rw.nameBox());
                rw.nameBox().mouseClicked(vEvent, doubleClick);
                return true;
            }
            if (GanKuraUi.inside(mouseX, mouseY, colXX, fieldY, coordW, 16)) {
                setFocused(rw.xBox());
                rw.xBox().mouseClicked(vEvent, doubleClick);
                return true;
            }
            if (GanKuraUi.inside(mouseX, mouseY, colYX, fieldY, coordYW, 16)) {
                setFocused(rw.yBox());
                rw.yBox().mouseClicked(vEvent, doubleClick);
                return true;
            }
            if (GanKuraUi.inside(mouseX, mouseY, colZX, fieldY, coordW, 16)) {
                setFocused(rw.zBox());
                rw.zBox().mouseClicked(vEvent, doubleClick);
                return true;
            }
        }

        setFocused(null);

        // サイドバー: Current Area
        if (GanKuraUi.inside(mouseX, mouseY, sideX + 6, currentAreaBtnY, sideW - 12, 18)) {
            GanKuraUi.playClick(minecraft);
            selectArea(WaypointManager.currentArea());
            return true;
        }

        // サイドバー: エリア一覧
        if (GanKuraUi.inside(mouseX, mouseY, sideX + 6, sideListY, sideW - 14, sideListH)) {
            int index = (int) (mouseY - sideListY + sidebarScroll) / SIDE_ITEM_STEP;
            List<String> areas = areaChoices();
            if (index >= 0 && index < areas.size()) {
                int itemTop = sideListY + index * SIDE_ITEM_STEP - sidebarScroll;
                if (mouseY <= itemTop + SIDE_ITEM_H) {
                    GanKuraUi.playClick(minecraft);
                    selectArea(areas.get(index));
                    return true;
                }
            }
        }

        // Global Render Controls
        WaypointData data = WaypointManager.getInstance().data();
        if (GanKuraUi.inside(mouseX, mouseY, renderChipX, globalChipY, globalChipW, 16)) {
            data.enabled = !data.enabled;
            GanKuraUi.playClick(minecraft);
            return true;
        }
        if (GanKuraUi.inside(mouseX, mouseY, distChipX, globalChipY, globalChipW, 16)) {
            data.showDistance = !data.showDistance;
            GanKuraUi.playClick(minecraft);
            return true;
        }
        if (GanKuraUi.inside(mouseX, mouseY, namesChipX, globalChipY, globalChipW, 16)) {
            data.showNames = !data.showNames;
            GanKuraUi.playClick(minecraft);
            return true;
        }

        // Group Card
        if (handleGroupCardClick(mouseX, mouseY)) return true;

        // Footer
        if (GanKuraUi.inside(mouseX, mouseY, addPosX, footerBtnY, addPosW, 18)) {
            GanKuraUi.playClick(minecraft);
            addAtPlayer();
            return true;
        }
        if (GanKuraUi.inside(mouseX, mouseY, addEmptyX, footerBtnY, addEmptyW, 18)) {
            GanKuraUi.playClick(minecraft);
            Waypoint created = new Waypoint(defaultName(), 0, 0, 0, Waypoint.DEFAULT_COLOR, group);
            if (addWaypoint(created)) {
                focusNameOf(created);
            }
            return true;
        }

        int totalPages = pageCount(shownWaypoints().size());
        if (totalPages > 1) {
            if (GanKuraUi.inside(mouseX, mouseY, pagePrevX, footerBtnY, 18, 18)) {
                GanKuraUi.playClick(minecraft);
                page = (page - 1 + totalPages) % totalPages;
                rebuildPageWidgets();
                return true;
            }
            if (GanKuraUi.inside(mouseX, mouseY, pageNextX, footerBtnY, 18, 18)) {
                GanKuraUi.playClick(minecraft);
                page = (page + 1) % totalPages;
                rebuildPageWidgets();
                return true;
            }
        }

        // 各行のボタン操作
        for (RowWidgets rw : rowWidgets) {
            Waypoint wp = rw.waypoint();
            int fieldY = rw.y() + 4;
            int swY = rw.y() + (ROW_H - GanKuraUi.SWITCH_H) / 2;

            if (GanKuraUi.inside(mouseX, mouseY, colSwatchX, fieldY, colSwatchW, 16)) {
                GanKuraUi.playClick(minecraft);
                openColorPicker(wp);
                return true;
            }
            if (GanKuraUi.inside(mouseX, mouseY, colStyleX, fieldY, colStyleW, 16)) {
                GanKuraUi.playClick(minecraft);
                wp.setStyle(wp.getStyle().next());
                return true;
            }
            if (GanKuraUi.inside(mouseX, mouseY, colMoveX, fieldY, colMoveW, 16)) {
                GanKuraUi.playClick(minecraft);
                openGroupSelect(wp);
                return true;
            }
            if (GanKuraUi.inside(mouseX, mouseY, colToggleX, swY - 2, GanKuraUi.SWITCH_W, GanKuraUi.SWITCH_H + 4)) {
                GanKuraUi.playClick(minecraft);
                wp.setEnabled(!wp.isEnabled());
                return true;
            }
            if (GanKuraUi.inside(mouseX, mouseY, colDeleteX, fieldY, colDeleteW, 16)) {
                GanKuraUi.playClick(minecraft);
                allWaypoints().remove(wp);
                status = null;
                rebuildPageWidgets();
                return true;
            }
        }

        return super.mouseClicked(vEvent, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return super.mouseDragged(viewport.toVirtual(event), dragX / viewport.scale, dragY / viewport.scale);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(viewport.toVirtual(event));
    }

    private boolean handleGroupCardClick(double mouseX, double mouseY) {
        if (!GanKuraUi.inside(mouseX, mouseY, innerX, groupCardY, innerW, GROUP_CARD_H)) {
            return false;
        }

        if (groupEdit == GroupEdit.CONFIRM_REMOVE) {
            if (GanKuraUi.inside(mouseX, mouseY, grpConfirmX, grpBtnY, grpConfirmW, 16)) {
                GanKuraUi.playClick(minecraft);
                WaypointManager.getInstance().removeGroup(area, group);
                group = Waypoint.DEFAULT_GROUP;
                groupEdit = GroupEdit.NONE;
                page = 0;
                rebuildPageWidgets();
                return true;
            }
            if (GanKuraUi.inside(mouseX, mouseY, grpCancelX, grpBtnY, grpCancelW, 16)) {
                GanKuraUi.playClick(minecraft);
                groupEdit = GroupEdit.NONE;
                return true;
            }
            return true;
        }

        if (groupEdit == GroupEdit.CREATE || groupEdit == GroupEdit.RENAME) {
            if (GanKuraUi.inside(mouseX, mouseY, grpConfirmX, grpBtnY, grpConfirmW, 16)) {
                GanKuraUi.playClick(minecraft);
                confirmGroupEdit();
                return true;
            }
            if (GanKuraUi.inside(mouseX, mouseY, grpCancelX, grpBtnY, grpCancelW, 16)) {
                GanKuraUi.playClick(minecraft);
                cancelGroupEdit();
                return true;
            }
            return true;
        }

        WaypointManager manager = WaypointManager.getInstance();
        boolean isCustom = !group.equals(Waypoint.DEFAULT_GROUP);

        // グループドロップダウンボタンのクリック
        if (GanKuraUi.inside(mouseX, mouseY, grpBoxX, grpBtnY, grpBoxW, 16)) {
            GanKuraUi.playClick(minecraft);
            groupDropdownOpen = !groupDropdownOpen;
            groupDropdownScroll = 0;
            return true;
        }
        if (GanKuraUi.inside(mouseX, mouseY, grpAddX, grpBtnY, 16, 16)) {
            GanKuraUi.playClick(minecraft);
            groupDropdownOpen = false;
            startGroupEdit(GroupEdit.CREATE);
            return true;
        }
        if (isCustom && GanKuraUi.inside(mouseX, mouseY, grpRenX, grpBtnY, 16, 16)) {
            GanKuraUi.playClick(minecraft);
            groupDropdownOpen = false;
            startGroupEdit(GroupEdit.RENAME);
            return true;
        }
        if (isCustom && GanKuraUi.inside(mouseX, mouseY, grpDelX, grpBtnY, 16, 16)) {
            GanKuraUi.playClick(minecraft);
            groupDropdownOpen = false;
            groupEdit = GroupEdit.CONFIRM_REMOVE;
            return true;
        }
        if (GanKuraUi.inside(mouseX, mouseY, grpToggleX, grpBtnY, grpToggleW, 16)) {
            GanKuraUi.playClick(minecraft);
            manager.setGroupEnabled(area, group, !manager.isGroupEnabled(area, group));
            return true;
        }
        return false;
    }

    private void selectArea(String selected) {
        area = selected;
        group = Waypoint.DEFAULT_GROUP;
        groupDropdownOpen = false;
        groupDropdownScroll = 0;
        groupEdit = GroupEdit.NONE;
        status = null;
        page = 0;
        rebuildPageWidgets();
        ensureAreaVisibleInSidebar();
    }

    private void selectGroup(String selected) {
        group = selected;
        groupDropdownOpen = false;
        page = 0;
        status = null;
        rebuildPageWidgets();
    }

    private void startGroupEdit(GroupEdit mode) {
        groupEdit = mode;
        editedGroupName = mode == GroupEdit.RENAME ? group : "";
        rebuildPageWidgets();
    }

    private void confirmGroupEdit() {
        String name = editedGroupName.trim();
        if (!name.isEmpty()) {
            if (groupEdit == GroupEdit.RENAME) {
                WaypointManager.getInstance().renameGroup(area, group, name);
            } else {
                WaypointManager.getInstance().addGroup(area, name);
            }
            group = name;
            page = 0;
        }
        cancelGroupEdit();
    }

    private void cancelGroupEdit() {
        groupEdit = GroupEdit.NONE;
        editedGroupName = "";
        rebuildPageWidgets();
    }

    private void openGroupSelect(Waypoint waypoint) {
        if (minecraft == null) return;
        WaypointManager manager = WaypointManager.getInstance();
        minecraft.gui.setScreen(new GroupSelectScreen(this, manager.groups(area), waypoint.getGroup(), selected -> {
            waypoint.setGroup(selected);
            manager.save();
        }));
    }

    private void openColorPicker(Waypoint waypoint) {
        if (minecraft == null) return;
        minecraft.gui.setScreen(new ColorPickerScreen(this, waypoint.getColor(), waypoint.getFillAlpha(),
                (rgb, fillAlpha) -> {
                    waypoint.setColor(rgb);
                    waypoint.setFillAlpha(fillAlpha);
                }));
    }

    private void addAtPlayer() {
        if (minecraft == null || minecraft.player == null) return;
        BlockPos pos = minecraft.player.blockPosition();
        area = WaypointManager.currentArea();
        addWaypoint(Waypoint.of(defaultName(), pos, group));
    }

    private boolean addWaypoint(Waypoint waypoint) {
        Waypoint existing = WaypointManager.getInstance()
                .findAt(area, waypoint.getX(), waypoint.getY(), waypoint.getZ());

        if (existing != null) {
            status = Component.literal("That block already has a waypoint.");
            group = existing.getGroup();
            int idx = shownWaypoints().indexOf(existing);
            page = idx < 0 ? 0 : idx / rowsPerPage;
            rebuildPageWidgets();
            ensureAreaVisibleInSidebar();
            return false;
        }

        status = null;
        allWaypoints().add(waypoint);
        page = pageCount(shownWaypoints().size()) - 1;
        rebuildPageWidgets();
        ensureAreaVisibleInSidebar();
        return true;
    }

    private void focusNameOf(Waypoint target) {
        for (RowWidgets rw : rowWidgets) {
            if (rw.waypoint() == target) {
                setFocused(rw.nameBox());
                rw.nameBox().moveCursorToEnd(false);
                return;
            }
        }
    }

    private String defaultName() {
        return "Waypoint " + (shownWaypoints().size() + 1);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (groupDropdownOpen && event.isEscape()) {
            groupDropdownOpen = false;
            return true;
        }
        if (groupEdit == GroupEdit.CREATE || groupEdit == GroupEdit.RENAME) {
            if (event.isConfirmation()) {
                confirmGroupEdit();
                return true;
            }
            if (event.isEscape()) {
                cancelGroupEdit();
                return true;
            }
        } else if (groupEdit == GroupEdit.CONFIRM_REMOVE && event.isEscape()) {
            groupEdit = GroupEdit.NONE;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double vx = viewport.toVirtualX(mouseX);
        double vy = viewport.toVirtualY(mouseY);
        if (scrollY == 0.0D) return super.mouseScrolled(vx, vy, scrollX, scrollY);

        if (GanKuraUi.inside(vx, vy, sideX, sideY, sideW, sideH)) {
            int max = maxSidebarScroll();
            if (max > 0) {
                sidebarScroll = Math.clamp(sidebarScroll + (int) (-Math.signum(scrollY) * SIDE_ITEM_STEP * 2), 0, max);
                return true;
            }
        }

        if (groupDropdownOpen && groupEdit == GroupEdit.NONE) {
            List<String> groups = WaypointManager.getInstance().groups(area);
            int mx = groupDropdownMenuX();
            int my = groupDropdownMenuY();
            int mw = groupDropdownMenuW();
            int mh = groupDropdownMenuH(groups.size());
            if (GanKuraUi.inside(vx, vy, mx, my, mw, mh)) {
                int max = maxGroupDropdownScroll(groups.size(), mh - 8);
                if (max > 0) {
                    groupDropdownScroll = Math.clamp(
                            groupDropdownScroll + (int) (-Math.signum(scrollY) * GRP_MENU_ITEM_STEP), 0, max);
                }
                return true;
            }
        }

        if (GanKuraUi.inside(vx, vy, mainX, mainY, mainW, mainH)) {
            int totalPages = pageCount(shownWaypoints().size());
            if (totalPages > 1) {
                page = Math.clamp(page + (scrollY > 0.0D ? -1 : 1), 0, totalPages - 1);
                rebuildPageWidgets();
                return true;
            }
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
    public void removed() {
        WaypointManager manager = WaypointManager.getInstance();
        manager.pruneEmptyAreas();
        manager.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

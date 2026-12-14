package com.deeply.gankura.gui;

import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.MobVisual;
import com.deeply.gankura.data.MobVisualStore;
import com.deeply.gankura.data.ModConfig;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * GanKura 独自デザインの Mob Visuals 統合設定画面。
 *
 * モブごとの Highlight / Tracer / Nameplate（Safari は Keep Shown も含む）個別トグルと、
 * 全体トグル・Tracer モード・Nameplate サイズ/詳細・Safari 捕獲済み除外・Sea Creature 通知を
 * すべてこの1画面で完結して編集できる。
 */
public class MobVisualsScreen extends Screen {

    // GanKura ブランドカラー (NotificationUtils のグラデーションと統一)
    private static final int BRAND_START_RGB = 0x8290BF;
    private static final int BRAND_END_RGB = 0xA7DAE4;
    private static final int BRAND_STEEL = 0xFF3E4C70;
    private static final int BRAND_ICE = 0xFFA7DAE4;
    private static final int BRAND_PERIWINKLE = 0xFF8290BF;

    // サーフェス・テキストカラー
    private static final int BACKDROP_TOP = 0x9E060912;
    private static final int BACKDROP_BOTTOM = 0xCC0A0F1C;
    private static final int SHADOW_COLOR = 0x66000000;
    private static final int WINDOW_BG = 0xF20D111C;
    private static final int HEADER_BG = 0xF5111726;
    private static final int SIDEBAR_BG = 0xF2090D16;
    private static final int CARD_BG = 0xFF131A29;
    private static final int CARD_HOVER = 0xFF1B2438;
    private static final int CARD_ACTIVE = 0xFF172236;
    private static final int INPUT_BG = 0xFF0A0E18;
    private static final int BORDER_SUBTLE = 0xFF1D263B;
    private static final int BORDER_STRONG = 0xFF2D3B59;

    private static final int TEXT_PRIMARY = 0xFFF1F5F9;
    private static final int TEXT_SECONDARY = 0xFF94A3B8;
    private static final int TEXT_MUTED = 0xFF5A6B89;
    private static final int TEXT_DISABLED = 0xFFF87171;

    // 機能ごとのアクセントカラー
    private static final int ACCENT_HL = 0xFF4ADE80;     // Highlight: Mint Emerald
    private static final int ACCENT_TR = 0xFF7DD3FC;     // Tracer: Ice Cyan
    private static final int ACCENT_NP = 0xFFC084FC;     // Nameplate: Soft Violet
    private static final int ACCENT_KEEP = 0xFFFBBF24;   // Keep Shown: Warm Amber
    private static final int ACCENT_WARN_BG = 0xFF5C3412;
    private static final int ACCENT_WARN_BORDER = 0xFFFBBF24;
    private static final int TRACK_OFF = 0xFF1C2436;
    private static final int KNOB_ON = 0xFFFFFFFF;
    private static final int KNOB_OFF = 0xFF64748B;

    // レイアウト定数
    private static final int HEADER_H = 28;
    private static final int GLOBAL_CARD_H = 46;
    private static final int CONTEXT_BAR_H = 22;
    private static final int SLAYER_CONTEXT_H = 66;
    private static final int TOOLBAR_H = 20;
    private static final int COL_HEADER_H = 14;
    private static final int SIDE_ITEM_H = 18;
    private static final int SIDE_ITEM_GAP = 2;
    private static final int SIDE_ITEM_STEP = SIDE_ITEM_H + SIDE_ITEM_GAP;
    private static final int ROW_H = 22;
    private static final int ROW_GAP = 2;
    private static final int ROW_STEP = ROW_H + ROW_GAP;
    private static final int SWITCH_W = 28;
    private static final int SWITCH_H = 13;
    private static final int SCROLLBAR_W = 4;

    private static final float SCALE_MIN = 0.25F;
    private static final float SCALE_MAX = 3.00F;
    private static final float SCALE_STEP = 0.05F;
    private static final long TOOLTIP_DELAY_MS = 500L;
    private static final int BASE_WIN_W = 580;
    private static final int BASE_WIN_H = 344;

    private record Entry(MobVisual mob, MobVisual.Category category) {
    }

    private final Screen parent;
    private MobVisual.Category category;
    private String searchQuery = "";

    private int sidebarScroll = 0;
    private int listScroll = 0;
    private boolean draggingScale = false;
    private boolean draggingScrollbar = false;
    private double scrollbarDragOffset = 0;

    private final GanKuraUi.Viewport viewport = new GanKuraUi.Viewport();

    // 画面サイズに応じた計算済みジオメトリ (仮想座標 0..BASE_WIN_W, 0..BASE_WIN_H)
    private int winX, winY, winW, winH;
    private int sideX, sideY, sideW, sideH;
    private int sideListY, sideListH, currentAreaBtnY;
    private int mainX, mainY, mainW, mainH;
    private int innerX, innerW;
    private int searchX, searchY, searchW, searchH;
    private int closeBtnX, closeBtnY;
    private int globalCardY;
    private int contextBarY;
    private int toolbarY;
    private int colHeaderY;
    private int listY, listH;
    private int scrollbarX;

    // Global Row 1 / Row 2 コントロール座標
    private int hlChipX, hlChipY, hlChipW;
    private int trChipX, trChipY, trChipW;
    private int trModeX, trModeY, trModeW;
    private int npChipX, npChipY, npChipW;
    private int scaleX, scaleY, scaleW;
    private int scaleTrackX, scaleTrackW;
    private int hpChipX, hpChipY, hpChipW;
    private int capChipX, capChipY, capChipW;

    // Contextual bar コントロール座標
    private int ctxBtn1X, ctxBtn1Y, ctxBtn1W;
    private int ctxBtn2X, ctxBtn2Y, ctxBtn2W;
    private int ctxBtn3X, ctxBtn3Y, ctxBtn3W;
    private int slayerChipStartX, slayerChipRow1Y, slayerChipRow2Y, slayerChipW;

    // Toolbar 一括操作ボタン座標
    private int bulkHX, bulkTX, bulkNX, bulkOnX, bulkOffX, bulkY;
    private static final int BULK_MINI_W = 20;
    private static final int BULK_WORD_W = 40;

    // テーブル列のX座標
    private int colHlX, colTrX, colNpX, colKeepX, colAllX;

    private EditBox searchBox;
    private List<Entry> shownEntries = List.of();
    private String pendingTooltip;
    private String hoveredTooltip;
    private long hoveredTooltipSince;

    public MobVisualsScreen(Screen parent) {
        this(parent, MobVisual.Category.currentAreaOrDefault());
    }

    public MobVisualsScreen(Screen parent, MobVisual.Category initialCategory) {
        super(Component.literal("Mob Visuals"));
        this.parent = parent;
        this.category = initialCategory != null ? initialCategory : MobVisual.Category.THE_END;
    }

    @Override
    protected void init() {
        computeLayout();

        searchBox = new EditBox(font, searchX + 16, searchY + 5, searchW - 30, 12, Component.literal("Search"));
        searchBox.setBordered(false);
        searchBox.setMaxLength(64);
        searchBox.setTextColor(TEXT_PRIMARY);
        searchBox.setHint(Component.literal("Search mobs...").withStyle(Style.EMPTY.withColor(TEXT_MUTED)));
        searchBox.setValue(searchQuery);
        searchBox.setResponder(value -> {
            if (value.equals(searchQuery)) return;
            searchQuery = value;
            listScroll = 0;
            rebuildEntries();
        });
        addRenderableWidget(searchBox);

        rebuildEntries();
        ensureCategoryVisibleInSidebar();
    }

    private void computeLayout() {
        viewport.update(width, height, BASE_WIN_W, BASE_WIN_H, 8);
        winW = BASE_WIN_W;
        winH = BASE_WIN_H;
        winX = 0;
        winY = 0;

        // ヘッダー内コントロール
        closeBtnX = winX + winW - 24;
        closeBtnY = winY + 6;
        searchW = 176;
        searchH = 16;
        searchX = closeBtnX - searchW - 8;
        searchY = winY + 7;

        // 左サイドバー
        sideW = 138;
        sideX = winX;
        sideY = winY + HEADER_H;
        sideH = winH - HEADER_H;
        sideListY = sideY + 18;
        currentAreaBtnY = sideY + sideH - 24;
        sideListH = Math.max(20, currentAreaBtnY - sideListY - 6);

        // 右メイン領域
        mainX = winX + sideW;
        mainY = winY + HEADER_H;
        mainW = winW - sideW;
        mainH = winH - HEADER_H;

        innerX = mainX + 10;
        innerW = mainW - 20;

        // Global Controls Card (2行)
        globalCardY = mainY + 8;
        int row1Y = globalCardY + 5;
        int row2Y = globalCardY + 25;

        // Row 1: [Highlight] [Tracer] [Near|All] [Nameplate] を均等幅で配置
        int gap = 4;
        trModeW = 72;
        int chipsTotalW = innerW - 12 - trModeW - gap * 3;
        hlChipW = chipsTotalW / 3;
        trChipW = chipsTotalW / 3;
        npChipW = chipsTotalW - hlChipW - trChipW;
        hlChipX = innerX + 6;
        hlChipY = row1Y;
        trChipX = hlChipX + hlChipW + gap;
        trChipY = row1Y;
        trModeX = trChipX + trChipW + gap;
        trModeY = row1Y;
        npChipX = trModeX + trModeW + gap;
        npChipY = row1Y;

        // Row 2: [Nameplate Scale slider] [HP] [Capsule]
        capChipW = 62;
        hpChipW = 42;
        scaleX = innerX + 6;
        scaleY = row2Y;
        scaleW = innerW - 12 - hpChipW - capChipW - gap * 2;
        scaleTrackX = scaleX + 38;
        scaleTrackW = Math.max(40, scaleW - 38 - 38);
        hpChipX = scaleX + scaleW + gap;
        hpChipY = row2Y;
        capChipX = hpChipX + hpChipW + gap;
        capChipY = row2Y;

        updateVerticalListLayout();
    }

    private void updateVerticalListLayout() {
        boolean hasContextBar = hasContextBar();
        contextBarY = globalCardY + GLOBAL_CARD_H + 5;

        if (hasContextBar) {
            ctxBtn1Y = contextBarY + 3;
            ctxBtn2Y = contextBarY + 3;
            if (isSeaCreatureView()) {
                ctxBtn2W = Math.max(58, font.width("Sound") + 20);
                ctxBtn1W = Math.max(54, font.width("Title") + 20);
                ctxBtn2X = innerX + innerW - 6 - ctxBtn2W;
                ctxBtn1X = ctxBtn2X - 5 - ctxBtn1W;
            } else if (isSlayerView()) {
                int gap = 4;
                ctxBtn1Y = contextBarY + 4;
                ctxBtn2Y = ctxBtn1Y;
                ctxBtn3Y = ctxBtn1Y;
                ctxBtn3W = font.width("Own Boss Only") + 18;
                ctxBtn2W = font.width("Active Type Only") + 18;
                ctxBtn1W = font.width("Only In Quest") + 18;
                ctxBtn3X = innerX + innerW - 6 - ctxBtn3W;
                ctxBtn2X = ctxBtn3X - gap - ctxBtn2W;
                ctxBtn1X = ctxBtn2X - gap - ctxBtn1W;

                slayerChipStartX = innerX + 8;
                slayerChipW = (innerW - 14 - gap * 2) / 3;
                slayerChipRow1Y = contextBarY + 28;
                slayerChipRow2Y = contextBarY + 46;
            } else {
                ctxBtn1W = font.width("Hide Captured") + 20;
                ctxBtn1X = innerX + innerW - 6 - ctxBtn1W;
                ctxBtn2W = 0;
            }
            toolbarY = contextBarY + contextBarHeight() + 5;
        } else {
            toolbarY = globalCardY + GLOBAL_CARD_H + 6;
        }

        // Toolbar 右側の一括操作ボタン
        bulkY = toolbarY + 2;
        bulkOffX = innerX + innerW - BULK_WORD_W;
        bulkOnX = bulkOffX - 3 - BULK_WORD_W;
        bulkNX = bulkOnX - 5 - BULK_MINI_W;
        bulkTX = bulkNX - 3 - BULK_MINI_W;
        bulkHX = bulkTX - 3 - BULK_MINI_W;

        colHeaderY = toolbarY + TOOLBAR_H + 2;
        listY = colHeaderY + COL_HEADER_H;
        listH = Math.max(24, (winY + winH - 8) - listY);
        scrollbarX = innerX + innerW - SCROLLBAR_W;

        // テーブル列の X 位置 (右揃え)
        int tableRight = scrollbarX - 6;
        boolean showKeep = showKeepColumn();
        int colGap = showKeep ? 6 : 8;
        colAllX = tableRight - SWITCH_W;
        if (showKeep) {
            colKeepX = colAllX - colGap - SWITCH_W;
            colNpX = colKeepX - colGap - SWITCH_W;
        } else {
            colKeepX = -1;
            colNpX = colAllX - colGap - SWITCH_W;
        }
        colTrX = colNpX - colGap - SWITCH_W;
        colHlX = colTrX - colGap - SWITCH_W;
    }

    private boolean isSearching() {
        return !searchQuery.trim().isEmpty();
    }

    private boolean isSeaCreatureView() {
        return !isSearching() && category == MobVisual.Category.SEA_CREATURE;
    }

    private boolean isSafariView() {
        return !isSearching() && category.isSafari();
    }

    private boolean isSlayerView() {
        return !isSearching() && category == MobVisual.Category.SLAYER;
    }

    private boolean hasContextBar() {
        return isSeaCreatureView() || isSafariView() || isSlayerView();
    }

    private int contextBarHeight() {
        return isSlayerView() ? SLAYER_CONTEXT_H : CONTEXT_BAR_H;
    }

    private boolean showKeepColumn() {
        return isSafariView();
    }

    private void rebuildEntries() {
        updateVerticalListLayout();
        if (!isSearching()) {
            List<Entry> list = new ArrayList<>(category.mobs().size());
            for (MobVisual mob : category.mobs()) {
                list.add(new Entry(mob, category));
            }
            shownEntries = list;
        } else {
            String needle = searchQuery.trim().toLowerCase(Locale.ROOT);
            List<Entry> list = new ArrayList<>();
            for (MobVisual.Category cat : MobVisual.Category.values()) {
                boolean catMatch = cat.displayName().toLowerCase(Locale.ROOT).contains(needle);
                for (MobVisual mob : cat.mobs()) {
                    if (catMatch || mob.plainLabel().toLowerCase(Locale.ROOT).contains(needle)) {
                        list.add(new Entry(mob, cat));
                    }
                }
            }
            shownEntries = list;
        }
        listScroll = Math.clamp(listScroll, 0, maxListScroll());
    }

    private int maxSidebarScroll() {
        int contentH = MobVisual.Category.values().length * SIDE_ITEM_STEP - SIDE_ITEM_GAP;
        return Math.max(0, contentH - sideListH);
    }

    private int maxListScroll() {
        if (shownEntries.isEmpty()) return 0;
        int contentH = shownEntries.size() * ROW_STEP - ROW_GAP;
        return Math.max(0, contentH - listH);
    }

    private void ensureCategoryVisibleInSidebar() {
        int itemTop = category.ordinal() * SIDE_ITEM_STEP;
        int itemBottom = itemTop + SIDE_ITEM_H;
        if (itemTop < sidebarScroll) {
            sidebarScroll = itemTop;
        } else if (itemBottom > sidebarScroll + sideListH) {
            sidebarScroll = itemBottom - sideListH;
        }
        sidebarScroll = Math.clamp(sidebarScroll, 0, maxSidebarScroll());
    }

    private void selectCategory(MobVisual.Category next) {
        category = next;
        listScroll = 0;
        if (!searchQuery.isEmpty()) {
            searchQuery = "";
            if (searchBox != null) searchBox.setValue("");
        }
        rebuildEntries();
        ensureCategoryVisibleInSidebar();
    }

    private void playClickSound() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    // -------------------------------------------------- 描画

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // フルスクリーン背景は extractRenderState 冒頭で Viewport の外側に描画する
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // バニラのぼかし・暗幕を使わず、画面全体へ GanKura のダークグラス背景を描く
        graphics.fillGradient(0, 0, width, height, BACKDROP_TOP, BACKDROP_BOTTOM);

        pendingTooltip = null;
        int vx = viewport.toVirtualXi(mouseX);
        int vy = viewport.toVirtualYi(mouseY);

        viewport.push(graphics);

        // 1. ウィンドウ本体 (ドロップシャドウ + サーフェス + 枠)
        fillRounded(graphics, winX + 3, winY + 4, winW, winH, SHADOW_COLOR);
        fillRounded(graphics, winX, winY, winW, winH, WINDOW_BG);

        // サイドバー & ヘッダーの下地
        graphics.fill(sideX + 1, sideY, sideX + sideW, sideY + sideH - 1, SIDEBAR_BG);
        graphics.fill(winX + 1, winY + 2, winX + winW - 1, winY + HEADER_H, HEADER_BG);

        // 区切り線
        graphics.fill(sideX + sideW, sideY, sideX + sideW + 1, sideY + sideH - 1, BORDER_SUBTLE);
        graphics.fill(winX + 1, winY + HEADER_H, winX + winW - 1, winY + HEADER_H + 1, BORDER_SUBTLE);

        // 外枠とトップの GanKura ブランドグラデーション帯 (2px)
        outlineRounded(graphics, winX, winY, winW, winH, BORDER_STRONG);
        drawBrandAccentBar(graphics, winX + 2, winY + 1, winW - 4, 2);

        // 2. 各セクションの描画
        drawHeader(graphics, vx, vy);
        drawSidebar(graphics, vx, vy);
        drawGlobalControlsCard(graphics, vx, vy);
        if (hasContextBar()) {
            drawContextBar(graphics, vx, vy);
        }
        drawToolbarAndHeaders(graphics, vx, vy);
        drawMobList(graphics, vx, vy);

        // 検索バー内の borderless EditBox だけウィジェットとして上に描画する
        super.extractRenderState(graphics, vx, vy, partialTick);

        // 3. ホバーツールチップ (一定時間ホバーし続けたときだけ最前面に出す)
        if (pendingTooltip == null) {
            hoveredTooltip = null;
            hoveredTooltipSince = 0L;
        } else {
            long now = System.currentTimeMillis();
            if (!pendingTooltip.equals(hoveredTooltip)) {
                hoveredTooltip = pendingTooltip;
                hoveredTooltipSince = now;
            } else if (now - hoveredTooltipSince >= TOOLTIP_DELAY_MS) {
                drawCustomTooltip(graphics, pendingTooltip, vx, vy);
            }
        }

        viewport.pop(graphics);
    }

    private void drawHeader(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // 小さなダイヤ紋章 (ピクセル描画)
        int dx = winX + 10;
        int dy = winY + 12;
        graphics.fill(dx + 2, dy, dx + 4, dy + 6, BRAND_ICE);
        graphics.fill(dx, dy + 2, dx + 6, dy + 4, BRAND_PERIWINKLE);
        graphics.fill(dx + 2, dy + 2, dx + 4, dy + 4, 0xFFFFFFFF);

        // ブランドタイトル ("GanKura" グラデーション + "MOB VISUALS")
        MutableComponent titleComp = gradientText("GanKura", BRAND_START_RGB, BRAND_END_RGB, true)
                .append(Component.literal("  ·  ").withStyle(Style.EMPTY.withColor(BRAND_STEEL)))
                .append(Component.literal("Mob Visuals").withStyle(Style.EMPTY.withColor(TEXT_PRIMARY)));
        graphics.text(font, titleComp, winX + 21, winY + 11, TEXT_PRIMARY);

        // 全エリア合計の有効モブ数バッジ
        int totalActive = countAllActiveMobs();
        String badgeText = totalActive + " active";
        int badgeX = winX + 21 + font.width(titleComp) + 8;
        int badgeW = font.width(badgeText) + 10;
        if (badgeX + badgeW < searchX - 6) {
            int badgeBg = totalActive > 0 ? 0xFF16273B : 0xFF141B29;
            int badgeBorder = totalActive > 0 ? BRAND_STEEL : BORDER_SUBTLE;
            fillRounded(graphics, badgeX, winY + 9, badgeW, 13, badgeBg);
            outlineRounded(graphics, badgeX, winY + 9, badgeW, 13, badgeBorder);
            graphics.text(font, Component.literal(badgeText), badgeX + 5, winY + 12,
                    totalActive > 0 ? BRAND_ICE : TEXT_MUTED, false);
        }

        // カスタム検索ボックス外枠
        boolean searchFocused = getFocused() == searchBox;
        boolean searchHovered = inside(mouseX, mouseY, searchX, searchY, searchW, searchH);
        fillRounded(graphics, searchX, searchY, searchW, searchH, INPUT_BG);
        outlineRounded(graphics, searchX, searchY, searchW, searchH,
                searchFocused ? BRAND_ICE : (searchHovered ? BRAND_STEEL : BORDER_SUBTLE));

        // 虫眼鏡アイコン (フォント依存ゼロのピクセル描画)
        int mx = searchX + 5;
        int my = searchY + 4;
        int iconColor = searchFocused ? BRAND_ICE : TEXT_MUTED;
        graphics.outline(mx, my, 5, 5, iconColor);
        graphics.fill(mx + 4, my + 4, mx + 6, my + 6, iconColor);
        graphics.fill(mx + 5, my + 5, mx + 7, my + 7, iconColor);

        // 検索クリアボタン (文字があるときだけ表示)
        if (!searchQuery.isEmpty()) {
            int cx = searchX + searchW - 13;
            int cy = searchY + 3;
            boolean clearHover = inside(mouseX, mouseY, cx - 1, cy - 1, 12, 12);
            if (clearHover) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
                fillRounded(graphics, cx - 1, cy - 1, 12, 12, 0xFF28354E);
            }
            drawCloseIcon(graphics, cx + 2, cy + 2, clearHover ? TEXT_PRIMARY : TEXT_SECONDARY);
        }

        // 閉じるボタン [x]
        boolean closeHover = inside(mouseX, mouseY, closeBtnX, closeBtnY, 18, 18);
        if (closeHover) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            fillRounded(graphics, closeBtnX, closeBtnY, 18, 18, 0xFF5C1D24);
            outlineRounded(graphics, closeBtnX, closeBtnY, 18, 18, 0xFFEF4444);
        } else {
            fillRounded(graphics, closeBtnX, closeBtnY, 18, 18, 0xFF151C2C);
            outlineRounded(graphics, closeBtnX, closeBtnY, 18, 18, BORDER_SUBTLE);
        }
        drawCloseIcon(graphics, closeBtnX + 6, closeBtnY + 6, closeHover ? 0xFFFCA5A5 : TEXT_SECONDARY);
    }

    private void drawSidebar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, Component.literal("AREAS").withStyle(ChatFormatting.BOLD),
                sideX + 9, sideY + 6, TEXT_MUTED, false);

        graphics.enableScissor(sideX + 1, sideListY, sideX + sideW - 1, sideListY + sideListH);

        MobVisual.Category[] categories = MobVisual.Category.values();
        int itemX = sideX + 6;
        int itemW = sideW - 14;
        boolean searching = isSearching();

        for (int i = 0; i < categories.length; i++) {
            MobVisual.Category cat = categories[i];
            int itemY = sideListY + i * SIDE_ITEM_STEP - sidebarScroll;
            if (itemY + SIDE_ITEM_H < sideListY || itemY > sideListY + sideListH) continue;

            boolean selected = !searching && cat == category;
            boolean hovered = inside(mouseX, mouseY, itemX, itemY, itemW, SIDE_ITEM_H)
                    && mouseY >= sideListY && mouseY < sideListY + sideListH;

            if (hovered) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
            }

            if (selected) {
                fillRounded(graphics, itemX, itemY, itemW, SIDE_ITEM_H, CARD_ACTIVE);
                graphics.fill(itemX, itemY + 3, itemX + 2, itemY + SIDE_ITEM_H - 3, BRAND_ICE);
            } else if (hovered) {
                fillRounded(graphics, itemX, itemY, itemW, SIDE_ITEM_H, CARD_HOVER);
            }

            int enabledCount = countEnabledInCategory(cat);
            String countStr = enabledCount + "/" + cat.mobs().size();
            int countW = font.width(countStr);
            int maxNameW = itemW - countW - 16;
            String label = elide(cat.displayName(), maxNameW);

            graphics.text(font, Component.literal(label), itemX + 6, itemY + 5,
                    selected ? TEXT_PRIMARY : (hovered ? 0xFFE2E8F0 : TEXT_SECONDARY), false);
            graphics.text(font, Component.literal(countStr), itemX + itemW - countW - 4, itemY + 5,
                    enabledCount > 0 ? BRAND_ICE : TEXT_MUTED, false);
        }

        graphics.disableScissor();

        // サイドバースクロールバー
        int maxSide = maxSidebarScroll();
        if (maxSide > 0) {
            int trackX = sideX + sideW - 5;
            int barH = Math.max(14, sideListH * sideListH / (sideListH + maxSide));
            int barY = sideListY + (sideListH - barH) * sidebarScroll / maxSide;
            graphics.fill(trackX, sideListY, trackX + 2, sideListY + sideListH, 0xFF131A29);
            graphics.fill(trackX, barY, trackX + 2, barY + barH, BRAND_STEEL);
        }

        // 下部固定ボタン: Current Area
        int btnX = sideX + 6;
        int btnW = sideW - 12;
        boolean curHover = inside(mouseX, mouseY, btnX, currentAreaBtnY, btnW, 18);
        if (curHover) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
        }
        fillRounded(graphics, btnX, currentAreaBtnY, btnW, 18, curHover ? 0xFF1D2C44 : 0xFF141E30);
        outlineRounded(graphics, btnX, currentAreaBtnY, btnW, 18, curHover ? BRAND_ICE : BRAND_STEEL);
        graphics.centeredText(font, Component.literal("Current Area"), btnX + btnW / 2, currentAreaBtnY + 5,
                curHover ? BRAND_ICE : TEXT_PRIMARY);
    }

    private void drawGlobalControlsCard(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        fillRounded(graphics, innerX, globalCardY, innerW, GLOBAL_CARD_H, CARD_BG);
        outlineRounded(graphics, innerX, globalCardY, innerW, GLOBAL_CARD_H, BORDER_SUBTLE);

        // Row 1: マスタースイッチ & Tracer Mode
        drawToggleChip(graphics, hlChipX, hlChipY, hlChipW, 16, "Highlight",
                ModConfig.MobVisuals.enableHighlight, ACCENT_HL, mouseX, mouseY,
                "Master switch for Mob Highlight.");

        drawToggleChip(graphics, trChipX, trChipY, trChipW, 16, "Tracer",
                ModConfig.MobVisuals.enableTracer, ACCENT_TR, mouseX, mouseY,
                "Master switch for Mob Tracer.");

        drawTracerModeSegmented(graphics, trModeX, trModeY, trModeW, 16, mouseX, mouseY);

        drawToggleChip(graphics, npChipX, npChipY, npChipW, 16, "Nameplate",
                ModConfig.MobVisuals.enableNameplate, ACCENT_NP, mouseX, mouseY,
                "Master switch for Mob Nameplate.");

        // Row 2: Nameplate Scale スライダー + HP + Capsule
        drawScaleSlider(graphics, mouseX, mouseY);

        drawToggleChip(graphics, hpChipX, hpChipY, hpChipW, 16, "HP",
                ModConfig.MobVisuals.showNameplateHealth, ACCENT_NP, mouseX, mouseY,
                "Show the mob's health under its nameplate.");

        drawToggleChip(graphics, capChipX, capChipY, capChipW, 16, "Capsule",
                ModConfig.MobVisuals.showNameplateCapsule, ACCENT_NP, mouseX, mouseY,
                "Show thrown Critter Capsule count (Wumpa & Doomspiral).");
    }

    private void drawTracerModeSegmented(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                                         int mouseX, int mouseY) {
        boolean nearest = ModConfig.MobVisuals.tracerMode == ModConfig.MobVisuals.TracerMode.NEAREST;
        int halfW = w / 2;
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        if (hovered) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            pendingTooltip = "Tracer target: Nearest mob per kind, or All matching mobs.";
        }

        fillRounded(graphics, x, y, w, h, INPUT_BG);
        outlineRounded(graphics, x, y, w, h, hovered ? BRAND_STEEL : BORDER_SUBTLE);

        int activeFill = ModConfig.MobVisuals.enableTracer ? 0xFF1D3549 : 0xFF1B2233;
        int activeText = ModConfig.MobVisuals.enableTracer ? ACCENT_TR : TEXT_SECONDARY;

        if (nearest) {
            fillRounded(graphics, x + 1, y + 1, halfW - 1, h - 2, activeFill);
        } else {
            fillRounded(graphics, x + halfW, y + 1, w - halfW - 1, h - 2, activeFill);
        }

        graphics.centeredText(font, Component.literal("Near"), x + halfW / 2, y + 4,
                nearest ? activeText : TEXT_MUTED);
        graphics.centeredText(font, Component.literal("All"), x + halfW + (w - halfW) / 2, y + 4,
                !nearest ? activeText : TEXT_MUTED);
    }

    private void drawScaleSlider(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        boolean hovered = inside(mouseX, mouseY, scaleX, scaleY, scaleW, 16) || draggingScale;
        if (hovered) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            pendingTooltip = "Nameplate text size (drag to adjust, right-click to reset to 1.00x).";
        }

        fillRounded(graphics, scaleX, scaleY, scaleW, 16, INPUT_BG);
        outlineRounded(graphics, scaleX, scaleY, scaleW, 16,
                draggingScale ? ACCENT_NP : (hovered ? BRAND_STEEL : BORDER_SUBTLE));

        graphics.text(font, Component.literal("Scale"), scaleX + 5, scaleY + 4, TEXT_SECONDARY, false);

        float ratio = Math.clamp((ModConfig.MobVisuals.nameplateScale - SCALE_MIN) / (SCALE_MAX - SCALE_MIN), 0.0F, 1.0F);
        int trackY = scaleY + 7;
        int fillW = Math.round(scaleTrackW * ratio);
        int fillColor = ModConfig.MobVisuals.enableNameplate ? ACCENT_NP : TEXT_MUTED;

        graphics.fill(scaleTrackX, trackY, scaleTrackX + scaleTrackW, trackY + 2, 0xFF232E45);
        if (fillW > 0) {
            graphics.fill(scaleTrackX, trackY, scaleTrackX + fillW, trackY + 2, fillColor);
        }

        int knobX = scaleTrackX + fillW - 3;
        fillRounded(graphics, knobX, scaleY + 4, 6, 8, draggingScale ? 0xFFFFFFFF : fillColor);

        String valText = String.format(Locale.ROOT, "%.2fx", ModConfig.MobVisuals.nameplateScale);
        int valW = font.width(valText);
        graphics.text(font, Component.literal(valText), scaleX + scaleW - valW - 5, scaleY + 4,
                TEXT_PRIMARY, false);
    }

    private void drawContextBar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int barH = contextBarHeight();
        int accent = isSeaCreatureView() ? ACCENT_TR : (isSlayerView() ? 0xFFEF4444 : ACCENT_KEEP);
        fillRounded(graphics, innerX, contextBarY, innerW, barH, 0xFF111929);
        outlineRounded(graphics, innerX, contextBarY, innerW, barH, BORDER_SUBTLE);
        graphics.fill(innerX + 1, contextBarY + 3, innerX + 3, contextBarY + barH - 3, accent);

        if (isSeaCreatureView()) {
            graphics.text(font, Component.literal("Sea Creature Alerts"), innerX + 8, contextBarY + 7,
                    TEXT_PRIMARY, false);
            drawToggleChip(graphics, ctxBtn1X, ctxBtn1Y, ctxBtn1W, 16, "Title",
                    ModConfig.MobVisuals.enableSeaCreatureTitle, ACCENT_TR, mouseX, mouseY,
                    "Show a title when an enabled Sea Creature is caught or found.");
            drawToggleChip(graphics, ctxBtn2X, ctxBtn2Y, ctxBtn2W, 16, "Sound",
                    ModConfig.MobVisuals.enableSeaCreatureSound, ACCENT_TR, mouseX, mouseY,
                    "Play a sound together with the Sea Creature title.");
        } else if (isSlayerView()) {
            graphics.text(font, Component.literal("Slayer"), innerX + 8, contextBarY + 8,
                    TEXT_PRIMARY, false);

            MobVisual.SlayerType active = GameState.Slayer.activeQuest;
            String activeText = active != null ? active.displayName() : "No quest";
            int badgeX = innerX + 8 + font.width("Slayer") + 6;
            int badgeW = font.width(activeText) + 8;
            if (badgeX + badgeW < ctxBtn1X - 4) {
                fillRounded(graphics, badgeX, contextBarY + 5, badgeW, 13, active != null ? 0xFF16273B : 0xFF131A29);
                outlineRounded(graphics, badgeX, contextBarY + 5, badgeW, 13, active != null ? BRAND_STEEL : BORDER_SUBTLE);
                graphics.text(font, Component.literal(activeText), badgeX + 4, contextBarY + 8,
                        active != null ? BRAND_ICE : TEXT_MUTED, false);
            }

            drawToggleChip(graphics, ctxBtn1X, ctxBtn1Y, ctxBtn1W, 16, "Only In Quest",
                    ModConfig.MobVisuals.slayerOnlyInActiveQuest, 0xFFEF4444, mouseX, mouseY,
                    "Hide Slayer visuals when you do not have an active Slayer Quest.");

            drawToggleChip(graphics, ctxBtn2X, ctxBtn2Y, ctxBtn2W, 16, "Active Type Only",
                    ModConfig.MobVisuals.slayerMatchActiveType, ACCENT_TR, mouseX, mouseY,
                    "During a Slayer Quest, hide bosses and minibosses of other Slayer types.");

            drawToggleChip(graphics, ctxBtn3X, ctxBtn3Y, ctxBtn3W, 16, "Own Boss Only",
                    ModConfig.MobVisuals.slayerOwnBossOnly, ACCENT_KEEP, mouseX, mouseY,
                    "Show visuals only for your own Slayer Boss. Turn OFF to include other players' bosses.");

            // 上段(表示条件)と下段(スレイヤー種別)を視覚的に区切る
            graphics.fill(innerX + 8, contextBarY + 23, innerX + innerW - 6, contextBarY + 24, BORDER_SUBTLE);

            MobVisual.SlayerType[] types = MobVisual.SlayerType.values();
            for (int i = 0; i < types.length; i++) {
                MobVisual.SlayerType type = types[i];
                int col = i % 3;
                int row = i / 3;
                int cx = slayerChipStartX + col * (slayerChipW + 4);
                int cy = row == 0 ? slayerChipRow1Y : slayerChipRow2Y;
                boolean enabled = MobVisual.isSlayerTypeEnabled(type);
                drawToggleChip(graphics, cx, cy, slayerChipW, 15, type.displayName(),
                        enabled, type.accentColorARGB(), mouseX, mouseY,
                        "Show Slayer visuals for " + type.displayName() + " bosses and minibosses.");
            }
        } else {
            graphics.text(font, Component.literal("Critter Safari"), innerX + 8, contextBarY + 7,
                    TEXT_PRIMARY, false);
            int hintX = innerX + 8 + font.width("Critter Safari") + 8;
            if (hintX + 80 < ctxBtn1X) {
                graphics.text(font, Component.literal("Use KEEP to always show"), hintX, contextBarY + 7,
                        TEXT_MUTED, false);
            }
            drawToggleChip(graphics, ctxBtn1X, ctxBtn1Y, ctxBtn1W, 16, "Hide Captured",
                    ModConfig.MobVisuals.hideCapturedCritters, ACCENT_KEEP, mouseX, mouseY,
                    "Hide already-captured critters unless KEEP is enabled on that row.");
        }
    }

    private void drawToolbarAndHeaders(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // 左側: カテゴリ見出し + カウント
        int activeCount = 0;
        for (Entry e : shownEntries) {
            if (MobVisualStore.anyFlagEnabled(e.mob())) activeCount++;
        }

        String heading = isSearching() ? "Search Results" : category.displayName();
        Component headingComp = Component.literal(heading).withStyle(ChatFormatting.BOLD);
        int headingW = font.width(headingComp);
        graphics.text(font, headingComp, innerX + 2, toolbarY + 5, TEXT_PRIMARY);

        String countBadge = activeCount + " / " + shownEntries.size();
        int badgeX = innerX + 2 + headingW + 8;
        int badgeW = font.width(countBadge) + 8;
        if (badgeX + badgeW < bulkHX - 4) {
            fillRounded(graphics, badgeX, toolbarY + 3, badgeW, 13, activeCount > 0 ? 0xFF16273B : 0xFF131A29);
            outlineRounded(graphics, badgeX, toolbarY + 3, badgeW, 13, activeCount > 0 ? BRAND_STEEL : BORDER_SUBTLE);
            graphics.text(font, Component.literal(countBadge), badgeX + 4, toolbarY + 6,
                    activeCount > 0 ? BRAND_ICE : TEXT_MUTED, false);
        }

        // 右側: 一括操作ミニピル
        boolean hasEntries = !shownEntries.isEmpty();
        boolean allHl = hasEntries && shownEntries.stream().allMatch(e -> MobVisualStore.highlight(e.mob()));
        boolean allTr = hasEntries && shownEntries.stream().allMatch(e -> MobVisualStore.tracer(e.mob()));
        boolean allNp = hasEntries && shownEntries.stream().allMatch(e -> MobVisualStore.nameplate(e.mob()));

        drawMiniPill(graphics, bulkHX, bulkY, BULK_MINI_W, 15, "H",
                allHl, ACCENT_HL, hasEntries, mouseX, mouseY,
                (allHl ? "Disable" : "Enable") + " Highlight for all mobs in this view.");
        drawMiniPill(graphics, bulkTX, bulkY, BULK_MINI_W, 15, "T",
                allTr, ACCENT_TR, hasEntries, mouseX, mouseY,
                (allTr ? "Disable" : "Enable") + " Tracer for all mobs in this view.");
        drawMiniPill(graphics, bulkNX, bulkY, BULK_MINI_W, 15, "N",
                allNp, ACCENT_NP, hasEntries, mouseX, mouseY,
                (allNp ? "Disable" : "Enable") + " Nameplate for all mobs in this view.");
        drawMiniPill(graphics, bulkOnX, bulkY, BULK_WORD_W, 15, "All ON",
                false, ACCENT_HL, hasEntries, mouseX, mouseY,
                "Enable Highlight, Tracer and Nameplate for all mobs in this view.");
        drawMiniPill(graphics, bulkOffX, bulkY, BULK_WORD_W, 15, "All OFF",
                false, TEXT_SECONDARY, hasEntries, mouseX, mouseY,
                "Disable all visuals for all mobs in this view.");

        // 列見出し
        graphics.text(font, Component.literal("MOB"), innerX + 9, colHeaderY + 2, TEXT_MUTED, false);
        graphics.centeredText(font, Component.literal("HL"), colHlX + SWITCH_W / 2, colHeaderY + 2,
                ModConfig.MobVisuals.enableHighlight ? ACCENT_HL : TEXT_DISABLED);
        graphics.centeredText(font, Component.literal("TR"), colTrX + SWITCH_W / 2, colHeaderY + 2,
                ModConfig.MobVisuals.enableTracer ? ACCENT_TR : TEXT_DISABLED);
        graphics.centeredText(font, Component.literal("NP"), colNpX + SWITCH_W / 2, colHeaderY + 2,
                ModConfig.MobVisuals.enableNameplate ? ACCENT_NP : TEXT_DISABLED);
        if (showKeepColumn()) {
            graphics.centeredText(font, Component.literal("KEEP"), colKeepX + SWITCH_W / 2, colHeaderY + 2,
                    ModConfig.MobVisuals.hideCapturedCritters ? ACCENT_KEEP : TEXT_MUTED);
        }
        graphics.centeredText(font, Component.literal("ROW"), colAllX + SWITCH_W / 2, colHeaderY + 2, TEXT_MUTED);
    }

    private void drawMobList(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (shownEntries.isEmpty()) {
            fillRounded(graphics, innerX, listY, innerW, Math.min(44, listH), CARD_BG);
            outlineRounded(graphics, innerX, listY, innerW, Math.min(44, listH), BORDER_SUBTLE);
            graphics.centeredText(font, Component.literal("No matching mobs found."),
                    innerX + innerW / 2, listY + 17, TEXT_MUTED);
            return;
        }

        int listW = scrollbarX - innerX - 4;
        boolean searching = isSearching();
        boolean showKeep = showKeepColumn();
        int maxNameW = colHlX - (innerX + 12);

        graphics.enableScissor(innerX, listY, innerX + listW, listY + listH);

        for (int i = 0; i < shownEntries.size(); i++) {
            int rowY = listY + i * ROW_STEP - listScroll;
            if (rowY + ROW_H < listY || rowY > listY + listH) continue;

            Entry entry = shownEntries.get(i);
            MobVisual mob = entry.mob();
            boolean anyOn = MobVisualStore.anyFlagEnabled(mob);
            boolean rowHover = inside(mouseX, mouseY, innerX, rowY, listW, ROW_H)
                    && mouseY >= listY && mouseY < listY + listH;

            int rowBg = rowHover ? CARD_HOVER : (anyOn ? 0xFF151E30 : CARD_BG);
            fillRounded(graphics, innerX, rowY, listW, ROW_H, rowBg);
            outlineRounded(graphics, innerX, rowY, listW, ROW_H,
                    rowHover ? BRAND_STEEL : (anyOn ? 0xFF23324D : BORDER_SUBTLE));

            // 左端のモブ固有カラーバー
            int mobAccent = 0xFF000000 | mob.glowColorRGB();
            graphics.fill(innerX + 1, rowY + 3, innerX + 4, rowY + ROW_H - 3, mobAccent);

            // モブ名 (検索中はカテゴリ名も薄く添える)
            String display = mob.label();
            if (searching) {
                display = display + " §8[" + entry.category().displayName() + "]";
            }
            if (font.width(display) > maxNameW) {
                display = font.plainSubstrByWidth(display, Math.max(0, maxNameW - font.width("..."))) + "...";
            }
            graphics.text(font, Component.literal(display), innerX + 9, rowY + 7, TEXT_PRIMARY);

            // スイッチ群
            int swY = rowY + (ROW_H - SWITCH_H) / 2;
            boolean inListBounds = mouseY >= listY && mouseY < listY + listH;

            drawSwitch(graphics, colHlX, swY,
                    MobVisualStore.highlight(mob), ModConfig.MobVisuals.enableHighlight, ACCENT_HL,
                    inListBounds && inside(mouseX, mouseY, colHlX, swY, SWITCH_W, SWITCH_H),
                    "Highlight");

            drawSwitch(graphics, colTrX, swY,
                    MobVisualStore.tracer(mob), ModConfig.MobVisuals.enableTracer, ACCENT_TR,
                    inListBounds && inside(mouseX, mouseY, colTrX, swY, SWITCH_W, SWITCH_H),
                    "Tracer");

            drawSwitch(graphics, colNpX, swY,
                    MobVisualStore.nameplate(mob), ModConfig.MobVisuals.enableNameplate, ACCENT_NP,
                    inListBounds && inside(mouseX, mouseY, colNpX, swY, SWITCH_W, SWITCH_H),
                    "Nameplate");

            if (showKeep) {
                boolean keep = MobVisual.isKeepShown(mob);
                boolean keepHover = inListBounds && inside(mouseX, mouseY, colKeepX, swY, SWITCH_W, SWITCH_H);
                drawSwitch(graphics, colKeepX, swY, keep, true, ACCENT_KEEP, keepHover, null);
                if (keepHover) {
                    pendingTooltip = keep
                            ? "Always shown even after captured."
                            : "Hidden after captured when Hide Captured is ON.";
                }
            }

            // 行単位 All/Off ピル
            boolean allOn = MobVisualStore.allFlagsEnabled(mob);
            boolean allHover = inListBounds && inside(mouseX, mouseY, colAllX, swY, SWITCH_W, SWITCH_H);
            if (allHover) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
                pendingTooltip = allOn ? "Turn off Highlight, Tracer and Nameplate."
                        : "Turn on Highlight, Tracer and Nameplate.";
            }
            int allBg = allHover ? (allOn ? 0xFF28344B : 0xFF1B3347) : (allOn ? 0xFF192233 : 0xFF152538);
            int allBorder = allHover ? (allOn ? TEXT_SECONDARY : BRAND_ICE) : (allOn ? BORDER_STRONG : BRAND_STEEL);
            fillRounded(graphics, colAllX, swY, SWITCH_W, SWITCH_H, allBg);
            outlineRounded(graphics, colAllX, swY, SWITCH_W, SWITCH_H, allBorder);
            graphics.centeredText(font, Component.literal(allOn ? "Off" : "All"),
                    colAllX + SWITCH_W / 2, swY + 3, allOn ? TEXT_SECONDARY : BRAND_ICE);
        }

        graphics.disableScissor();

        // カスタムスクロールバー
        int maxScroll = maxListScroll();
        if (maxScroll > 0) {
            int barH = Math.max(20, listH * listH / (listH + maxScroll));
            int barY = listY + (listH - barH) * listScroll / maxScroll;
            boolean barHover = inside(mouseX, mouseY, scrollbarX - 2, barY, SCROLLBAR_W + 4, barH) || draggingScrollbar;
            if (barHover) {
                graphics.requestCursor(CursorTypes.POINTING_HAND);
            }
            fillRounded(graphics, scrollbarX, listY, SCROLLBAR_W, listH, 0xFF121826);
            fillRounded(graphics, scrollbarX, barY, SCROLLBAR_W, barH, barHover ? BRAND_ICE : BRAND_STEEL);
        }
    }

    // -------------------------------------------------- カスタムUIパーツ描画

    private void drawToggleChip(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                                String label, boolean enabled, int accent,
                                int mouseX, int mouseY, String tooltip) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        if (hovered) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            if (tooltip != null) pendingTooltip = tooltip;
        }

        int bg = enabled ? blendDark(accent, hovered ? 0.28F : 0.20F) : (hovered ? 0xFF182133 : INPUT_BG);
        int border = enabled ? blendDark(accent, hovered ? 0.85F : 0.65F) : (hovered ? BRAND_STEEL : BORDER_SUBTLE);

        fillRounded(graphics, x, y, w, h, bg);
        outlineRounded(graphics, x, y, w, h, border);

        // 左のステータスドット (4x4)
        int dotX = x + 6;
        int dotY = y + (h - 4) / 2;
        graphics.fill(dotX, dotY, dotX + 4, dotY + 4, enabled ? accent : TEXT_MUTED);

        int textColor = enabled ? TEXT_PRIMARY : TEXT_SECONDARY;
        int availW = w - 16;
        String text = elide(label, availW);
        graphics.text(font, Component.literal(text), x + 13, y + (h - 8) / 2, textColor, false);
    }

    private void drawMiniPill(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                              String label, boolean active, int accent, boolean enabled,
                              int mouseX, int mouseY, String tooltip) {
        boolean hovered = enabled && inside(mouseX, mouseY, x, y, w, h);
        if (hovered) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            if (tooltip != null) pendingTooltip = tooltip;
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
            bg = hovered ? 0xFF1B253A : 0xFF131B2C;
            border = hovered ? blendDark(accent, 0.80F) : BORDER_STRONG;
            textCol = hovered ? accent : TEXT_SECONDARY;
        }

        fillRounded(graphics, x, y, w, h, bg);
        outlineRounded(graphics, x, y, w, h, border);
        graphics.centeredText(font, Component.literal(label), x + w / 2, y + (h - 8) / 2, textCol);
    }

    private void drawSwitch(GuiGraphicsExtractor graphics, int x, int y,
                            boolean on, boolean globalOn, int accent, boolean hovered, String featureName) {
        if (hovered) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            if (on && !globalOn && featureName != null) {
                pendingTooltip = "Enabled for this mob, but Global " + featureName + " is OFF.";
            }
        }

        int trackBg;
        int trackBorder;
        if (on && globalOn) {
            trackBg = blendDark(accent, hovered ? 0.60F : 0.48F);
            trackBorder = accent;
        } else if (on) {
            trackBg = ACCENT_WARN_BG;
            trackBorder = ACCENT_WARN_BORDER;
        } else {
            trackBg = hovered ? 0xFF232F46 : TRACK_OFF;
            trackBorder = hovered ? BRAND_STEEL : BORDER_STRONG;
        }

        fillRounded(graphics, x, y, SWITCH_W, SWITCH_H, trackBg);
        outlineRounded(graphics, x, y, SWITCH_W, SWITCH_H, trackBorder);

        int knobSize = SWITCH_H - 4;
        int knobX = on ? (x + SWITCH_W - knobSize - 2) : (x + 2);
        int knobY = y + 2;
        fillRounded(graphics, knobX, knobY, knobSize, knobSize, on ? KNOB_ON : KNOB_OFF);
    }

    private void drawCustomTooltip(GuiGraphicsExtractor graphics, String text, int mouseX, int mouseY) {
        int padX = 6;
        int padY = 4;
        int tw = font.width(text) + padX * 2;
        int th = 8 + padY * 2;
        int tx = mouseX + 10;
        int ty = mouseY - th - 4;

        if (tx + tw > winW - 6) tx = winW - tw - 6;
        if (tx < 6) tx = 6;
        if (ty < 6) ty = mouseY + 14;

        fillRounded(graphics, tx + 2, ty + 2, tw, th, 0x66000000);
        fillRounded(graphics, tx, ty, tw, th, 0xF50A0F1A);
        outlineRounded(graphics, tx, ty, tw, th, BRAND_STEEL);
        graphics.text(font, Component.literal(text), tx + padX, ty + padY, TEXT_PRIMARY, false);
    }

    private void drawBrandAccentBar(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        int segments = 24;
        for (int i = 0; i < segments; i++) {
            int sx0 = x + w * i / segments;
            int sx1 = x + w * (i + 1) / segments;
            float ratio = (float) i / (segments - 1);
            int color = 0xFF000000 | lerpRgb(BRAND_START_RGB, BRAND_END_RGB, ratio);
            graphics.fill(sx0, y, sx1, y + h, color);
        }
    }

    private static void drawCloseIcon(GuiGraphicsExtractor graphics, int x, int y, int color) {
        for (int i = 0; i < 6; i++) {
            graphics.fill(x + i, y + i, x + i + 1, y + i + 1, color);
            graphics.fill(x + 5 - i, y + i, x + 6 - i, y + i + 1, color);
        }
    }

    private static void fillRounded(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
        if (w <= 2 || h <= 2) {
            graphics.fill(x, y, x + w, y + h, color);
            return;
        }
        graphics.fill(x + 1, y, x + w - 1, y + h, color);
        graphics.fill(x, y + 1, x + 1, y + h - 1, color);
        graphics.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private static void outlineRounded(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
        if (w <= 2 || h <= 2) return;
        graphics.fill(x + 1, y, x + w - 1, y + 1, color);
        graphics.fill(x + 1, y + h - 1, x + w - 1, y + h, color);
        graphics.fill(x, y + 1, x + 1, y + h - 1, color);
        graphics.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private static MutableComponent gradientText(String text, int startRgb, int endRgb, boolean bold) {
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

    private static int lerpRgb(int from, int to, float ratio) {
        int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * ratio);
        int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * ratio);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * ratio);
        return (r << 16) | (g << 8) | b;
    }

    private static int blendDark(int accentArgb, float amount) {
        int baseRgb = 0x0D111C;
        int accentRgb = accentArgb & 0xFFFFFF;
        return 0xFF000000 | lerpRgb(baseRgb, accentRgb, Math.clamp(amount, 0.0F, 1.0F));
    }

    private String elide(String text, int maxWidth) {
        if (maxWidth <= 0) return "";
        if (font.width(text) <= maxWidth) return text;
        int dots = font.width("...");
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - dots)) + "...";
    }

    // -------------------------------------------------- 入力処理

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        MouseButtonEvent vEvent = viewport.toVirtual(event);
        double mouseX = vEvent.x();
        double mouseY = vEvent.y();
        int input = vEvent.input();

        // 閉じるボタン
        if (input == InputConstants.MOUSE_BUTTON_LEFT && inside(mouseX, mouseY, closeBtnX, closeBtnY, 18, 18)) {
            playClickSound();
            onClose();
            return true;
        }

        // 検索クリアボタン
        if (input == InputConstants.MOUSE_BUTTON_LEFT && !searchQuery.isEmpty()
                && inside(mouseX, mouseY, searchX + searchW - 14, searchY + 2, 12, 12)) {
            playClickSound();
            searchQuery = "";
            searchBox.setValue("");
            listScroll = 0;
            rebuildEntries();
            return true;
        }

        // 検索バークリック
        if (inside(mouseX, mouseY, searchX, searchY, searchW, searchH)) {
            setFocused(searchBox);
            searchBox.mouseClicked(vEvent, doubleClick);
            return true;
        }
        setFocused(null);

        // Nameplate Scale スライダー (右クリックで 1.00x にリセット)
        if (inside(mouseX, mouseY, scaleX, scaleY, scaleW, 16)) {
            if (input == InputConstants.MOUSE_BUTTON_RIGHT) {
                ModConfig.MobVisuals.nameplateScale = ModConfig.MobVisuals.DEFAULT_NAMEPLATE_SCALE;
                playClickSound();
                return true;
            }
            if (input == InputConstants.MOUSE_BUTTON_LEFT) {
                draggingScale = true;
                updateScaleFromMouse(mouseX);
                return true;
            }
        }

        if (input != InputConstants.MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(vEvent, doubleClick);
        }

        // サイドバー: Current Area ボタン
        if (inside(mouseX, mouseY, sideX + 6, currentAreaBtnY, sideW - 12, 18)) {
            playClickSound();
            selectCategory(MobVisual.Category.currentAreaOrDefault());
            return true;
        }

        // サイドバー: カテゴリ項目
        if (inside(mouseX, mouseY, sideX + 6, sideListY, sideW - 14, sideListH)) {
            int index = (int) (mouseY - sideListY + sidebarScroll) / SIDE_ITEM_STEP;
            MobVisual.Category[] categories = MobVisual.Category.values();
            if (index >= 0 && index < categories.length) {
                int itemTop = sideListY + index * SIDE_ITEM_STEP - sidebarScroll;
                if (mouseY <= itemTop + SIDE_ITEM_H) {
                    playClickSound();
                    selectCategory(categories[index]);
                    return true;
                }
            }
        }

        // Global Controls Card
        if (inside(mouseX, mouseY, hlChipX, hlChipY, hlChipW, 16)) {
            ModConfig.MobVisuals.enableHighlight = !ModConfig.MobVisuals.enableHighlight;
            playClickSound();
            return true;
        }
        if (inside(mouseX, mouseY, trChipX, trChipY, trChipW, 16)) {
            ModConfig.MobVisuals.enableTracer = !ModConfig.MobVisuals.enableTracer;
            playClickSound();
            return true;
        }
        if (inside(mouseX, mouseY, trModeX, trModeY, trModeW, 16)) {
            boolean clickNear = mouseX < trModeX + trModeW / 2.0;
            ModConfig.MobVisuals.tracerMode = clickNear
                    ? ModConfig.MobVisuals.TracerMode.NEAREST
                    : ModConfig.MobVisuals.TracerMode.ALL;
            playClickSound();
            return true;
        }
        if (inside(mouseX, mouseY, npChipX, npChipY, npChipW, 16)) {
            ModConfig.MobVisuals.enableNameplate = !ModConfig.MobVisuals.enableNameplate;
            playClickSound();
            return true;
        }
        if (inside(mouseX, mouseY, hpChipX, hpChipY, hpChipW, 16)) {
            ModConfig.MobVisuals.showNameplateHealth = !ModConfig.MobVisuals.showNameplateHealth;
            playClickSound();
            return true;
        }
        if (inside(mouseX, mouseY, capChipX, capChipY, capChipW, 16)) {
            ModConfig.MobVisuals.showNameplateCapsule = !ModConfig.MobVisuals.showNameplateCapsule;
            playClickSound();
            return true;
        }

        // Contextual Bar (Sea Creature / Slayer / Critter Safari)
        if (hasContextBar()) {
            if (isSeaCreatureView()) {
                if (inside(mouseX, mouseY, ctxBtn1X, ctxBtn1Y, ctxBtn1W, 16)) {
                    ModConfig.MobVisuals.enableSeaCreatureTitle = !ModConfig.MobVisuals.enableSeaCreatureTitle;
                    playClickSound();
                    return true;
                }
                if (inside(mouseX, mouseY, ctxBtn2X, ctxBtn2Y, ctxBtn2W, 16)) {
                    ModConfig.MobVisuals.enableSeaCreatureSound = !ModConfig.MobVisuals.enableSeaCreatureSound;
                    playClickSound();
                    return true;
                }
            } else if (isSlayerView()) {
                if (inside(mouseX, mouseY, ctxBtn1X, ctxBtn1Y, ctxBtn1W, 16)) {
                    ModConfig.MobVisuals.slayerOnlyInActiveQuest = !ModConfig.MobVisuals.slayerOnlyInActiveQuest;
                    playClickSound();
                    return true;
                }
                if (inside(mouseX, mouseY, ctxBtn2X, ctxBtn2Y, ctxBtn2W, 16)) {
                    ModConfig.MobVisuals.slayerMatchActiveType = !ModConfig.MobVisuals.slayerMatchActiveType;
                    playClickSound();
                    return true;
                }
                if (inside(mouseX, mouseY, ctxBtn3X, ctxBtn3Y, ctxBtn3W, 16)) {
                    ModConfig.MobVisuals.slayerOwnBossOnly = !ModConfig.MobVisuals.slayerOwnBossOnly;
                    playClickSound();
                    return true;
                }
                MobVisual.SlayerType[] types = MobVisual.SlayerType.values();
                for (int i = 0; i < types.length; i++) {
                    int col = i % 3;
                    int row = i / 3;
                    int cx = slayerChipStartX + col * (slayerChipW + 4);
                    int cy = row == 0 ? slayerChipRow1Y : slayerChipRow2Y;
                    if (inside(mouseX, mouseY, cx, cy, slayerChipW, 15)) {
                        MobVisual.setSlayerTypeEnabled(types[i], !MobVisual.isSlayerTypeEnabled(types[i]));
                        playClickSound();
                        return true;
                    }
                }
            } else if (isSafariView()) {
                if (inside(mouseX, mouseY, ctxBtn1X, ctxBtn1Y, ctxBtn1W, 16)) {
                    ModConfig.MobVisuals.hideCapturedCritters = !ModConfig.MobVisuals.hideCapturedCritters;
                    playClickSound();
                    return true;
                }
            }
        }

        // Toolbar 一括操作
        if (!shownEntries.isEmpty() && mouseY >= bulkY && mouseY < bulkY + 15) {
            List<MobVisual> shownMobs = shownEntries.stream().map(Entry::mob).toList();
            if (inside(mouseX, mouseY, bulkHX, bulkY, BULK_MINI_W, 15)) {
                boolean all = shownMobs.stream().allMatch(MobVisualStore::highlight);
                MobVisualStore.setHighlightAll(shownMobs, !all);
                playClickSound();
                return true;
            }
            if (inside(mouseX, mouseY, bulkTX, bulkY, BULK_MINI_W, 15)) {
                boolean all = shownMobs.stream().allMatch(MobVisualStore::tracer);
                MobVisualStore.setTracerAll(shownMobs, !all);
                playClickSound();
                return true;
            }
            if (inside(mouseX, mouseY, bulkNX, bulkY, BULK_MINI_W, 15)) {
                boolean all = shownMobs.stream().allMatch(MobVisualStore::nameplate);
                MobVisualStore.setNameplateAll(shownMobs, !all);
                playClickSound();
                return true;
            }
            if (inside(mouseX, mouseY, bulkOnX, bulkY, BULK_WORD_W, 15)) {
                MobVisualStore.setAll(shownMobs, true);
                playClickSound();
                return true;
            }
            if (inside(mouseX, mouseY, bulkOffX, bulkY, BULK_WORD_W, 15)) {
                MobVisualStore.setAll(shownMobs, false);
                playClickSound();
                return true;
            }
        }

        // リストスクロールバードラッグ
        int maxScroll = maxListScroll();
        if (maxScroll > 0 && inside(mouseX, mouseY, scrollbarX - 3, listY, SCROLLBAR_W + 6, listH)) {
            int barH = Math.max(20, listH * listH / (listH + maxScroll));
            int barY = listY + (listH - barH) * listScroll / maxScroll;
            draggingScrollbar = true;
            if (mouseY >= barY && mouseY <= barY + barH) {
                scrollbarDragOffset = mouseY - barY;
            } else {
                scrollbarDragOffset = barH / 2.0;
                updateScrollFromMouse(mouseY);
            }
            return true;
        }

        // モブ一覧の各スイッチ
        int listW = scrollbarX - innerX - 4;
        if (inside(mouseX, mouseY, innerX, listY, listW, listH)) {
            int rowIndex = (int) (mouseY - listY + listScroll) / ROW_STEP;
            if (rowIndex >= 0 && rowIndex < shownEntries.size()) {
                int rowY = listY + rowIndex * ROW_STEP - listScroll;
                if (mouseY >= rowY && mouseY < rowY + ROW_H) {
                    MobVisual mob = shownEntries.get(rowIndex).mob();
                    int swY = rowY + (ROW_H - SWITCH_H) / 2;
                    if (inside(mouseX, mouseY, colHlX, swY - 2, SWITCH_W, SWITCH_H + 4)) {
                        MobVisualStore.setHighlight(mob, !MobVisualStore.highlight(mob));
                        playClickSound();
                        return true;
                    }
                    if (inside(mouseX, mouseY, colTrX, swY - 2, SWITCH_W, SWITCH_H + 4)) {
                        MobVisualStore.setTracer(mob, !MobVisualStore.tracer(mob));
                        playClickSound();
                        return true;
                    }
                    if (inside(mouseX, mouseY, colNpX, swY - 2, SWITCH_W, SWITCH_H + 4)) {
                        MobVisualStore.setNameplate(mob, !MobVisualStore.nameplate(mob));
                        playClickSound();
                        return true;
                    }
                    if (showKeepColumn() && inside(mouseX, mouseY, colKeepX, swY - 2, SWITCH_W, SWITCH_H + 4)) {
                        MobVisual.setKeepShown(mob, !MobVisual.isKeepShown(mob));
                        playClickSound();
                        return true;
                    }
                    if (inside(mouseX, mouseY, colAllX, swY - 2, SWITCH_W, SWITCH_H + 4)) {
                        MobVisualStore.setAll(mob, !MobVisualStore.allFlagsEnabled(mob));
                        playClickSound();
                        return true;
                    }
                }
            }
        }

        return super.mouseClicked(vEvent, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        MouseButtonEvent vEvent = viewport.toVirtual(event);
        if (draggingScale) {
            updateScaleFromMouse(vEvent.x());
            return true;
        }
        if (draggingScrollbar) {
            updateScrollFromMouse(vEvent.y());
            return true;
        }
        return super.mouseDragged(vEvent, dragX / viewport.scale, dragY / viewport.scale);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingScale = false;
        draggingScrollbar = false;
        return super.mouseReleased(viewport.toVirtual(event));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double vx = viewport.toVirtualX(mouseX);
        double vy = viewport.toVirtualY(mouseY);
        if (scrollY == 0.0D) return super.mouseScrolled(vx, vy, scrollX, scrollY);

        int delta = (int) (-Math.signum(scrollY) * ROW_STEP);
        if (inside(vx, vy, sideX, sideY, sideW, sideH)) {
            int max = maxSidebarScroll();
            if (max > 0) {
                sidebarScroll = Math.clamp(sidebarScroll + (int) (-Math.signum(scrollY) * SIDE_ITEM_STEP * 2), 0, max);
                return true;
            }
        }
        if (inside(vx, vy, mainX, mainY, mainW, mainH)) {
            int max = maxListScroll();
            if (max > 0) {
                listScroll = Math.clamp(listScroll + delta * 2, 0, max);
                return true;
            }
        }
        return super.mouseScrolled(vx, vy, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape() && getFocused() == searchBox && !searchQuery.isEmpty()) {
            searchQuery = "";
            searchBox.setValue("");
            listScroll = 0;
            rebuildEntries();
            return true;
        }
        return super.keyPressed(event);
    }

    private void updateScaleFromMouse(double mouseX) {
        float ratio = Math.clamp((float) (mouseX - scaleTrackX) / Math.max(1, scaleTrackW), 0.0F, 1.0F);
        float raw = SCALE_MIN + ratio * (SCALE_MAX - SCALE_MIN);
        float snapped = Math.round(raw / SCALE_STEP) * SCALE_STEP;
        ModConfig.MobVisuals.nameplateScale = Math.clamp(snapped, SCALE_MIN, SCALE_MAX);
    }

    private void updateScrollFromMouse(double mouseY) {
        int maxScroll = maxListScroll();
        if (maxScroll <= 0) return;
        int barH = Math.max(20, listH * listH / (listH + maxScroll));
        int travel = Math.max(1, listH - barH);
        double ratio = Math.clamp((mouseY - listY - scrollbarDragOffset) / travel, 0.0D, 1.0D);
        listScroll = (int) Math.round(ratio * maxScroll);
    }

    private static int countEnabledInCategory(MobVisual.Category cat) {
        int count = 0;
        for (MobVisual mob : cat.mobs()) {
            if (MobVisualStore.anyFlagEnabled(mob)) count++;
        }
        return count;
    }

    private static int countAllActiveMobs() {
        int total = 0;
        for (MobVisual.Category cat : MobVisual.Category.values()) {
            total += countEnabledInCategory(cat);
        }
        return total;
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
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
        MobVisualStore.save();
        ModConfig.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

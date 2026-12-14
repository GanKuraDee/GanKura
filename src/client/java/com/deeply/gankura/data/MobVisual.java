package com.deeply.gankura.data;

import java.util.Arrays;
import java.util.List;

/**
 * Highlight / Tracer / Nameplate の対象モブ。
 * モブごとに Highlight / Tracer / Nameplate を個別に設定でき ({@link MobVisualStore})、
 * さらに機能ごとの全体トグル ({@link ModConfig.MobVisuals}) との論理積で表示を決める。
 *
 * エリアごとに別の enum として定義し、共通の判定・カテゴリ管理はこのインターフェースにまとめている。
 * 色は Glowing の輪郭(RGB)と Tracer の線(ARGB)で別々に持つ。ARGB 側は不透明固定。
 */
public interface MobVisual {

    String label();

    int glowColorRGB();

    /** mob_visuals.json で使う安定した識別キー (例: "TheEnd.ZEALOT") */
    default String storageKey() {
        return getClass().getSimpleName() + "." + ((Enum<?>) this).name();
    }

    /** 色コードを除いた表示名。ネームプレートのように色を別途付ける場合に使う */
    default String plainLabel() {
        return label().replaceAll("§.", "");
    }

    default int tracerColorARGB() {
        return 0xFF000000 | glowColorRGB();
    }

    /**
     * モブ単位で Highlight / Tracer / Nameplate のいずれかが有効か。
     * 全体トグルとは切り離しているため、Sea Creature タイトルのように
     * 対象として選んでいる種かどうかだけを判定したいときに使う。
     */
    default boolean isSelected() {
        return MobVisualStore.anyFlagEnabled(this);
    }

    /**
     * そのモブが出現するエリアに今いるか。
     *
     * 対象リストは4エリアぶんをまとめて持てるので、全エリアの対象を選んでいると
     * 別のエリアで同じ型のモブを拾ってしまうことがある。
     * enum の種類がそのままエリアを表すので、ここで絞り込む。
     */
    private static boolean inOwnArea(MobVisual target) {
        if (target instanceof TheEnd) return GameState.Server.isTheEnd();
        if (target instanceof SpidersDen) return GameState.Server.isSpidersDen();
        if (target instanceof CrimsonIsle) return GameState.Server.isCrimsonIsle();
        if (target instanceof CrystalHollows) return GameState.Server.isCrystalHollows();
        if (target instanceof MoongladeMarsh) return GameState.Server.isMoongladeMarsh();
        if (target instanceof TorrhusCanyon) {
            return GameState.Server.isTorrhusCanyon() || GameState.Server.isTorrhusHeights();
        }
        if (target instanceof LotusAtoll) return GameState.Server.isLotusAtoll();
        if (target instanceof GlaciteMineshaft) return GameState.Server.isMineshaft();
        if (target instanceof Garden) return GameState.Server.isGarden();
        // Sea Creature は釣れる場所が種類ごとに決まっている。
        // どこでも釣れるものだけ ANYWHERE として素通しにする
        if (target instanceof SeaCreature seaCreature) return seaCreature.area().isHere();
        if (target instanceof Slayer) {
            if (!GameState.Server.isSkyblock()) return false;
            return !ModConfig.MobVisuals.slayerOnlyInActiveQuest || GameState.Slayer.activeQuest != null;
        }
        // 残りは Critter Safari の4バイオーム。バイオームの区別は座標で行う
        return GameState.Server.isSafari();
    }

    /**
     * キャプチャ済みとして表示から外すか。
     * Critter Safari は1種につき1体捕まえれば済むので、終わった種は消せるようにしている。
     * 対象は Critter Safari の4バイオームのモブだけで、他エリアのモブには効かない
     */
    private static boolean hiddenAsCaptured(MobVisual target) {
        if (!ModConfig.MobVisuals.hideCapturedCritters) return false;
        if (target instanceof TheEnd || target instanceof SpidersDen
                || target instanceof CrimsonIsle || target instanceof CrystalHollows
                || target instanceof MoongladeMarsh || target instanceof TorrhusCanyon
                || target instanceof SeaCreature || target instanceof Garden
                || target instanceof Slayer) {
            return false;
        }
        // 捕まえた後も見ていたい種は、名指しで残せるようにしてある
        if (isKeepShown(target)) return false;

        return GameState.CritterSafari.isCaptured(target.plainLabel());
    }

    /** Critter Safari の4バイオームに属するモブか */
    static boolean isSafariMob(MobVisual target) {
        return target instanceof SafariCavern || target instanceof SafariForest
                || target instanceof SafariHaunted || target instanceof SafariIcy;
    }

    /** キャプチャ済みでも消さない種として選ばれているか */
    static boolean isKeepShown(MobVisual target) {
        if (target instanceof SafariCavern cavern) return Arrays.asList(ModConfig.MobVisuals.keepShownSafariCavern).contains(cavern);
        if (target instanceof SafariForest forest) return Arrays.asList(ModConfig.MobVisuals.keepShownSafariForest).contains(forest);
        if (target instanceof SafariHaunted haunted) return Arrays.asList(ModConfig.MobVisuals.keepShownSafariHaunted).contains(haunted);
        if (target instanceof SafariIcy icy) return Arrays.asList(ModConfig.MobVisuals.keepShownSafariIcy).contains(icy);
        return false;
    }

    /** キャプチャ済みでも表示を残す設定を切り替える (Critter Safari のみ有効) */
    static void setKeepShown(MobVisual target, boolean keep) {
        if (target instanceof SafariCavern cavern) {
            ModConfig.MobVisuals.keepShownSafariCavern = updateArray(ModConfig.MobVisuals.keepShownSafariCavern, cavern, keep);
        } else if (target instanceof SafariForest forest) {
            ModConfig.MobVisuals.keepShownSafariForest = updateArray(ModConfig.MobVisuals.keepShownSafariForest, forest, keep);
        } else if (target instanceof SafariHaunted haunted) {
            ModConfig.MobVisuals.keepShownSafariHaunted = updateArray(ModConfig.MobVisuals.keepShownSafariHaunted, haunted, keep);
        } else if (target instanceof SafariIcy icy) {
            ModConfig.MobVisuals.keepShownSafariIcy = updateArray(ModConfig.MobVisuals.keepShownSafariIcy, icy, keep);
        }
    }

    /** 指定したスレイヤー種別のクエスト中に Slayer Mob Visuals を有効にするか */
    static boolean isSlayerTypeEnabled(SlayerType type) {
        if (type == null || ModConfig.MobVisuals.enabledSlayerQuests == null) return false;
        return Arrays.asList(ModConfig.MobVisuals.enabledSlayerQuests).contains(type);
    }

    /** 指定したスレイヤー種別の有効/無効を切り替える */
    static void setSlayerTypeEnabled(SlayerType type, boolean enabled) {
        if (type == null) return;
        SlayerType[] current = ModConfig.MobVisuals.enabledSlayerQuests != null
                ? ModConfig.MobVisuals.enabledSlayerQuests
                : new SlayerType[0];
        ModConfig.MobVisuals.enabledSlayerQuests = updateArray(current, type, enabled);
    }

    /**
     * 検出した個別の Slayer Boss / Miniboss を表示してよいか判定する。
     *   - slayerOnlyInActiveQuest: クエスト未受注の間は非表示
     *   - slayerMatchActiveType: 受注中のスレイヤーと異なる種類のボス/ミニボスを非表示
     *   - enabledSlayerQuests: 種別ごとの ON/OFF
     */
    static boolean shouldShowSlayerMob(SlayerType mobType) {
        SlayerType active = GameState.Slayer.activeQuest;
        if (ModConfig.MobVisuals.slayerOnlyInActiveQuest && active == null) {
            return false;
        }
        if (ModConfig.MobVisuals.slayerMatchActiveType && active != null && mobType != null && mobType != active) {
            return false;
        }
        if (mobType != null) {
            return isSlayerTypeEnabled(mobType);
        }
        return active == null || isSlayerTypeEnabled(active);
    }

    private static <T> T[] updateArray(T[] array, T item, boolean present) {
        java.util.List<T> list = new java.util.ArrayList<>(Arrays.asList(array));
        if (present) {
            if (!list.contains(item)) list.add(item);
        } else {
            list.remove(item);
        }
        return list.toArray(Arrays.copyOf(array, list.size()));
    }

    // モブ個別設定と機能ごとの全体トグルの両方が ON で、今いるエリアのモブであれば表示する
    default boolean highlight() {
        return ModConfig.MobVisuals.enableHighlight
                && MobVisualStore.highlight(this)
                && visibleNow(this);
    }

    default boolean tracer() {
        return ModConfig.MobVisuals.enableTracer
                && MobVisualStore.tracer(this)
                && visibleNow(this);
    }

    default boolean nameplate() {
        return ModConfig.MobVisuals.enableNameplate
                && MobVisualStore.nameplate(this)
                && visibleNow(this);
    }

    // エリアとキャプチャ済み除外の、3機能に共通する環境条件
    private static boolean visibleNow(MobVisual target) {
        return inOwnArea(target) && !hiddenAsCaptured(target);
    }

    /** どれか1つでも有効なら、そのモブを探す必要がある */
    default boolean anyEnabled() {
        return highlight() || tracer() || nameplate();
    }

    /** Mob Visuals 画面や旧設定移行で使うカテゴリ一覧 */
    enum Category {
        THE_END("The End", "targetsTheEnd", TheEnd.values()),
        SPIDERS_DEN("Spider's Den", "targetsSpidersDen", SpidersDen.values()),
        CRIMSON_ISLE("Crimson Isle", "targetsCrimsonIsle", CrimsonIsle.values()),
        CRYSTAL_HOLLOWS("Crystal Hollows", "targetsCrystalHollows", CrystalHollows.values()),
        MOONGLADE_MARSH("Moonglade Marsh", "targetsMoongladeMarsh", MoongladeMarsh.values()),
        TORRHUS_CANYON("Torrhus Canyon", "targetsTorrhusCanyon", TorrhusCanyon.values()),
        LOTUS_ATOLL("Lotus Atoll", "targetsLotusAtoll", LotusAtoll.values()),
        GLACITE_MINESHAFT("Glacite Mineshaft", "targetsGlaciteMineshaft", GlaciteMineshaft.values()),
        GARDEN("Garden", "targetsGarden", Garden.values()),
        SAFARI_CAVERN("Safari: Cavern", "targetsSafariCavern", SafariCavern.values()),
        SAFARI_FOREST("Safari: Forest", "targetsSafariForest", SafariForest.values()),
        SAFARI_HAUNTED("Safari: Haunted", "targetsSafariHaunted", SafariHaunted.values()),
        SAFARI_ICY("Safari: Icy", "targetsSafariIcy", SafariIcy.values()),
        SEA_CREATURE("Sea Creatures", "targetsSeaCreature", SeaCreature.values()),
        SLAYER("Slayer", "targetsSlayer", Slayer.values());

        private final String displayName;
        private final String legacyConfigKey;
        private final List<MobVisual> mobs;

        Category(String displayName, String legacyConfigKey, MobVisual[] mobs) {
            this.displayName = displayName;
            this.legacyConfigKey = legacyConfigKey;
            this.mobs = List.copyOf(Arrays.asList(mobs));
        }

        public String displayName() {
            return displayName;
        }

        public String legacyConfigKey() {
            return legacyConfigKey;
        }

        public boolean isSafari() {
            return this == SAFARI_CAVERN || this == SAFARI_FOREST
                    || this == SAFARI_HAUNTED || this == SAFARI_ICY;
        }

        public List<MobVisual> mobs() {
            return mobs;
        }

        public MobVisual findByEnumName(String name) {
            if (name == null) return null;
            for (MobVisual mob : mobs) {
                if (((Enum<?>) mob).name().equals(name)) return mob;
            }
            return null;
        }

        /** プレイヤーが現在いる SkyBlock エリアに対応するカテゴリを返す */
        public static Category currentAreaOrDefault() {
            if (GameState.Server.isTheEnd()) return THE_END;
            if (GameState.Server.isSpidersDen()) return SPIDERS_DEN;
            if (GameState.Server.isCrimsonIsle()) return CRIMSON_ISLE;
            if (GameState.Server.isCrystalHollows()) return CRYSTAL_HOLLOWS;
            if (GameState.Server.isMoongladeMarsh()) return MOONGLADE_MARSH;
            if (GameState.Server.isTorrhusCanyon() || GameState.Server.isTorrhusHeights()) return TORRHUS_CANYON;
            if (GameState.Server.isLotusAtoll()) return LOTUS_ATOLL;
            if (GameState.Server.isMineshaft()) return GLACITE_MINESHAFT;
            if (GameState.Server.isGarden()) return GARDEN;
            if (GameState.Server.isSafari()) return SAFARI_CAVERN;
            return THE_END;
        }
    }

    /** The End のモブ */
    enum TheEnd implements MobVisual {
        GOLEM("§6End Stone Protector", 0xFFAA00),
        DRAGON("§dDragon", 0xFF55FF),
        ZEALOT("§5Zealot", 0xAA00AA),
        ZEALOT_BRUISER("§dZealot Bruiser", 0xFF55FF),
        SPECIAL_ZEALOT("§eSpecial Zealot", 0xFFFF55);

        private final String label;
        private final int glowColorRGB;

        TheEnd(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Spider's Den のモブ */
    enum SpidersDen implements MobVisual {
        BROODMOTHER("§cBroodmother", 0xFF5555),
        ARACHNE("§5Arachne", 0xAA00AA),
        ARACHNE_BROOD("§dArachne's Brood", 0xFF55FF);

        private final String label;
        private final int glowColorRGB;

        SpidersDen(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Crimson Isle のモブ */
    enum CrimsonIsle implements MobVisual {
        BARBARIAN_DUKE_X("§cBarbarian Duke X", 0xFF5555),
        BLADESOUL("§8Bladesoul", 0x555555),
        MAGE_OUTLAW("§5Mage Outlaw", 0xAA00AA),
        ASHFANG("§7Ashfang", 0xAAAAAA),
        ASHFANG_FOLLOWER("§8Ashfang Follower", 0x555555),
        ASHFANG_ACOLYTE("§9Ashfang Acolyte", 0x5555FF),
        ASHFANG_UNDERLING("§cAshfang Underling", 0xFF5555),
        MAGMA_BOSS("§6Magma Boss", 0xFFAA00),
        MAGMA_GLARE("§cMagma Glare", 0xFF5555),
        MATCHO("§bMatcho", 0x55FFFF);

        private final String label;
        private final int glowColorRGB;

        CrimsonIsle(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Crystal Hollows のモブ */
    enum CrystalHollows implements MobVisual {
        BOSS_CORLEONE("§dBoss Corleone", 0xFF55FF);

        private final String label;
        private final int glowColorRGB;

        CrystalHollows(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Critter Safari: Cavern のモブ */
    enum SafariCavern implements MobVisual {
        CAVERNFISH("§bCavernfish", 0x55FFFF),
        FLITTER("§eFlitter", 0xFFFF55),
        SHYWORM("§aShyworm", 0x55FF55),
        DRIFTLING("§9Driftling", 0x5555FF),
        CHUCKWALLA("§6Chuckwalla", 0xFFAA00),
        ROCKMITE("§7Rockmite", 0xAAAAAA),
        SCRAPPY("§cScrappy", 0xFF5555),
        SNOOZLE("§dSnoozle", 0xFF55FF),
        GEMZIE("§5Gemzie", 0xAA00AA);

        private final String label;
        private final int glowColorRGB;

        SafariCavern(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Critter Safari: Forest のモブ */
    enum SafariForest implements MobVisual {
        FOXTROT("§cFoxtrot", 0xFF5555),
        BLUEBIRD("§9Bluebird", 0x5555FF),
        HONEYBUG("§eHoneybug", 0xFFFF55),
        TREEFROG("§aTreefrog", 0x55FF55),
        WOODCHUCKER("§8Woodchucker", 0x555555),
        FLUFFLING("§fFluffling", 0xFFFFFF),
        HIDEONFLOOR("§aHideonfloor", 0x55FF55),
        PARAKEET("§aParakeet", 0x55FF55),
        MACAW("§cMacaw", 0xFF5555);

        private final String label;
        private final int glowColorRGB;

        SafariForest(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Critter Safari: Haunted のモブ */
    enum SafariHaunted implements MobVisual {
        AREITA("§5Areita", 0xAA00AA),
        BLOODBAT("§cBloodbat", 0xFF5555),
        DUPLICO("§dDuplico", 0xFF55FF),
        GAZER("§bGazer", 0x55FFFF),
        LITTERBUG("§8Litterbug", 0x555555),
        SOLSNATCHER("§eSolsnatcher", 0xFFFF55),
        GIMMIEGOLD("§6Gimmiegold", 0xFFAA00),
        HIDEONWALL("§5Hideonwall", 0xAA00AA),
        HIDEYHO("§fHideyho", 0xFFFFFF),
        DOOMSPIRAL("§5Doomspiral", 0xAA00AA);

        private final String label;
        private final int glowColorRGB;

        SafariHaunted(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Critter Safari: Icy のモブ */
    enum SafariIcy implements MobVisual {
        BILLYGOAT("§fBillygoat", 0xFFFFFF),
        MANTIS_SHRIMP("§cMantis Shrimp", 0xFF5555),
        NOZZLENOSE("§bNozzlenose", 0x55FFFF),
        POLARIS("§fPolaris", 0xFFFFFF),
        SHUDDERSQUID("§9Shuddersquid", 0x5555FF),
        STRONGARM("§fStrongarm", 0xFFFFFF),
        TEPID("§6Tepid", 0xFFAA00),
        TROODON("§aTroodon", 0x55FF55),
        WUMPA("§bWumpa", 0x55FFFF);

        private final String label;
        private final int glowColorRGB;

        SafariIcy(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Moonglade Marsh のモブ */
    enum MoongladeMarsh implements MobVisual {
        HIDEONLEAF("§aHideonleaf", 0x55FF55),
        CORALOT("§dCoralot", 0xFF55FF),
        MOSSYBIT("§aMossybit", 0x55FF55),
        COD("§7Cod", 0xAAAAAA),
        SALMON("§cSalmon", 0xFF5555),
        JOYDIVE("§bJoydive", 0x55FFFF),
        LUMISQUID("§9Lumisquid", 0x5555FF),
        SHELLWISE("§aShellwise", 0x55FF55),
        SPIKE("§eSpike", 0xFFFF55),
        BIRRIES("§8Birries", 0x555555),
        BAMBULEAF("§fBambuleaf", 0xFFFFFF),
        MOCHIBEAR("§6Mochibear", 0xFFAA00),
        PHANPYRE("§5Phanpyre", 0xAA00AA),
        PHANFLARE("§6Phanflare", 0xFFAA00),
        DREADWING("§cDreadwing", 0xFF5555),
        INVISIBUG("§dInvisibug", 0xFF55FF),
        AZURE("§bAzure", 0x55FFFF),
        VERDANT("§aVerdant", 0x55FF55),
        HEWVER("§6Hewver", 0xFFAA00),
        HONEYHOG("§eHoneyhog", 0xFFFF55),
        HONEYMITE("§5Honeymite", 0xAA00AA),
        MURKBAT("§8Murkbat", 0x555555),
        TIDETOT("§9Tidetot", 0x5555FF),
        CHILL("§bChill", 0x55FFFF),
        STAG_BEETLE("§7Stag Beetle", 0xAAAAAA),
        WOODLOUSE("§aWoodlouse", 0x55FF55);

        private final String label;
        private final int glowColorRGB;

        MoongladeMarsh(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Torrhus Canyon のモブ */
    enum TorrhusCanyon implements MobVisual {
        HIDEONSUN("§eHideonsun", 0xFFFF55),
        BLUE_JAY("§9Blue Jay", 0x5555FF),
        DUSTYBIT("§7Dustybit", 0xAAAAAA),
        SEPIALOT("§6Sepialot", 0xFFAA00),
        GOLDOLOT("§eGoldolot", 0xFFFF55),
        PANGOLIN("§bPangolin", 0x55FFFF),
        BUNBUN("§fBunbun", 0xFFFFFF),
        DRYBARK("§8Drybark", 0x555555),
        FIREFOX("§cFirefox", 0xFF5555),
        GROUNDHOG("§dGroundhog", 0xFF55FF),
        HIVETHIEF("§bHivethief", 0x55FFFF),
        MOUNTAIN_GOAT("§7Mountain Goat", 0xAAAAAA),
        PUCK("§5Puck", 0xAA00AA),
        BEEHEEMOTH("§6Beeheemoth", 0xFFAA00),
        HONEYBUZZ("§eHoneybuzz", 0xFFFF55),
        POLLENDART("§aPollendart", 0x55FF55),
        EMBER("§6Ember", 0xFFAA00),
        SOLAR("§eSolar", 0xFFFF55),
        TIMIL("§dTimil", 0xFF55FF),
        WATER_SNAKE("§9Water Snake", 0x5555FF),
        PARCHED("§6Parched", 0xFFAA00),
        GRIZZLY_BEAR("§6Grizzly Bear", 0xFFAA00),
        QUEEN_ANT("§5Queen Ant", 0xAA00AA),
        ANT("§cAnt", 0xFF5555),
        SNEAKY_TIKI("§aSneaky Tiki", 0x55FF55),
        SHRIEKY_TIKI("§dShrieky Tiki", 0xFF55FF),
        CHEEKY_TIKI("§bCheeky Tiki", 0x55FFFF);

        private final String label;
        private final int glowColorRGB;

        TorrhusCanyon(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * 釣りで湧く Sea Creature のうち、LEGENDARY / MYTHIC のティアと Special の面々。
     *
     * 釣れる場所は種類ごとに決まっているので、そのエリアにいるときだけ対象にする。
     * Basic / Spooky / Shark と水の Hotspot の面々はどのエリアでも釣れるため ANYWHERE にしてある。
     * 色は SkyBlock のレア度の色に合わせている。
     */
    /**
     * Sea Creature を釣れる場所。
     *
     * Basic / Spooky / Shark と水の Hotspot の面々はどのエリアでも釣れるので ANYWHERE。
     * Fiery Scuttler と Ragnarok は溶岩の Hotspot 限定だが、
     * それが湧くのは Crimson Isle だけなので CRIMSON_ISLE にしてある。
     */
    /**
     * Lotus Atoll の Critter。
     *
     * どれも Hunting に紐づいていて、普通の攻撃では倒せない。
     * Sea Creature とは別の面々なので、エリアの enum として分けている
     */
    enum LotusAtoll implements MobVisual {
        LOTUSFISH("§bLotusfish", 0x55FFFF),
        LOTUM("§dLotum", 0xFF55FF),
        TEWTIL("§aTewtil", 0x55FF55),
        FLIPFLOPPER("§6Flipflopper", 0xFFAA00),
        SEASHINE("§eSeashine", 0xFFFF55);

        private final String label;
        private final int glowColorRGB;

        LotusAtoll(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * Glacite Mineshaft のモブ。
     *
     * Littlefoot は見た目だけプレイヤーの NPC 型で、実体名で見分ける
     */
    enum GlaciteMineshaft implements MobVisual {
        LITTLEFOOT("§bLittlefoot", 0x55FFFF);

        private final String label;
        private final int glowColorRGB;

        GlaciteMineshaft(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * Garden に湧く Pest。
     *
     * どれも skull を被せたアーマースタンドで作られていて、
     * 被っているスキンだけで種まで決まる。
     * Earthworm だけは頭と胴体でスキンが違い、頭1つと胴体2つで一体を成す
     */
    enum Garden implements MobVisual {
        FLY("§8Fly", 0x555555),
        FIELD_MOUSE("§7Field Mouse", 0xAAAAAA),
        RAT("§4Rat", 0xAA0000),
        MITE("§cMite", 0xFF5555),
        MOSQUITO("§9Mosquito", 0x5555FF),
        EARTHWORM("§dEarthworm", 0xFF55FF),
        CRICKET("§aCricket", 0x55FF55),
        LOCUST("§eLocust", 0xFFFF55),
        MOTH("§fMoth", 0xFFFFFF),
        LUNAR_MOTH("§1Lunar Moth", 0x0000AA),
        SLUG("§5Slug", 0xAA00AA),
        BEETLE("§3Beetle", 0x00AAAA),
        FIREFLY("§6Firefly", 0xFFAA00),
        DRAGONFLY("§bDragonfly", 0x55FFFF),
        PRAYING_MANTIS("§2Praying Mantis", 0x00AA00);

        private final String label;
        private final int glowColorRGB;

        Garden(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    enum FishingArea {
        ANYWHERE,
        BACKWATER_BAYOU,
        LOTUS_ATOLL,
        MOONGLADE_MARSH,
        TORRHUS_CANYON,
        CRIMSON_ISLE,
        JERRYS_WORKSHOP,
        DWARVEN_MINES,
        FARMING_ISLANDS,
        CRYSTAL_HOLLOWS;

        public boolean isHere() {
            return switch (this) {
                case ANYWHERE -> true;
                case BACKWATER_BAYOU -> GameState.Server.isBackwaterBayou();
                case LOTUS_ATOLL -> GameState.Server.isLotusAtoll();
                case MOONGLADE_MARSH -> GameState.Server.isMoongladeMarsh();
                case TORRHUS_CANYON -> GameState.Server.isTorrhusCanyon();
                case CRIMSON_ISLE -> GameState.Server.isCrimsonIsle();
                case JERRYS_WORKSHOP -> GameState.Server.isJerrysWorkshop();
                case DWARVEN_MINES -> GameState.Server.isDwarvenMines();
                case FARMING_ISLANDS -> GameState.Server.isFarmingIslands();
                case CRYSTAL_HOLLOWS -> GameState.Server.isCrystalHollows();
            };
        }
    }

    enum SeaCreature implements MobVisual {
        // LEGENDARY
        WATER_HYDRA("§6Water Hydra", 0xFFAA00, FishingArea.ANYWHERE),
        ALLIGATOR("§6Alligator", 0xFFAA00, FishingArea.BACKWATER_BAYOU),
        PUDDLE_JUMPER("§6Puddle Jumper", 0xFFAA00, FishingArea.LOTUS_ATOLL),
        THE_LOCH_EMPEROR("§6The Loch Emperor", 0xFFAA00, FishingArea.MOONGLADE_MARSH),
        SILKBREEZE("§6Silkbreeze", 0xFFAA00, FishingArea.TORRHUS_CANYON),
        THUNDER("§6Thunder", 0xFFAA00, FishingArea.CRIMSON_ISLE),
        FIERY_SCUTTLER("§6Fiery Scuttler", 0xFFAA00, FishingArea.CRIMSON_ISLE),
        BLUE_RINGED_OCTOPUS("§6Blue Ringed Octopus", 0xFFAA00, FishingArea.ANYWHERE),
        YETI("§6Yeti", 0xFFAA00, FishingArea.JERRYS_WORKSHOP),
        PHANTOM_FISHER("§6Phantom Fisher", 0xFFAA00, FishingArea.ANYWHERE),
        GREAT_WHITE_SHARK("§6Great White Shark", 0xFFAA00, FishingArea.ANYWHERE),

        // MYTHIC
        TITANOBOA("§dTitanoboa", 0xFF55FF, FishingArea.BACKWATER_BAYOU),
        FROG_PRINCE("§dFrog Prince", 0xFF55FF, FishingArea.LOTUS_ATOLL),
        NESSIE("§dNessie", 0xFF55FF, FishingArea.MOONGLADE_MARSH),
        GIANT_ISOPOD("§dGiant Isopod", 0xFF55FF, FishingArea.TORRHUS_CANYON),
        LORD_JAWBUS("§dLord Jawbus", 0xFF55FF, FishingArea.CRIMSON_ISLE),
        RAGNAROK("§dRagnarok", 0xFF55FF, FishingArea.CRIMSON_ISLE),
        WIKI_TIKI("§dWiki Tiki", 0xFF55FF, FishingArea.ANYWHERE),
        REINDRAKE("§dReindrake", 0xFF55FF, FishingArea.JERRYS_WORKSHOP),
        GRIM_REAPER("§dGrim Reaper", 0xFF55FF, FishingArea.ANYWHERE),

        // Special
        MITHRIL_GRUBBER("§aMithril Grubber", 0x55FF55, FishingArea.DWARVEN_MINES),
        OASIS_SHEEP("§aOasis Sheep", 0x55FF55, FishingArea.FARMING_ISLANDS),
        OASIS_RABBIT("§aOasis Rabbit", 0x55FF55, FishingArea.FARMING_ISLANDS),
        CARROT_KING("§9Carrot King", 0x5555FF, FishingArea.ANYWHERE),
        AGARIMOO("§9Agarimoo", 0x5555FF, FishingArea.ANYWHERE),
        WATER_WORM("§9Water Worm", 0x5555FF, FishingArea.CRYSTAL_HOLLOWS),
        POISONED_WATER_WORM("§9Poisoned Water Worm", 0x5555FF, FishingArea.CRYSTAL_HOLLOWS),
        FLAMING_WORM("§9Flaming Worm", 0x5555FF, FishingArea.CRYSTAL_HOLLOWS),
        LAVA_BLAZE("§5Lava Blaze", 0xAA00AA, FishingArea.CRYSTAL_HOLLOWS),
        LAVA_PIGMAN("§5Lava Pigman", 0xAA00AA, FishingArea.CRYSTAL_HOLLOWS),
        ABYSSAL_MINER("§6Abyssal Miner", 0xFFAA00, FishingArea.CRYSTAL_HOLLOWS),
        PLHLEGBLAST("§dPlhlegblast", 0xFF55FF, FishingArea.CRIMSON_ISLE);

        private final String label;
        private final int glowColorRGB;
        private final FishingArea area;

        SeaCreature(String label, int glowColorRGB, FishingArea area) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
            this.area = area;
        }

        public FishingArea area() {
            return area;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** サイドバーやモブのネームタグから判別するスレイヤーの種類 */
    enum SlayerType {
        REVENANT("Revenant", 0xFF4ADE80,
                new String[]{"Revenant", "Atoned"}),
        TARANTULA("Tarantula", 0xFFF87171,
                new String[]{"Tarantula", "Broodfather", "Conjoined Brood", "Primordial"}),
        SVEN("Sven", 0xFFE2E8F0,
                new String[]{"Sven", "Packmaster", "Pack Enforcer", "Follower Soul", "Alpha Soul", "Enforcer Soul"}),
        VOIDGLOOM("Voidgloom", 0xFFC084FC,
                new String[]{"Voidgloom", "Voidling", "Voidcrazed"}),
        INFERNO("Inferno", 0xFFFB923C,
                new String[]{"Inferno", "Demonlord", "Flare Demon", "Kindleheart", "Burningsoul"}),
        RIFTSTALKER("Riftstalker", 0xFFF43F5E,
                new String[]{"Riftstalker", "Bloodfiend"});

        private final String displayName;
        private final int accentColorARGB;
        private final String[] keywords;

        SlayerType(String displayName, int accentColorARGB, String[] keywords) {
            this.displayName = displayName;
            this.accentColorARGB = accentColorARGB;
            this.keywords = keywords;
        }

        public String displayName() {
            return displayName;
        }

        public int accentColorARGB() {
            return accentColorARGB;
        }

        public static SlayerType fromSidebarBossLine(String plainLine) {
            return fromText(plainLine);
        }

        /** ボス・ミニボスのネームタグ文字列からスレイヤー種別を推定する */
        public static SlayerType fromText(String plainText) {
            if (plainText == null || plainText.isEmpty()) return null;
            for (SlayerType type : values()) {
                for (String keyword : type.keywords) {
                    if (ModConstants.containsIgnoreCase(plainText, keyword)) {
                        return type;
                    }
                }
            }
            return null;
        }
    }

    /** Slayer のボス・ミニボス */
    enum Slayer implements MobVisual {
        SLAYER_BOSS("§4Slayer Boss", 0xAA0000),
        SLAYER_MINIBOSS("§cSlayer Miniboss", 0xFF5555);

        private final String label;
        private final int glowColorRGB;

        Slayer(String label, int glowColorRGB) {
            this.label = label;
            this.glowColorRGB = glowColorRGB;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public int glowColorRGB() {
            return glowColorRGB;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}

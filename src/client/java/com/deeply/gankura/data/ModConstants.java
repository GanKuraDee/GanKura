package com.deeply.gankura.data;

import net.minecraft.core.BlockPos;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ModConstants {

    // HP文字列の先頭に付ける印。サイドバーから取得済みで色コードも含んでいるため、
    // 表示側で数値パース・色付けを行わずそのまま描画することを示す
    public static final String RAW_HEALTH_PREFIX = "RAW:";
    public static final String LOGGER_NAME = "HypixelMod";

    // エリア判定用。値はタブリストの "Area: " 行に出る表示名そのもの
    public static final String GAME_TYPE_SKYBLOCK = "SKYBLOCK";
    public static final String MAP_THE_END = "The End";
    public static final String MAP_SPIDERS_DEN = "Spider's Den";
    public static final String MAP_CRIMSON_ISLE = "Crimson Isle";
    public static final String MAP_CRYSTAL_HOLLOWS = "Crystal Hollows";
    // Critter Safari のエリア名はタブリスト上では "Safari" とだけ表示される
    public static final String MAP_SAFARI = "Safari";
    // シュルカー(Hideon系)が敵として出現するエリア
    public static final String MAP_MOONGLADE_MARSH = "Moonglade Marsh";
    public static final String MAP_TORRHUS_CANYON = "Torrhus Canyon";
    // Torrhus Canyon の高所側。Tiki 系はこちらにも湧く
    public static final String MAP_TORRHUS_HEIGHTS = "Torrhus Heights";
    // Sea Creature の釣り場になるエリア
    public static final String MAP_BACKWATER_BAYOU = "Backwater Bayou";
    public static final String MAP_LOTUS_ATOLL = "Lotus Atoll";
    public static final String MAP_JERRYS_WORKSHOP = "Jerry's Workshop";
    public static final String MAP_DWARVEN_MINES = "Dwarven Mines";
    // Dwarven Mines の奥。Hypixel がここを別のエリア名で載せる場合に備えて持っておく
    public static final String MAP_GLACITE_TUNNELS = "Glacite Tunnels";
    // 潜るたびに作り直される坑道。"Glacite Mineshafts" と書かれることもあるので、
    // 完全一致ではなくこの言葉を含むかどうかで見る
    public static final String MAP_MINESHAFT = "Mineshaft";
    public static final String MAP_FARMING_ISLANDS = "The Farming Islands";
    // サイドバーには "The Garden" と出るが、タブリストの Area 行では "Garden" とだけ書かれる。
    // どちらで来ても拾えるよう、この言葉を含むかどうかで見る
    public static final String MAP_GARDEN = "Garden";

    // タブリスト上で現在地とサーバーIDを載せている行の接頭辞
    public static final String TAB_AREA_PREFIX = "Area:";
    public static final String TAB_SERVER_PREFIX = "Server:";

    // サイドバーのタイトル。"SKYBLOCK CO-OP" のような派生表記があるため部分一致で判定する
    public static final String SIDEBAR_SKYBLOCK_TITLE = "SKYBLOCK";

    // ステージ名
    public static final String STAGE_RESTING = "Resting";
    public static final String STAGE_DORMANT = "Dormant";
    public static final String STAGE_AGITATED = "Agitated";
    public static final String STAGE_DISTURBED = "Disturbed";
    public static final String STAGE_AWAKENING = "Awakening"; // Stage 4
    public static final String STAGE_SUMMONED = "Summoned";   // Stage 5

    // ゴーレム像が出現しているステージ (Stage 1〜5) かどうか
    public static boolean isGolemActiveStage(String stage) {
        return STAGE_DORMANT.equals(stage)
                || STAGE_AGITATED.equals(stage)
                || STAGE_DISTURBED.equals(stage)
                || STAGE_AWAKENING.equals(stage)
                || STAGE_SUMMONED.equals(stage);
    }

    // 正規表現・メッセージ
    // Hypixel側の表記ゆれ（大文字小文字）に対応するため、chat/tabの文言にマッチする正規表現には
    // 基本的に Pattern.CASE_INSENSITIVE を付与する
    public static final Pattern PROTECTOR_PATTERN = Pattern.compile("Protector:\\s*(.+)", Pattern.CASE_INSENSITIVE);

    // ★追加: Broodmother のタブリストスキャン用パターン
    public static final Pattern BROODMOTHER_PATTERN = Pattern.compile("Broodmother:\\s+(.+)", Pattern.CASE_INSENSITIVE);

    // Hypixel側の表記ゆれ ("End Stone Protector" / "Endstone Protector") 両方に対応する共通の名前パターン
    private static final String PROTECTOR_NAME_REGEX = "End ?Stone Protector";

    // エンティティ名でのマッチング用 (EntityHealthScanner, EntityHighlightManager)
    public static final Pattern PROTECTOR_ENTITY_NAME_PATTERN = Pattern.compile(PROTECTOR_NAME_REGEX, Pattern.CASE_INSENSITIVE);

    // Stage 5 (Spawn Timer Start)
    public static final Pattern GOLEM_SPAWN_PATTERN = Pattern.compile(
            "The ground begins to shake as an " + PROTECTOR_NAME_REGEX + " rises from below!", Pattern.CASE_INSENSITIVE);

    // DPS計測用 (Fight Start / End)
    public static final Pattern GOLEM_RISE_PATTERN = Pattern.compile(
            "BEWARE - An " + PROTECTOR_NAME_REGEX + " has risen!", Pattern.CASE_INSENSITIVE);
    public static final Pattern GOLEM_DOWN_PATTERN = Pattern.compile(
            PROTECTOR_NAME_REGEX + " DOWN!", Pattern.CASE_INSENSITIVE);

    // ダメージ取得用 ("Your Damage: 1,234,567 (Position #5)")
    public static final Pattern DAMAGE_PATTERN = Pattern.compile("Your Damage: ([\\d,]+) \\(Position #([\\d,]+)\\)", Pattern.CASE_INSENSITIVE);

    // 1位〜3位のDPS計算 & Loot Quality用
    // "1st Damager - [MVP+] Name - 1,000,000" や "2nd Damager - Name - 800,000" に対応
    public static final Pattern TOP_DAMAGER_PATTERN = Pattern.compile("(1st|2nd|3rd) Damager - (?:.*\\] )?([A-Za-z0-9_]+) - ([\\d,]+)", Pattern.CASE_INSENSITIVE);

    // "Zealots Contributed: 50/100"
    public static final Pattern ZEALOT_PATTERN = Pattern.compile("Zealots Contributed: ([\\d,]+)/100", Pattern.CASE_INSENSITIVE);

    // Crimson Isle ボスの固定スポーン座標
    public static final BlockPos BLADESOUL_POS        = new BlockPos(-295, 83,  -518);
    public static final BlockPos ASHFANG_POS           = new BlockPos(-485, 137, -1016);
    public static final BlockPos MAGMA_BOSS_POS        = new BlockPos(-369, 66,  -805);
    public static final BlockPos MAGE_OUTLAW_POS       = new BlockPos(-181, 106, -860);
    public static final BlockPos BARBARIAN_DUKE_X_POS  = new BlockPos(-537, 117, -905);

    // ゴーレム像の頭(スカル)の座標リスト (Stage 1 時点の Y=5 を基準とし、Stage が 1 上がるごとに Y+1、Stage 5 は Y=9)
    public record GolemSpot(String name, BlockPos pos) {}
    public static final List<GolemSpot> GOLEM_SPOTS = List.of(
            new GolemSpot("Middle Front", new BlockPos(-644, 5, -269)),
            new GolemSpot("Right Front", new BlockPos(-639, 5, -328)),
            new GolemSpot("Right Behind", new BlockPos(-678, 5, -332)),
            new GolemSpot("Left", new BlockPos(-649, 5, -219)),
            new GolemSpot("Middle Behind", new BlockPos(-727, 5, -284)),
            new GolemSpot("Middle Center", new BlockPos(-689, 5, -273))
    );

    // =======================================================
    // ドラゴン関連の正規表現
    // =======================================================
    // 目には普通のものと powerful なものがあり、どちらも同じ文型で流れてくる
    public static final Pattern EYE_PLACED_CHAT_PATTERN = Pattern.compile("placed a (?:powerful )?Summoning Eye! \\((\\d)/8\\)", Pattern.CASE_INSENSITIVE);
    public static final Pattern EYE_PLACED_8_CHAT_PATTERN = Pattern.compile("placed a (?:powerful )?Summoning Eye! Brace yourselves! \\(8/8\\)", Pattern.CASE_INSENSITIVE);
    // 置いたのが自分かどうか。自分の分だけを数えるために見る
    public static final Pattern EYE_PLACED_SELF_PATTERN = Pattern.compile("You placed a (?:powerful )?Summoning Eye!", Pattern.CASE_INSENSITIVE);
    public static final Pattern EYE_RECOVERED_PATTERN = Pattern.compile("You recovered a (?:powerful )?Summoning Eye!", Pattern.CASE_INSENSITIVE);
    public static final Pattern EYE_PLACED_TAB_PATTERN = Pattern.compile("Eyes placed: (\\d)/8", Pattern.CASE_INSENSITIVE);
    public static final Pattern DRAGON_TYPE_TAB_PATTERN = Pattern.compile("Dragon:\\s*\\(?([A-Za-z]+)\\)?", Pattern.CASE_INSENSITIVE);
    public static final Pattern DRAGON_ENTITY_TYPE_PATTERN = Pattern.compile("\\b(Protector|Old|Unstable|Young|Strong|Wise|Superior)\\s+Dragon\\b", Pattern.CASE_INSENSITIVE);
    public static final Pattern DRAGON_SPAWN_PATTERN = Pattern.compile("The .*?(Protector|Old|Unstable|Young|Strong|Wise|Superior) Dragon has spawned!", Pattern.CASE_INSENSITIVE);
    public static final Pattern DRAGON_DOWN_PATTERN = Pattern.compile("([A-Za-z]+) DRAGON DOWN!", Pattern.CASE_INSENSITIVE);
    public static final String DRAGON_EGG_SPAWNED_MSG = "The Dragon Egg has spawned!";

    // =======================================================
    // Arachne (Spider's Den) 関連のメッセージ
    // =======================================================
    public static final String ARACHNE_CALLING_MSG = "placed an Arachne's Calling! Something is awakening! (4/4)"; // Small
    public static final String ARACHNE_CRYSTAL_MSG = "placed an Arachne Crystal! Something is awakening!"; // Big
    public static final String ARACHNE_DOWN_MSG = "ARACHNE DOWN!";
    // このプレフィックスで始まるメッセージが来たら、蜘蛛の巣未検知時の「間もなくスポーン」の合図として使う
    public static final String ARACHNE_BOSS_MSG_PREFIX = "[BOSS] Arachne";
    // 戦闘中・撃破時のセリフもこのプレフィックスに一致してしまうため、Soon判定から除外する
    private static final String[] ARACHNE_EXCLUDED_QUOTES = {
            "No, this is impossible...",
            "I will be back, even stronger!",
            "Stop resisting.",
            "How can this be...what a humiliation.",
            "This isn't the end. You will learn how resourceful spiders are."
    };

    public static boolean isArachneExcludedQuote(String msg) {
        for (String quote : ARACHNE_EXCLUDED_QUOTES) {
            if (containsIgnoreCase(msg, quote)) return true;
        }
        return false;
    }

    // Arachne Crystal(Big)のQuick/Normal Spawn判定用に観測するパーティクルの基準座標(祭壇)
    public static final BlockPos ARACHNE_ALTAR_POS = new BlockPos(-283, 51, -179);
    // Arachneがスポーンすると、この座標に蜘蛛の巣ブロックが出現する(スポーン確定の判定に使用)
    public static final BlockPos ARACHNE_WEB_POS = new BlockPos(-283, 48, -210);

    // スコアボードに「Arachne's Sanctuary」の行がそのまま表示されるので、それを直接検知する
    public static final String AREA_ARACHNES_SANCTUARY = "Arachne's Sanctuary";
    public static final String AREA_MAGMA_CHAMBER = "Magma Chamber";

    // =======================================================
    // Foraging 関連のチャット
    // =======================================================
    /**
     * 通常は木を最後まで切らないと倒せないが、Timber が発動すると途中でも一度に切り倒せる。
     *
     * 文面は木の種類ごとに変わり、他人の Timber でも流れてくる。
     *   "TIMBER! You felled the entire Oak Tree!"
     *   "TIMBER! <player> felled the entire Helix Tree!"
     * 変わらないのは "felled the entire ... Tree!" の部分だけなので、そこだけを見る
     */
    public static final Pattern TREE_FELLED_PATTERN =
            Pattern.compile("felled the entire .*Tree!", Pattern.CASE_INSENSITIVE);
    // 切り倒した木からモブが降ってきたときに流れる。モブ名は複数種類あるのでキャプチャして表示に使う
    public static final Pattern TREE_MOB_FELL_PATTERN =
            Pattern.compile("A (.+?) fell from the Tree!", Pattern.CASE_INSENSITIVE);

    // Critter Capsule を当てた回数の上限。20回以内に必ずキャプチャできる
    public static final int CAPSULE_MAX_THROWS = 20;
    // "You threw a Critter Capsule at the Wumpa!"
    public static final Pattern CAPSULE_THROW_PATTERN =
            Pattern.compile("You threw a Critter Capsule at the (.+?)!", Pattern.CASE_INSENSITIVE);
    public static final String WUMPA_NAME = "Wumpa";
    public static final String DOOMSPIRAL_NAME = "Doomspiral";

    // Forest Biome の Legendary Critter。Birdfeeder に寄ってきた時のメッセージでしか分からない
    public static final String MACAW_ATTRACTED_MSG = "Two Macaws were attracted to the Birdfeeder!";

    // "BEEHEEMOTH! A Beeheemoth has spawned at Torrhus Springs!"
    // Torrhus Canyon のミニボス。湧いた場所はサブエリア名で知らされるので、そこを取り出す
    public static final Pattern BEEHEEMOTH_SPAWN_PATTERN =
            Pattern.compile("A Beeheemoth has spawned at (.+?)!", Pattern.CASE_INSENSITIVE);

    // Wumpa のキャプチャ成功の合図
    public static final String WUMPA_CAPTURED_MSG = "The cave opens up again";

    // Wumpaに敗れた後、戦闘エリアへ戻るための小さな穴。ウェイポイントとして目印を出す
    public static final BlockPos WUMPA_REENTER_POS = new BlockPos(-95, 84, -65);

    // Critter Safari の Fairy Soul(SF-1〜SF-4)。4つのバイオームに1つずつある。
    // 見た目が「名前なし・装備あり」のアーマースタンドで Gazer と同じ作りのため、
    // モブとして拾ってしまわないよう座標で除外する
    public static final List<BlockPos> SAFARI_FAIRY_SOUL_POSITIONS = List.of(
            new BlockPos(5, 106, 18),      // SF-1 Forest
            new BlockPos(-162, 60, 63),    // SF-2 Cavern
            new BlockPos(-75, 40, -32),    // SF-3 Icy
            new BlockPos(40, 63, -14));    // SF-4 Haunted

    // Tiki 系(Sneaky / Shrieky / Cheeky)のスポーン地点。3種とも同じ場所に湧く。
    // 湧いていないと何も見えないため、目印として座標そのものを表示する
    public static final List<BlockPos> TIKI_SPAWN_POSITIONS = List.of(
            new BlockPos(-596, 128, 284), new BlockPos(-735, 128, 268), new BlockPos(-729, 143, 179),
            new BlockPos(-731, 134, 153), new BlockPos(-600, 137, 153), new BlockPos(-614, 124, 281),
            new BlockPos(-667, 133, 263), new BlockPos(-674, 143, 146), new BlockPos(-591, 139, 175),
            new BlockPos(-661, 125, 245), new BlockPos(-687, 131, 219), new BlockPos(-573, 136, 184),
            new BlockPos(-587, 152, 239), new BlockPos(-625, 133, 283), new BlockPos(-700, 132, 288),
            new BlockPos(-714, 135, 290), new BlockPos(-742, 136, 231), new BlockPos(-637, 142, 161),
            new BlockPos(-731, 130, 172), new BlockPos(-759, 125, 245), new BlockPos(-560, 144, 191),
            new BlockPos(-544, 139, 208), new BlockPos(-545, 131, 213), new BlockPos(-603, 172, 231));

    // Doomspiral の儀式。キャンドル4本をともすと出現する。
    // 本数はメッセージ後半の文面から確定させるので、途中を取りこぼしても次の1本で復帰できる
    public static final String DOOMSPIRAL_CANDLE_MSG = "You used the Soothing Incense to light the candle!";
    private static final String[] DOOMSPIRAL_CANDLE_SUFFIXES = {
            "You begin to feel uneasy.",
            "Something is off about this place...",
            "Are you sure you wish to continue?",
            "The ground beneath your feet starts to shift..."
    };
    public static final int DOOMSPIRAL_CANDLE_TOTAL = DOOMSPIRAL_CANDLE_SUFFIXES.length;

    // ともした本数(1〜4)。キャンドルのメッセージでなければ0
    public static int doomspiralCandleCount(String msg) {
        if (!containsIgnoreCase(msg, DOOMSPIRAL_CANDLE_MSG)) return 0;
        for (int i = 0; i < DOOMSPIRAL_CANDLE_SUFFIXES.length; i++) {
            if (containsIgnoreCase(msg, DOOMSPIRAL_CANDLE_SUFFIXES[i])) return i + 1;
        }
        return 0;
    }

    public static final String DOOMSPIRAL_SUMMON_MSG = "Your ritual summoned a Doomspiral into this world";
    // 実際の文面は "The darkness in the Haunted Biome  fades away..." だが、
    // 空白の数が揺れても拾えるよう前半だけを一致条件にする
    public static final String DOOMSPIRAL_CAPTURED_MSG = "The darkness in the Haunted Biome";
    public static final String DOOMSPIRAL_DESPAWN_MSG = "The Doomspiral retreats back underground";

    // Icy Biome に出現する Critter(Wumpa を除く8種)。
    // これらをすべてキャプチャすると Wumpa がスポーンする
    public static final List<String> ICY_BIOME_CRITTERS = List.of(
            "Strongarm", "Tepid", "Polaris", "Shuddersquid",
            "Billygoat", "Mantis Shrimp", "Nozzlenose", "Troodon");

    // "CAUGHT! You cocooned a Zombie!"
    // Cocooning は Critter Safari とは別の仕組みで、どのエリアのモブにも使える。
    // モブ名に "!" は入らないので、最初の "!" までを名前として取る
    public static final Pattern COCOON_CAUGHT_PATTERN =
            Pattern.compile("CAUGHT! You cocooned an? (.+?)!", Pattern.CASE_INSENSITIVE);

    // "  YOU COCOONED YOUR SLAYER BOSS"
    // Slayer Boss はチャット文面にボス名が出ないため、サイドバーの "Slayer Quest" の次行から名前と色を取得する
    public static final Pattern COCOON_SLAYER_PATTERN =
            Pattern.compile("^YOU COCOONED YOUR SLAYER BOSS!?$", Pattern.CASE_INSENSITIVE);

    // "SLAYER BOSS! The ☠ Packmaster Soul spawned!"
    public static final Pattern SLAYER_BOSS_SPAWN_PATTERN =
            Pattern.compile("^\\s*SLAYER BOSS!\\s+(?:The|An?)\\s+(?:☠\\s*)?(.+?)\\s+spawned!\\s*$", Pattern.CASE_INSENSITIVE);

    // "MINIBOSS! A Follower Soul spawned!"
    public static final Pattern SLAYER_MINIBOSS_SPAWN_PATTERN =
            Pattern.compile("^\\s*MINIBOSS!\\s+(?:The|An?)\\s+(?:☠\\s*)?(.+?)\\s+spawned!\\s*$", Pattern.CASE_INSENSITIVE);

    // "VERY RARE DROP! (Shriveled Wasp)" / "CRAZY RARE DROP! (Shriveled Wasp) (+253% ✯ Magic Find)" / "INSANE DROP! (Primordial Eye)"
    // アイテム名自体に括弧を含むケース (例: Enchanted Book (Smite VII)) にも対応するため、末尾の (+...) だけを任意サフィックスとして除外する
    public static final Pattern SLAYER_RARE_DROP_PATTERN =
            Pattern.compile("^\\s*(VERY RARE DROP!|CRAZY RARE DROP!|INSANE DROP!)\\s+\\((.+?)\\)(?:\\s+\\(\\+[^)]*\\))*\\s*$");

    // "CAPTURE! You caught a Troodon and gained a Troodon Shard!"
    // シャードが複数落ちると "gained 2x Troodon Shard!" のように個数表記へ変わるため、
    // 獲得側の文面は個数・冠詞を問わず素通しにし、捕まえた側の名前だけを取る
    public static final Pattern CRITTER_CAPTURE_PATTERN =
            Pattern.compile("CAPTURE! You caught an? (.+?) and gained .+? Shard!", Pattern.CASE_INSENSITIVE);

    // "CAPTURE! You found the Hideyho, and as a reward it gave you 4x Hideyho Shard!"
    // 隠れている Critter は「捕まえた」ではなく「見つけた」の文面になる。
    // シャードの個数は落ちた数で変わるため、獲得側は個数を問わず素通しにする
    public static final Pattern CRITTER_FOUND_PATTERN =
            Pattern.compile("CAPTURE! You found the (.+?), and as a reward it gave you .+? Shard!",
                    Pattern.CASE_INSENSITIVE);

    // キャプチャのメッセージから Critter の呼び名を取る。文面は捕まえ方によって2通りある。
    // どちらにも当てはまらなければ null
    public static String findCapturedCritter(String message) {
        Matcher matcher = CRITTER_CAPTURE_PATTERN.matcher(message);
        if (matcher.find()) return matcher.group(1).trim();

        matcher = CRITTER_FOUND_PATTERN.matcher(message);
        if (matcher.find()) return matcher.group(1).trim();

        return null;
    }

    // キャプチャ表示名から対象の Critter を引く。名前は ICY_BIOME_CRITTERS を唯一の定義とし、
    // Hypixel 側の表記ゆれに備えて大文字小文字は無視する
    public static String findIcyBiomeCritter(String name) {
        if (name == null) return null;
        String trimmed = name.trim();
        for (String critter : ICY_BIOME_CRITTERS) {
            if (critter.equalsIgnoreCase(trimmed)) return critter;
        }
        return null;
    }

    // Critter Safari の Wumpa スポーン告知。
    // 全文は "You hear the sound of massive footsteps echoing through the Icy Biome... What could it be?" だが、
    // 末尾の煽り文が変わっても拾えるよう、核となる部分だけを一致条件にする
    public static final String WUMPA_SPAWN_MSG = "massive footsteps echoing through the Icy Biome";

    /**
     * プレイヤーの発言か。サーバーからの知らせと見分けるために使う。
     *
     * SkyBlock の発言には必ずスカイブロックレベルが先に付き、
     * 逆に "[数字]" で始まるサーバーの知らせは無い。これが一番確かな手掛かりになる。
     *   "[500] [MVP+] Name: text" / "Party > [500] Name: text"
     *
     * レベルが付かない場面(ささやきなど)に備えて、名前とコロンの形も併せて見る。
     * どちらも行頭に限って調べるので、文中にコロンがあるだけの知らせは弾かれない
     */
    public static boolean isPlayerChat(String unformattedMsg) {
        if (unformattedMsg == null) return false;
        // ボスやNPCのセリフも「名前: 中身」の形をしているが、これはサーバー側の知らせ
        if (DIALOGUE_PATTERN.matcher(unformattedMsg).find()) return false;

        return PLAYER_CHAT_LEVEL_PATTERN.matcher(unformattedMsg).find()
                || PLAYER_CHAT_NAME_PATTERN.matcher(unformattedMsg).find();
    }

    // "[BOSS] Arachne: ..." や "[NPC] Jerry: ..." のセリフ
    private static final Pattern DIALOGUE_PATTERN = Pattern.compile("^\\[(?:BOSS|NPC)\\] ");

    // 発言の前に付く、パーティやギルドなどの宛先
    private static final String CHAT_CHANNEL = "^(?:(?:Party|Guild|Co-op|Officer) > |From |To )?";

    // スカイブロックレベル。これで始まるのは発言だけ
    private static final Pattern PLAYER_CHAT_LEVEL_PATTERN =
            Pattern.compile(CHAT_CHANNEL + "\\[\\d+\\] ");

    // 括弧の前置き(レベル・ランク・称号)はいくつ付いても許す
    private static final Pattern PLAYER_CHAT_NAME_PATTERN =
            Pattern.compile(CHAT_CHANNEL + "(?:\\[[^\\]]+\\] )*\\w{1,16}(?: \\[[^\\]]+\\])?: ");

    // Hypixel側の大文字小文字の表記ゆれに対応するための共通ヘルパー
    public static boolean containsIgnoreCase(String source, String target) {
        return source != null && target != null
                && source.toLowerCase(java.util.Locale.ROOT).contains(target.toLowerCase(java.util.Locale.ROOT));
    }

    public static boolean startsWithIgnoreCase(String source, String prefix) {
        return source != null && prefix != null
                && source.toLowerCase(java.util.Locale.ROOT).startsWith(prefix.toLowerCase(java.util.Locale.ROOT));
    }

    // Sanctuary内には「Arachne」を名前に含む雑魚も存在するため、
    // 実際のボス(Lv300 または Lv500)かどうかをレベル表記の有無で判別する
    public static boolean isArachneBossName(String nameStr) {
        return containsIgnoreCase(nameStr, "Arachne")
                && (containsIgnoreCase(nameStr, "Lv300") || containsIgnoreCase(nameStr, "Lv500"));
    }

    // Arachneはダメージを受けると複数体の Arachne's Brood に分裂する。レベル表記(Lv100/Lv200)の有無で判別する
    public static boolean isArachneBroodName(String nameStr) {
        return containsIgnoreCase(nameStr, "Arachne's Brood")
                && (containsIgnoreCase(nameStr, "Lv100") || containsIgnoreCase(nameStr, "Lv200"));
    }
}
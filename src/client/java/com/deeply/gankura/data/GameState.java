package com.deeply.gankura.data;

import net.minecraft.core.BlockPos;

public class GameState {

    public static class Server {
        // id/map はタブリストの "Server: " / "Area: " 行、gametype はサイドバーのタイトルから取得する。
        // 取得元が毎tick読めるため、locraw のように参加時1回きりで取りこぼす心配がない
        public static String id = "Unknown";
        public static String gametype = "Unknown";
        public static String map = "Unknown";

        public static long lastTimePacket = 0;
        public static long lastPacketArrivalMillis = 0;

        public static double tps = 20.0;

        public static boolean isClosing = false;
        public static String closingTime = null;
        public static long lastWorldJoinTime = 0;
        public static long dayTime = 0;

        // 時刻パケットの送信周期。実測したところ、実時間ではなくサーバー Tick 基準で
        // きっちり 20 Tick おきだった(TPS 8 なら 2.5 秒おき、TPS 20 なら 1 秒おきに届く)。
        // 合間を埋めるのはここまでで打ち切る。これより先へ進めても、
        // サーバーが固まっているのか単に遅れているのかを区別できない
        private static final double PACKET_INTERVAL_TICKS = 20.0;

        // TPS の均し具合。1通ごとの値をそのまま使うと表示が跳ねるが、
        // 均しすぎると TPS が動いた直後の見積もりが古いままになる
        private static final double TPS_SMOOTHING = 0.4;

        // 見積もりの巻き戻り止め。前に返した値を覚えておく
        private static double lastEstimate = 0;

        /**
         * 時刻パケット1通ぶんから TPS を測り直す。
         *
         * 20 Tick 進むのに何ミリ秒かかったかが1通ごとに分かるので、
         * 一定時間ぶんを溜める必要はない。溜めるとその間だけ推定が古くなり、
         * カウントダウンの補間もその古い速さで進んでしまう
         */
        public static void updateTps(long gameTime, long arrivalMillis) {
            long deltaTicks = gameTime - lastTimePacket;
            long deltaMillis = arrivalMillis - lastPacketArrivalMillis;

            // 初回とワールド移動直後は、間隔が意味を成さないので測らない
            if (lastPacketArrivalMillis > 0 && deltaTicks > 0 && deltaMillis > 0) {
                double sample = Math.min(20.0, deltaTicks * 1000.0 / deltaMillis);
                tps = tps + (sample - tps) * TPS_SMOOTHING;
            }
        }

        /**
         * いまのサーバー側 Tick の見積もり。
         *
         * クライアントの level.getGameTime() は TPS が落ちても 20/秒で進み続けるので、
         * カウントダウンの目標を置くときも残りを測るときも、必ずこちらを使う。
         * 片方だけクライアントの時計を使うと、その差がそのまま残り時間の誤差になる。
         *
         * パケットとパケットの間は自前で進めるが、その速さは実測の TPS に合わせる。
         * 20 固定にすると TPS が落ちている間だけ進みすぎ、
         * 次のパケットが届いた瞬間に残り時間が巻き戻って見える
         */
        public static double estimatedTicks() {
            long sincePacket = System.currentTimeMillis() - lastPacketArrivalMillis;
            double advanced = Math.min(sincePacket * tps / 1000.0, PACKET_INTERVAL_TICKS);
            double estimate = lastTimePacket + Math.max(0.0, advanced);

            // 進めすぎていた分はパケット到着時に必ず戻るので、そのままだと表示が増える。
            // カウントダウンが増えるのは見ていて分かるほど不自然なので、その場で止める。
            // ただしワールドが変わって Tick が飛んだときは、素直に新しい値へ乗り換える
            if (estimate < lastEstimate && lastEstimate - estimate <= PACKET_INTERVAL_TICKS) {
                return lastEstimate;
            }

            lastEstimate = estimate;
            return estimate;
        }

        /** 目標時刻を置くときの現在 Tick。まだ一度もパケットが来ていなければ、渡した値で代用する */
        public static long estimatedTicks(long fallbackTicks) {
            if (lastPacketArrivalMillis == 0) return fallbackTicks;
            return Math.round(estimatedTicks());
        }

        public static void reset() {
            id = "Unknown"; gametype = "Unknown"; map = "Unknown";
            lastTimePacket = 0; lastPacketArrivalMillis = 0; lastEstimate = 0;
            tps = 20.0; dayTime = 0;
            isClosing = false; closingTime = null;
            lastWorldJoinTime = System.currentTimeMillis();
        }

        // エリア判定はここに集約する。表示名(Area:行の値)が唯一の判定材料なので、
        // Hypixel側の名称が変わった場合もModConstantsの定数1箇所を直せば済むようにしておく
        public static boolean isSkyblock() {
            return ModConstants.GAME_TYPE_SKYBLOCK.equals(gametype);
        }

        public static boolean isTheEnd() {
            return ModConstants.MAP_THE_END.equals(map);
        }

        public static boolean isSpidersDen() {
            return ModConstants.MAP_SPIDERS_DEN.equals(map);
        }

        public static boolean isCrimsonIsle() {
            return ModConstants.MAP_CRIMSON_ISLE.equals(map);
        }

        public static boolean isCrystalHollows() {
            return ModConstants.MAP_CRYSTAL_HOLLOWS.equals(map);
        }

        public static boolean isSafari() {
            return ModConstants.MAP_SAFARI.equals(map);
        }

        public static boolean isMoongladeMarsh() {
            return ModConstants.MAP_MOONGLADE_MARSH.equals(map);
        }

        public static boolean isTorrhusCanyon() {
            return ModConstants.MAP_TORRHUS_CANYON.equals(map);
        }

        public static boolean isTorrhusHeights() {
            return ModConstants.MAP_TORRHUS_HEIGHTS.equals(map);
        }

        public static boolean isBackwaterBayou() {
            return ModConstants.MAP_BACKWATER_BAYOU.equals(map);
        }

        public static boolean isLotusAtoll() {
            return ModConstants.MAP_LOTUS_ATOLL.equals(map);
        }

        public static boolean isJerrysWorkshop() {
            return ModConstants.MAP_JERRYS_WORKSHOP.equals(map);
        }

        public static boolean isDwarvenMines() {
            return ModConstants.MAP_DWARVEN_MINES.equals(map);
        }

        // Dwarven Mines の奥。座標は Dwarven Mines とひと続きだが、
        // Hypixel が別のエリア名で載せてくることがあるので分けて見る
        public static boolean isGlaciteTunnels() {
            return ModConstants.MAP_GLACITE_TUNNELS.equals(map);
        }

        // 潜るたびに作り直される坑道。書かれ方が揺れるので、言葉が入っているかどうかで見る
        public static boolean isMineshaft() {
            return ModConstants.containsIgnoreCase(map, ModConstants.MAP_MINESHAFT);
        }

        public static boolean isFarmingIslands() {
            return ModConstants.MAP_FARMING_ISLANDS.equals(map);
        }

        public static boolean isGarden() {
            return ModConstants.containsIgnoreCase(map, ModConstants.MAP_GARDEN);
        }
    }

    public static class Player {
        public static String locationName = "None";
        public static BlockPos locationPos = null;
        public static String activePetName = "§8Scanning...";

        public static int crimsonStack = 0; public static boolean isCrimsonBold = false;
        public static int terrorStack = 0;  public static boolean isTerrorBold = false;
        public static int hollowStack = 0;  public static boolean isHollowBold = false;
        public static int fervorStack = 0;  public static boolean isFervorBold = false;
        public static int auroraStack = 0;  public static boolean isAuroraBold = false;
        public static long lastArmorStackUpdateTime = 0;

        public static String activePoison = "NONE";
        public static int activePoisonCount = 0;

        // 矢筒で選んでいる矢と、その残り本数。矢が無いときは null
        public static String quiverArrow = null;
        public static int quiverArrowCount = 0;

        // 釣り竿に付けている餌と、その残数。付けていないときは null
        public static String fishingBait = null;
        public static int fishingBaitCount = 0;

        // Ferocity。タブリストから読めていないときは -1
        public static int ferocity = -1;

        // Soulflow。タブリストから読めていないときは -1。
        // 読み込み途中と「ウィジェットに行が無い」とを見分けるため、無いと分かったときだけ missing を立てる
        public static int soulflow = -1;
        public static boolean soulflowWidgetMissing = false;

        public static boolean hasShownDropAlert = false;
        public static boolean isLootScanning = false;

        public static void reset() {
            locationName = "None"; locationPos = null; activePetName = "§8Scanning...";
            crimsonStack = 0; isCrimsonBold = false; terrorStack = 0; isTerrorBold = false;
            hollowStack = 0; isHollowBold = false; fervorStack = 0; isFervorBold = false;
            auroraStack = 0; isAuroraBold = false; lastArmorStackUpdateTime = 0;
            activePoison = "NONE"; activePoisonCount = 0;
            quiverArrow = null; quiverArrowCount = 0;
            fishingBait = null; fishingBaitCount = 0;
            ferocity = -1;
            soulflow = -1; soulflowWidgetMissing = false;
            hasShownDropAlert = false; isLootScanning = false;
        }
    }

    public static class Golem {
        public static String stage = ModConstants.STAGE_RESTING;
        public static boolean isScanning = true;
        // タブリストは揃っているのに End Stone Protector の行が無い。ウィジェットで出していない
        public static boolean widgetMissing = false;
        public static boolean hasRisen = false;
        public static long stage4StartTime = 0;
        public static long stage5TargetTime = 0;
        public static String health = null;
        public static boolean hasAnnouncedDay30 = false;

        public static long fightStartTime = 0; public static long fightEndTime = 0;
        public static long lastFirstPlaceDamage = 0; public static int lastZealotKills = 0;

        public static String top1Name = null; public static long top1Damage = 0;
        public static String top2Name = null; public static long top2Damage = 0;
        public static String top3Name = null; public static long top3Damage = 0;

        public static void reset() {
            stage = ModConstants.STAGE_RESTING; isScanning = true; hasRisen = false; widgetMissing = false;
            stage4StartTime = 0; stage5TargetTime = 0; health = null; hasAnnouncedDay30 = false;
            fightStartTime = 0; fightEndTime = 0; lastFirstPlaceDamage = 0; lastZealotKills = 0;
            top1Name = null; top1Damage = 0; top2Name = null; top2Damage = 0; top3Name = null; top3Damage = 0;
        }
    }

    public static class Dragon {
        public static String eggState = "Scanning...";
        // タブリストは揃っているのに卵・目の行が無い。ウィジェットで出していない
        public static boolean widgetMissing = false;
        public static int eyes = 0;
        public static int playerEyes = 0;
        // 撃破直後にタブリストの "Egg respawning" で playerEyes が 0 に戻る前に、
        // その戦闘で置いた Eye 数を退避して Loot Quality 計算へ渡す
        public static int lastFightPlayerEyes = 0;
        public static String type = null;
        // 撃破直後に type を null に戻すため、直後のダメージ結果で種別別 DPS を記録するための控え
        public static String lastKilledType = null;
        // スコアボードの「Dragon HP: 4,824,217❤」から取得する現在HP(カンマ区切りの生文字列)
        public static String health = null;
        public static long spawnTargetTime = 0;
        public static long lastChatTime = 0;

        public static long fightStartTime = 0; public static long fightEndTime = 0;

        public static String top1Name = null; public static long top1Damage = 0;
        public static String top2Name = null; public static long top2Damage = 0;
        public static String top3Name = null; public static long top3Damage = 0;

        public static void reset() {
            eggState = "Scanning..."; eyes = 0; playerEyes = 0; lastFightPlayerEyes = 0; type = null; lastKilledType = null; health = null; widgetMissing = false;
            spawnTargetTime = 0; lastChatTime = 0; fightStartTime = 0; fightEndTime = 0;
            top1Name = null; top1Damage = 0; top2Name = null; top2Damage = 0; top3Name = null; top3Damage = 0;
        }
    }

    public static class Broodmother {
        public static String stage = "Scanning...";
        // タブリストは揃っているのに Broodmother の行が無い。ウィジェットで出していない
        public static boolean widgetMissing = false;
        public static long stage4StartTime = 0;
        // Stage 4 になる瞬間をこのロビーで見ていたときの、湧く見込みのサーバー Tick。
        // ロビーに入った時点ですでに Stage 4 だったなら、いつ湧くか分からないので 0 のまま
        public static long spawnTargetTick = 0;
        public static String health = null;

        public static void reset() {
            stage = "Scanning...";
            stage4StartTime = 0;
            spawnTargetTick = 0;
            health = null;
            widgetMissing = false;
        }
    }

    public static class Arachne {
        public static boolean isSummoning = false;
        public static long spawnTargetTime = 0; // 目標ワールドTick数 (Golem/Dragonと同様のTPS考慮方式)
        public static boolean inSanctuary = false; // スコアボードに「Arachne's Sanctuary」の行が検出された場合 true
        public static boolean cobwebDetected = false; // 蜘蛛の巣ブロックが基準座標に存在する間 true。これでSpawnedを判定し、エンティティスキャンの実行条件にもなる
        public static boolean webAreaLoaded = false; // 基準座標のチャンクが読み込まれている間 true。falseなら判定不能(Scanning...)
        public static boolean arachneMessageSeen = false; // 「[BOSS] Arachne」で始まるメッセージを検知した間 true(蜘蛛の巣未検知時のSoon表示に使用)
        public static boolean downConfirmed = false; // 「ARACHNE DOWN!」検知で true。次のCalling/Crystalまではチャンク未読み込みでもScanning...にせずReady扱いにする
        public static String health = null;
        public static int broodCount = 0; // Arachne's Brood の残りエンティティ数
        public static String size = null; // Lvl300/Lvl100 なら "Small"、Lvl500/Lvl200 なら "Big"
        public static boolean awaitingCrystalParticles = false; // Arachne Crystal使用後、Quick/Normal判定のパーティクル観測中か
        public static long crystalMessageTime = 0; // Arachne Crystal検知時刻(ミリ秒)
        public static int particleBurstCounter = 0; // 観測中のDUSTパーティクル数
        public static boolean everConfirmed = false; // Sanctuary内で一度でも状態(Ready/Spawning/Spawned)を確定できたか。falseの間はエリア外でUnknown表示
        public static boolean lastConfirmedWasReady = false; // 直近確定した状態がReadyだったか。falseならSpawning/Spawned(エリア外ではSpawned/Killed表示に使う)
        public static void reset() {
            isSummoning = false; spawnTargetTime = 0; inSanctuary = false;
            cobwebDetected = false; webAreaLoaded = false; arachneMessageSeen = false; downConfirmed = false; health = null; broodCount = 0; size = null;
            awaitingCrystalParticles = false; crystalMessageTime = 0; particleBurstCounter = 0;
            everConfirmed = false; lastConfirmedWasReady = false;
        }
    }

    public static class BarbarianDukeX {
        public static boolean isDetected = false;
        public static String health = null;
        public static long respawnEndTime = 0;
        public static void reset() { isDetected = false; health = null; respawnEndTime = 0; }
    }

    public static class Bladesoul {
        public static boolean isDetected = false;
        public static String health = null;
        public static long respawnEndTime = 0;
        public static void reset() { isDetected = false; health = null; respawnEndTime = 0; }
    }

    public static class MageOutlaw {
        public static boolean isDetected = false;
        public static String health = null;
        public static long respawnEndTime = 0;
        public static void reset() { isDetected = false; health = null; respawnEndTime = 0; }
    }

    public static class Ashfang {
        public static boolean isDetected = false;
        public static String health = null;
        public static long respawnEndTime = 0;
        public static void reset() { isDetected = false; health = null; respawnEndTime = 0; }
    }

    public static class AshfangFollower {
        public static boolean isDetected = false;
        public static String health = null;
        public static void reset() { isDetected = false; health = null; }
    }

    public static class AshfangAcolyte {
        public static boolean isDetected = false;
        public static String health = null;
        public static void reset() { isDetected = false; health = null; }
    }

    public static class AshfangUnderling {
        public static boolean isDetected = false;
        public static String health = null;
        public static void reset() { isDetected = false; health = null; }
    }

    public static class MagmaBoss {
        public static boolean isDetected = false;
        public static String health = null;
        // HP HUDのタイトル差し替え。Kill the Magmasフェーズ中のみ非nullになる(nullなら既定の「Magma Boss HP」)
        public static String healthLabel = null;
        // サイドバーに「Magma Chamber」が出ているか(= 戦闘エリア内)。
        // 判定用のフェーズ行が1つも無い状態を「撃破済み」と確定してよいかの前提になる
        public static boolean inArena = false;
        public static long respawnEndTime = 0;
        public static String spawnStatus = null;
        public static void reset() { isDetected = false; health = null; healthLabel = null; inArena = false; respawnEndTime = 0; spawnStatus = null; }
    }

    public static class CrimsonDrop {
        public static boolean isScanning = false;
        public static String killedBoss = null;
        public static boolean hasShownAlert = false;
        public static void reset() { isScanning = false; killedBoss = null; hasShownAlert = false; }
    }

    public static class Warp {
        public static long cooldownEndAt = 0;
        public static String queuedCommand = null;
        public static boolean awaitingConfirmation = false;
        public static long awaitingConfirmationSince = 0;
        public static void reset() { cooldownEndAt = 0; queuedCommand = null; awaitingConfirmation = false; awaitingConfirmationSince = 0; }
    }

    // Doomspiral (Haunted Biome) の儀式の進行状況
    public static class Doomspiral {
        public static final String STATUS_SPAWNING = "Spawning...";
        public static final String STATUS_SPAWNED = "Spawned";
        public static final String STATUS_CAPTURED = "Captured";
        public static final String STATUS_DESPAWNED = "Despawned";

        // ともしたキャンドルの数
        public static int litCandles = 0;
        // 4本ともした後の状態。儀式の途中は null
        public static String status = null;
        // Critter Capsule を当てた回数。湧き直すたびに数え直す
        public static int capsuleHits = 0;

        public static void reset() {
            litCandles = 0;
            status = null;
            capsuleHits = 0;
        }
    }

    // Critter Safari (Icy Biome) のキャプチャ進捗
    public static class CritterSafari {
        public static final String STATUS_SPAWNED = "Spawned";
        public static final String STATUS_CAPTURED = "Captured";

        // キャプチャ済みの Critter 名。バイオームを問わず全 Critter を覚える。
        // Hypixel 側の表記ゆれに備えて小文字で持つ
        private static final java.util.Set<String> captured = new java.util.HashSet<>();
        // Wumpa 自体の状態。8種そろう前は null
        public static String wumpaStatus = null;
        // Critter Capsule を当てた回数。湧き直すたびに数え直す
        public static int wumpaCapsuleHits = 0;

        public static void markCaptured(String critterName) {
            captured.add(capturedKey(critterName));
        }

        // 複数人で狩っていると自分にキャプチャのメッセージが来ないことがあるため、
        // Wumpa のスポーンが確認できた時点で8種そろったものとして扱う
        public static void markAllCaptured() {
            for (String critter : ModConstants.ICY_BIOME_CRITTERS) markCaptured(critter);
        }

        public static boolean isCaptured(String critterName) {
            return captured.contains(capturedKey(critterName));
        }

        // Wumpa の湧き判定に使う、Icy Biome の8種のうちキャプチャ済みの数。
        // 他バイオームの Critter も同じ集合に入れているため、数え上げは8種に絞る
        public static int icyCapturedCount() {
            int count = 0;
            for (String critter : ModConstants.ICY_BIOME_CRITTERS) {
                if (isCaptured(critter)) count++;
            }
            return count;
        }

        private static String capturedKey(String critterName) {
            return critterName.trim().toLowerCase(java.util.Locale.ROOT);
        }

        // Wumpa が湧いていて、まだキャプチャされていない状態か
        public static boolean isWumpaSpawned() {
            return STATUS_SPAWNED.equals(wumpaStatus);
        }

        public static void reset() {
            captured.clear();
            wumpaStatus = null;
            wumpaCapsuleHits = 0;
        }
    }

    public static class Slayer {
        /** サイドバーで進行中のスレイヤークエスト種別 (未受注や Boss slain! / Quest failed! の間は null) */
        public static MobVisual.SlayerType activeQuest = null;
        /** サイドバーに "Slayer Quest" が表示されている間の種別 (Boss slain! 等も含む) */
        public static MobVisual.SlayerType sidebarQuest = null;
        /** 直近に検出されたスレイヤー種別 (クエスト完了直後のドロップ紐付け・HUD表示用) */
        public static MobVisual.SlayerType lastQuest = null;
        /** 最後にサイドバーでスレイヤークエストを確認した時刻(ms)。非スレイヤー時の誤検知防止に使う */
        public static long lastQuestSeenAt = 0;

        public static void reset() {
            activeQuest = null;
            sidebarQuest = null;
            lastQuestSeenAt = 0;
        }
    }

    public static void resetAll() {
        Server.reset();
        Player.reset();
        Golem.reset();
        Dragon.reset();
        Broodmother.reset();
        Arachne.reset();
        BarbarianDukeX.reset();
        Bladesoul.reset();
        MageOutlaw.reset();
        Ashfang.reset();
        AshfangFollower.reset();
        AshfangAcolyte.reset();
        AshfangUnderling.reset();
        MagmaBoss.reset();
        CrimsonDrop.reset();
        CritterSafari.reset();
        Doomspiral.reset();
        Slayer.reset();
        // Warp のクールダウンは /warp 自体がワールド移動を伴うため、resetAll() の対象から除外する
    }
}

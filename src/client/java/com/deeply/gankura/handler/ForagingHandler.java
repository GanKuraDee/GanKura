package com.deeply.gankura.handler;

import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.ModConfig;
import com.deeply.gankura.data.ModConstants;
import com.deeply.gankura.util.NotificationUtils;
import com.deeply.gankura.util.ScoreboardUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;

public class ForagingHandler {

    public static void handleMessage(Component message, String unformattedMsg, Minecraft client) {
        // 木を一度に切り倒せた合図。チャットに埋もれると見逃すのでタイトルで知らせる
        if (ModConfig.Foraging.enableTreeFelledTitle
                && ModConstants.TREE_FELLED_PATTERN.matcher(unformattedMsg).find()) {
            MutableComponent title = Component.literal("TREE FELLED!")
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
            client.execute(() -> NotificationUtils.showTitle(client, title, null));
            return;
        }

        // Cocooning はエリアを問わず使えるので、Critter Safari の判定より先に見る
        if (handleCocoonCatch(message, unformattedMsg, client)) return;

        if (handleBeeheemothSpawn(unformattedMsg, client)) return;

        // Wumpa と Critter のキャプチャは Critter Safari 限定。
        // 他エリアで同じ文言が流れても反応させない
        if (GameState.Server.isSafari()) {
            if (handleWumpaSpawn(unformattedMsg, client)) return;
            if (handleMacawSpawn(unformattedMsg, client)) return;
            if (handleCritterCapture(unformattedMsg)) return;
            // Wumpa のキャプチャ成功。洞窟が開く合図なので、湧いている状態から Captured へ進める
            if (ModConstants.containsIgnoreCase(unformattedMsg, ModConstants.WUMPA_CAPTURED_MSG)) {
                GameState.CritterSafari.wumpaStatus = GameState.CritterSafari.STATUS_CAPTURED;
                GameState.CritterSafari.markCaptured(ModConstants.WUMPA_NAME);
                if (ModConfig.Foraging.enableWumpaCapsuleMessage) {
                    if (ModConfig.Foraging.enableWumpaCapsuleMessage) {
                    announceCapsuleUsage(client, "§b§lWumpa", GameState.CritterSafari.wumpaCapsuleHits);
                }
                }
                return;
            }
            if (handleCapsuleThrow(unformattedMsg)) return;
            if (handleDoomspiral(unformattedMsg, client)) return;
        }

        if (!ModConfig.Foraging.enableTreeMobTitle) return;

        // 切り倒した木からモブが降ってくるパターン。何が降ってきたかが重要なので、
        // モブ名をタイトル本体に、状況説明をサブタイトルに出す
        Matcher matcher = ModConstants.TREE_MOB_FELL_PATTERN.matcher(unformattedMsg);
        if (!matcher.find()) return;

        String mobName = matcher.group(1).trim();
        MutableComponent title = Component.literal(mobName)
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        MutableComponent subtitle = Component.literal("Fell from the Tree!")
                .withStyle(ChatFormatting.YELLOW);
        client.execute(() -> NotificationUtils.showTitle(client, title, subtitle));
    }

    // Cocooning でモブを捕まえた合図。何を捕まえたかが重要なので、
    // チャットのモブ名の色をそのまま引き継いでタイトル本体に、状況説明をサブタイトルに出す。
    // Slayer Boss の場合はチャットに名前が出ないため、サイドバーの Slayer Quest 行から名前と色を取る
    private static boolean handleCocoonCatch(Component message, String unformattedMsg, Minecraft client) {
        Matcher matcher = ModConstants.COCOON_CAUGHT_PATTERN.matcher(unformattedMsg);
        if (matcher.find()) {
            if (ModConfig.Combat.enableCocoonCatchTitle) {
                int start = matcher.start(1);
                int end = matcher.end(1);
                while (start < end && Character.isWhitespace(unformattedMsg.charAt(start))) start++;
                while (end > start && Character.isWhitespace(unformattedMsg.charAt(end - 1))) end--;

                MutableComponent title = sliceStyledBold(message, start, end);
                if (title.getString().isEmpty()) {
                    title = Component.literal(matcher.group(1).trim())
                            .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
                }
                MutableComponent finalTitle = title;
                MutableComponent subtitle = Component.literal("Cocooned!")
                        .withStyle(ChatFormatting.YELLOW);
                client.execute(() -> NotificationUtils.showTitle(client, finalTitle, subtitle));
            }
            return true;
        }

        if (ModConstants.COCOON_SLAYER_PATTERN.matcher(unformattedMsg.trim()).matches()) {
            if (ModConfig.Combat.enableCocoonCatchTitle) {
                client.execute(() -> {
                    MutableComponent title = readSlayerBossTitle(client);
                    MutableComponent subtitle = Component.literal("Cocooned!")
                            .withStyle(ChatFormatting.YELLOW);
                    NotificationUtils.showTitle(client, title, subtitle);
                });
            }
            return true;
        }

        return false;
    }

    // サイドバーの "Slayer Quest" の次の行にあるボス名(例: "§5Sven Packmaster V")を色付き太字で返す。
    // 見つからない場合は "Slayer Boss" にフォールバックする
    private static MutableComponent readSlayerBossTitle(Minecraft client) {
        List<String> lines = ScoreboardUtils.getSidebarLines(client);
        for (int i = 0; i + 1 < lines.size(); i++) {
            if (!"Slayer Quest".equalsIgnoreCase(ScoreboardUtils.stripColor(lines.get(i)).trim())) continue;

            String rawBossLine = lines.get(i + 1);
            String plainBoss = ScoreboardUtils.stripColor(rawBossLine);
            int start = 0;
            int end = plainBoss.length();
            while (start < end && Character.isWhitespace(plainBoss.charAt(start))) start++;
            while (end > start && Character.isWhitespace(plainBoss.charAt(end - 1))) end--;
            if (start < end) {
                MutableComponent styled = sliceStyledBold(Component.literal(rawBossLine), start, end);
                if (!styled.getString().isEmpty()) return styled;
            }
            break;
        }
        return Component.literal("Slayer Boss").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
    }

    // チャット Component から [start, end) の可視文字範囲を元の色付きのまま切り出し、太字を付けて返す。
    // Component の Style と文字列内の § コードのどちらで色が付いていても引き継ぐ
    private static MutableComponent sliceStyledBold(Component message, int start, int end) {
        MutableComponent result = Component.empty();
        int[] cursor = {0};

        message.visitWithoutResult((style, part) -> {
            if (cursor[0] >= end) return FormattedText.STOP_ITERATION;

            Style currentStyle = style;
            StringBuilder buf = new StringBuilder();
            int len = part.length();
            for (int i = 0; i < len; i++) {
                char c = part.charAt(i);
                if (c == '§' && i + 1 < len) {
                    ChatFormatting fmt = ChatFormatting.getByCode(part.charAt(i + 1));
                    if (fmt != null) {
                        if (!buf.isEmpty()) {
                            result.append(Component.literal(buf.toString()).withStyle(currentStyle.withBold(true)));
                            buf.setLength(0);
                        }
                        currentStyle = fmt == ChatFormatting.RESET ? Style.EMPTY : currentStyle.applyFormat(fmt);
                        i++;
                        continue;
                    }
                }
                int pos = cursor[0]++;
                if (pos >= start && pos < end) {
                    buf.append(c);
                }
            }
            if (!buf.isEmpty()) {
                result.append(Component.literal(buf.toString()).withStyle(currentStyle.withBold(true)));
            }
            return cursor[0] >= end ? FormattedText.STOP_ITERATION : Optional.empty();
        }, Style.EMPTY);

        return result;
    }

    // Wumpa のスポーンは足音のメッセージでしか分からないので、見逃さないようタイトルで知らせる
    private static boolean handleWumpaSpawn(String unformattedMsg, Minecraft client) {
        if (!ModConstants.containsIgnoreCase(unformattedMsg, ModConstants.WUMPA_SPAWN_MSG)) return false;

        // Wumpaが湧いた = 8種そろったことが確定する。
        // 他プレイヤーがキャプチャした分はメッセージが来ないので、ここで全種そろった扱いにする
        GameState.CritterSafari.markAllCaptured();
        GameState.CritterSafari.wumpaStatus = GameState.CritterSafari.STATUS_SPAWNED;
        GameState.CritterSafari.wumpaCapsuleHits = 0;

        if (ModConfig.Foraging.enableWumpaSpawnTitle) {
            MutableComponent title = Component.literal("WUMPA SPAWNED!")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
            MutableComponent subtitle = Component.literal("Icy Biome")
                    .withStyle(ChatFormatting.YELLOW);
            client.execute(() -> NotificationUtils.showTitle(client, title, subtitle));
        }
        return true;
    }

    /**
     * Torrhus Canyon のミニボス。湧いた場所がサブエリア名で知らされるので、
     * どこへ向かえばよいかが分かるようにタイトルへ出す。
     *
     * 文面が Beeheemoth 専用で紛れようがないため、エリアでは絞っていない
     */
    private static boolean handleBeeheemothSpawn(String unformattedMsg, Minecraft client) {
        Matcher matcher = ModConstants.BEEHEEMOTH_SPAWN_PATTERN.matcher(unformattedMsg);
        if (!matcher.find()) return false;

        if (ModConfig.Foraging.enableBeeheemothSpawnTitle) {
            String subArea = matcher.group(1).trim();
            MutableComponent title = Component.literal("BEEHEEMOTH!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            MutableComponent subtitle = Component.literal(subArea)
                    .withStyle(ChatFormatting.YELLOW);
            client.execute(() -> NotificationUtils.showTitle(client, title, subtitle));
        }
        return true;
    }

    // Macaw は Birdfeeder に寄ってきたメッセージでしか分からないので、見逃さないようタイトルで知らせる
    private static boolean handleMacawSpawn(String unformattedMsg, Minecraft client) {
        if (!ModConstants.containsIgnoreCase(unformattedMsg, ModConstants.MACAW_ATTRACTED_MSG)) return false;

        if (ModConfig.Foraging.enableMacawSpawnTitle) {
            MutableComponent title = Component.literal("MACAWS ATTRACTED!")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
            MutableComponent subtitle = Component.literal("Forest Biome")
                    .withStyle(ChatFormatting.YELLOW);
            client.execute(() -> NotificationUtils.showTitle(client, title, subtitle));
        }
        return true;
    }

    // Icy Biome の Critter を8種すべてキャプチャすると Wumpa が湧くため、進捗を記録してHUDに出す。
    // 他バイオームのCritterも同じ文面でキャプチャされるので、8種に一致するものだけ拾う
    private static boolean handleCritterCapture(String unformattedMsg) {
        String captured = ModConstants.findCapturedCritter(unformattedMsg);
        if (captured == null) return false;

        // チェックリストは全バイオームの Critter が対象なので、名前をそのまま記録する
        GameState.CritterSafari.markCaptured(captured);

        String critter = ModConstants.findIcyBiomeCritter(captured);
        if (critter == null) return true;

        // Wumpa は1回のSafari入場につき1体しか湧かない。湧いた後もCritter自体は捕まえ続けられるが、
        // それを数え直すと 8/8 (Spawned) の表示が 1/8 に巻き戻ってしまうため、以降は進捗を触らない
        if (GameState.CritterSafari.wumpaStatus != null) return true;

        // 8種そろった時点で Wumpa が湧く。足音のメッセージを待たずに状態を進める
        if (GameState.CritterSafari.icyCapturedCount() >= ModConstants.ICY_BIOME_CRITTERS.size()) {
            GameState.CritterSafari.wumpaStatus = GameState.CritterSafari.STATUS_SPAWNED;
            GameState.CritterSafari.wumpaCapsuleHits = 0;
        }
        return true;
    }

    // Doomspiral の儀式の進行を追う。キャンドルの本数はメッセージの文面から確定させるので、
    // 途中のメッセージを見逃しても次の1本で正しい本数に復帰する
    private static boolean handleDoomspiral(String unformattedMsg, Minecraft client) {
        // Doomspiral も1回のSafari入場につき1体まで。湧いた後にキャンドルをともしても
        // 2体目にはならないので、儀式の進行はスポーン確定後は更新しない
        int candles = ModConstants.doomspiralCandleCount(unformattedMsg);
        if (candles > 0 && GameState.Doomspiral.status != null) return true;
        if (candles > 0) {
            GameState.Doomspiral.litCandles = candles;
            // 4本目をともした時点ではまだ湧いていないので、召喚メッセージが来るまでは Spawning 扱い
            GameState.Doomspiral.status = candles == ModConstants.DOOMSPIRAL_CANDLE_TOTAL
                    ? GameState.Doomspiral.STATUS_SPAWNING
                    : null;
            return true;
        }

        if (ModConstants.containsIgnoreCase(unformattedMsg, ModConstants.DOOMSPIRAL_SUMMON_MSG)) {
            GameState.Doomspiral.litCandles = ModConstants.DOOMSPIRAL_CANDLE_TOTAL;
            GameState.Doomspiral.status = GameState.Doomspiral.STATUS_SPAWNED;
            GameState.Doomspiral.capsuleHits = 0;
            return true;
        }

        if (ModConstants.containsIgnoreCase(unformattedMsg, ModConstants.DOOMSPIRAL_CAPTURED_MSG)) {
            GameState.Doomspiral.status = GameState.Doomspiral.STATUS_CAPTURED;
            GameState.CritterSafari.markCaptured(ModConstants.DOOMSPIRAL_NAME);
            if (ModConfig.Foraging.enableDoomspiralCapsuleMessage) {
                if (ModConfig.Foraging.enableDoomspiralCapsuleMessage) {
                announceCapsuleUsage(client, "§5§lDoomspiral", GameState.Doomspiral.capsuleHits);
            }
            }
            return true;
        }

        // 戦闘に負けると地中へ戻り、この周回ではもうキャプチャできない
        if (ModConstants.containsIgnoreCase(unformattedMsg, ModConstants.DOOMSPIRAL_DESPAWN_MSG)) {
            GameState.Doomspiral.status = GameState.Doomspiral.STATUS_DESPAWNED;
            return true;
        }

        return false;
    }

    // Critter Capsule を当てるたびに1回分数える。20回以内に必ずキャプチャできるので、
    // ネームプレートに残り回数の目安として出す
    private static boolean handleCapsuleThrow(String unformattedMsg) {
        Matcher matcher = ModConstants.CAPSULE_THROW_PATTERN.matcher(unformattedMsg);
        if (!matcher.find()) return false;

        String target = matcher.group(1).trim();
        if (ModConstants.WUMPA_NAME.equalsIgnoreCase(target)) {
            GameState.CritterSafari.wumpaCapsuleHits++;
        } else if (ModConstants.DOOMSPIRAL_NAME.equalsIgnoreCase(target)) {
            GameState.Doomspiral.capsuleHits++;
        }
        return true;
    }

    // キャプチャに何個 Critter Capsule を使ったかをチャットに残す。
    // 投擲のメッセージは戦闘中に流れて埋もれるため、決着した時点で改めて出す
    private static void announceCapsuleUsage(Minecraft client, String coloredName, int hits) {
        String unit = hits == 1 ? "Critter Capsule" : "Critter Capsules";
        MutableComponent message = Component.literal(
                coloredName + " §fcaptured! Used §e" + hits + " §f" + unit + ".");
        client.execute(() -> NotificationUtils.sendSystemChat(client, message));
    }
}

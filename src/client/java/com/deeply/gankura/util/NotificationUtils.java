package com.deeply.gankura.util;

import com.deeply.gankura.data.ModConfig;
import com.deeply.gankura.data.RareDropSound;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

public class NotificationUtils {

    // 括弧の色。名前と同じ青系のまま、彩度も明度も一段深く沈めた鋼色。
    // 名前の彩度を落としてあるぶん、枠まで近い色にすると境目が消えてしまうので、
    // 明度差で「枠と名前」が分かれて見えるところに置いてある
    private static final int BRACKET_COLOR = 0x3E4C70;

    private static final String NAME = "GanKura";
    // 名前のグラデーション。青から水色へ流す。
    // 彩度は落としてあるが、チャットは暗い背景に重なるので明度は下げない。
    // 彩度と明度を一緒に落とすと、ただの灰色に見えてしまう
    private static final int NAME_START_COLOR = 0x8290BF;
    private static final int NAME_END_COLOR = 0xA7DAE4;

    public static MutableComponent getGanKuraPrefix() {
        MutableComponent prefix = Component.literal("[").withStyle(Style.EMPTY.withColor(BRACKET_COLOR));

        for (int i = 0; i < NAME.length(); i++) {
            // 色を持てるのは1文字ずつなので、両端がちょうど始点と終点の色になるように割る
            float ratio = NAME.length() == 1 ? 0f : (float) i / (NAME.length() - 1);
            int color = lerpColor(NAME_START_COLOR, NAME_END_COLOR, ratio);
            prefix.append(Component.literal(String.valueOf(NAME.charAt(i))).withStyle(Style.EMPTY.withColor(color)));
        }

        return prefix.append(Component.literal("] ").withStyle(Style.EMPTY.withColor(BRACKET_COLOR)));
    }

    /** 2色の間。赤緑青それぞれを別々に混ぜる */
    private static int lerpColor(int from, int to, float ratio) {
        int r = lerp((from >> 16) & 0xFF, (to >> 16) & 0xFF, ratio);
        int g = lerp((from >> 8) & 0xFF, (to >> 8) & 0xFF, ratio);
        int b = lerp(from & 0xFF, to & 0xFF, ratio);
        return (r << 16) | (g << 8) | b;
    }

    private static int lerp(int from, int to, float ratio) {
        return Math.round(from + (to - from) * ratio);
    }

    // ドロップ通知でアイテム名を挟む1文字。中身は見えないので何でもよい
    private static final String SPARKLE = "a";

    // レアドロップタイトルの表示時間(単発時は従来通り 5 + 100 + 20 tick)
    private static final int DROP_FADE_IN_TICKS = 5;
    private static final int DROP_STAY_TICKS = 100;
    private static final int DROP_FADE_OUT_TICKS = 20;
    private static final int DROP_TOTAL_TICKS = DROP_FADE_IN_TICKS + DROP_STAY_TICKS + DROP_FADE_OUT_TICKS;
    // 次のレアドロップが待機しているときに切り替えるまでの最短表示時間(2秒)
    private static final int DROP_MIN_STAY_WHEN_QUEUED_TICKS = 40;

    // 同一ボスから複数ドロップしたときにタイトルを上書きで見落とさないよう順番に表示するキュー
    private record DropAlert(Component title, Component subtitle, boolean playSound) {
    }

    private static final Deque<DropAlert> dropAlertQueue = new ArrayDeque<>();
    private static boolean dropTitleActive = false;
    private static int dropTitleElapsedTicks = 0;

    // 複数音で構成されるメロディ(SkyBlock 公式レアドロップ音など)を tick 単位で遅延再生するためのキュー
    private static final class ScheduledSound {
        int ticksLeft;
        final SoundEvent sound;
        final float volume;
        final float pitch;

        ScheduledSound(int ticksLeft, SoundEvent sound, float volume, float pitch) {
            this.ticksLeft = ticksLeft;
            this.sound = sound;
            this.volume = volume;
            this.pitch = pitch;
        }
    }

    private static final class ScheduledTask {
        int ticksLeft;
        final Runnable task;

        ScheduledTask(int ticksLeft, Runnable task) {
            this.ticksLeft = ticksLeft;
            this.task = task;
        }
    }

    private static final List<ScheduledSound> scheduledSounds = new ArrayList<>();
    private static final List<ScheduledTask> scheduledTasks = new ArrayList<>();
    // ALLOW_GAME 中に同期送信すると元メッセージより上に並んでしまうため、次 tick に回すチャット通知キュー
    private static final Deque<Component> deferredSystemChats = new ArrayDeque<>();

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(NotificationUtils::tick);
    }

    public static void resetDropAlerts() {
        dropAlertQueue.clear();
        dropTitleActive = false;
        dropTitleElapsedTicks = 0;
        scheduledSounds.clear();
        scheduledTasks.clear();
        deferredSystemChats.clear();
    }

    private static void tick(Minecraft client) {
        tickScheduledSounds(client);
        tickScheduledTasks(client);
        tickDeferredChats(client);
        tickDropAlerts(client);
    }

    /** 指定 tick 後にクライアントスレッド上で実行する（ワールド切替・ログアウト時に自動キャンセル） */
    public static void runAfterTicks(int delayTicks, Runnable task) {
        if (task == null) return;
        scheduledTasks.add(new ScheduledTask(Math.max(1, delayTicks), task));
    }

    private static void tickScheduledTasks(Minecraft client) {
        if (scheduledTasks.isEmpty()) return;
        if (client.player == null) {
            scheduledTasks.clear();
            return;
        }
        Iterator<ScheduledTask> it = scheduledTasks.iterator();
        while (it.hasNext()) {
            ScheduledTask entry = it.next();
            entry.ticksLeft--;
            if (entry.ticksLeft <= 0) {
                it.remove();
                entry.task.run();
            }
        }
    }

    private static void tickDeferredChats(Minecraft client) {
        if (deferredSystemChats.isEmpty()) return;
        if (client.player == null) {
            deferredSystemChats.clear();
            return;
        }
        while (!deferredSystemChats.isEmpty()) {
            sendSystemChat(client, deferredSystemChats.pollFirst());
        }
    }

    /** 受信チャットより下に並ぶよう、次のクライアント tick でシステムチャットへ出力する */
    public static void sendSystemChatNextTick(Component message) {
        if (message == null) return;
        deferredSystemChats.addLast(deepCopy(message));
    }

    private static void tickScheduledSounds(Minecraft client) {
        if (scheduledSounds.isEmpty()) return;
        if (client.player == null) {
            scheduledSounds.clear();
            return;
        }
        Iterator<ScheduledSound> it = scheduledSounds.iterator();
        while (it.hasNext()) {
            ScheduledSound entry = it.next();
            entry.ticksLeft--;
            if (entry.ticksLeft <= 0) {
                playUiSound(client, entry.sound, entry.volume, entry.pitch);
                it.remove();
            }
        }
    }

    /** 選択中のレアドロップサウンドを再生する。設定画面からの試聴でもそのまま呼べる */
    public static void playRareDropSound(Minecraft client, RareDropSound preset) {
        if (client == null || preset == null) return;
        scheduledSounds.clear();
        for (RareDropSound.Note note : preset.notes()) {
            SoundEvent sound = note.sound();
            if (sound == null) continue;
            if (note.delayTicks() <= 0) {
                playUiSound(client, sound, note.volume(), note.pitch());
            } else {
                scheduledSounds.add(new ScheduledSound(note.delayTicks(), sound, note.volume(), note.pitch()));
            }
        }
    }

    private static void playUiSound(Minecraft client, SoundEvent sound, float volume, float pitch) {
        if (client == null || sound == null) return;
        client.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(sound), pitch, volume));
    }

    /**
     * レアドロップのタイトル・音通知をキューへ積む。
     * 他にレアドロップを表示中でなければ即座に表示し、表示中なら前の表示を 2 秒で切り上げて順に流す
     */
    public static void queueDropAlert(Minecraft client, Component itemName, int count) {
        MutableComponent title = Component.literal("DROP!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        Component subtitle = dropSubtitle(deepCopy(itemName), count);
        queueCustomDropAlert(client, title, subtitle, true);
    }

    /**
     * 任意のメインタイトル・サブタイトルでレアドロップ通知をキューへ積む（Slayer レアドロップ等で使用）。
     */
    public static void queueCustomDropAlert(Minecraft client, Component title, Component subtitle, boolean playSound) {
        DropAlert alert = new DropAlert(deepCopy(title), deepCopy(subtitle), playSound);
        if (!dropTitleActive) {
            showDropAlert(client, alert);
            dropTitleActive = true;
            dropTitleElapsedTicks = 0;
        } else {
            dropAlertQueue.addLast(alert);
        }
    }

    private static void tickDropAlerts(Minecraft client) {
        if (!dropTitleActive) return;
        if (client.player == null) {
            resetDropAlerts();
            return;
        }

        dropTitleElapsedTicks++;
        if (!dropAlertQueue.isEmpty() && dropTitleElapsedTicks >= DROP_MIN_STAY_WHEN_QUEUED_TICKS) {
            DropAlert next = dropAlertQueue.pollFirst();
            showDropAlert(client, next);
            dropTitleElapsedTicks = 0;
            return;
        }
        if (dropTitleElapsedTicks >= DROP_TOTAL_TICKS) {
            dropTitleActive = false;
            dropTitleElapsedTicks = 0;
        }
    }

    private static void showDropAlert(Minecraft client, DropAlert alert) {
        showTitle(client, alert.title(), alert.subtitle(), DROP_FADE_IN_TICKS, DROP_STAY_TICKS, DROP_FADE_OUT_TICKS);
        if (alert.playSound()) {
            playRareDropSound(client, ModConfig.Combat.rareDropSound);
        }
    }

    /**
     * ペットのドロップ通知用テキスト。
     * レアリティ名(太字・レアリティ色) + [Lvl 1] (灰) + ペット名(レアリティ色) の形に組む
     */
    public static MutableComponent petDropText(String rarity, ChatFormatting rarityColor, String petName) {
        return Component.empty()
                .append(Component.literal(rarity + " ").withStyle(rarityColor, ChatFormatting.BOLD))
                .append(Component.literal("[Lvl 1] ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(petName).withStyle(rarityColor));
    }

    /**
     * ドロップ通知の副題。
     *
     * アイテム名と通算数を、まとめてちらつく1文字で挟む
     */
    public static MutableComponent dropSubtitle(Component itemName, int count) {
        TextColor color = rarityColor(itemName);
        return Component.empty()
                .append(sparkle(color))
                .append(Component.literal(" "))
                .append(itemName)
                .append(Component.literal(" #" + count).withStyle(ChatFormatting.GRAY))
                .append(Component.literal(" "))
                .append(sparkle(color));
    }

    private static Component sparkle(TextColor color) {
        return Component.literal(SPARKLE).withStyle(style -> style.withObfuscated(true).withColor(color));
    }

    /**
     * アイテム名に付いている色。Hypixel ではこれがレアリティの色になる。
     *
     * 名前は色ごとに切れた部品の集まりになっていることがあるので、
     * 先に見つかった色を採る。分からなければ null(色を付けない)
     */
    private static TextColor rarityColor(Component itemName) {
        TextColor color = itemName.getStyle().getColor();
        if (color != null) return color;

        for (Component sibling : itemName.getSiblings()) {
            TextColor found = rarityColor(sibling);
            if (found != null) return found;
        }

        // 色コードを文字列のまま持っている場合。最初の1つを見る
        return legacyColor(itemName.getString());
    }

    private static TextColor legacyColor(String text) {
        for (int i = 0; i + 1 < text.length(); i++) {
            if (text.charAt(i) != '\u00a7') continue;

            ChatFormatting formatting = ChatFormatting.getByCode(text.charAt(i + 1));
            if (formatting == null) continue;

            // 色でない装飾コード(太字など)には色が無いので、その場合は次を見る
            TextColor color = TextColor.fromLegacyFormat(formatting);
            if (color != null) return color;
        }
        return null;
    }

    public static void showTitle(Minecraft client, Component title, Component subtitle) {
        showTitle(client, title, subtitle, 5, 70, 20);
    }

    public static void showTitle(Minecraft client, Component title, Component subtitle, int fadeIn, int stay, int fadeOut) {
        if (client.player == null) return;
        // 26.2: Gui.setTimes/setSubtitle/setTitle 廃止 -> Hud に移動
        client.gui.hud.setTimes(fadeIn, stay, fadeOut);
        client.gui.hud.setSubtitle(subtitle != null ? subtitle : Component.empty());
        client.gui.hud.setTitle(title);
    }

    public static void sendSystemChat(Minecraft client, Component message) {
        if (client == null || client.player == null || client.gui == null || client.gui.hud == null) return;
        if (!client.isSameThread()) {
            client.execute(() -> sendSystemChat(client, message));
            return;
        }

        // 接頭辞の括弧の色が本文へ引き継がれないよう、空の親の下に並べる。
        // また、message を再帰的に複製してから渡す。
        // ItemStack#getHoverName() 等の生 Component をそのままチャットへ渡すと、
        // チャットの Component を破壊的に書き換える他 Mod (Click to Translate Chat 等) に
        // 元の ItemStack 側の DataComponents.CUSTOM_NAME まで書き換えられてしまい、
        // クリックパケット生成時の HashedStack ハッシュ化で例外が起きるため
        MutableComponent fullMessage = Component.empty()
                .append(getGanKuraPrefix())
                .append(deepCopy(message));

        // LocalPlayer#sendSystemMessage は ChatListener#handleSystemMessage(..., true) を経由するため、
        // サーバー由来のチャット扱いになり Fabric の ClientReceiveMessageEvents (ALLOW_GAME / MODIFY_GAME 等) が発火する。
        // そのため他 Mod が GanKura の通知をサーバーチャットと誤認して文字列から作り直し、
        // 接頭辞の RGB 色が "<#3E4C70>[" のようなタグ文字列として露出することがある。
        // クライアント自身の通知は ChatComponent#addClientSystemMessage で直接チャット欄に追加し、受信イベントを通さない
        client.gui.hud.getChat().addClientSystemMessage(fullMessage);
    }

    /**
     * Component と子要素を再帰的に複製する。
     * {@link Component#copy()} は子リスト(siblings)の浅いコピーしかしないため、自前で深く複製する
     */
    public static MutableComponent deepCopy(Component component) {
        MutableComponent copy = component.plainCopy().withStyle(component.getStyle());
        for (Component sibling : component.getSiblings()) {
            copy.append(deepCopy(sibling));
        }
        return copy;
    }

    public static void playSound(Minecraft client, SoundEvent sound, float volume, float pitch) {
        if (client.player != null) {
            client.player.playSound(sound, volume, pitch);
        }
    }
}
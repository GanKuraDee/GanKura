package com.deeply.gankura.gui;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.world.level.block.entity.SignTextSlot;

import java.util.List;

/**
 * Hypixel が看板で受け取る入力を、普通の入力欄で受け取る。
 *
 * 看板は Enter で確定できず、長い名前も入りきらない。
 * ここでは Enter で確定でき、幅も自由に取れる。
 * 送る内容は看板と同じなので、サーバー側は違いに気付かない
 */
public class SignInputScreen extends Screen {

    private static final int FIELD_WIDTH = 300;
    private static final int FIELD_HEIGHT = 20;
    private static final int BUTTON_WIDTH = 100;
    // 看板1行に入る上限。これ以上はサーバーが切り捨てる
    private static final int MAX_LENGTH = 384;

    private static final int PROMPT_COLOR = 0xFFA0A0A0;
    // 検索送信後、サーバーから結果画面が届くまで入力画面を残しておく上限 (15 tick = 0.75秒)。
    // Enter 押下直後に画面を null へ閉じると、押しっぱなしの WASD が即座に移動入力へ流れ、
    // Hypixel 側が移動検知で Auction 等の検索結果 GUI をキャンセルしてしまうのを防ぐ
    private static final int MAX_WAIT_TICKS = 15;

    // 書き換える看板
    private final BlockPos pos;
    private final SignTextSlot slot;
    // 看板に書かれていた案内。何を入れる欄なのかを見せる
    private final Component prompt;

    private EditBox input;
    private Button searchButton;
    // 閉じるときに一度だけ送る
    private boolean sent;
    private boolean waitingForServer;
    private int waitTicks;

    public SignInputScreen(BlockPos pos, SignTextSlot slot, Component prompt) {
        super(Component.literal("Search"));
        this.pos = pos;
        this.slot = slot;
        this.prompt = prompt;
    }

    @Override
    protected void init() {
        int centerX = width / 2;
        int centerY = height / 2;
        String previousValue = input != null ? input.getValue() : "";

        input = new EditBox(font, centerX - FIELD_WIDTH / 2, centerY - FIELD_HEIGHT / 2,
                FIELD_WIDTH, FIELD_HEIGHT, prompt);
        input.setMaxLength(MAX_LENGTH);
        input.setValue(previousValue);
        addRenderableWidget(input);

        searchButton = addRenderableWidget(Button.builder(Component.literal("Search"), button -> confirm())
                .bounds(centerX - BUTTON_WIDTH / 2, centerY + FIELD_HEIGHT, BUTTON_WIDTH, FIELD_HEIGHT)
                .build());

        if (waitingForServer) {
            input.setEditable(false);
            searchButton.active = false;
        } else {
            setInitialFocus(input);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (waitingForServer) {
            waitTicks++;
            if (waitTicks >= MAX_WAIT_TICKS) {
                waitingForServer = false;
                onClose();
            }
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (waitingForServer) {
            if (event.isEscape()) {
                waitingForServer = false;
                onClose();
                return true;
            }
            // 結果画面を待っている間の WASD リピート入力などが外へ漏れないようにする
            return true;
        }
        // Enter で確定。看板では出来なかった操作
        if (event.isConfirmation()) {
            confirm();
            return true;
        }
        return super.keyPressed(event);
    }

    private void confirm() {
        if (sent) return;
        send(input.getValue());
        // すぐに画面を閉じず、サーバーが結果 GUI を開くのを短時間待つ。
        // 画面を閉じた瞬間の KeyMapping.setAll() で押しっぱなしの WASD が発火するのを防ぐ
        waitingForServer = true;
        waitTicks = 0;
        if (input != null) {
            input.setEditable(false);
        }
        if (searchButton != null) {
            searchButton.active = false;
        }
        clearFocus();
    }

    @Override
    public void onClose() {
        super.onClose();
        // 画面を閉じた直後に押しっぱなしの移動キーが発火しないよう解放する
        KeyMapping.releaseAll();
    }

    // 看板と同じ形で送る。1行目だけが読まれる
    private void send(String text) {
        if (sent || minecraft == null || minecraft.getConnection() == null) return;

        sent = true;
        minecraft.getConnection().send(
                new ServerboundSignUpdatePacket(pos, List.of(text, "", "", ""), slot));
    }

    @Override
    public void removed() {
        // 確定せずに閉じたときも、看板を閉じたときと同じ扱いにしておく
        send("");
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        graphics.centeredText(font, prompt, width / 2, height / 2 - FIELD_HEIGHT - 12, PROMPT_COLOR);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

package com.deeply.gankura.scanner;

import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.ModConstants;
import com.deeply.gankura.util.ScoreboardUtils;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

public class ArrowPoisonScanner {

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            scan(client);
        });
    }

    private static void scan(Minecraft client) {
        if (client.player == null || client.level == null) return;

        // SKYBLOCK内でのみスキャン
        if (!GameState.Server.isSkyblock()) {
            GameState.Player.activePoison = "NONE";
            GameState.Player.activePoisonCount = 0;
            return;
        }

        String firstFound = "NONE";
        int toxicTotal = 0;
        int twilightTotal = 0;

        // 全てのスロットをホットバー優先(0〜8)の順にカウントしつつ、最初に見つけた種類も記憶する
        for (int i = 0; i < 36; i++) {
            ItemStack stack = client.player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                // Yarn: getName() -> Mojang: getHoverName()
                String name = ScoreboardUtils.stripColor(stack.getHoverName().getString());

                if (ModConstants.containsIgnoreCase(name, "Toxic Arrow Poison")) {
                    if ("NONE".equals(firstFound)) firstFound = "TOXIC";
                    toxicTotal += stack.getCount(); // 個数を加算
                } else if (ModConstants.containsIgnoreCase(name, "Twilight Arrow Poison")) {
                    if ("NONE".equals(firstFound)) firstFound = "TWILIGHT";
                    twilightTotal += stack.getCount(); // 個数を加算
                }
            }
        }

        // 結果をGameStateに反映
        GameState.Player.activePoison = firstFound;
        if ("TOXIC".equals(firstFound)) {
            GameState.Player.activePoisonCount = toxicTotal;
        } else if ("TWILIGHT".equals(firstFound)) {
            GameState.Player.activePoisonCount = twilightTotal;
        } else {
            GameState.Player.activePoisonCount = 0;
        }
    }
}
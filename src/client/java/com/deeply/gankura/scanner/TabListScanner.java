package com.deeply.gankura.scanner;

import com.deeply.gankura.handler.BroodmotherHandler;
import com.deeply.gankura.handler.CommissionWaypointHandler;
import com.deeply.gankura.handler.DragonHandler;
import com.deeply.gankura.handler.GolemHandler;
import com.deeply.gankura.handler.PestSpawnHandler;
import com.deeply.gankura.handler.PetHandler;
import com.deeply.gankura.handler.VisitorHandler;
import com.deeply.gankura.util.ScoreboardUtils;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class TabListScanner {

    private static List<String> previousUnformattedLines = null;
    private static List<String> previousFormattedLines = null;

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> scanTabList(client));
    }

    public static void reset() {
        previousUnformattedLines = null;
        previousFormattedLines = null;
    }

    private static void scanTabList(Minecraft client) {
        if (client.level == null || client.player == null) return;
        ClientPacketListener networkHandler = client.getConnection();
        if (networkHandler == null) return;

        // 26.1.2 における修正ポイント1:
        // getListedPlayers() -> getListedPlayerInfos() への変更
        Collection<PlayerInfo> entries = networkHandler.getListedOnlinePlayers();
        if (entries == null || entries.isEmpty()) return;

        Scoreboard scoreboard = client.level.getScoreboard();
        List<String> unformattedLines = new ArrayList<>();
        List<String> formattedLines = new ArrayList<>();

        for (PlayerInfo entry : entries) {
            // 26.1.2 における修正ポイント2:
            // getName() -> name() (レコード形式のアクセサ)
            String profileName = entry.getProfile().name();
            Component displayName = entry.getTabListDisplayName();
            Component nameText = displayName != null ? displayName : Component.literal(profileName);

            PlayerTeam team = scoreboard.getPlayersTeam(profileName);
            Component decoratedText = team != null ? PlayerTeam.formatNameForTeam(team, nameText) : nameText;

            String legacyStr = ScoreboardUtils.toLegacyString(decoratedText);
            formattedLines.add(legacyStr);
            unformattedLines.add(ScoreboardUtils.stripColor(legacyStr).trim());
        }

        if (previousUnformattedLines != null && previousFormattedLines != null &&
                previousUnformattedLines.equals(unformattedLines) && previousFormattedLines.equals(formattedLines)) {
            return;
        }

        previousUnformattedLines = unformattedLines;
        previousFormattedLines = formattedLines;

        // エリア/サーバーIDは他のハンドラーの判定条件になるため、必ず先に更新する
        LocationScanner.processTabList(unformattedLines);
        FerocityScanner.processTabList(unformattedLines);
        SoulflowScanner.processTabList(unformattedLines);
        CommissionWaypointHandler.processTabList(unformattedLines);
        GolemHandler.processTabList(unformattedLines, client);
        BroodmotherHandler.processTabList(unformattedLines);
        DragonHandler.processTabList(unformattedLines, client);
        PetHandler.processTabList(formattedLines, unformattedLines, client);
        VisitorHandler.processTabList(formattedLines, unformattedLines, client);
        PestSpawnHandler.processTabList(formattedLines, unformattedLines, client);
    }
}
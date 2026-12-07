package com.deeply.gankura.handler;

import com.deeply.gankura.data.GameState;
import com.deeply.gankura.data.ModConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PetHandler {

    // タブリストのペットウィジェットが無いと読めないので、出し方を案内する。
    // 改行で区切り、HUD側で行ごとに描く
    public static final String MISSING_WIDGET_MESSAGE =
            "§cMissing Pet Widget!\n§c(/widget -> Enable Pet Widget)";
    // "(1/3) Loadouts" メニュー左側の Active Pet 表示スロット(3行4列目)
    public static final int LOADOUTS_PET_SLOT = 21;

    public static boolean hasScannedTabList = false;
    // タブリストから最後に観測したペット表記。
    // ペットウィジェットの行そのものが変わったときだけ HUD へ反映することで、
    // クリック/チャット直後の即時反映を古いタブリスト(時刻やPurseの更新等)で巻き戻さないようにする
    private static String lastTabPetValue = null;
    private static boolean hasTabPetValue = false;

    // [Lvl 100] 等のレベル表記があれば名前と合わせて抽出する(HUDにレベルまで表示するため)
    private static final Pattern AUTOPET_SUMMON = Pattern.compile("Autopet equipped your ((?:\\[Lvl \\d+\\] )?.+?)! VIEW RULE", Pattern.CASE_INSENSITIVE);

    // Pets メニューの案内文。押した先が本当に着脱になるかは、これで見分ける。
    // "Left-click to summon!" とも "Click to despawn!" とも書かれるので、後ろだけを見る
    private static final String SUMMON_LINE = "to summon!";
    private static final String DESPAWN_LINE = "to despawn!";

    public static void register() {
    }

    public static void reset() {
        hasScannedTabList = false;
        lastTabPetValue = null;
        hasTabPetValue = false;
        GameState.Player.activePetName = "§8Scanning...";
    }

    // ★復活: チャットからのペット名・色・スキンの直接抽出ロジック
    public static void handleMessage(Component message) {
        if (!GameState.Server.isSkyblock()) return;

        // 1. Componentオブジェクトから色情報(§)を保持した文字列を復元
        String formatted = toLegacyString(message);
        String unformatted = formatted.replaceAll("§[0-9a-fk-or]", "");

        // 2. しまった時の判定
        if (ModConstants.containsIgnoreCase(unformatted, "You despawned your") || ModConstants.containsIgnoreCase(unformatted, "No pet selected")) {
            GameState.Player.activePetName = null;
            return;
        }

        // 3. オートペット装備時の判定 (レベル表記も含めて抽出)
        Matcher autoMatcher = AUTOPET_SUMMON.matcher(unformatted);
        if (autoMatcher.find()) {
            String levelAndName = autoMatcher.group(1).trim();
            setActivePetName(extractPerfectColor(formatted, levelAndName));
        }
    }

    public static void processTabList(List<String> formattedLines, List<String> unformattedLines, Minecraft client) {
        if (!GameState.Server.isSkyblock()) return;
        if (formattedLines.size() < 20) return; // ロード待ち

        for (int i = 0; i < unformattedLines.size(); i++) {
            String unformatted = unformattedLines.get(i);
            String formatted = formattedLines.get(i);

            // タブリストの [Lvl X] {ペット名} をレベル表記ごと抽出
            int bracketIdx = unformatted.indexOf("[Lvl ");
            if (bracketIdx != -1 && unformatted.indexOf("] ", bracketIdx) != -1) {
                String levelAndName = unformatted.substring(bracketIdx).trim();
                String tabPet = normalizePetName(extractPerfectColor(formatted, levelAndName));
                if (!hasTabPetValue || !Objects.equals(lastTabPetValue, tabPet)) {
                    lastTabPetValue = tabPet;
                    hasTabPetValue = true;
                    GameState.Player.activePetName = tabPet;
                }
                hasScannedTabList = true;
                return;
            }
            if (ModConstants.containsIgnoreCase(unformatted, "No pet selected")) {
                if (!hasTabPetValue || lastTabPetValue != null) {
                    lastTabPetValue = null;
                    hasTabPetValue = true;
                    GameState.Player.activePetName = null;
                }
                hasScannedTabList = true;
                return;
            }
        }

        if (hasScannedTabList) return;

        if (System.currentTimeMillis() - GameState.Server.lastWorldJoinTime > 5000) {
            GameState.Player.activePetName = MISSING_WIDGET_MESSAGE;
            hasScannedTabList = true;
        } else {
            GameState.Player.activePetName = "§8Scanning...";
        }
    }

    // Loadoutsメニューのロードアウト切り替えスロットをクリックした瞬間のツールチップから
    // "Pet: [Lvl X] {ペット名}" の行を探し、"Pet: " より後ろの部分だけをレベル表記ごとHUD表示に反映する
    // (ホバーだけでは切り替え先の情報を継続的に読み取れないため、クリックをトリガーとして読み取る)
    public static void processLoadoutsSlotClick(ItemStack stack) {
        if (!GameState.Server.isSkyblock()) return;
        if (stack.isEmpty()) return;

        List<Component> tooltip = Screen.getTooltipFromItem(Minecraft.getInstance(), stack);
        for (Component line : tooltip) {
            if (tryExtractPetLineFromTooltip(line)) return;
        }
    }

    // Loadoutsメニューの Active Pet 表示スロット(スロット21)がサーバーから同期されたときに呼び出される。
    // クリック時のツールチップ読み取りをすり抜けたケースやクールダウン等で切り替えが通らなかった場合でも、
    // サーバー側の確定状態へ追従させる
    public static void onLoadoutsPetSlotSynced(ItemStack stack) {
        if (!GameState.Server.isSkyblock()) return;
        if (stack.isEmpty()) return;

        if (tryExtractPetNameAndLevelLine(stack.getHoverName())) return;

        String hoverPlain = stack.getHoverName().getString();
        if (ModConstants.containsIgnoreCase(hoverPlain, "No Pet")) {
            GameState.Player.activePetName = null;
            return;
        }

        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) return;

        for (Component line : lore.lines()) {
            if (tryExtractPetNameAndLevelLine(line)) return;
            String text = line.getString();
            if (ModConstants.containsIgnoreCase(text, "No Pet Selected")
                    || ModConstants.containsIgnoreCase(text, "No Pet Equipped")) {
                GameState.Player.activePetName = null;
                return;
            }
        }
    }

    // Petsメニューでアイテムを左クリックした瞬間のスロットのツールチップから
    // "[Lvl X] {ペット名}" の行を読み取り、レベル表記まで含めてそのままHUD表示に反映する
    // (Loadoutsと違い名前だけに絞らず、行全体の色付き文字列をそのまま使うことでレベル部分の色も維持する)
    //
    // Loadouts のペット設定画面も見出しが "(1/4) Pets" で同じだが、そちらは切り替え先を
    // 決めるだけで、その場では着かない("Click to select!")。
    // 見出しでは区別できないので、押した先が本当に着脱になるかを案内文で確かめる
    public static void processPetsMenuClick(ItemStack stack) {
        if (!GameState.Server.isSkyblock()) return;
        if (stack.isEmpty()) return;

        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) return;

        boolean summons = false;
        for (Component line : lore.lines()) {
            String text = line.getString();

            // 今着いているペット。押すと外れるので、HUD からも下ろす
            if (text.contains(DESPAWN_LINE)) {
                GameState.Player.activePetName = null;
                return;
            }
            if (text.contains(SUMMON_LINE)) summons = true;
        }
        if (!summons) return;

        if (tryExtractPetNameAndLevelLine(stack.getHoverName())) return;

        for (Component line : lore.lines()) {
            if (tryExtractPetNameAndLevelLine(line)) return;
        }
    }

    private static boolean tryExtractPetNameAndLevelLine(Component line) {
        String formatted = toLegacyString(line);
        String unformatted = formatted.replaceAll("§[0-9a-fk-or]", "");

        if (!ModConstants.containsIgnoreCase(unformatted, "[Lvl ")) return false;
        if (unformatted.indexOf("] ") == -1) return false;

        setActivePetName(formatted);
        return true;
    }

    // "Pet: [Lvl X] {ペット名}" 行から "Pet: " より後ろの部分だけを色付きのまま抽出する
    private static boolean tryExtractPetLineFromTooltip(Component line) {
        String formatted = toLegacyString(line);
        String unformatted = formatted.replaceAll("§[0-9a-fk-or]", "");

        int petIdx = unformatted.indexOf("Pet:");
        if (petIdx == -1) return false;

        String afterPet = unformatted.substring(petIdx + "Pet:".length()).trim();
        if (afterPet.isEmpty()) return false;

        if (afterPet.equalsIgnoreCase("None") || ModConstants.containsIgnoreCase(afterPet, "No pet")) {
            GameState.Player.activePetName = null;
            return true;
        }
        // "Not Set" や "Disabled" のような未設定表記でペット名を上書きしないよう、[Lvl X] を含む行のみ反映する
        if (!ModConstants.containsIgnoreCase(afterPet, "[Lvl ") || afterPet.indexOf("] ") == -1) {
            return false;
        }

        setActivePetName(extractPerfectColor(formatted, afterPet));
        return true;
    }

    /**
     * HUD に出すペット名を控える。
     *
     * お気に入りの星印は、名前を読んだ場所によって付いたり付かなかったりする。
     * 印の文字を決め打ちにすると Hypixel 側の書き換えで外すので、
     * "[Lvl" より前に付いているものは種類を問わず落とす
     */
    private static void setActivePetName(String formatted) {
        GameState.Player.activePetName = normalizePetName(formatted);
    }

    private static String normalizePetName(String formatted) {
        String unformatted = formatted.replaceAll("§[0-9a-fk-or]", "");
        int bracket = unformatted.indexOf("[Lvl ");

        if (bracket <= 0) {
            return formatted.trim();
        }

        // 切り出すと色指定も落ちるので、色は元の並びから拾い直す
        return extractPerfectColor(formatted, unformatted.substring(bracket).trim());
    }

    // 元々の完璧な色抽出ロジック
    private static String extractPerfectColor(String formatted, String targetUnformatted) {
        String unformatted = formatted.replaceAll("§[0-9a-fk-or]", "");
        int targetIdx = unformatted.indexOf(targetUnformatted);
        if (targetIdx == -1) return "§7" + targetUnformatted;

        StringBuilder result = new StringBuilder();
        String currentColor = "§7", startingColor = "§7";
        int unformattedCount = 0;

        for (int i = 0; i < formatted.length(); i++) {
            if (formatted.charAt(i) == '§' && i + 1 < formatted.length()) {
                char code = formatted.charAt(i + 1);
                currentColor = "§" + code;
                if (unformattedCount > targetIdx && unformattedCount < targetIdx + targetUnformatted.length()) {
                    result.append("§").append(code);
                }
                i++;
            } else {
                if (unformattedCount == targetIdx) startingColor = currentColor;
                if (unformattedCount >= targetIdx && unformattedCount < targetIdx + targetUnformatted.length()) {
                    result.append(formatted.charAt(i));
                }
                unformattedCount++;
            }
        }
        return startingColor + result.toString();
    }

    // ★復活: MinecraftのComponentオブジェクトからレガシーなカラーコード(§)を再構築するヘルパーメソッド
    private static String toLegacyString(Component text) {
        StringBuilder sb = new StringBuilder();
        text.visit((style, part) -> {
            TextColor color = style.getColor();
            if (color != null) {
                Integer rgb = color.getValue();
                for (ChatFormatting f : ChatFormatting.values()) {
                    TextColor legacy = TextColor.fromLegacyFormat(f);
                    if (legacy != null && legacy.getValue() == rgb) {
                        sb.append(f);
                        break;
                    }
                }
            }
            if (style.isObfuscated()) sb.append("§k");
            if (style.isBold()) sb.append("§l");
            if (style.isStrikethrough()) sb.append("§m");
            if (style.isUnderlined()) sb.append("§n");
            if (style.isItalic()) sb.append("§o");

            sb.append(part);
            return java.util.Optional.empty();
        }, Style.EMPTY);
        return sb.toString();
    }
}
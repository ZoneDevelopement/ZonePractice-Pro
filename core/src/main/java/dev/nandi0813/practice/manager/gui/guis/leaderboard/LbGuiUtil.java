package dev.nandi0813.practice.manager.gui.guis.leaderboard;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.division.Division;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.leaderboard.Leaderboard;
import dev.nandi0813.practice.manager.leaderboard.LeaderboardManager;
import dev.nandi0813.practice.manager.leaderboard.types.LbMainType;
import dev.nandi0813.practice.manager.leaderboard.types.LbSecondaryType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.queue.QueueModes;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.ItemCreateUtil;
import dev.nandi0813.practice.util.StringUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public enum LbGuiUtil {
    ;

    private static final int SHOW_PLAYERS = 10;

    private static Component parseColor(String raw) {
        if (raw == null || raw.isEmpty()) return Component.empty();
        return ZonePractice.getMiniMessage()
                .deserialize(StringUtil.legacyToMiniMessage(raw))
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private static List<Component> parseColorLore(List<String> lore) {
        return lore.stream().map(LbGuiUtil::parseColor).collect(Collectors.toList());
    }

    // if it says not used don't listen to it, buggy
    public static ItemStack createProfileStatItem(Profile profile, Player opener) {
        String playerName = profile.getPlayer().getName();
        if (playerName == null) playerName = "Unknown";

        ItemStack itemStack = ItemCreateUtil.getPlayerHead(profile.getPlayer());
        ItemMeta itemMeta = itemStack.getItemMeta();

        String displayName;
        List<String> lore = new ArrayList<>();

        if (opener.equals(profile.getPlayer())) {
            for (String line : GUIFile.getStringList("GUIS.STATISTICS.SELECTOR.ICONS.OWN-PLAYER-STATS.LORE"))
                lore.add(line.replace("%player%", playerName));
            displayName = GUIFile.getString("GUIS.STATISTICS.SELECTOR.ICONS.OWN-PLAYER-STATS.NAME")
                    .replace("%player%", playerName);
        } else {
            for (String line : GUIFile.getStringList("GUIS.STATISTICS.SELECTOR.ICONS.PLAYER-STATS.LORE"))
                lore.add(line.replace("%target%", playerName));
            displayName = GUIFile.getString("GUIS.STATISTICS.SELECTOR.ICONS.PLAYER-STATS.NAME")
                    .replace("%target%", playerName);
        }

        itemMeta.displayName(parseColor(displayName));
        itemMeta.lore(parseColorLore(lore));
        ItemCreateUtil.hideItemFlags(itemMeta);
        itemStack.setItemMeta(itemMeta);
        return itemStack;
    }

    public static GUIItem createLadderStatItem(Profile profile, NormalLadder ladder) {
        boolean canRanked = QueueModes.canRanked(ladder);
        GUIItem guiItem = GUIFile.getGuiItem("GUIS.STATISTICS.PLAYER-STATISTICS.ICONS."
                + (QueueModes.canUnranked(ladder) && canRanked
                        ? "UNRANKED-RANKED-STATS"
                        : canRanked ? "RANKED-LADDER-STATS" : "UNRANKED-LADDER-STATS"));
        guiItem.setLore(QueueModes.filterLore(guiItem.getLore()));

        switch (ladder.getWeightClass()) {
            case RANKED:
            case UNRANKED_AND_RANKED:
                guiItem.replace(
                        "%elo%",
                        String.valueOf(profile.getStats().getLadderStat(ladder).getElo()));
                break;
        }

        String divisionName = profile.getStats().getDivision() != null
                ? Common.mmToNormal(profile.getStats().getDivision().getFullName())
                : "<red>N/A";
        String divisionShort = profile.getStats().getDivision() != null
                ? Common.mmToNormal(profile.getStats().getDivision().getShortName())
                : "<red>N/A";

        guiItem.replace("%ladder%", ladder.getDisplayName())
                .replace(
                        "%unranked_wins%",
                        String.valueOf(profile.getStats().getLadderStat(ladder).getUnRankedWins()))
                .replace(
                        "%unranked_losses%",
                        String.valueOf(profile.getStats().getLadderStat(ladder).getUnRankedLosses()))
                .replace(
                        "%unranked_w/l_ratio%",
                        String.valueOf(profile.getStats().getLadderRatio(ladder, false)))
                .replace(
                        "%ranked_wins%",
                        String.valueOf(profile.getStats().getLadderStat(ladder).getRankedWins()))
                .replace(
                        "%ranked_losses%",
                        String.valueOf(profile.getStats().getLadderStat(ladder).getRankedLosses()))
                .replace("%ranked_w/l_ratio%", String.valueOf(profile.getStats().getLadderRatio(ladder, true)))
                .replace(
                        "%overall_w/l_ratio%", String.valueOf(profile.getStats().getOverallRatio(ladder)))
                .replace("%division%", divisionName)
                .replace("%division_short%", divisionShort);

        if (ladder.getIcon() != null) guiItem.setBaseItem(ladder.getIcon());
        return guiItem;
    }

    public static ItemStack createProfileAllStatItem(Profile profile) {
        ItemStack itemStack = ItemCreateUtil.getPlayerHead(profile.getPlayer());
        ItemMeta itemMeta = itemStack.getItemMeta();
        List<String> lore = new ArrayList<>();

        String divisionName = profile.getStats().getDivision() != null
                ? Common.mmToNormal(profile.getStats().getDivision().getFullName())
                : "<red>N/A";
        String divisionShort = profile.getStats().getDivision() != null
                ? Common.mmToNormal(profile.getStats().getDivision().getShortName())
                : "<red>N/A";

        for (String line :
                QueueModes.filterLore(GUIFile.getStringList("GUIS.STATISTICS.PLAYER-STATISTICS.ICONS.ALL-STAT.LORE"))) {
            lore.add(line.replace(
                            "%unranked_wins%", String.valueOf(profile.getStats().getWins(false)))
                    .replace(
                            "%unranked_losses%",
                            String.valueOf(profile.getStats().getLosses(false)))
                    .replace(
                            "%unranked_w/l_ratio%",
                            String.valueOf(profile.getStats().getRatio(false)))
                    .replace("%ranked_wins%", String.valueOf(profile.getStats().getWins(true)))
                    .replace(
                            "%ranked_losses%", String.valueOf(profile.getStats().getLosses(true)))
                    .replace(
                            "%ranked_w/l_ratio%",
                            String.valueOf(profile.getStats().getRatio(true)))
                    .replace("%global_wins%", String.valueOf(profile.getStats().getGlobalWins()))
                    .replace(
                            "%global_losses%", String.valueOf(profile.getStats().getGlobalLosses()))
                    .replace("%w/l_ratio%", String.valueOf(profile.getStats().getGlobalRatio()))
                    .replace("%global_elo%", String.valueOf(profile.getStats().getGlobalElo()))
                    .replace("%division%", divisionName)
                    .replace("%division_short%", divisionShort));
        }

        String name = GUIFile.getString("GUIS.STATISTICS.PLAYER-STATISTICS.ICONS.ALL-STAT.NAME")
                .replace("%player%", Objects.requireNonNull(profile.getPlayer().getName()));
        itemMeta.displayName(parseColor(name));
        itemMeta.lore(parseColorLore(lore));
        itemStack.setItemMeta(itemMeta);
        return itemStack;
    }

    /** Top 10 item of a ladder, or of the global leaderboard when the ladder is null. */
    public static ItemStack createLbItem(LbSecondaryType type, NormalLadder ladder) {
        boolean global = ladder == null;
        String path = "GUIS.STATISTICS." + type.name() + "-LEADERBOARD.ICONS." + (global ? "GLOBAL" : "LADDER")
                + "-LEADERBOARD.";
        String statPlaceholder =
                "%" + (global ? "global_" : "ladder_") + type.name().toLowerCase(Locale.ROOT) + "%";
        Leaderboard leaderboard =
                LeaderboardManager.getInstance().searchLB(global ? LbMainType.GLOBAL : LbMainType.LADDER, type, ladder);

        List<String> lore = new ArrayList<>();
        if (leaderboard == null) {
            lore.addAll(GUIFile.getStringList(path + "LORE.NO-LEADERBOARD"));
        } else {
            List<String> topStrings = getTopLines(leaderboard.getList(), path, statPlaceholder);
            for (String line : GUIFile.getStringList(path + "LORE.LEADERBOARD")) {
                if (line.contains("%top%")) lore.addAll(topStrings);
                else lore.add(line);
            }
        }

        String name = GUIFile.getString(path + "NAME").replace("%number%", String.valueOf(SHOW_PLAYERS));
        if (global) return buildItem(new ItemStack(Material.valueOf(GUIFile.getString(path + "MATERIAL"))), name, lore);
        return buildItem(ladder.getIcon(), name.replace("%ladder%", ladder.getDisplayName()), lore);
    }

    private static List<String> getTopLines(Map<OfflinePlayer, Integer> list, String path, String statPlaceholder) {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<OfflinePlayer, Integer> entry : list.entrySet()) {
            if (lines.size() >= SHOW_PLAYERS) break;
            OfflinePlayer player = entry.getKey();
            Profile profile = ProfileManager.getInstance().getProfiles().get(player.getUniqueId());
            if (player.getName() == null || profile == null) continue;

            Division division = profile.getStats().getDivision();
            lines.add(GUIFile.getString(path + "LORE.FORMAT")
                    .replace("%number%", String.valueOf(lines.size() + 1))
                    .replace("%division%", division != null ? Common.mmToNormal(division.getFullName()) : "")
                    .replace("%division_short%", division != null ? Common.mmToNormal(division.getShortName()) : "")
                    .replace("%player%", player.getName())
                    .replace(statPlaceholder, String.valueOf(entry.getValue())));
        }
        while (lines.size() < SHOW_PLAYERS)
            lines.add(
                    GUIFile.getString(path + "LORE.FORMAT-NULL").replace("%number%", String.valueOf(lines.size() + 1)));
        return lines;
    }

    public static ItemStack getCacheInfoItem() {
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray><st>------------------------");
        lore.add("<gray>This leaderboard automatically");
        lore.add("<gray>updates every <yellow>5 minutes<gray>.");
        lore.add("");
        lore.add("<gray>Last update: <green>Recently");
        lore.add("<gray>Next update: <yellow>Within 5 minutes");
        lore.add("<dark_gray><st>------------------------");
        return buildItem(new ItemStack(Material.CLOCK), "<yellow>Auto-Update Info", lore);
    }

    // Item building helpers
    /** Builds an ItemStack from an existing icon with a parsed name and lore. */
    private static ItemStack buildItem(ItemStack icon, String name, List<String> lore) {
        ItemStack item = icon != null ? icon.clone() : new ItemStack(Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(parseColor(name));
            meta.lore(parseColorLore(lore));
            ItemCreateUtil.hideItemFlags(meta);
            item.setItemMeta(meta);
        }
        return item;
    }
}

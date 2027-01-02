package dev.nandi0813.practice.util.placeholderapi;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.division.DivisionManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.interfaces.Team;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.match.util.TeamUtil;
import dev.nandi0813.practice.manager.fight.util.PlayerUtil;
import dev.nandi0813.practice.manager.inventory.InventoryUtil;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.leaderboard.Leaderboard;
import dev.nandi0813.practice.manager.leaderboard.LeaderboardManager;
import dev.nandi0813.practice.manager.leaderboard.types.LbMainType;
import dev.nandi0813.practice.manager.leaderboard.types.LbSecondaryType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.group.Group;
import dev.nandi0813.practice.manager.queue.Queue;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.manager.queue.QueueModes;
import java.util.ArrayList;
import java.util.Map;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Relational;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class PlayerExpansion extends PlaceholderExpansion implements Relational {

    private final String identifier;

    public PlayerExpansion(String identifier) {
        this.identifier = identifier;
    }

    @Override
    public @NotNull String getIdentifier() {
        return identifier;
    }

    @Override
    public @NotNull String getAuthor() {
        return "Nandi0813";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.1";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if ("ping".equalsIgnoreCase(params)) {
            Player onlinePlayer = player.getPlayer();
            return onlinePlayer != null ? String.valueOf(PlayerUtil.getPing(onlinePlayer)) : "N/A";
        }

        if ("nametag_color".equalsIgnoreCase(params)) {
            return resolveNametagColor(player);
        }

        if ("queue_ladder".equalsIgnoreCase(params)) {
            Player onlinePlayer = player.getPlayer();
            Queue queue = onlinePlayer != null ? QueueManager.getInstance().getQueue(onlinePlayer) : null;
            return queue != null ? queue.getCyclingSidebarLadder() : "";
        }

        if ("player_head".equalsIgnoreCase(params)) {
            return player.getName() != null ? "<head:" + player.getName() + ">" : "";
        }

        if ("opponent_head".equalsIgnoreCase(params)) {
            Player onlinePlayer = player.getPlayer();
            Match match = onlinePlayer != null ? MatchManager.getInstance().getLiveMatchByPlayer(onlinePlayer) : null;
            Player opponent = match instanceof Duel duel ? duel.getOppositePlayer(onlinePlayer) : null;
            return opponent != null ? "<head:" + opponent.getName() + ">" : "";
        }

        if (isDisabledModePlaceholder(params)) return "";

        final Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return null;

        if (params.startsWith("match_ladder_")) {
            return resolveLadderPlaceholder(
                    profile, getMatchLadder(player), params.substring("match_ladder_".length()));
        }
        if (params.startsWith("best_ladder_")) {
            return resolveLadderPlaceholder(profile, getBestLadder(profile), params.substring("best_ladder_".length()));
        }

        String[] input = params.split("_");
        if (input.length == 0) return null;

        switch (input[0]) {
            case "group":
                if (input.length == 1) return null;

                Group group = profile.getGroup();
                if (group == null) return null;

                switch (input[1]) {
                    case "name":
                        if (input.length == 2) return group.getDisplayName();
                        break;
                    case "prefix":
                        if (input.length == 2)
                            return ZonePractice.getMiniMessage().serialize(group.getPrefix());
                        break;
                    case "suffix":
                        if (input.length == 2)
                            return ZonePractice.getMiniMessage().serialize(group.getSuffix());
                        break;
                    case "limit":
                        if (input.length == 2) return null;

                        switch (input[2]) {
                            case "u":
                                return Group.format(group.getUnrankedLimit());
                            case "r":
                                return Group.format(group.getRankedLimit());
                        }
                        break;
                }
                break;
            case "in":
                if (input.length == 1) return null;

                switch (input[1]) {
                    case "queue":
                        if (input.length == 2) {
                            return String.valueOf(
                                    QueueManager.getInstance().getQueues().size());
                        } else {
                            if (input.length != 3) return null;

                            NormalLadder ladder = LadderManager.getInstance().getLadder(input[2]);
                            if (ladder == null) return null;

                            return String.valueOf(QueueManager.getInstance().getQueueSize(ladder));
                        }
                    case "fight":
                        if (input.length == 2) {
                            return String.valueOf(MatchManager.getInstance().getPlayerInMatchSize());
                        } else {
                            if (input.length != 3) return null;

                            NormalLadder ladder = LadderManager.getInstance().getLadder(input[2]);
                            if (ladder == null) return null;

                            return String.valueOf(MatchManager.getInstance().getPlayerInMatchSize(ladder));
                        }
                }
                break;
            case "division":
                if (input.length == 1) return null;
                if (profile.getStats().getDivision() == null) return null;

                switch (input[1]) {
                    // division_weight
                    case "weight":
                        return String.valueOf(DivisionManager.getInstance()
                                .getDivisionWeight(profile.getStats().getDivision()));
                    // division_short
                    case "short":
                        return profile.getStats().getDivision().getShortName();
                    // division_full
                    case "full":
                        return profile.getStats().getDivision().getFullName();
                }
                break;
            case "kills":
                if (input.length != 2) break;

                // kills_global
                if (input[1].equals("global"))
                    return String.valueOf(profile.getStats().getKills());
                break;
            case "deaths":
                if (input.length != 2) break;

                // deaths_global
                if (input[1].equals("global"))
                    return String.valueOf(profile.getStats().getDeaths());
                break;
            case "killstreak":
                // killstreak
                if (input.length == 1) return String.valueOf(profile.getStats().getKillStreak());
                if (input.length < 3 || !input[1].equals("best")) break;

                switch (input[2]) {
                    // killstreak_best_global
                    case "global":
                        if (input.length == 3)
                            return String.valueOf(profile.getStats().getBestKillStreak());
                        break;
                    // killstreak_best_ladder_<ladder>
                    case "ladder":
                        if (input.length != 4) return null;

                        NormalLadder ladder = LadderManager.getInstance().getLadder(input[3]);
                        if (ladder == null) return null;

                        return String.valueOf(
                                profile.getStats().getLadderStat(ladder).getBestKillStreak());
                }
                break;
            case "wins":
                if (input.length == 1) return null;

                switch (input[1]) {
                    case "ranked":
                        if (input.length == 2) {
                            // wins_ranked
                            return String.valueOf(profile.getStats().getWins(true));
                        }
                        break;
                    case "unranked":
                        if (input.length == 2) {
                            // wins_unranked
                            return String.valueOf(profile.getStats().getWins(false));
                        }
                        break;
                    case "global":
                        if (input.length == 2) {
                            // wins_global
                            return String.valueOf(profile.getStats().getGlobalWins());
                        } else if (input.length == 3) {
                            switch (input[2]) {
                                // wins_global_u
                                case "u":
                                    return String.valueOf(profile.getStats().getWins(false));
                                // wins_global_r
                                case "r":
                                    return String.valueOf(profile.getStats().getWins(true));
                            }
                        }
                        break;
                    case "ladder":
                        if (input.length != 4) return null;

                        NormalLadder ladder = LadderManager.getInstance().getLadder(input[2]);
                        if (ladder == null) return null;

                        switch (input[3]) {
                            // wins_ladder_<ladder>_u
                            case "u":
                                return String.valueOf(
                                        profile.getStats().getLadderStat(ladder).getUnRankedWins());
                            // wins_ladder_<ladder>_r
                            case "r":
                                if (ladder.isRanked())
                                    return String.valueOf(profile.getStats()
                                            .getLadderStat(ladder)
                                            .getRankedWins());
                                break;
                        }
                        break;
                }
                break;
            case "losses":
                if (input.length == 1) return null;

                switch (input[1]) {
                    case "ranked":
                        if (input.length == 2) {
                            // losses_ranked
                            return String.valueOf(profile.getStats().getLosses(true));
                        }
                        break;
                    case "unranked":
                        if (input.length == 2) {
                            // losses_unranked
                            return String.valueOf(profile.getStats().getLosses(false));
                        }
                        break;
                    case "global":
                        if (input.length == 2) {
                            // losses_global
                            return String.valueOf(profile.getStats().getGlobalLosses());
                        } else if (input.length == 3) {
                            switch (input[2]) {
                                // losses_global_u
                                case "u":
                                    return String.valueOf(profile.getStats().getLosses(false));
                                // losses_global_r
                                case "r":
                                    return String.valueOf(profile.getStats().getLosses(true));
                            }
                        }
                        break;
                    case "ladder":
                        if (input.length != 4) return null;

                        NormalLadder ladder = LadderManager.getInstance().getLadder(input[2]);
                        if (ladder == null) return null;

                        switch (input[3]) {
                            // losses_ladder_<ladder>_u
                            case "u":
                                return String.valueOf(
                                        profile.getStats().getLadderStat(ladder).getUnRankedLosses());
                            // losses_ladder_<ladder>_r
                            case "r":
                                if (ladder.isRanked())
                                    return String.valueOf(profile.getStats()
                                            .getLadderStat(ladder)
                                            .getRankedLosses());
                                break;
                        }
                        break;
                }
                break;
            case "kdr":
                if (input.length != 2) break;

                // kdr_global
                if (input[1].equals("global"))
                    return String.valueOf(profile.getStats().getGlobalKdr());
                break;
            case "winrate":
                if (input.length != 2) break;

                switch (input[1]) {
                    // winrate_global
                    case "global":
                        return String.valueOf(profile.getStats().getGlobalWinrate());
                    // winrate_ranked
                    case "ranked":
                        return String.valueOf(profile.getStats().getWinrate(true));
                    // winrate_unranked
                    case "unranked":
                        return String.valueOf(profile.getStats().getWinrate(false));
                }
                break;
            case "elo":
                if (input.length == 1) return null;

                switch (input[1]) {
                    // elo_global
                    case "global":
                        if (input.length == 2)
                            return String.valueOf(profile.getStats().getGlobalElo());
                        break;
                    // elo_ladder_<ladder>
                    case "ladder":
                        if (input.length != 3) return null;

                        NormalLadder ladder = LadderManager.getInstance().getLadder(input[2]);
                        if (ladder == null || !ladder.isRanked()) return null;

                        return String.valueOf(
                                profile.getStats().getLadderStat(ladder).getElo());
                }
                break;
            case "lb":
                if (input.length == 1) return null;

                Leaderboard leaderboard;
                Map<OfflinePlayer, Integer> list;
                OfflinePlayer lbPlayer;
                int rank;

                switch (input[1]) {
                    case "global":
                        // lb_global_<wins|elo>_position
                        if (input.length == 4 && input[3].equals("position")) {
                            return switch (input[2]) {
                                case "wins" ->
                                    resolvePosition(
                                            LeaderboardManager.getInstance()
                                                    .searchLB(LbMainType.GLOBAL, LbSecondaryType.WIN, null),
                                            player);
                                case "elo" ->
                                    resolvePosition(
                                            LeaderboardManager.getInstance()
                                                    .searchLB(LbMainType.GLOBAL, LbSecondaryType.ELO, null),
                                            player);
                                default -> null;
                            };
                        }

                        if (input.length != 5) return null;

                        try {
                            rank = Integer.parseInt(input[3]);
                            if (rank < 1 || rank > 10) return null;
                        } catch (NumberFormatException e) {
                            return null;
                        }

                        leaderboard = switch (input[2]) {
                            case "wins" ->
                                LeaderboardManager.getInstance().searchLB(LbMainType.GLOBAL, LbSecondaryType.WIN, null);
                            case "elo" ->
                                LeaderboardManager.getInstance().searchLB(LbMainType.GLOBAL, LbSecondaryType.ELO, null);
                            default -> null;
                        };

                        if (leaderboard == null) return null;
                        list = leaderboard.getList();
                        if (list.size() < rank) return null;

                        lbPlayer = new ArrayList<>(list.keySet()).get(rank - 1);

                        switch (input[4]) {
                            // lb_global_wins_<1-10>_k || lb_global_elo_<1-10>_k
                            case "k":
                                return lbPlayer.getName();
                            // lb_global_wins_<1-10>_v || lb_global_elo_<1-10>_v
                            case "v":
                                return String.valueOf(list.get(lbPlayer));
                        }
                        break;
                    case "ladder":
                        // lb_ladder_<ladder>_<wins|elo>_position
                        if (input.length == 5 && input[4].equals("position")) {
                            NormalLadder ladder = LadderManager.getInstance().getLadder(input[2]);
                            if (ladder == null) return null;

                            return switch (input[3]) {
                                case "wins" ->
                                    resolvePosition(
                                            LeaderboardManager.getInstance()
                                                    .searchLB(LbMainType.LADDER, LbSecondaryType.WIN, ladder),
                                            player);
                                case "elo" ->
                                    resolvePosition(
                                            LeaderboardManager.getInstance()
                                                    .searchLB(LbMainType.LADDER, LbSecondaryType.ELO, ladder),
                                            player);
                                default -> null;
                            };
                        }

                        if (input.length != 6) return null;

                        try {
                            rank = Integer.parseInt(input[4]);
                            if (rank < 1 || rank > 10) return null;
                        } catch (NumberFormatException e) {
                            return null;
                        }

                        NormalLadder ladder = LadderManager.getInstance().getLadder(input[2]);
                        if (ladder == null) return null;

                        leaderboard = switch (input[3]) {
                            case "wins" ->
                                LeaderboardManager.getInstance()
                                        .searchLB(LbMainType.LADDER, LbSecondaryType.WIN, ladder);
                            case "elo" ->
                                LeaderboardManager.getInstance()
                                        .searchLB(LbMainType.LADDER, LbSecondaryType.ELO, ladder);
                            default -> null;
                        };

                        if (leaderboard == null) return null;
                        list = leaderboard.getList();
                        if (list.size() < rank) return null;

                        lbPlayer = new ArrayList<>(list.keySet()).get(rank - 1);

                        switch (input[5]) {
                            // lb_ladder_<ladder>_wins_<1-10>_k || lb_ladder_<ladder>_elo_<1-10>_k
                            case "k":
                                return lbPlayer.getName();
                            // lb_ladder_<ladder>_wins_<1-10>_v || lb_ladder_<ladder>_elo_<1-10>_v
                            case "v":
                                return String.valueOf(list.get(lbPlayer));
                        }
                        break;
                }
                break;
            case "ffa":
                if (input.length == 2) return null;

                FFAArena ffaArena = ArenaManager.getInstance().getFFAArena(input[1]);
                if (ffaArena == null) return null;

                FFA ffa = ffaArena.getFfa();
                if (ffa != null && ffa.isOpen()) {
                    if (input.length != 3) return null;

                    switch (input[2]) {
                        case "players":
                            return String.valueOf(ffa.getPlayers().size());
                        case "spectators":
                            return String.valueOf(ffa.getSpectators().size());
                    }
                }
                break;
        }

        return null;
    }

    /** True for ranked/unranked placeholders whose queue mode is disabled; they resolve to an empty string. */
    static boolean isDisabledModePlaceholder(String params) {
        boolean ranked = QueueModes.rankedEnabled();
        boolean unranked = QueueModes.unrankedEnabled();
        if (ranked && unranked) return false;

        String[] in = params.split("_");
        if (!unranked && isModePlaceholder(in, "unranked", "u")) return true;
        if (ranked) return false;

        if (isModePlaceholder(in, "ranked", "r") || params.startsWith("best_ladder_")) return true;
        if (params.startsWith("match_ladder_")) {
            String suffix = params.substring("match_ladder_".length());
            return suffix.equals("elo") || suffix.equals("division_full") || suffix.equals("division_short");
        }
        return switch (in[0]) {
            case "elo" -> true;
            case "lb" ->
                (in.length > 2 && in[1].equals("global") && in[2].equals("elo"))
                        || (in.length > 3 && in[1].equals("ladder") && in[3].equals("elo"));
            default -> false;
        };
    }

    private static boolean isModePlaceholder(String[] in, String mode, String suffix) {
        if (in.length < 2) return false;
        return switch (in[0]) {
            case "group" -> in.length == 3 && in[1].equals("limit") && in[2].equals(suffix);
            case "wins", "losses" ->
                (in.length == 2 && in[1].equals(mode))
                        || (in.length == 3 && in[1].equals("global") && in[2].equals(suffix))
                        || (in.length == 4 && in[1].equals("ladder") && in[3].equals(suffix));
            case "winrate" -> in.length == 2 && in[1].equals(mode);
            default -> false;
        };
    }

    private String resolveLadderPlaceholder(Profile profile, NormalLadder ladder, String suffix) {
        if (!suffix.equals("name")
                && !suffix.equals("elo")
                && !suffix.equals("division_full")
                && !suffix.equals("division_short")) return null;
        if (ladder == null) return "";
        if (suffix.equals("name")) return ladder.getDisplayName();
        if (!ladder.isRanked()) return "";

        int elo = profile.getStats().getLadderStat(ladder).getElo();
        if (suffix.equals("elo")) return String.valueOf(elo);

        var division = DivisionManager.getInstance().getDivisionByElo(elo);
        if (division == null) return "";
        return suffix.equals("division_full") ? division.getFullName() : division.getShortName();
    }

    private String resolvePosition(Leaderboard leaderboard, OfflinePlayer player) {
        if (leaderboard == null) return "";
        int position = leaderboard.positionOf(player.getUniqueId());
        return position > 0 ? String.valueOf(position) : "";
    }

    private NormalLadder getMatchLadder(OfflinePlayer player) {
        Player onlinePlayer = player.getPlayer();
        if (onlinePlayer == null || !onlinePlayer.isOnline()) return null;

        Match match = MatchManager.getInstance().getLiveMatchByPlayer(onlinePlayer);
        return match != null && match.getLadder() instanceof NormalLadder normalLadder ? normalLadder : null;
    }

    private NormalLadder getBestLadder(Profile profile) {
        NormalLadder bestLadder = null;
        int bestElo = Integer.MIN_VALUE;
        for (NormalLadder ladder : LadderManager.getInstance().getLadders()) {
            if (!ladder.isEnabled() || !ladder.isRanked()) continue;

            var stats = profile.getStats().getLadderStat(ladder);
            if (stats.getRankedWins() <= 0 && stats.getRankedLosses() <= 0) continue;

            int elo = stats.getElo();
            if (bestLadder == null
                    || elo > bestElo
                    || (elo == bestElo && ladder.getName().compareToIgnoreCase(bestLadder.getName()) < 0)) {
                bestLadder = ladder;
                bestElo = elo;
            }
        }
        return bestLadder;
    }

    @Override
    public String onPlaceholderRequest(Player one, Player two, String params) {
        if ("match_color".equalsIgnoreCase(params)) {
            return resolveMatchColor(one, two);
        }
        if (!"nametag_color".equalsIgnoreCase(params) || two == null) {
            return null;
        }
        return resolveNametagColor(two);
    }

    private String resolveMatchColor(Player one, Player two) {
        if (one == null || two == null) return "";
        Match match = MatchManager.getInstance().getLiveMatchByPlayer(one);
        if (match == null || match != MatchManager.getInstance().getLiveMatchByPlayer(two)) return "";
        // Bot identities have no profile, and TeamUtil.isInSameTeam dereferences both profiles.
        if (!one.equals(two)
                && (ProfileManager.getInstance().getProfile(one) == null
                        || ProfileManager.getInstance().getProfile(two) == null)) return "";
        boolean ally = one.equals(two) || TeamUtil.isInSameTeam(one, two);
        return ConfigManager.getString(ally ? "MATCH-SETTINGS.MATCH-COLOR.ALLY" : "MATCH-SETTINGS.MATCH-COLOR.ENEMY");
    }

    private String resolveNametagColor(OfflinePlayer offlinePlayer) {
        if (offlinePlayer == null) {
            return null;
        }

        Player onlinePlayer = offlinePlayer.getPlayer();
        if (onlinePlayer != null) {
            Match match = MatchManager.getInstance().getLiveMatchByPlayer(onlinePlayer);
            if (match instanceof Team teamMatch) {
                TeamEnum team = teamMatch.getTeam(onlinePlayer);
                if (team != null && team != TeamEnum.FFA) {
                    return team.getColorMM();
                }
            }
        }

        Profile profile = ProfileManager.getInstance().getProfile(offlinePlayer);
        if (profile == null) {
            return null;
        }

        String playerName = offlinePlayer.getName() == null ? "" : offlinePlayer.getName();
        NamedTextColor lobbyColor =
                InventoryUtil.getLobbyNametag(profile, playerName, onlinePlayer).getScoreboardNameColor();
        return "<" + lobbyColor.toString().toLowerCase() + ">";
    }
}

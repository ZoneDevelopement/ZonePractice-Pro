package dev.nandi0813.practice.command.practice.arguments;

import dev.nandi0813.practice.manager.api.ApiEventUtil;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.division.DivisionManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.statistics.LadderStats;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class EloArg {

    private static final String PATH = "COMMAND.PRACTICE.ARGUMENTS.ELO.";

    private EloArg() {}

    /** {@code /practice elo reset <player> <ladder|*>} and {@code /practice elo set <player> <ladder|*> <number>} */
    public static void run(CommandSender sender, String label, String[] args) {
        final boolean reset = args.length == 4 && args[1].equalsIgnoreCase("reset");
        if (!reset && !(args.length == 5 && args[1].equalsIgnoreCase("set"))) {
            for (String line : LanguageManager.getList(PATH + "COMMAND-HELP"))
                Common.sendMMMessage(sender, line.replace("%label%", label));
            return;
        }

        if (!Common.checkPermission(
                sender,
                reset ? "zpp.practice.elo.default" : "zpp.practice.elo.specific",
                "COMMAND.PRACTICE.NO-PERMISSION")) return;

        // Only the console can change offline players.
        final Profile target = sender instanceof Player
                ? ProfileManager.getInstance().getProfile(Bukkit.getPlayer(args[2]))
                : ProfileManager.getInstance()
                        .getProfile(ServerManager.getInstance().resolvePlayer(args[2]));
        if (target == null) {
            Common.sendLang(sender, PATH + "TARGET-OFFLINE", "%target%", args[2]);
            return;
        }

        final String name = target.getPlayer().getName();
        if (sender instanceof Player
                && sender != target.getPlayer().getPlayer()
                && target.getPlayer().isOp()
                && ConfigManager.getBoolean("ADMIN-SETTINGS.OP-BYPASS-ELO-CHANGE")) {
            Common.sendLang(sender, PATH + "TARGET-OP", "%target%", name);
            return;
        }

        int elo = LadderManager.getDEFAULT_ELO();
        if (!reset) {
            try {
                elo = Integer.parseInt(args[4]);
            } catch (NumberFormatException exception) {
                elo = -1;
            }
            if (elo < 0) {
                Common.sendLang(sender, PATH + "INVALID-NUMBER");
                return;
            }
        }

        final String eloPlaceholder = reset ? "%defaultElo%" : "%newElo%";
        if (args[3].equals("*")) {
            for (NormalLadder ladder : LadderManager.getInstance().getLadders())
                if (ladder.isRanked()) setElo(target, ladder, elo);

            Common.sendLang(
                    sender,
                    PATH + (reset ? "ALL-LADDER-ELO-RESET" : "ALL-LADDER-ELO-SET"),
                    "%target%",
                    name,
                    eloPlaceholder,
                    String.valueOf(elo));
            return;
        }

        final NormalLadder ladder = LadderManager.getInstance().getLadder(args[3]);
        if (ladder == null) {
            Common.sendLang(sender, PATH + "LADDER-NOT-EXISTS", "%ladder%", args[3]);
            return;
        }

        setElo(target, ladder, elo);
        Common.sendLang(
                sender,
                PATH + (reset ? "SPECIFIC-LADDER-ELO-RESET" : "SPECIFIC-LADDER-ELO-SET"),
                "%target%",
                name,
                "%ladder%",
                ladder.getDisplayName(),
                eloPlaceholder,
                String.valueOf(elo));
    }

    public static List<String> tabComplete(Player player, String[] args) {
        final boolean canReset = player.hasPermission("zpp.practice.elo.default");
        final boolean canSet = player.hasPermission("zpp.practice.elo.specific");

        if (args.length == 2) {
            final List<String> arguments = new ArrayList<>();
            if (canReset) arguments.add("reset");
            if (canSet) arguments.add("set");
            return Common.startingWith(args[1], arguments.stream());
        }

        if (!(canReset && args[1].equalsIgnoreCase("reset")) && !(canSet && args[1].equalsIgnoreCase("set")))
            return new ArrayList<>();
        if (args.length == 3)
            return Common.startingWith(
                    args[2], Bukkit.getOnlinePlayers().stream().map(Player::getName));
        if (args.length == 4)
            return Common.startingWith(
                    args[3],
                    Stream.concat(
                            LadderManager.getInstance().getLadders().stream().map(Ladder::getName), Stream.of("*")));
        return new ArrayList<>();
    }

    private static void setElo(Profile target, NormalLadder ladder, int newElo) {
        LadderStats stats = target.getStats().getLadderStat(ladder);
        int oldElo = stats.getElo();
        stats.setElo(newElo);
        target.getStats().setDivision(DivisionManager.getInstance().getDivision(target));
        target.getStats().setDivisionSeries(null);
        ApiEventUtil.callEloChange(target, ladder.getName(), oldElo, newElo, null);
    }
}

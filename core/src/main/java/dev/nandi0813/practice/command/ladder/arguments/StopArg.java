package dev.nandi0813.practice.command.ladder.arguments;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public final class StopArg {

    private StopArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!player.hasPermission("zpp.ladder.stop")) {
            Common.sendLang(player, "COMMAND.LADDER.NO-PERMISSION");
            return;
        }

        if (args.length != 2) {
            Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.STOP.COMMAND-HELP", "%label%", label);
            return;
        }

        Ladder ladder = LadderManager.getInstance().getLadder(args[1]);
        if (ladder == null) {
            Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.STOP.NOT-EXISTS", "%ladder%", args[1]);
            return;
        }

        if (!ladder.isEnabled()) {
            Common.sendLang(
                    player, "COMMAND.LADDER.ARGUMENTS.STOP.LADDER-DISABLED", "%ladder%", ladder.getDisplayName());
            return;
        }

        List<Match> matches = MatchManager.getInstance().getLiveMatchesByLadder(ladder);
        if (matches.isEmpty()) {
            Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.STOP.NO-MATCHES", "%ladder%", ladder.getDisplayName());
            return;
        }

        for (Match match : matches) {
            match.sendMessage(
                    LanguageManager.getString("COMMAND.LADDER.ARGUMENTS.STOP.MATCH-END-MESSAGE")
                            .replace("%player%", player.getName()),
                    true);
            match.endMatch();
        }
        Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.STOP.PLAYER-ENDED", "%ladder%", ladder.getDisplayName());
    }

    public static List<String> tabComplete(Player player, String[] args) {
        List<String> arguments = new ArrayList<>();
        if (!player.hasPermission("zpp.setup")) return arguments;

        if (args.length == 2) {
            for (Ladder ladder : LadderManager.getInstance().getLadders()) {
                if (!ladder.isEnabled()) continue;

                arguments.add(ladder.getName());
            }

            return StringUtil.copyPartialMatches(args[1], arguments, new ArrayList<>());
        }

        return arguments;
    }
}

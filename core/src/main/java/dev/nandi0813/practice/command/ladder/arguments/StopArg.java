package dev.nandi0813.practice.command.ladder.arguments;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.util.Common;
import java.util.List;
import org.bukkit.entity.Player;

public final class StopArg {

    private StopArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.ladder.stop", "COMMAND.LADDER.NO-PERMISSION")) return;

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
        return Common.tabComplete(
                player,
                "zpp.ladder.stop",
                args,
                2,
                LadderManager.getInstance().getLadders().stream()
                        .filter(Ladder::isEnabled)
                        .map(Ladder::getName));
    }
}

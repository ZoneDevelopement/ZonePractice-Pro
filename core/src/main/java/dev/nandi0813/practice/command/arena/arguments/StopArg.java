package dev.nandi0813.practice.command.arena.arguments;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.util.Common;
import java.util.List;
import org.bukkit.entity.Player;

public final class StopArg {

    private StopArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.arena.stop", "command.arena.no-permission")) return;

        if (args.length != 2) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.STOP.COMMAND-HELP", "%label%", label);
            return;
        }

        DisplayArena arena = ArenaManager.getInstance().getArena(args[1]);
        if (arena == null) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.STOP.ARENA-NOT-EXISTS", "%arena%", args[1]);
            return;
        }

        if (!arena.isEnabled()) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.STOP.ARENA-ENABLED", "%arena%", arena.getName());
            return;
        }

        List<Match> matches = MatchManager.getInstance().getLiveMatchesByArena(arena);
        if (matches.isEmpty()) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.STOP.NO-MATCHES", "%arena%", arena.getName());
            return;
        }

        for (Match match : matches) {
            match.sendMessage(
                    LanguageManager.getString("COMMAND.ARENA.ARGUMENTS.STOP.MATCH-END-MESSAGE")
                            .replace("%player%", player.getName()),
                    true);
            match.endMatch();
        }
        Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.STOP.PLAYER-ENDED");
    }

    public static List<String> tabComplete(Player player, String[] args) {
        return Common.tabComplete(
                player,
                "zpp.arena.stop",
                args,
                2,
                ArenaManager.getInstance().getArenaList().stream().map(DisplayArena::getName));
    }
}

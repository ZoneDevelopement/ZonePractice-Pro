package dev.nandi0813.practice.command.arena.arguments;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.arena.util.ArenaUtil;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public final class ArenaStatusArg {

    private ArenaStatusArg() {}

    public static void run(Player player, String label, String[] args, boolean enable) {
        if (!player.hasPermission("zpp.setup")) {
            Common.sendLang(player, "COMMAND.ARENA.NO-PERMISSION");
            return;
        }

        String action = enable ? "ENABLE" : "DISABLE";

        if (args.length != 2) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS." + action + ".COMMAND-HELP", "%label%", label);
            return;
        }

        DisplayArena arena = ArenaManager.getInstance().getArena(args[1]);
        if (arena == null) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS." + action + ".NOT-EXISTS", "%arena%", args[1]);
            return;
        }

        if (arena.isEnabled() == enable) {
            Common.sendLang(
                    player,
                    "COMMAND.ARENA.ARGUMENTS." + action + ".ALREADY-" + (enable ? "ENABLED" : "DISABLED"),
                    "%arena%",
                    arena.getName());
            return;
        }

        if (ArenaUtil.changeStatus(player, arena)) {
            Common.sendLang(
                    player,
                    "COMMAND.ARENA.ARGUMENTS." + action + ".ARENA-" + (enable ? "ENABLED" : "DISABLED"),
                    "%arena%",
                    arena.getName());
        }
    }

    public static List<String> tabComplete(Player player, String[] args, boolean enable) {
        List<String> arguments = new ArrayList<>();
        if (!player.hasPermission("zpp.setup")) return arguments;

        if (args.length == 2) {
            for (DisplayArena arena : ArenaManager.getInstance().getArenaList()) {
                if (arena.isEnabled() != enable) arguments.add(arena.getName());
            }

            return StringUtil.copyPartialMatches(args[1], arguments, new ArrayList<>());
        }

        return arguments;
    }
}

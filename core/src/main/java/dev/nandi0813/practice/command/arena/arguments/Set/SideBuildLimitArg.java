package dev.nandi0813.practice.command.arena.arguments.Set;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public final class SideBuildLimitArg {

    private SideBuildLimitArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.setup", "COMMAND.ARENA.NO-PERMISSION")) return;

        if (args.length != 4) {
            Common.sendLang(
                    player,
                    "COMMAND.ARENA.ARGUMENTS.SIDEBUILDLIMIT.COMMAND-HELP",
                    "%label%",
                    label,
                    "%label2%",
                    args[1]);
            return;
        }

        Arena arena = ArenaManager.getInstance().getNormalArena(args[2]);
        if (arena == null) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.SIDEBUILDLIMIT.ARENA-NOT-EXISTS", "%arena%", args[2]);
            return;
        }

        if (arena.isEnabled()) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.SIDEBUILDLIMIT.ARENA-ENABLED", "%arena%", arena.getName());
            return;
        }

        if (!arena.isBuild()) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.SIDEBUILDLIMIT.NOT-BUILD", "%arena%", arena.getName());
            return;
        }

        int sideBuildLimit;
        try {
            sideBuildLimit = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            Common.sendLang(
                    player, "COMMAND.ARENA.ARGUMENTS.SIDEBUILDLIMIT.INVALID-NUMBER", "%arena%", arena.getName());
            return;
        }

        if (sideBuildLimit < 0 || sideBuildLimit > 10) {
            Common.sendLang(
                    player, "COMMAND.ARENA.ARGUMENTS.SIDEBUILDLIMIT.INVALID-NUMBER", "%arena%", arena.getName());
            return;
        }

        arena.setSideBuildLimit(sideBuildLimit);
        ArenaGUISetupManager.update(arena, GUIType.Arena_Main);

        Common.sendLang(
                player,
                "COMMAND.ARENA.ARGUMENTS.SIDEBUILDLIMIT.SET-SIDEBUILDLIMIT",
                "%arena%",
                arena.getName(),
                "%sideBuildLimit%",
                args[3]);
    }

    public static List<String> tabComplete(Player player, String[] args) {
        List<String> arguments = new ArrayList<>();
        if (!player.hasPermission("zpp.setup")) return arguments;

        if (args.length == 3) {
            for (Arena arena : ArenaManager.getInstance().getNormalArenas()) arguments.add(arena.getName());

            return StringUtil.copyPartialMatches(args[2], arguments, new ArrayList<>());
        }

        return arguments;
    }
}

package dev.nandi0813.practice.command.arena.arguments;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.arena.setup.ArenaSetupManager;
import dev.nandi0813.practice.util.Common;
import java.util.List;
import org.bukkit.entity.Player;

public final class SetupArg {

    private SetupArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.setup", "COMMAND.ARENA.NO-PERMISSION")) return;

        if (args.length != 2) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.SETUP.COMMAND-HELP", "%label%", label);
            return;
        }

        DisplayArena arena = ArenaManager.getInstance().getArena(args[1]);
        if (arena == null) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.SETUP.ARENA-NOT-EXISTS", "%arena%", args[1]);
            return;
        }

        if (arena.isEnabled()) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.SETUP.CANT-EDIT");
            return;
        }

        ArenaSetupManager.getInstance().startSetup(player, arena);
    }

    public static List<String> tabComplete(Player player, String[] args) {
        return Common.tabComplete(
                player,
                "zpp.setup",
                args,
                2,
                ArenaManager.getInstance().getArenaList().stream().map(DisplayArena::getName));
    }
}

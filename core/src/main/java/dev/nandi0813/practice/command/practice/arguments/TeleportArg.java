package dev.nandi0813.practice.command.practice.arguments;

import dev.nandi0813.practice.util.Common;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class TeleportArg {

    private TeleportArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.setup", "COMMAND.PRACTICE.NO-PERMISSION")) return;

        if (args.length != 2) {
            Common.sendLang(player, "COMMAND.PRACTICE.ARGUMENTS.TELEPORT.COMMAND-HELP", "%label%", label);
            return;
        }

        World world = Bukkit.getWorld(args[1]);
        if (world == null) {
            Common.sendLang(player, "COMMAND.PRACTICE.ARGUMENTS.TELEPORT.WORLD-DONT-EXISTS", "%world%", args[1]);
            return;
        }

        player.teleport(world.getSpawnLocation());
        Common.sendLang(player, "COMMAND.PRACTICE.ARGUMENTS.TELEPORT.TELEPORTED", "%world%", world.getName());
    }

    public static List<String> tabComplete(Player player, String[] args) {
        return Common.tabComplete(
                player, "zpp.setup", args, 2, Bukkit.getWorlds().stream().map(World::getName));
    }
}

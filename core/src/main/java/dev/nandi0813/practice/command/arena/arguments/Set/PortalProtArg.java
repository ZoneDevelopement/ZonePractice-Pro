package dev.nandi0813.practice.command.arena.arguments.Set;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.util.Common;
import java.util.List;
import org.bukkit.entity.Player;

public final class PortalProtArg {

    private PortalProtArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.setup", "COMMAND.ARENA.NO-PERMISSION")) return;

        if (args.length != 4) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PORTAL-PROTECTION.COMMAND-HELP", "%label%", label);
            return;
        }

        Arena arena = ArenaManager.getInstance().getNormalArena(args[2]);
        if (arena == null) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PORTAL-PROTECTION.ARENA-NOT-EXISTS", "%arena%", args[2]);
            return;
        }

        if (arena.isEnabled()) {
            Common.sendLang(
                    player, "COMMAND.ARENA.ARGUMENTS.PORTAL-PROTECTION.ARENA-ENABLED", "%arena%", arena.getName());
            return;
        }

        if (!arena.isBuild()) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PORTAL-PROTECTION.NOT-BUILD", "%arena%", arena.getName());
            return;
        }

        try {
            final int portalProtection = Integer.parseInt(args[3]);

            if (portalProtection < 0 || portalProtection > 20) {
                Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PORTAL-PROTECTION.NOT-INTEGER");
                return;
            }

            arena.setPortalProtectionValue(portalProtection);
            arena.setPortalProtection(true);

            Common.sendLang(
                    player,
                    "COMMAND.ARENA.ARGUMENTS.PORTAL-PROTECTION.SET-PORTALPROT",
                    "%arena%",
                    arena.getName(),
                    "%portalProt%",
                    String.valueOf(portalProtection));
        } catch (NumberFormatException e) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PORTAL-PROTECTION.NOT-INTEGER");
        }
    }

    public static List<String> tabComplete(Player player, String[] args) {
        return Common.tabComplete(
                player,
                "zpp.setup",
                args,
                3,
                ArenaManager.getInstance().getNormalArenas().stream().map(Arena::getName));
    }
}

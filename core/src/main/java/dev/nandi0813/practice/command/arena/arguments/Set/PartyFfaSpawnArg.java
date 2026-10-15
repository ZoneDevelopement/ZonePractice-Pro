package dev.nandi0813.practice.command.arena.arguments.Set;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.setup.ArenaSetupManager;
import dev.nandi0813.practice.manager.arena.setup.SetupMode;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public final class PartyFfaSpawnArg {

    private PartyFfaSpawnArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.setup", "COMMAND.ARENA.NO-PERMISSION")) return;

        if (args.length != 3) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PARTYFFASPAWN.COMMAND-HELP", "%label%", label);
            return;
        }

        Arena arena = ArenaManager.getInstance().getNormalArena(args[2]);
        if (arena == null) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PARTYFFASPAWN.ARENA-NOT-EXISTS", "%arena%", args[2]);
            return;
        }

        if (arena.isEnabled()) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PARTYFFASPAWN.ARENA-ENABLED", "%arena%", arena.getName());
            return;
        }

        if (arena.hasCopies()) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PARTYFFASPAWN.CANT-EDIT", "%arena%", arena.getName());
            return;
        }

        if (arena.getCuboid() == null) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PARTYFFASPAWN.NO-REGION");
            return;
        }

        ArenaSetupManager setupManager = ArenaSetupManager.getInstance();
        if (!setupManager.startSetup(player, arena)) return;

        setupManager.getSession(player).setCurrentMode(SetupMode.PARTY_FFA_POSITIONS);
        setupManager.updateWand(player);
        Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PARTYFFASPAWN.WAND-GIVEN", "%arena%", arena.getName());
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

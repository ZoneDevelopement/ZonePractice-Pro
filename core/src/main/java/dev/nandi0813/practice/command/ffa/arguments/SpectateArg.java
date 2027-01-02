package dev.nandi0813.practice.command.ffa.arguments;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;

public final class SpectateArg {

    private SpectateArg() {}

    public static void run(Player player, String label, String[] args) {
        if (args.length != 2) {
            Common.sendLang(player, "FFA.COMMAND.SPECTATE.HELP", "%label%", label);
            return;
        }

        FFAArena ffaArena = ArenaManager.getInstance().getFFAArena(args[1]);
        if (ffaArena == null) {
            Common.sendLang(player, "FFA.COMMAND.SPECTATE.ARENA-NOT-FOUND");
            return;
        }

        FFA ffa = ffaArena.getFfa();
        if (ffa == null || !ffa.isOpen()) {
            Common.sendLang(player, "FFA.COMMAND.SPECTATE.ARENA-CLOSED", "%arena%", ffaArena.getDisplayName());
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (!profile.getStatus().equals(ProfileStatus.LOBBY)
                && !profile.getStatus().equals(ProfileStatus.SPECTATE)) {
            Common.sendLang(player, "FFA.COMMAND.SPECTATE.CANT-JOIN-FFA");
            return;
        }

        ffa.addSpectator(player, null, true, true);
    }

    public static List<String> tabComplete(Player player, String[] args) {
        ProfileStatus status = ProfileManager.getInstance().getProfile(player).getStatus();
        if (!status.equals(ProfileStatus.LOBBY) && !status.equals(ProfileStatus.SPECTATE) || args.length != 2)
            return new ArrayList<>();

        return Common.startingWith(
                args[1],
                ArenaManager.getInstance().getFFAArenas().stream()
                        .filter(arena ->
                                arena.getFfa() != null && arena.getFfa().isOpen())
                        .map(FFAArena::getName));
    }
}

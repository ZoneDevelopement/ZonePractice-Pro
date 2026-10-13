package dev.nandi0813.practice.command.ffa.arguments;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.ffa.game.FFAArenaSelectorGui;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public final class JoinArg {

    private JoinArg() {}

    public static void run(Player player, String[] args) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (!profile.getStatus().equals(ProfileStatus.LOBBY)) {
            Common.sendLang(player, "FFA.COMMAND.JOIN.CANT-JOIN-FFA");
            return;
        }

        if (args.length <= 1) {
            FFAManager.getInstance().getArenaSelectorGui().update();
            FFAManager.getInstance().getArenaSelectorGui().open(player);
            return;
        }

        if (args.length != 2) {
            Common.sendLang(player, "FFA.COMMAND.JOIN.HELP");
            return;
        }

        FFAArena ffaArena = ArenaManager.getInstance().getFFAArena(args[1]);
        if (ffaArena == null) {
            Common.sendLang(player, "FFA.COMMAND.JOIN.ARENA-NOT-FOUND");
            return;
        }

        FFAArenaSelectorGui.joinArena(player, ffaArena);
    }

    public static List<String> tabComplete(Player player, String[] args) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        List<String> arguments = new ArrayList<>();

        if (!profile.getStatus().equals(ProfileStatus.LOBBY)) return arguments;

        if (args.length == 2) {
            for (FFAArena ffaArena : ArenaManager.getInstance().getFFAArenas()) {
                FFA ffa = ffaArena.getFfa();
                if (ffaArena.isEnabled() && ffa != null && ffa.isOpen()) {
                    arguments.add(ffaArena.getName());
                }
            }

            return StringUtil.copyPartialMatches(args[1], arguments, new ArrayList<>());
        }

        return arguments;
    }
}

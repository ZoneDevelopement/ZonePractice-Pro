package dev.nandi0813.practice.command.singlecommands;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.StringUtil;
import java.util.UUID;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MatchStatsCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Common.sendConsoleMMMessage(LanguageManager.getString("CANT-USE-CONSOLE"));
            return false;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);

        if (profile.getStatus().equals(ProfileStatus.MATCH)) {
            // Allowed once the player's own match is decided and its inventories exist.
            Match current = MatchManager.getInstance().getLiveMatchByPlayer(player);
            if (current == null || current.getMatchStatsGuis().isEmpty()) return false;
        }

        if (args.length != 3) {
            Common.sendLang(player, "COMMAND.MATCH-STAT.COMMAND-HELP");
            return false;
        }

        Match match = MatchManager.getInstance().getMatches().get(args[0]);
        if (match == null) {
            Common.sendLang(player, "COMMAND.MATCH-STAT.INVALID-MATCH-ID");
            return false;
        }

        UUID target;
        try {
            target = UUID.fromString(args[1]);
        } catch (IllegalArgumentException e) {
            target = null;
        }
        if (target == null || !match.getMatchStatsGuis().containsKey(target)) {
            Common.sendLang(player, "COMMAND.MATCH-STAT.INVALID-PLAYER");
            return false;
        }

        int round = StringUtil.parseIntOrZero(args[2]);
        if (!match.getMatchStatsGuis().get(target).getGui().containsKey(round)) {
            Common.sendLang(player, "COMMAND.MATCH-STAT.INVALID-ROUND");
            return false;
        }

        match.getMatchStatsGuis().get(target).open(player, round);

        return true;
    }
}

package dev.nandi0813.practice.command.singlecommands;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Common;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.defaults.BukkitCommand;
import org.bukkit.entity.Player;

public class LeaveCommand extends BukkitCommand {

    public LeaveCommand() {
        super("leave");

        try {
            Field field = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            field.setAccessible(true);
            CommandMap map = (CommandMap) field.get(Bukkit.getServer());
            map.register(this.getName(), this);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            Common.sendConsoleMMMessage("<red>Error: " + e.getMessage());
        }
    }

    @Override
    public boolean execute(CommandSender commandSender, String s, String[] strings) {
        if (!(commandSender instanceof Player player)) return false;

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return false;

        // First check if player is in an FFA as a participant
        FFA ffa = FFAManager.getInstance().getFFAByPlayer(player);
        if (ffa != null) {
            if (ffa.isFfaLeaveBlocked() && ffa.isFfaInCombat(player)) {
                Common.sendLang(player, "FFA.COMMAND.LEAVE.IN-COMBAT");
                return true;
            }

            ffa.removePlayer(player);
            return true;
        }

        // Then check if player is waiting to join an FFA
        FFA joiningFfa = FFAManager.getInstance().getFFAByJoiningPlayer(player);
        if (joiningFfa != null) {
            joiningFfa.cancelJoin(player);
            return true;
        }

        // Then check if player is spectating an FFA
        FFA spectatingFfa = FFAManager.getInstance().getFFABySpectator(player);
        if (spectatingFfa != null) {
            spectatingFfa.removeSpectator(player);
            return true;
        }

        // Check if player is in a regular match as a spectator
        Match liveMatch = MatchManager.getInstance().getLiveMatchBySpectator(player);
        if (liveMatch != null) {
            liveMatch.removeSpectator(player);
            return true;
        }

        // Otherwise, check if player is in a match as a participant
        if (!profile.getStatus().equals(ProfileStatus.MATCH)) {
            Common.sendLang(player, "COMMAND.LEAVE.NOT-IN-MATCH");
            return false;
        }

        Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
        if (match == null) return false;

        if (match instanceof Duel duel) {
            if (!duel.isRanked()) {
                if (!ConfigManager.getBoolean("MATCH-SETTINGS.LEAVE-COMMAND.WEIGHT-CLASS.UNRANKED")) {
                    Common.sendLang(player, "COMMAND.LEAVE.CANT-LEAVE-DUEL-UNRANKED");
                    return false;
                }
            } else {
                if (!ConfigManager.getBoolean("MATCH-SETTINGS.LEAVE-COMMAND.WEIGHT-CLASS.RANKED")) {
                    Common.sendLang(player, "COMMAND.LEAVE.CANT-LEAVE-DUEL-RANKED");
                    return false;
                }
            }
        }

        match.removePlayer(player, true);

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) throws IllegalArgumentException {
        return Collections.emptyList();
    }
}

package dev.nandi0813.practice.command.singlecommands;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.follow.FollowManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public class FollowCommand implements CommandExecutor, TabCompleter {

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Common.sendConsoleMMMessage(LanguageManager.getString("CANT-USE-CONSOLE"));
            return false;
        }

        if (!Common.checkPermission(player, "zpp.follow", "COMMAND.FOLLOW.NO-PERMISSION")) return false;

        if (cmd.getName().equalsIgnoreCase("unfollow")) {
            UUID target = FollowManager.getInstance().unfollow(player.getUniqueId());
            if (target == null) Common.sendLang(player, "COMMAND.FOLLOW.NOT-FOLLOWING");
            else
                Common.sendLang(
                        player,
                        "COMMAND.FOLLOW.STOPPED",
                        "%target%",
                        Bukkit.getOfflinePlayer(target).getName());
            return true;
        }

        if (args.length != 1) {
            Common.sendLang(player, "COMMAND.FOLLOW.COMMAND-HELP", "%label%", label);
            return false;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            Common.sendLang(player, "COMMAND.FOLLOW.TARGET-OFFLINE", "%target%", args[0]);
            return false;
        }

        if (target == player) {
            Common.sendLang(player, "COMMAND.FOLLOW.CANT-SELF");
            return false;
        }

        if (target.getUniqueId().equals(FollowManager.getInstance().getTarget(player.getUniqueId()))) {
            FollowManager.getInstance().unfollow(player.getUniqueId());
            Common.sendLang(player, "COMMAND.FOLLOW.STOPPED", "%target%", target.getName());
            return true;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile.isStaffMode() || profile.getStatus() == ProfileStatus.STAFF_MODE) {
            Common.sendLang(player, "COMMAND.FOLLOW.IN-STAFF-MODE");
            return false;
        }

        if (profile.isParty()) {
            Common.sendLang(player, "COMMAND.FOLLOW.IN-PARTY");
            return false;
        }

        if (profile.getStatus() != ProfileStatus.LOBBY && profile.getStatus() != ProfileStatus.SPECTATE) {
            Common.sendLang(player, "COMMAND.FOLLOW.CANT-FOLLOW");
            return false;
        }

        Profile targetProfile = ProfileManager.getInstance().getProfile(target);
        if (!targetProfile.isAllowSpectate() && !player.hasPermission("zpp.bypass.spectate")) {
            Common.sendLang(player, "COMMAND.FOLLOW.NOT-ALLOWED", "%target%", target.getName());
            return false;
        }

        FollowManager.getInstance().follow(player.getUniqueId(), target.getUniqueId());
        Common.sendLang(player, "COMMAND.FOLLOW.STARTED", "%target%", target.getName());

        if (profile.getStatus() == ProfileStatus.LOBBY && targetProfile.getStatus() == ProfileStatus.MATCH) {
            Match match = MatchManager.getInstance().getLiveMatchByPlayer(target);
            if (match != null) match.addSpectator(player, target, true, true);
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> arguments = new ArrayList<>();
        List<String> completion = new ArrayList<>();
        if (!(sender instanceof Player player)) return arguments;
        if (!command.getName().equalsIgnoreCase("follow")) return arguments;
        if (!player.hasPermission("zpp.follow")) return arguments;

        if (args.length == 1) {
            for (Player online : Bukkit.getOnlinePlayers()) if (player != online) arguments.add(online.getName());

            StringUtil.copyPartialMatches(args[0], arguments, completion);
        }

        Collections.sort(completion);
        return completion;
    }
}

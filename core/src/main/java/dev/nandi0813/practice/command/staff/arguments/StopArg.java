package dev.nandi0813.practice.command.staff.arguments;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.interfaces.Event;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class StopArg {
    private StopArg() {}

    public static void run(CommandSender sender, String label, String[] args) {
        if (!Common.checkPermission(sender, "zpp.staffmode.stop", "COMMAND.STAFF.NO-PERMISSION")) return;

        if (args.length != 2) {
            Common.sendLang(sender, "COMMAND.STAFF.ARGUMENTS.STOP.COMMAND-HELP", "%label%", label);
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        Profile targetProfile = ProfileManager.getInstance().getProfile(target);
        if (target == null || targetProfile == null) {
            Common.sendLang(sender, "COMMAND.STAFF.ARGUMENTS.STOP.TARGET-OFFLINE", "%target%", args[1]);
            return;
        }

        if (sender instanceof Player && sender != target && target.hasPermission("zpp.bypass.stop")) {
            Common.sendLang(sender, "COMMAND.STAFF.ARGUMENTS.STOP.TARGET-BYPASS", "%target%", target.getName());
            return;
        }

        String actor = sender instanceof Player ? sender.getName() : LanguageManager.getString("CONSOLE-NAME");
        ProfileStatus profileStatus = targetProfile.getStatus();
        switch (profileStatus) {
            case MATCH:
                Match match = MatchManager.getInstance().getLiveMatchByPlayer(target);
                if (match == null) return;

                match.removePlayer(target, false);

                Common.sendLang(sender, "COMMAND.STAFF.ARGUMENTS.STOP.MATCH.PLAYER", "%target%", target.getName());
                target.sendMessage(LanguageManager.getString("COMMAND.STAFF.ARGUMENTS.STOP.MATCH.TARGET")
                        .replace("%player%", actor));
                match.sendMessage(
                        LanguageManager.getString("COMMAND.STAFF.ARGUMENTS.STOP.MATCH.MATCH")
                                .replace("%target%", target.getName()),
                        true);
                break;
            case EVENT:
                Event event = EventManager.getInstance().getEventByPlayer(target);
                if (event == null) return;

                event.removePlayer(target, false);

                Common.sendLang(sender, "COMMAND.STAFF.ARGUMENTS.STOP.EVENT.PLAYER", "%target%", target.getName());
                target.sendMessage(LanguageManager.getString("COMMAND.STAFF.ARGUMENTS.STOP.EVENT.TARGET")
                        .replace("%player%", actor));
                event.sendMessage(
                        LanguageManager.getString("COMMAND.STAFF.ARGUMENTS.STOP.EVENT.EVENT")
                                .replace("%target%", target.getName()),
                        true);
                break;
            case SPECTATE:
                Spectatable spectatable =
                        SpectatorManager.getInstance().getSpectators().get(target);
                if (spectatable != null) {
                    spectatable.removeSpectator(target);

                    Common.sendLang(
                            sender, "COMMAND.STAFF.ARGUMENTS.STOP.SPECTATE.PLAYER", "%target%", target.getName());
                    Common.sendLang(target, "COMMAND.STAFF.ARGUMENTS.STOP.SPECTATE.TARGET", "%player%", actor);
                }
                break;
        }
    }

    public static List<String> tabComplete(Player player, String[] args) {
        return Common.tabComplete(
                player,
                "zpp.staffmode.stop",
                args,
                2,
                Bukkit.getOnlinePlayers().stream().map(Player::getName));
    }
}

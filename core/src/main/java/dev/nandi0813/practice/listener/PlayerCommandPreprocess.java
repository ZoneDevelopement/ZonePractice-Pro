package dev.nandi0813.practice.listener;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.command.privatemessage.PrivateMessageCommand;
import dev.nandi0813.practice.command.singlecommands.LeaveCommand;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Common;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

public class PlayerCommandPreprocess implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onReloadCommand(PlayerCommandPreprocessEvent e) {
        String command = e.getMessage().split(" ", 2)[0].substring(1).toLowerCase(Locale.ROOT);

        if (command.startsWith("bukkit:")) {
            command = command.substring("bukkit:".length());
        }

        if (command.equals("reload") || command.equals("rl")) {
            e.setCancelled(true);
            Common.sendLang(e.getPlayer(), "RELOAD-DISABLED");
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onFightCommand(PlayerCommandPreprocessEvent e) {
        if (!ConfigManager.getBoolean("COMMAND-FILTER.ENABLED")) return;

        Player player = e.getPlayer();
        if (player.hasPermission("zpp.bypass.commands")) return;

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        ProfileStatus status = profile.getStatus();
        if (status != ProfileStatus.MATCH && status != ProfileStatus.FFA && status != ProfileStatus.EVENT) return;

        String label = e.getMessage().split(" ", 2)[0].substring(1).toLowerCase(Locale.ROOT);
        if (label.isEmpty()) return;
        int colon = label.indexOf(':');
        String name = colon >= 0 ? label.substring(colon + 1) : label;

        boolean listed = false;
        for (String entry : ConfigManager.getList("COMMAND-FILTER.COMMANDS")) {
            if (entry.toLowerCase(Locale.ROOT).replaceFirst("^/", "").equals(name)) {
                listed = true;
                break;
            }
        }

        boolean blocked;
        if ("BLACKLIST".equalsIgnoreCase(ConfigManager.getString("COMMAND-FILTER.MODE"))) {
            blocked = listed;
        } else {
            blocked = !listed && !isZonePracticeCommand(label);
        }

        if (blocked) {
            e.setCancelled(true);
            Common.sendLang(player, "COMMAND-BLOCKED-IN-FIGHT");
        }
    }

    private static boolean isZonePracticeCommand(String label) {
        Command command = Bukkit.getCommandMap().getCommand(label);
        return command instanceof LeaveCommand
                || command instanceof PrivateMessageCommand
                || (command instanceof PluginCommand pluginCommand
                        && pluginCommand.getPlugin() == ZonePractice.getInstance());
    }
}

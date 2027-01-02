package dev.nandi0813.practice.command.practice.arguments;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.gui.guis.profile.ProfileSetupGui;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.util.Common;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class InfoArg {

    private InfoArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.practice.info", "COMMAND.PRACTICE.NO-PERMISSION")) return;

        if (args.length != 2) {
            Common.sendLang(player, "COMMAND.PRACTICE.ARGUMENTS.INFO.COMMAND-HELP", "%label%", label);
            return;
        }

        Profile target = ProfileManager.getInstance()
                .getProfile(ServerManager.getInstance().resolvePlayer(args[1]));
        if (target == null) {
            Common.sendLang(player, "COMMAND.PRACTICE.ARGUMENTS.INFO.TARGET-NOT-FOUND", "%target%", args[1]);
            return;
        }

        if (!player.equals(target.getPlayer())
                && target.getPlayer().isOp()
                && ConfigManager.getBoolean("ADMIN-SETTINGS.OP-BYPASS-INFOGUI")) {
            Common.sendLang(
                    player,
                    "COMMAND.PRACTICE.ARGUMENTS.INFO.TARGET-OP",
                    "%target%",
                    target.getPlayer().getName());
            return;
        }

        new ProfileSetupGui(target).open(player);
    }

    public static List<String> tabComplete(Player player, String[] args) {
        return Common.tabComplete(
                player,
                "zpp.practice.info",
                args,
                2,
                Bukkit.getOnlinePlayers().stream().map(Player::getName));
    }
}

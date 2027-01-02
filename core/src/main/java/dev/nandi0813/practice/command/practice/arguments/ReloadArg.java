package dev.nandi0813.practice.command.practice.arguments;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.util.Common;
import org.bukkit.command.CommandSender;

public final class ReloadArg {

    private ReloadArg() {}

    private static String message(String path, String fallback) {
        String value = LanguageManager.getString(path);
        return value != null ? value : fallback;
    }

    public static void run(CommandSender sender, String label, String[] args) {
        if (!Common.checkPermission(sender, "zpp.practice.reload", "COMMAND.PRACTICE.NO-PERMISSION")) return;

        if (args.length != 1) {
            Common.sendMMMessage(
                    sender,
                    message("COMMAND.PRACTICE.ARGUMENTS.RELOAD.COMMAND-HELP", "<red>/%label% reload")
                            .replace("%label%", label));
            return;
        }

        if (ServerManager.getInstance().reloadFiles()) {
            Common.sendMMMessage(
                    sender,
                    message(
                            "COMMAND.PRACTICE.ARGUMENTS.RELOAD.RELOADED",
                            "<green>Practice config files have been reloaded."));
            return;
        }

        Common.sendMMMessage(
                sender,
                message("COMMAND.PRACTICE.ARGUMENTS.RELOAD.FAILED", "<red>Reload failed. Check console for details."));
    }
}

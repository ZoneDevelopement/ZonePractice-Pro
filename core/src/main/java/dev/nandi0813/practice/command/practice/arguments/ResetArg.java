package dev.nandi0813.practice.command.practice.arguments;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.division.DivisionManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.util.Common;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ResetArg {

    private ResetArg() {}

    public static void run(CommandSender sender, String label, String[] args) {
        if (!Common.checkPermission(sender, "zpp.practice.reset", "COMMAND.PRACTICE.NO-PERMISSION")) return;

        if (args.length != 2) {
            Common.sendLang(sender, "COMMAND.PRACTICE.ARGUMENTS.RESET.COMMAND-HELP", "%label%", label);
            return;
        }

        Profile target = ProfileManager.getInstance()
                .getProfile(ServerManager.getInstance().resolvePlayer(args[1]));
        if (target == null) {
            Common.sendLang(sender, "COMMAND.PRACTICE.ARGUMENTS.RESET.TARGET-OFFLINE", "%target%", args[1]);
            return;
        }

        if (sender instanceof Player
                && sender != target.getPlayer()
                && target.getPlayer().isOp()
                && ConfigManager.getBoolean("ADMIN-SETTINGS.OP-BYPASS-FULL-RESET")) {
            Common.sendLang(
                    sender,
                    "COMMAND.PRACTICE.ARGUMENTS.RESET.TARGET-OP",
                    "%target%",
                    target.getPlayer().getName());
            return;
        }

        for (NormalLadder ladder : LadderManager.getInstance().getLadders()) {
            target.getStats().loadDefaultStats(ladder);

            if (target.getUnrankedCustomKits().containsKey(ladder))
                target.getUnrankedCustomKits().get(ladder).clear();

            if (target.getRankedCustomKits().containsKey(ladder))
                target.getRankedCustomKits().get(ladder).clear();
        }
        target.getStats().setExperience(0);
        target.getStats().setDivision(DivisionManager.getInstance().getDivision(target));

        Common.sendLang(
                sender,
                "COMMAND.PRACTICE.ARGUMENTS.RESET.RESET-PLAYER",
                "%target%",
                target.getPlayer().getName());
    }

    public static List<String> tabComplete(Player player, String[] args) {
        return Common.tabComplete(
                player,
                "zpp.practice.reset",
                args,
                2,
                Bukkit.getOnlinePlayers().stream().map(Player::getName));
    }
}

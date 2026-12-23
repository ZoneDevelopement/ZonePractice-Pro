package dev.nandi0813.practice.command.practice.arguments;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.queue.QueueModes;
import dev.nandi0813.practice.util.Common;
import java.util.List;
import org.bukkit.entity.Player;

public final class HelpArg {

    private HelpArg() {}

    /** Drops help lines of the elo/ranked/unranked commands while their queue mode is off. */
    private static List<String> visible(List<String> lines) {
        boolean ranked = QueueModes.rankedEnabled();
        boolean unranked = QueueModes.unrankedEnabled();
        return lines.stream()
                .filter(line -> ranked || !(line.contains("%label% elo") || line.contains("%label% ranked")))
                .filter(line -> unranked || !line.contains("%label% unranked"))
                .toList();
    }

    public static void run(Player player, String label) {
        if (player.hasPermission("zpp.admin")) {
            for (String line : visible(LanguageManager.getList("COMMAND.PRACTICE.ARGUMENTS.HELP.ADMIN")))
                Common.sendMMMessage(player, line.replace("%label%", label));
        } else if (player.hasPermission("zpp.staff")) {
            for (String line : visible(LanguageManager.getList("COMMAND.PRACTICE.ARGUMENTS.HELP.STAFF")))
                Common.sendMMMessage(player, line.replace("%label%", label));
        } else Common.sendLang(player, "COMMAND.PRACTICE.NO-PERMISSION");
    }

    public static void run(String label) {
        for (String line : visible(LanguageManager.getList("COMMAND.PRACTICE.ARGUMENTS.HELP.ADMIN")))
            Common.sendConsoleMMMessage(line.replace("%label%", label));
    }
}

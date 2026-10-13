package dev.nandi0813.practice.command.ladder.arguments;

import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public final class FreezeArg {

    private FreezeArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!player.hasPermission("zpp.ladder.freeze")) {
            Common.sendLang(player, "COMMAND.LADDER.NO-PERMISSION");
            return;
        }

        if (args.length != 2) {
            Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.FREEZE.COMMAND-HELP", "%label%", label);
            return;
        }

        NormalLadder ladder = LadderManager.getInstance().getLadder(args[1]);
        if (ladder == null) {
            Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.FREEZE.NOT-EXISTS", "%ladder%", args[1]);
            return;
        }

        if (!ladder.isEnabled()) {
            Common.sendLang(
                    player, "COMMAND.LADDER.ARGUMENTS.FREEZE.LADDER-DISABLED", "%ladder%", ladder.getDisplayName());
            return;
        }

        if (!ladder.isFrozen())
            Common.sendLang(
                    player, "COMMAND.LADDER.ARGUMENTS.FREEZE.FREEZE-SUCCESS", "%ladder%", ladder.getDisplayName());
        else
            Common.sendLang(
                    player, "COMMAND.LADDER.ARGUMENTS.FREEZE.UNFREEZE-SUCCESS", "%ladder%", ladder.getDisplayName());

        ladder.setFrozen(!ladder.isFrozen());
    }

    public static List<String> tabComplete(Player player, String[] args) {
        List<String> arguments = new ArrayList<>();
        if (!player.hasPermission("zpp.arena.freeze")) return arguments;

        if (args.length == 2) {
            for (Ladder ladder : LadderManager.getInstance().getLadders()) {
                if (ladder.isEnabled()) arguments.add(ladder.getName());
            }

            return StringUtil.copyPartialMatches(args[1], arguments, new ArrayList<>());
        }

        return arguments;
    }
}

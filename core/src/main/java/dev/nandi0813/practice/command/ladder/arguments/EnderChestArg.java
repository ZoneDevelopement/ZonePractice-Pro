package dev.nandi0813.practice.command.ladder.arguments;

import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public final class EnderChestArg {

    private EnderChestArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.setup", "COMMAND.LADDER.NO-PERMISSION")) return;

        if (args.length != 2) {
            Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.ENDERCHEST.COMMAND-HELP", "%label%", label);
            return;
        }

        Ladder ladder = LadderManager.getInstance().getLadder(args[1]);
        if (ladder == null) {
            Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.ENDERCHEST.NOT-EXISTS", "%ladder%", args[1]);
            return;
        }

        if (ladder.isEnabled()) {
            Common.sendLang(
                    player, "COMMAND.LADDER.ARGUMENTS.ENDERCHEST.LADDER-ENABLED", "%ladder%", ladder.getDisplayName());
            return;
        }

        ladder.getKitData().setEnderChest(player.getEnderChest().getContents());

        LadderSetupManager.update(ladder, GUIType.Ladder_Inventory);

        Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.ENDERCHEST.SET", "%ladder%", ladder.getDisplayName());
    }

    public static List<String> tabComplete(Player player, String[] args) {
        List<String> arguments = new ArrayList<>();
        if (!player.hasPermission("zpp.setup")) return arguments;

        if (args.length == 2) {
            for (Ladder ladder : LadderManager.getInstance().getLadders()) arguments.add(ladder.getName());

            return StringUtil.copyPartialMatches(args[1], arguments, new ArrayList<>());
        }

        return arguments;
    }
}

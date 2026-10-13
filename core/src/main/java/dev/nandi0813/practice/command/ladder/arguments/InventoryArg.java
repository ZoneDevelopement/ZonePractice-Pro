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

public final class InventoryArg {

    private InventoryArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!player.hasPermission("zpp.setup")) {
            Common.sendLang(player, "COMMAND.LADDER.NO-PERMISSION");
            return;
        }

        if (args.length != 3) {
            Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.INVENTORY.COMMAND-HELP", "%label%", label);
            return;
        }

        Ladder ladder = LadderManager.getInstance().getLadder(args[2]);
        if (ladder == null) {
            Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.INVENTORY.NOT-EXISTS", "%ladder%", args[2]);
            return;
        }

        if (ladder.isEnabled()) {
            Common.sendLang(
                    player, "COMMAND.LADDER.ARGUMENTS.INVENTORY.LADDER-ENABLED", "%ladder%", ladder.getDisplayName());
            return;
        }

        ladder.getKitData().setKitData(player, true);

        LadderSetupManager.getInstance()
                .getLadderSetupGUIs()
                .get(ladder)
                .get(GUIType.Ladder_Inventory)
                .update();

        Common.sendLang(
                player, "COMMAND.LADDER.ARGUMENTS.INVENTORY.SAVED-INVENTORY", "%ladder%", ladder.getDisplayName());
    }

    public static List<String> tabComplete(Player player, String[] args) {
        List<String> arguments = new ArrayList<>();
        if (!player.hasPermission("zpp.setup")) return arguments;

        if (args.length == 3) {
            for (Ladder ladder : LadderManager.getInstance().getLadders()) arguments.add(ladder.getName());

            return StringUtil.copyPartialMatches(args[2], arguments, new ArrayList<>());
        }

        return arguments;
    }
}

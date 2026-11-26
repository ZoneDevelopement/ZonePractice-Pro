package dev.nandi0813.practice.command.ladder.arguments;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.util.Common;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public final class CloneArg {

    private CloneArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.setup", "COMMAND.LADDER.NO-PERMISSION")) return;

        if (args.length != 3) {
            Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.CLONE.COMMAND-HELP", "%label%", label);
            return;
        }

        NormalLadder source = LadderManager.getInstance().getLadder(args[1]);
        if (source == null) {
            Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.CLONE.NOT-EXISTS", "%ladder%", args[1]);
            return;
        }

        if (CreateArg.MAX_LADDERS > 0
                && LadderManager.getInstance().getLadders().size() >= CreateArg.MAX_LADDERS) {
            Common.sendLang(
                    player,
                    "COMMAND.LADDER.ARGUMENTS.CREATE.REACHED-MAX",
                    "%max%",
                    String.valueOf(CreateArg.MAX_LADDERS));
            return;
        }

        String name = args[2];
        String response = CreateArg.checkName(name);
        if (response != null) {
            Common.sendMMMessage(player, response);
            return;
        }

        NormalLadder clone;
        try {
            clone = LadderManager.getInstance().cloneLadder(source, name);
        } catch (IOException | ReflectiveOperationException e) {
            Common.sendConsoleMMMessage("<red>Could not clone ladder " + source.getName() + ": " + e.getMessage());
            Common.sendLang(player, "COMMAND.LADDER.ARGUMENTS.CLONE.FAILED", "%ladder%", source.getName());
            return;
        }

        LadderSetupManager.getInstance().buildLadderSetupGUIs(clone);
        GUIManager.getInstance().searchGUI(GUIType.Ladder_Summary).update();
        GUIManager.getInstance().searchGUI(GUIType.Arena_Summary).update();

        Common.sendLang(
                player, "COMMAND.LADDER.ARGUMENTS.CLONE.CLONE-SUCCESS", "%ladder%", source.getName(), "%clone%", name);

        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> LadderSetupManager.getGUI(clone, GUIType.Ladder_Main)
                                .open(player),
                        3L);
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

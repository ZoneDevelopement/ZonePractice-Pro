package dev.nandi0813.practice.command.arena.arguments;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.util.Common;
import java.util.List;
import org.bukkit.entity.Player;

public final class FreezeArg {

    private FreezeArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.arena.freeze", "command.arena.no-permission")) return;

        if (args.length != 2) {
            Common.sendLang(player, "command.arena.arguments.freeze.command-help", "%label%", label);
            return;
        }

        Arena arena = ArenaManager.getInstance().getNormalArena(args[1]);
        if (arena == null) {
            Common.sendLang(player, "command.arena.arguments.freeze.not-exists", "%arena%", args[1]);
            return;
        }

        if (!arena.isEnabled()) {
            Common.sendLang(player, "command.arena.arguments.freeze.arena-frozen", "%arena%", arena.getName());
            return;
        }

        if (!arena.isFrozen())
            Common.sendLang(player, "command.arena.arguments.freeze.freeze-success", "%arena%", arena.getName());
        else Common.sendLang(player, "command.arena.arguments.freeze.unfreeze-success", "%arena%", arena.getName());

        arena.setFrozen(!arena.isFrozen());
        GUIManager.getInstance().searchGUI(GUIType.Arena_Summary).update();
        ArenaGUISetupManager.update(arena, GUIType.Arena_Main);
    }

    public static List<String> tabComplete(Player player, String[] args) {
        return Common.tabComplete(
                player,
                "zpp.arena.freeze",
                args,
                2,
                ArenaManager.getInstance().getNormalArenas().stream()
                        .filter(Arena::isEnabled)
                        .map(Arena::getName));
    }
}

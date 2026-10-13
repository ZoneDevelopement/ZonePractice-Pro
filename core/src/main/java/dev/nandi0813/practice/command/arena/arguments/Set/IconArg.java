package dev.nandi0813.practice.command.arena.arguments.Set;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.util.PlayerUtil;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.StringUtil;

public final class IconArg {

    private IconArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!player.hasPermission("zpp.setup")) {
            Common.sendLang(player, "COMMAND.ARENA.NO-PERMISSION");
            return;
        }

        if (args.length != 3) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.ICON.COMMAND-HELP", "%label%", label);
            return;
        }

        DisplayArena arena = ArenaManager.getInstance().getArena(args[2]);
        if (arena == null) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.ICON.ARENA-NOT-EXISTS", "%arena%", args[2]);
            return;
        }

        if (arena.isEnabled() && !ConfigManager.getBoolean("SETUP.ALLOW-ICON-EDIT-WHILE-ENABLED")) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.ICON.CANT-EDIT", "%arena%", arena.getName());
            return;
        }

        ItemStack icon = PlayerUtil.getPlayerMainHand(player);
        if (icon.getType().equals(Material.AIR)) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.ICON.ICON-IN-HAND");
            return;
        }

        if (icon.getItemMeta() == null || !icon.getItemMeta().hasDisplayName()) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.ICON.NO-DISPLAYNAME", "%arena%", arena.getDisplayName());
            return;
        }

        arena.setIcon(icon);

        GUIManager.getInstance().searchGUI(GUIType.Arena_Summary).update();
        ArenaGUISetupManager.getInstance()
                .getArenaSetupGUIs()
                .get(arena)
                .get(GUIType.Arena_Main)
                .update();

        Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.ICON.SAVED-ICON", "%arena%", arena.getName());
    }

    public static List<String> tabComplete(Player player, String[] args) {
        List<String> arguments = new ArrayList<>();
        if (!player.hasPermission("zpp.setup")) return arguments;

        if (args.length == 3) {
            for (DisplayArena arena : ArenaManager.getInstance().getArenaList()) arguments.add(arena.getName());

            return StringUtil.copyPartialMatches(args[2], arguments, new ArrayList<>());
        }

        return arguments;
    }
}

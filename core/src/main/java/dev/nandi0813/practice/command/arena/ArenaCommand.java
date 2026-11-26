package dev.nandi0813.practice.command.arena;

import dev.nandi0813.practice.command.arena.arguments.*;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public class ArenaCommand implements CommandExecutor, TabCompleter {

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Common.sendConsoleMMMessage(LanguageManager.getString("CANT-USE-CONSOLE"));
            return false;
        }

        if (args.length > 0) {
            switch (args[0]) {
                case "info":
                    InfoArg.run(player, label, args);
                    break;
                case "create":
                    CreateArg.run(player, label, args);
                    break;
                case "setup":
                    SetupArg.run(player, label, args);
                    break;
                case "delete":
                    DeleteArg.run(player, label, args);
                    break;
                case "set":
                    SetArg.run(player, label, args);
                    break;
                case "teleport":
                    TeleportArg.run(player, label, args);
                    break;
                case "freeze":
                    FreezeArg.run(player, label, args);
                    break;
                case "enable":
                    ArenaStatusArg.run(player, label, args, true);
                    break;
                case "disable":
                    ArenaStatusArg.run(player, label, args, false);
                    break;
                case "stop":
                    StopArg.run(player, label, args);
                    break;
                default:
                    HelpArg.run(player, label);
                    break;
            }
        } else HelpArg.run(player, label);

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> arguments = new ArrayList<>();
        List<String> completion = new ArrayList<>();
        if (!(sender instanceof Player player)) return arguments;

        if (args.length == 1) {
            if (player.hasPermission("zpp.setup")) {
                arguments.add("create");
                arguments.add("setup");
                arguments.add("delete");
                arguments.add("info");
                arguments.add("set");
                arguments.add("teleport");
                arguments.add("enable");
                arguments.add("disable");
            }

            if (player.hasPermission("zpp.arena.stop")) arguments.add("stop");
            if (player.hasPermission("zpp.arena.freeze")) arguments.add("freeze");

            StringUtil.copyPartialMatches(args[0], arguments, completion);
        } else {
            completion = switch (args[0]) {
                case "delete" -> DeleteArg.tabComplete(player, args);
                case "freeze" -> FreezeArg.tabComplete(player, args);
                case "enable" -> ArenaStatusArg.tabComplete(player, args, true);
                case "setup" -> SetupArg.tabComplete(player, args);
                case "disable" -> ArenaStatusArg.tabComplete(player, args, false);
                case "info" -> InfoArg.tabComplete(player, args);
                case "set" -> SetArg.tabComplete(player, args);
                case "stop" -> StopArg.tabComplete(player, args);
                case "teleport" -> TeleportArg.tabComplete(player, args);
                default -> completion;
            };
        }

        Collections.sort(completion);
        return completion;
    }
}

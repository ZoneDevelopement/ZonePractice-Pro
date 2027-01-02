package dev.nandi0813.practice.command.event;

import dev.nandi0813.practice.command.event.arguments.EventSetupArg;
import dev.nandi0813.practice.command.event.arguments.HelpArg;
import dev.nandi0813.practice.command.event.arguments.HostArg;
import dev.nandi0813.practice.command.event.arguments.JoinArg;
import dev.nandi0813.practice.command.event.arguments.StopArg;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public class EventCommand implements CommandExecutor, TabCompleter {

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Common.sendConsoleMMMessage(LanguageManager.getString("CANT-USE-CONSOLE"));
            return false;
        }

        if (args.length >= 1) {
            switch (args[0]) {
                case "host":
                    HostArg.run(player, label, args);
                    break;
                case "join":
                    JoinArg.run(player, label, args);
                    break;
                case "stop":
                    StopArg.run(player, label, args);
                    break;
                default:
                    EventType type = eventType(args[0]);
                    if (type != null) EventSetupArg.run(player, type, label, args);
                    else HelpArg.run(player, label);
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
            if (player.hasPermission("zpp.event.host")) arguments.add("host");
            if (player.hasPermission("zpp.event.join")) arguments.add("join");
            if (player.hasPermission("zpp.event.stop.collecting") || player.hasPermission("zpp.event.stop.live"))
                arguments.add("stop");
            if (player.hasPermission("zpp.setup")) {
                for (EventType type : EventType.values())
                    arguments.add(type.name().toLowerCase(Locale.ROOT));
            }

            StringUtil.copyPartialMatches(args[0], arguments, completion);
        } else if (args[0].equals("stop")) {
            completion = StopArg.tabComplete(player, args);
        } else {
            EventType type = eventType(args[0]);
            if (type != null) completion = EventSetupArg.tabComplete(player, type, args);
        }

        Collections.sort(completion);
        return completion;
    }

    private static EventType eventType(String name) {
        if (name.equals("jn")) return EventType.JUGGERNAUT;
        for (EventType type : EventType.values())
            if (type.name().toLowerCase(Locale.ROOT).equals(name)) return type;
        return null;
    }
}

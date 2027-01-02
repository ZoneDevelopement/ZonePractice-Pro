package dev.nandi0813.practice.command.singlecommands;

import dev.nandi0813.practice.manager.queue.QueueModes;
import java.util.Arrays;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class QueueCommand implements CommandExecutor {

    private final UnrankedCommand unrankedCommand = new UnrankedCommand();
    private final RankedCommand rankedCommand = new RankedCommand();

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("ranked")) {
            return rankedCommand.onCommand(sender, cmd, label, Arrays.copyOfRange(args, 1, args.length));
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("unranked")) {
            return unrankedCommand.onCommand(sender, cmd, label, Arrays.copyOfRange(args, 1, args.length));
        }

        if (!QueueModes.unrankedEnabled()) return rankedCommand.onCommand(sender, cmd, label, args);

        return unrankedCommand.onCommand(sender, cmd, label, args);
    }
}

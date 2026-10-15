package dev.nandi0813.practice.command.privatemessage;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.Common;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ReplyCommand extends PrivateMessageCommand {

    public ReplyCommand() {
        super("reply", new String[] {"r", "re"});
    }

    @Override
    public void executeCommand(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Common.sendConsoleMMMessage(LanguageManager.getString("CANT-USE-CONSOLE"));
            return;
        }

        if (args.length < 1) {
            Common.sendLang(player, "COMMAND.PRIVATE-MESSAGE.REPLY.COMMAND-HELP", "%label%", label);
            return;
        }

        if (!MessageCommand.getLatestMessage().containsKey(player)) {
            Common.sendLang(player, "COMMAND.PRIVATE-MESSAGE.REPLY.NO-MESSAGE");
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (!profile.isPrivateMessages()) {
            Common.sendLang(player, "COMMAND.PRIVATE-MESSAGE.REPLY.CANT-REPLY");
            return;
        }

        Player target = MessageCommand.getLatestMessage().get(player);
        if (!target.isOnline()) {
            Common.sendLang(player, "COMMAND.PRIVATE-MESSAGE.REPLY.PLAYER-LEFT", "%target%", target.getName());
            return;
        }

        Profile targetProfile = ProfileManager.getInstance().getProfile(target);
        if (!targetProfile.isPrivateMessages() && !player.hasPermission("zpp.bypass.privatemessage")) {
            Common.sendLang(player, "COMMAND.PRIVATE-MESSAGE.REPLY.CANT-REPLY2", "%target%", target.getName());
            return;
        }

        StringBuilder message = new StringBuilder();
        for (String arg : args) message.append(arg).append(" ");

        Common.sendLang(
                player,
                "COMMAND.PRIVATE-MESSAGE.REPLY.SENDER-MESSAGE",
                "%sender%",
                player.getName(),
                "%receiver%",
                target.getName(),
                "%message%",
                message.toString());
        Common.sendLang(
                target,
                "COMMAND.PRIVATE-MESSAGE.REPLY.RECEIVER-MESSAGE",
                "%sender%",
                player.getName(),
                "%receiver%",
                target.getName(),
                "%message%",
                message.toString());

        MessageCommand.getLatestMessage().put(target, player);
        MessageCommand.getLatestMessage().put(player, target);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        return null;
    }
}

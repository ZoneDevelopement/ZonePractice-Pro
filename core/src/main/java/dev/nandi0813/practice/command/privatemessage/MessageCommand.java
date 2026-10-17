package dev.nandi0813.practice.command.privatemessage;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.ChatFormatUtil;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MessageCommand extends PrivateMessageCommand {

    @Getter
    public static HashMap<Player, Player> latestMessage = new HashMap<>();

    public MessageCommand() {
        super("message", new String[] {"m", "msg", "tell", "whisper", "w"});
    }

    @Override
    public void executeCommand(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Common.sendConsoleMMMessage(LanguageManager.getString("CANT-USE-CONSOLE"));
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);

        if (args.length < 2) {
            Common.sendLang(player, "COMMAND.PRIVATE-MESSAGE.MESSAGE.COMMAND-HELP", "%label%", label);
            return;
        }

        if (!profile.isPrivateMessages()) {
            Common.sendLang(player, "COMMAND.PRIVATE-MESSAGE.MESSAGE.CANT-SEND");
            return;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            Common.sendLang(player, "COMMAND.PRIVATE-MESSAGE.MESSAGE.TARGET-OFFLINE", "%target%", args[0]);
            return;
        }

        Profile targetProfile = ProfileManager.getInstance().getProfile(target);
        if (player != target && targetProfile.isHideFromPlayers() && !player.hasPermission("zpp.staffmode.see")) {
            Common.sendLang(player, "COMMAND.PRIVATE-MESSAGE.MESSAGE.TARGET-HIDE", "%target%", target.getName());
            return;
        }

        if (!targetProfile.isPrivateMessages() && !player.hasPermission("zpp.bypass.privatemessage")) {
            Common.sendLang(player, "COMMAND.PRIVATE-MESSAGE.MESSAGE.CANT-SEND2", "%target%", target.getName());
            return;
        }

        String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        String senderFormat = LanguageManager.getString("COMMAND.PRIVATE-MESSAGE.MESSAGE.SENDER-MESSAGE");
        String receiverFormat = LanguageManager.getString("COMMAND.PRIVATE-MESSAGE.MESSAGE.RECEIVER-MESSAGE");
        if (senderFormat != null)
            Common.send(
                    player,
                    ChatFormatUtil.formatChatMessage(
                            player,
                            senderFormat.replace("%sender%", player.getName()).replace("%receiver%", target.getName()),
                            message));
        if (receiverFormat != null)
            Common.send(
                    target,
                    ChatFormatUtil.formatChatMessage(
                            target,
                            receiverFormat
                                    .replace("%sender%", player.getName())
                                    .replace("%receiver%", target.getName()),
                            message));

        latestMessage.put(target, player);
        latestMessage.put(player, target);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> results = new ArrayList<>();
        if (!(sender instanceof Player player)) return results;

        if (args.length == 1) {
            List<String> onlineNames = new ArrayList<>();

            for (Player online : Bukkit.getOnlinePlayers()) {
                Profile onlineProfile = ProfileManager.getInstance().getProfile(online);
                if (player != online
                        && (!onlineProfile.isHideFromPlayers() || player.hasPermission("zpp.staffmode.see"))
                        && (onlineProfile.isPrivateMessages() || player.hasPermission("zpp.bypass.privatemessage")))
                    onlineNames.add(online.getName());
            }

            return org.bukkit.util.StringUtil.copyPartialMatches(args[0], onlineNames, new ArrayList<>());
        }

        return results;
    }
}

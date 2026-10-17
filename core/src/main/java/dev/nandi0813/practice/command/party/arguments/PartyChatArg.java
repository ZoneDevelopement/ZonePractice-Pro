package dev.nandi0813.practice.command.party.arguments;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.ChatFormatUtil;
import dev.nandi0813.practice.util.Common;
import java.util.Arrays;
import org.bukkit.entity.Player;

public final class PartyChatArg {

    private PartyChatArg() {}

    public static void ChatCommand(Player player, String[] args) {
        if (!ConfigManager.isPartyChatEnabled()) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.CHAT.DISABLED");
            return;
        }

        Party party = PartyManager.getInstance().getParty(player);
        if (party == null) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.CHAT.NO-PARTY");
            return;
        }

        if (!party.canUsePartyChat(player)) {
            Common.sendLang(player, "PARTY.PARTY-CHAT-DISABLED-BY-LEADER");
            return;
        }

        if (args.length == 1) {
            Profile profile = ProfileManager.getInstance().getProfile(player);
            profile.setPartyChat(!profile.isPartyChat());
            String key = profile.isPartyChat()
                    ? "COMMAND.PARTY.ARGUMENTS.CHAT.CHAT-ENABLED"
                    : "COMMAND.PARTY.ARGUMENTS.CHAT.CHAT-DISABLED";
            Common.sendLang(player, key);
            return;
        }

        String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        String format = ChatFormatUtil.buildPartyChatMessage(player);
        for (Player member : party.getMembers())
            Common.send(member, ChatFormatUtil.formatChatMessage(member, format, message));
    }
}

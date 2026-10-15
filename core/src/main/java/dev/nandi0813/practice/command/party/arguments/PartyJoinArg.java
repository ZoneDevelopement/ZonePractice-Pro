package dev.nandi0813.practice.command.party.arguments;

import dev.nandi0813.practice.util.Common;
import org.bukkit.entity.Player;

public final class PartyJoinArg {

    private PartyJoinArg() {}

    public static void JoinCommand(Player player, String label, String[] args) {
        if (args.length != 2) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.ACCEPT.COMMAND-HELP2", "%label%", label);
            return;
        }

        PartyAcceptArg.AcceptCommand(player, label, args);
    }
}

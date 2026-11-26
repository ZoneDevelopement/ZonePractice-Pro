package dev.nandi0813.practice.command.party.arguments;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partyvsparty.PartyVsParty;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.util.Common;
import org.bukkit.entity.Player;

public final class PartySurrenderArg {

    private PartySurrenderArg() {}

    public static void SurrenderCommand(Player player, String label, String[] args) {
        if (args.length != 1) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.SURRENDER.COMMAND-HELP", "%label%", label);
            return;
        }

        Party party = PartyManager.getInstance().getParty(player);
        if (party == null) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.SURRENDER.NO-PARTY");
            return;
        }

        if (!party.getLeader().equals(player)) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.SURRENDER.NOT-LEADER");
            return;
        }

        Match match = party.getMatch();
        if (match == null || match.getStatus() == MatchStatus.END || match.getStatus() == MatchStatus.OVER) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.SURRENDER.NOT-IN-MATCH");
            return;
        }

        if (match.getCurrentRound() == null || match.getCurrentRound().getRoundStatus() == RoundStatus.END) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.SURRENDER.NOT-NOW");
            return;
        }

        match.sendMessage(
                LanguageManager.getString("COMMAND.PARTY.ARGUMENTS.SURRENDER.SURRENDERED")
                        .replace("%player%", player.getName()),
                true);

        if (match instanceof PartyVsParty partyVsParty) partyVsParty.surrender(party);
        else match.endMatch();
    }
}

package dev.nandi0813.practice.command.party.arguments;

import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Common;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class PartyAcceptArg {

    private PartyAcceptArg() {}

    public static void AcceptCommand(Player player, String label, String[] args) {
        if (args.length != 2) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.ACCEPT.COMMAND-HELP", "%label%", label);
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (!profile.getStatus().equals(ProfileStatus.LOBBY)) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.ACCEPT.CANT-JOIN-NOW");
            return;
        }

        if (profile.isParty()) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.ACCEPT.ALREADY-MEMBER");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.ACCEPT.TARGET-OFFLINE", "%target%", args[1]);
            return;
        }

        Party party = PartyManager.getInstance().getParty(target);
        if (party == null) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.ACCEPT.PARTY-NOT-EXISTS");
            return;
        }

        if (party.getMembers().size() >= party.getMaxPlayerLimit()) {
            Common.sendLang(
                    player,
                    "COMMAND.PARTY.ARGUMENTS.ACCEPT.PARTY-FULL",
                    "%leader%",
                    party.getLeader().getName());
            return;
        }

        if (party.isPublicParty() && !party.getInvites().containsKey(player)) {
            if (!Common.checkPermission(player, "zpp.party.joinpublic", "PARTY.NO-PERMISSION")) return;
            party.addMember(player);
        } else {
            if (!party.getInvites().containsKey(player)) {
                Common.sendLang(
                        player,
                        "COMMAND.PARTY.ARGUMENTS.ACCEPT.NO-INVITE",
                        "%leader%",
                        party.getLeader().getName());
                return;
            }

            if (party.getInvites().get(player) + PartyManager.INVITE_COOLDOWN > System.currentTimeMillis()) {
                profile.setSpectatorMode(false);
                party.addMember(player);
            } else
                Common.sendLang(
                        player,
                        "COMMAND.PARTY.ARGUMENTS.ACCEPT.INVITE-EXPIRED",
                        "%leader%",
                        party.getLeader().getName());

            party.getInvites().remove(player);
        }
    }
}

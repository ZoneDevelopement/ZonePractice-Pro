package dev.nandi0813.practice.command.party.arguments;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public final class PartyInviteArg {

    private PartyInviteArg() {}

    public static void InviteCommand(Player player, String label, String[] args) {
        if (args.length != 2) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.INVITE.COMMAND-HELP", "%label%", label);
            return;
        }

        Party party = PartyManager.getInstance().getParty(player);
        if (party == null) {
            // Validate the target first so a failed invite does not leave an empty party behind.
            Player newTarget = Bukkit.getPlayer(args[1]);
            if (newTarget == null) {
                Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.INVITE.TARGET-OFFLINE", "%target%", args[1]);
                return;
            }
            if (player.equals(newTarget)) {
                Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.INVITE.CANT-INVITE-YOURSELF");
                return;
            }
            if (!ProfileManager.getInstance().getProfile(newTarget).isPartyInvites()) {
                Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.INVITE.NO-INVITES", "%target%", newTarget.getName());
                return;
            }
            PartyManager.getInstance().createParty(player);
            party = PartyManager.getInstance().getParty(player);
            if (party == null) return; // createParty already told the player why
        }

        if (!party.isAllInvite() && !party.getLeader().equals(player)) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.INVITE.CANT-INVITE");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.INVITE.TARGET-OFFLINE", "%target%", args[1]);
            return;
        }

        if (player.equals(target)) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.INVITE.CANT-INVITE-YOURSELF");
            return;
        }

        if (party.getMembers().contains(target)) {
            Common.sendLang(
                    player, "COMMAND.PARTY.ARGUMENTS.INVITE.PLAYER-ALREADY-IN-PARTY", "%target%", target.getName());
            return;
        }

        if (party.getMembers().size() >= party.getMaxPlayerLimit()) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.INVITE.PARTY-FULL");
            return;
        }

        Profile targetProfile = ProfileManager.getInstance().getProfile(target);
        if (!targetProfile.isPartyInvites()) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.INVITE.NO-INVITES", "%target%", target.getName());
            return;
        }

        if (party.getInvites().containsKey(target)
                && (party.getInvites().get(target) + PartyManager.INVITE_COOLDOWN > System.currentTimeMillis())) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.INVITE.ALREADY-INVITED", "%target%", target.getName());
            return;
        }

        party.getInvites().put(target, System.currentTimeMillis());

        party.sendMessage(LanguageManager.getString("COMMAND.PARTY.ARGUMENTS.INVITE.PLAYER-INVITED")
                .replace("%target%", target.getName()));
        Common.sendLang(target, "COMMAND.PARTY.ARGUMENTS.INVITE.PLAYER-GOT-INVITE", "%inviter%", player.getName());
    }

    public static List<String> invitableNames(Player player) {
        List<String> names = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.equals(player)) continue;
            Profile onlineProfile = ProfileManager.getInstance().getProfile(online);
            if (onlineProfile.isParty()) continue;

            names.add(online.getName());
        }
        return names;
    }

    public static List<String> tabComplete(Player player, String[] args) {
        List<String> arguments = new ArrayList<>();

        Party party = PartyManager.getInstance().getParty(player);

        if (party == null || party.getLeader().equals(player) || party.isAllInvite()) {
            if (args.length == 2) {
                arguments.addAll(invitableNames(player));

                return StringUtil.copyPartialMatches(args[1], arguments, new ArrayList<>());
            }
        }

        return arguments;
    }
}

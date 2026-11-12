package dev.nandi0813.practice.listener;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.command.privatemessage.MessageCommand;
import dev.nandi0813.practice.manager.bot.BotIdentity;
import dev.nandi0813.practice.manager.duel.DuelManager;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.nametag.NametagManager;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.util.cooldown.PlayerCooldown;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerQuit implements Listener {

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerQuit(PlayerQuitEvent e) {
        e.quitMessage(Component.empty());
        final Player player = e.getPlayer();
        if (BotIdentity.isManaged(player.getUniqueId())) return;

        NametagManager.getInstance().onPlayerQuit(player);
        ServerManager.getInstance().onPlayerQuit(player);
        PlayerCooldown.clearPlayer(player);

        StatisticListener.getCURRENT_CPS().remove(player);
        StatisticListener.getCPS().remove(player);
        StatisticListener.getCURRENT_COMBO().remove(player);

        MessageCommand.latestMessage.remove(player);
        MessageCommand.latestMessage.values().removeIf(target -> target.equals(player));

        DuelManager.getInstance().getPendingRequestTarget().remove(player);
        DuelManager.getInstance().getPendingRequestTarget().values().removeIf(target -> target.equals(player));

        final Profile profile = ProfileManager.getInstance().getProfile(player);
        final Party party = PartyManager.getInstance().getParty(player);

        if (party != null) party.removeMember(player, false);

        MatchManager.getInstance().invalidateRematchByPlayer(player);

        if (profile != null) {
            profile.getActionBar().resetForReconnect();

            profile.setLastJoin(System.currentTimeMillis());
            profile.setStaffMode(false);
            profile.setHideFromPlayers(false);

            // Check how many custom kits the player is allowed to save.
            int customKitPerm = profile.getCustomKitPerm();
            if (customKitPerm > 0) profile.setAllowedCustomKits(customKitPerm);

            profile.setPlayerCustomKitSelector(null);

            if (ZonePractice.getInstance().isEnabled()) {
                Bukkit.getScheduler()
                        .runTaskLater(ZonePractice.getInstance(), () -> profile.setStatus(ProfileStatus.OFFLINE), 5L);

                UUID uuid = player.getUniqueId();
                Bukkit.getScheduler()
                        .runTaskLater(
                                ZonePractice.getInstance(),
                                () -> ProfileManager.getInstance().demoteOfflineProfile(uuid),
                                40L);
            }
        }

        ProfileManager.getInstance().clearPlayerReference(player);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerKick(PlayerKickEvent e) {
        Player player = e.getPlayer();
        if (BotIdentity.isManaged(player.getUniqueId())) return;

        NametagManager.getInstance().onPlayerQuit(player);
        ServerManager.getInstance().onPlayerQuit(player);
        PlayerCooldown.clearPlayer(player);

        StatisticListener.getCURRENT_CPS().remove(player);
        StatisticListener.getCPS().remove(player);
        StatisticListener.getCURRENT_COMBO().remove(player);

        MessageCommand.latestMessage.remove(player);
        MessageCommand.latestMessage.values().removeIf(target -> target.equals(player));

        MatchManager.getInstance().invalidateRematchByPlayer(player);

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile != null) {
            profile.getActionBar().resetForReconnect();
            profile.setLastJoin(System.currentTimeMillis());
            profile.setStaffMode(false);
            profile.setHideFromPlayers(false);

            if (ZonePractice.getInstance().isEnabled()) {
                UUID uuid = player.getUniqueId();
                Bukkit.getScheduler()
                        .runTaskLater(
                                ZonePractice.getInstance(),
                                () -> {
                                    profile.setStatus(ProfileStatus.OFFLINE);
                                    ProfileManager.getInstance().demoteOfflineProfile(uuid);
                                },
                                40L);
            }
        }

        ProfileManager.getInstance().clearPlayerReference(player);
    }
}

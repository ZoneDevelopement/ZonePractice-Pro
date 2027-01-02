package dev.nandi0813.practice.listener;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.ChatFormatUtil;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.Collection;
import java.util.Set;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class PlayerChatListener implements Listener {

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerChat(AsyncChatEvent e) {
        Player player = e.getPlayer();

        Profile profile = ProfileManager.getInstance().getProfile(player);
        Party party = PartyManager.getInstance().getParty(player);

        String rawMessage = PlainTextComponentSerializer.plainText().serialize(e.message());

        // Party chat
        String partyChatShortcut = ConfigManager.getPartyChatShortcut();
        boolean partyChatShortcutUsed = !partyChatShortcut.isEmpty() && rawMessage.startsWith(partyChatShortcut);

        if (ConfigManager.isPartyChatEnabled()
                && profile.isParty()
                && party != null
                && (partyChatShortcutUsed || profile.isPartyChat())) {

            String partyChatMessage =
                    partyChatShortcutUsed ? rawMessage.substring(partyChatShortcut.length()) : rawMessage;

            if (party.canUsePartyChat(player)) {

                setViewers(e, party.getMembers());

                applyRenderer(e, partyChatMessage, ChatFormatUtil.buildPartyChatMessage(player));

            } else {
                e.setCancelled(true);

                String cantUse = LanguageManager.getString("PARTY.PARTY-CHAT-DISABLED-BY-LEADER");

                Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> Common.sendMMMessage(player, cantUse));
            }

            return;
        }

        // Staff chat toggle
        if (profile.isStaffChat()) {

            applyStaffChat(e, player, rawMessage);

            return;
        }

        // Staff shortcut
        if (player.hasPermission("zpp.staff")
                && ConfigManager.getBoolean("CHAT.STAFF-CHAT.SHORTCUT")
                && rawMessage.startsWith("#")) {

            applyStaffChat(e, player, rawMessage.substring(1));

            return;
        }

        // Server chat
        applyMatchChatIsolation(e, player);
        if (ConfigManager.getBoolean("CHAT.SERVER-CHAT-ENABLED")) {
            applyRenderer(e, rawMessage, ChatFormatUtil.buildServerChatMessage(profile, player));
        }
    }

    private void applyStaffChat(AsyncChatEvent e, Player player, String message) {

        setViewers(e, ChatFormatUtil.getStaffRecipients());

        applyRenderer(e, message, ChatFormatUtil.buildStaffChatMessage(player));
    }

    private void applyRenderer(AsyncChatEvent e, String message, String formatString) {

        e.renderer((_, _, _, viewer) ->
                ChatFormatUtil.renderMessage(viewer instanceof Player p ? p : null, formatString, message));
    }

    private void applyMatchChatIsolation(AsyncChatEvent e, Player sender) {

        if (!ConfigManager.isMatchChatIsolated()) {
            return;
        }

        MatchManager matchManager = MatchManager.getInstance();
        FFAManager ffaManager = FFAManager.getInstance();

        Set<Audience> viewers = e.viewers();

        viewers.add(Bukkit.getConsoleSender());

        Match match = matchManager.getLiveMatchByPlayer(sender);

        if (match != null) {
            viewers.clear();
            viewers.addAll(match.getPlayers());
            if (ConfigManager.isShowMatchChatToSpectators()) {
                viewers.addAll(match.getSpectators());
            }
            return;
        }

        FFA ffa = ffaManager.getFFAByPlayer(sender);

        if (ffa != null) {
            viewers.clear();
            viewers.addAll(ffa.getPlayers().keySet());
            if (ConfigManager.isShowMatchChatToSpectators()) {
                viewers.addAll(ffa.getSpectators());
            }
            return;
        }

        Spectatable watched = SpectatorManager.getInstance().getSpectators().get(sender);
        viewers.removeIf(viewer -> {
            if (!(viewer instanceof Player recipient)) return false;
            Spectatable fight = matchManager.getLiveMatchByPlayer(recipient);
            if (fight == null) fight = ffaManager.getFFAByPlayer(recipient);
            return fight != null && (fight != watched || !wantsSpectatorMessages(recipient));
        });
    }

    private static boolean wantsSpectatorMessages(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        return profile != null && profile.isSpectatorMessages();
    }

    private void setViewers(AsyncChatEvent e, Collection<? extends Audience> targets) {

        Set<Audience> viewers = e.viewers();

        viewers.clear();

        viewers.add(Bukkit.getConsoleSender());
        viewers.addAll(targets);
    }
}

package dev.nandi0813.practice.util.entityhider;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.TextureProperty;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoRemove;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import dev.nandi0813.api.Event.Spectate.End.MatchSpectateEndEvent;
import dev.nandi0813.api.Event.Spectate.Start.MatchSpectateStartEvent;
import dev.nandi0813.api.Interface.BotOpponent;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.bot.BotIdentity;
import dev.nandi0813.practice.manager.bot.BotManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.nametag.NametagManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.manager.server.WorldEnum;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.NameFormatUtil;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public class PlayerHider implements Listener {

    private static PlayerHider instance;

    public static PlayerHider getInstance() {
        if (instance == null) instance = new PlayerHider();
        return instance;
    }

    private PlayerHider() {
        Bukkit.getPluginManager().registerEvents(this, ZonePractice.getInstance());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void playerJoin(PlayerJoinEvent e) {
        if (BotIdentity.isManaged(e.getPlayer().getUniqueId())) return;
        if (checkInvalidLobby()) return;

        final Player player = e.getPlayer();
        final Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> {
                            for (Player online : Bukkit.getOnlinePlayers()) {
                                if (player == online) continue;

                                Profile onlineProfile =
                                        ProfileManager.getInstance().getProfile(online);
                                if (onlineProfile == null) continue;
                                ProfileStatus onlineStatus = onlineProfile.getStatus();

                                /*
                                 * Hide the player from the online.
                                 */
                                if (onlineStatus.equals(ProfileStatus.MATCH)
                                        || onlineStatus.equals(ProfileStatus.EVENT)
                                        || onlineStatus.equals(ProfileStatus.FFA)) {
                                    hidePlayer(online, player);
                                    if (!ConfigManager.isShowPlayersInTab()) {
                                        hidePlayer(player, online);
                                    }
                                } else if (!onlineStatus.equals(ProfileStatus.SPECTATE)
                                        && onlineProfile.isHidePlayers()) {
                                    hidePlayer(online, player);
                                } else if (profile.isHideFromPlayers() && !online.hasPermission("zpp.staffmode.see")) {
                                    hidePlayer(online, player);
                                }

                                /*
                                 * Hide the online from the player.
                                 */
                                if (onlineProfile.isHideFromPlayers() && !player.hasPermission("zpp.staffmode.see")) {
                                    hidePlayer(player, online);
                                } else if (profile.isHidePlayers()
                                        && ServerManager.getInstance()
                                                        .getInWorld()
                                                        .get(online)
                                                == WorldEnum.LOBBY) {
                                    hidePlayer(player, online);
                                }
                            }
                        },
                        2L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void playerTeleport(PlayerTeleportEvent e) {
        if (BotIdentity.isManaged(e.getPlayer().getUniqueId())) return;
        if (checkInvalidLobby()) return;
        if (e.getFrom().getWorld().equals(e.getTo().getWorld())) return;

        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> {
                            if (ServerManager.getInstance().getInWorld().get(player) != WorldEnum.LOBBY) return;

                            for (Player online : Bukkit.getOnlinePlayers()) {
                                if (player == online) continue;

                                Profile onlineProfile =
                                        ProfileManager.getInstance().getProfile(online);
                                if (onlineProfile == null) continue;

                                // Handle the teleported player
                                if (profile.isHidePlayers()
                                        && ServerManager.getInstance()
                                                        .getInWorld()
                                                        .get(online)
                                                == WorldEnum.LOBBY) {
                                    hidePlayer(player, online);
                                } else if (!onlineProfile.isHideFromPlayers()
                                        || player.hasPermission("zpp.staffmode.see")) {
                                    showPlayer(player, online);
                                } else {
                                    hidePlayer(player, online);
                                }

                                // Handle the online player
                                if (!(onlineProfile.getStatus().equals(ProfileStatus.MATCH)
                                        || onlineProfile.getStatus().equals(ProfileStatus.EVENT)
                                        || onlineProfile.getStatus().equals(ProfileStatus.FFA))) {
                                    if (onlineProfile.isHidePlayers()
                                            && ServerManager.getInstance()
                                                            .getInWorld()
                                                            .get(online)
                                                    == WorldEnum.LOBBY) {
                                        hidePlayer(online, player);
                                    } else if (!profile.isHideFromPlayers()
                                            || online.hasPermission("zpp.staffmode.see")) {
                                        showPlayer(online, player);
                                        showTabEntry(online, player);
                                    } else if (profile.isHideFromPlayers()
                                            || !online.hasPermission("zpp.staffmode.see")) {
                                        hidePlayer(online, player);
                                    }
                                } else if (!ConfigManager.isShowPlayersInTab()) {
                                    hidePlayer(player, online);
                                }
                            }
                        },
                        2L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent e) {
        if (BotIdentity.isManaged(e.getPlayer().getUniqueId())) return;
        if (!ConfigManager.isShowPlayersInTab() && !ConfigManager.isShowSpectatorsInTab()) return;

        final UUID uuid = e.getPlayer().getUniqueId();

        /*
         * The tab list entry of a hidden player (SHOW-PLAYERS-IN-TAB) is sent manually, so the server does not
         * remove it when the player disconnects. Removing it for everyone is safe, clients ignore the removal of
         * a player they do not know.
         */
        final WrapperPlayServerPlayerInfoRemove packet = new WrapperPlayServerPlayerInfoRemove(uuid);

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getUniqueId().equals(uuid)) continue;

            PacketEvents.getAPI().getPlayerManager().sendPacket(online, packet);
        }
    }

    /**
     * When a player starts spectating a match, hide the player from other spectators if they have the option enabled, and
     * show the player to the players in the match
     *
     * @param e The event that is being called.
     */
    @EventHandler
    public void onSpectatingStart(MatchSpectateStartEvent e) {
        if (e.getMatch() instanceof BotMatch) return;
        if (e.isCancelled()) return;
        Player player = e.getPlayer();
        showSpectatingMatch(player, e.getMatch());
    }

    public void showSpectatingMatch(Player player, dev.nandi0813.api.Interface.Match match) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        for (Player online : match.getSpectators()) {
            if (player == online) continue;

            if (profile.isHideSpectators()) hidePlayer(player, online, false);

            if (ProfileManager.getInstance().getProfile(online).isHidePlayers()) hidePlayer(online, player);
        }

        // Show match players.
        for (Player matchPlayer : match.getPlayers()) showPlayer(player, matchPlayer);

        // Show the spectator in the tab list of the fighters, with the configured prefix in front of the
        // name. Sent per viewer, because the tab list name of a player is global.
        if (ConfigManager.isShowSpectatorsInTab()) {
            Component tabName = NametagManager.getInstance().getTabListName(player);
            String prefix = ConfigManager.getSpectatorTabPrefix();

            if (!prefix.isEmpty()) {
                tabName = NameFormatUtil.parseConfiguredComponent(prefix.replace("%player%", player.getName()))
                        .append(tabName);
            }

            for (Player matchPlayer : match.getPlayers()) showTabEntry(matchPlayer, player, tabName);
        }

        // Hide other players.
        if (match instanceof Match) {
            for (Player hide : MatchManager.getInstance().getHidePlayers((Match) match)) {
                this.hidePlayer(player, hide, false);
            }
        }
    }

    /**
     * Takes the spectator back out of the tab list of the fighters once they stopped spectating. The
     * global tab list name only updates the name and keeps the entry listed, so it has to be undone here.
     */
    @EventHandler
    public void onSpectatingEnd(MatchSpectateEndEvent e) {
        boolean keepInTab = ConfigManager.isShowPlayersInTab();
        Player spectator = e.getPlayer();

        for (Player fighter : e.getMatch().getPlayers()) {
            if (fighter.equals(spectator)) continue;

            if (keepInTab) {
                showTabEntry(fighter, spectator);
            } else {
                removeTabEntry(fighter, spectator);
            }
        }
    }

    /**
     * If the player is in the lobby, hide or show all players in the lobby
     *
     * @param player The player who is toggling their lobby visibility.
     */
    public void toggleLobbyVisibility(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);

        if (!ServerManager.getInstance().getInWorld().get(player).equals(WorldEnum.LOBBY)) return;

        for (Player online : ServerManager.getInstance().getInWorld().keySet()) {
            if (player.equals(online)) continue;
            if (!ServerManager.getInstance().getInWorld().get(online).equals(WorldEnum.LOBBY)) continue;

            if (profile.isHidePlayers()) {
                hidePlayer(player, online);
            } else {
                Profile onlineProfile = ProfileManager.getInstance().getProfile(online);

                if (!onlineProfile.isHideFromPlayers() || player.hasPermission("zpp.staffmode.see")) {
                    showPlayer(player, online);
                }
            }
        }
    }

    /**
     * If the player is spectating, hide or show all the other spectators in the match
     *
     * @param player The player who is toggling their visibility
     */
    public void toggleSpectatorVisibility(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);

        if (profile.getStatus().equals(ProfileStatus.SPECTATE)) {
            Match match = MatchManager.getInstance().getLiveMatchBySpectator(player);

            if (match != null && match.getSpectators().size() > 1) {
                for (Player online : match.getSpectators()) {
                    if (player.equals(online)) continue;

                    Profile onlineProfile = ProfileManager.getInstance().getProfile(online);
                    if (profile.isHideSpectators()) {
                        hidePlayer(player, online);
                    } else {
                        if (!onlineProfile.isHideFromPlayers() || player.hasPermission("zpp.staffmode.see")) {
                            showPlayer(player, online);
                        }
                    }
                }
            }
            /*
             *
             * CURRENTLY SPECTATOR MODE DURING EVENTS IS NOT SUPPORTED.
             *
             */
        }
    }

    /**
     * If the player is in staff mode, hide them from all players who are not in staff mode
     *
     * @param player The player who is toggling staff mode.
     */
    public void toggleStaffVisibility(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (player.equals(online)) continue;

            if (profile.isHideFromPlayers()) {
                if (online.hasPermission("zpp.staffmode.see")) continue;

                hidePlayer(online, player);
            } else {
                if (ServerManager.getInstance().getInWorld().get(online) != WorldEnum.LOBBY) continue;

                Profile onlineProfile = ProfileManager.getInstance().getProfile(online);

                if (!onlineProfile.isHidePlayers()) showPlayer(online, player);
                else hidePlayer(online, player);
            }
        }
    }

    public void hidePlayer(Player observer, Player target) {
        hidePlayer(observer, target, ConfigManager.isShowPlayersInLobbyTab() && isLobbyPlayer(observer));
    }

    public void hidePlayer(Player observer, Player target, boolean keepInLobbyTab) {
        if (BotIdentity.isManaged(observer.getUniqueId())) return;
        if (BotIdentity.isManaged(target.getUniqueId())) {
            BotMatch match = getOwnedBotMatch(target);
            BotOpponent actor = match == null ? null : match.getActor(target.getUniqueId());
            if (actor != null) actor.hide(observer);
            else observer.hideEntity(ZonePractice.getInstance(), target);
            return;
        }
        boolean inLobby = keepInLobbyTab && ConfigManager.isShowPlayersInLobbyTab();
        boolean showPlayersInTab = ConfigManager.isShowPlayersInTab() || inLobby;

        observer.hidePlayer(ZonePractice.getInstance(), target);

        if (showPlayersInTab) {
            showTabEntry(
                    observer, target, inLobby ? NametagManager.getInstance().getTabListName(target) : null);
        } else {
            removeTabEntry(observer, target);
        }
    }

    /**
     * Hides an eliminated fighter from a match player but keeps its tab entry with the current tab list
     * name, so the struck name stays visible. Paper's hide removes the client entry, so the name is resent.
     */
    public void hideEliminated(Player observer, Player target) {
        if (!ConfigManager.getBoolean("MATCH-SETTINGS.STRIKE-DEAD-PLAYERS-IN-TAB", true)
                || BotIdentity.isManaged(observer.getUniqueId())
                || BotIdentity.isManaged(target.getUniqueId())) {
            hidePlayer(observer, target);
            return;
        }
        observer.hidePlayer(ZonePractice.getInstance(), target);
        showTabEntry(observer, target, NametagManager.getInstance().getTabListName(target));
    }

    private boolean isLobbyPlayer(Player player) {
        if (ServerManager.getInstance().getInWorld().get(player) != WorldEnum.LOBBY) return false;

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return false;

        ProfileStatus status = profile.getStatus();
        return status == ProfileStatus.LOBBY
                || status == ProfileStatus.QUEUE
                || status == ProfileStatus.EDITOR
                || status == ProfileStatus.CUSTOM_EDITOR
                || status == ProfileStatus.STAFF_MODE;
    }

    /**
     * Takes the tab list entry of {@code target} away from {@code observer} without touching the
     * entity visibility, so the caller stays in charge of who can see the player.
     */
    public void removeTabEntry(Player observer, Player target) {
        if (BotIdentity.isManaged(observer.getUniqueId()) || BotIdentity.isManaged(target.getUniqueId())) return;
        WrapperPlayServerPlayerInfoUpdate.PlayerInfo playerInfo =
                new WrapperPlayServerPlayerInfoUpdate.PlayerInfo(target.getUniqueId());
        playerInfo.setListed(false);

        WrapperPlayServerPlayerInfoUpdate playerInfoUpdate = new WrapperPlayServerPlayerInfoUpdate(
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LISTED, playerInfo);

        PacketEvents.getAPI().getPlayerManager().sendPacket(observer, playerInfoUpdate);
    }

    public void showPlayer(Player observer, Player target) {
        if (BotIdentity.isManaged(observer.getUniqueId())) return;
        if (BotIdentity.isManaged(target.getUniqueId())) {
            BotMatch match = getOwnedBotMatch(target);
            BotOpponent actor = match == null ? null : match.getActor(target.getUniqueId());
            if (actor != null
                    && (match.isHuman(observer) || match.getSpectators().contains(observer))) actor.show(observer);
            return;
        }
        observer.showPlayer(ZonePractice.getInstance(), target);
    }

    private BotMatch getOwnedBotMatch(Player target) {
        ZonePractice plugin = ZonePractice.getInstance();
        BotManager manager = plugin == null ? null : plugin.getBotManager();
        return manager == null ? null : manager.getCombatMatch(target);
    }

    /**
     * Re-lists {@code target} in the tab list of {@code observer} without touching the display
     * name, so the global name the server already broadcasts (LuckPerms, TAB,
     * {@link NametagManager}) is kept.
     */
    public void showTabEntry(Player observer, Player target) {
        showTabEntry(observer, target, null);
    }

    /**
     * Sends the tab list entry of {@code target} to {@code observer} only, using the given
     * display name. The name stays viewer specific, so it does not overwrite the global
     * tab list name other viewers see.
     */
    public void showTabEntry(Player observer, Player target, Component tabName) {
        if (BotIdentity.isManaged(observer.getUniqueId()) || BotIdentity.isManaged(target.getUniqueId())) return;
        if (!observer.isOnline() || !target.isOnline()) return;

        List<TextureProperty> properties = target.getPlayerProfile().getProperties().stream()
                .map(property -> new TextureProperty(property.getName(), property.getValue(), property.getSignature()))
                .toList();

        EnumSet<WrapperPlayServerPlayerInfoUpdate.Action> actions = EnumSet.of(
                WrapperPlayServerPlayerInfoUpdate.Action.ADD_PLAYER,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LISTED,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LATENCY,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_GAME_MODE,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LIST_ORDER);

        if (tabName != null) {
            actions.add(WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_DISPLAY_NAME);
        }

        WrapperPlayServerPlayerInfoUpdate packet = new WrapperPlayServerPlayerInfoUpdate(
                actions,
                new WrapperPlayServerPlayerInfoUpdate.PlayerInfo(
                        new UserProfile(target.getUniqueId(), target.getName(), properties),
                        true,
                        target.getPing(),
                        GameMode.valueOf(target.getGameMode().name()),
                        tabName,
                        null,
                        target.getPlayerListOrder()));

        PacketEvents.getAPI().getPlayerManager().sendPacket(observer, packet);
    }

    private boolean checkInvalidLobby() {
        if (ServerManager.getLobby() == null) {
            Common.sendConsoleMMMessage(LanguageManager.getString("SET-SERVER-LOBBY"));
            return true;
        }
        return false;
    }
}

package dev.nandi0813.practice.manager.inventory.inventoryitem;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.interfaces.Event;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.guis.SpectatorTargetsGui;
import dev.nandi0813.practice.manager.gui.guis.leaderboard.LbSelectorGui;
import dev.nandi0813.practice.manager.gui.guis.party.PartyLeaveConfirmGui;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.inventory.inventoryitem.lobbyitems.RematchInvItem;
import dev.nandi0813.practice.manager.inventory.inventoryitem.spectatoritems.spectatormodeitems.Match.SpectatorVisibilityInvItem;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.manager.queue.QueueModes;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/** The configured items of every hotbar. List order decides which item wins a shared slot, name or material. */
public final class HotbarItems {

    public static final String QUEUE = "LOBBY-BASIC.NORMAL.QUEUE";
    public static final String UNRANKED = "LOBBY-BASIC.NORMAL.UNRANKED";
    public static final String PLAYER_INVENTORY = "STAFF-MODE.NORMAL.PLAYER-INVENTORY";

    private HotbarItems() {}

    public static List<InvItem> lobby() {
        List<InvItem> items = new ArrayList<>();
        items.add(new InvItem("LOBBY-BASIC.NORMAL.KIT-EDITOR", command("editor")));
        items.add(new InvItem(
                "LOBBY-BASIC.NORMAL.PARTY-CREATE",
                player -> PartyManager.getInstance().createParty(player)));
        items.add(new InvItem(
                "LOBBY-BASIC.NORMAL.PARTY-JOIN", HotbarItems::openPublicParties, permission("zpp.party.joinpublic")));
        if (ConfigManager.getBoolean("QUEUE.COMBINED.ENABLED")) {
            items.add(new InvItem(QUEUE, HotbarItems::openQueue));
        } else {
            if (QueueModes.rankedEnabled()) {
                items.add(new InvItem("LOBBY-BASIC.NORMAL.RANKED", command("ranked")));
            }
            if (QueueModes.unrankedEnabled()) {
                items.add(new InvItem(UNRANKED, command("unranked")));
            }
        }
        items.add(new RematchInvItem());
        items.add(new InvItem("LOBBY-BASIC.NORMAL.SETTINGS", HotbarItems::openSettings));
        items.add(new InvItem("LOBBY-BASIC.NORMAL.COSMETICS", command("cosmetics"), permission("zpp.cosmetics.main")));
        items.add(new InvItem(
                "LOBBY-BASIC.NORMAL.ENABLE-SPECTATE-MODE",
                player -> setSpectatorMode(player, true),
                player -> InventoryManager.SPECTATOR_MODE_ENABLED));
        items.add(new InvItem(
                "LOBBY-BASIC.NORMAL.STAFF-MODE", HotbarItems::enableStaffMode, permission("zpp.staffmode")));
        items.add(new InvItem("LOBBY-BASIC.NORMAL.SETUP", command("setup"), permission("zpp.setup")));
        items.add(new InvItem(
                "LOBBY-BASIC.NORMAL.STATISTICS", player -> new LbSelectorGui(player, profile(player)).open(player)));
        return items;
    }

    public static List<InvItem> party() {
        return List.of(
                new InvItem("PARTY.NORMAL.PARTY-KIT-EDITOR", command("editor")),
                new InvItem("PARTY.NORMAL.LEAVE-PARTY", HotbarItems::leaveParty),
                new InvItem("PARTY.NORMAL.OTHER-PARTIES", player -> {
                    if (ledParty(player) != null) open(player, GUIType.Party_OtherParties);
                }),
                new InvItem("PARTY.NORMAL.HOST-PARTY-GAME", HotbarItems::hostPartyGame),
                new InvItem("PARTY.NORMAL.PARTY-INFO", command("party info")),
                new InvItem("PARTY.NORMAL.PARTY-SETTINGS", player -> {
                    Party party = ledParty(player);
                    if (party != null) party.getPartySettingsGui().open(player);
                }));
    }

    public static List<InvItem> matchQueue() {
        return List.of(new InvItem(
                "QUEUE.MATCH.NORMAL.LEAVE-MATCH-QUEUE",
                player -> QueueManager.getInstance().leaveAllQueues(player),
                player -> profile(player).getStatus().equals(ProfileStatus.QUEUE)));
    }

    public static List<InvItem> eventQueue() {
        return List.of(new InvItem("QUEUE.EVENT.NORMAL.LEAVE-EVENT-QUEUE", player -> {
            Event event = EventManager.getInstance().getEventByPlayer(player);
            if (event != null) event.removePlayer(player, true);
        }));
    }

    public static List<InvItem> staff() {
        return List.of(
                // Used by right-clicking a player, see InventoryListener#onPlayerInteractWithEntity.
                new InvItem(PLAYER_INVENTORY, player -> {}),
                new InvItem(
                        "STAFF-MODE.NORMAL.HIDE-FROM-PLAYERS-ON",
                        HotbarItems::toggleHideFromPlayers,
                        player -> profile(player).isHideFromPlayers()),
                new InvItem(
                        "STAFF-MODE.NORMAL.HIDE-FROM-PLAYERS-OFF",
                        HotbarItems::toggleHideFromPlayers,
                        player -> !profile(player).isHideFromPlayers()),
                new InvItem(
                        "STAFF-MODE.NORMAL.LEAVE-SPECTATE",
                        player -> {
                            Spectatable spectatable = SpectatorManager.getInstance()
                                    .getSpectators()
                                    .get(player);
                            if (spectatable != null) spectatable.removeSpectator(player);
                        },
                        player -> SpectatorManager.getInstance().getSpectators().containsKey(player)),
                new InvItem("STAFF-MODE.NORMAL.TURN-OFF", HotbarItems::disableStaffMode),
                new InvItem("STAFF-MODE.NORMAL.RANDOM-GAME-SPECTATE", SpectatorManager::spectateRandomMatch));
    }

    public static List<InvItem> spectateEvent() {
        return List.of(new InvItem("SPECTATOR.EVENT.NORMAL.LEAVE", player -> {
            Event event = EventManager.getInstance().getEventBySpectator(player);
            if (event != null) event.removeSpectator(player);
        }));
    }

    public static List<InvItem> spectateFfa() {
        return List.of(new InvItem("SPECTATOR.FFA.NORMAL.LEAVE", player -> {
            FFA ffa = FFAManager.getInstance().getFFABySpectator(player);
            if (ffa != null) ffa.removeSpectator(player);
        }));
    }

    public static List<InvItem> spectateMatch() {
        return List.of(
                new SpectatorVisibilityInvItem(true),
                new InvItem(
                        "SPECTATOR.MATCH.NORMAL.RANDOM",
                        SpectatorManager::spectateRandomMatchItemUse,
                        player -> InventoryManager.SPECTATOR_MODE_ENABLED),
                new SpectatorVisibilityInvItem(false),
                new InvItem(
                        "SPECTATOR.MATCH.NORMAL.MENU",
                        player -> SpectatorManager.getInstance().spectateMenuUse(player),
                        player -> InventoryManager.SPECTATOR_MODE_ENABLED && InventoryManager.SPECTATOR_MENU_ENABLED),
                new InvItem("SPECTATOR.MATCH.NORMAL.TARGETS", HotbarItems::openSpectatorTargets),
                new InvItem("SPECTATOR.MATCH.NORMAL.LEAVE", player -> {
                    Match match = MatchManager.getInstance().getLiveMatchBySpectator(player);
                    if (match != null) match.removeSpectator(player);
                }));
    }

    public static List<InvItem> spectatorLobby() {
        return List.of(
                new InvItem("SPECTATOR.LOBBY.NORMAL.DISABLE", player -> setSpectatorMode(player, false)),
                new InvItem("SPECTATOR.LOBBY.NORMAL.RANDOM", SpectatorManager::spectateRandomMatchItemUse),
                new InvItem(
                        "SPECTATOR.LOBBY.NORMAL.MENU",
                        player -> SpectatorManager.getInstance().spectateMenuUse(player)));
    }

    private static Consumer<Player> command(String command) {
        return player -> player.performCommand(command);
    }

    private static Predicate<Player> permission(String permission) {
        return player -> player.hasPermission(permission);
    }

    private static Profile profile(Player player) {
        return ProfileManager.getInstance().getProfile(player);
    }

    private static void open(Player player, GUIType type) {
        GUIManager.getInstance().searchGUI(type).open(player);
    }

    private static void openPublicParties(Player player) {
        if (PartyManager.getInstance().hasJoinablePublicParty()) open(player, GUIType.Party_PublicParties);
        else Common.sendLang(player, "PARTY.NO-JOINABLE-PARTY");
    }

    private static void openQueue(Player player) {
        boolean ranked = QueueModes.rankedEnabled()
                && (!QueueModes.unrankedEnabled()
                        || ConfigManager.getString("QUEUE.COMBINED.DEFAULT-GUI")
                                .trim()
                                .toUpperCase(Locale.ROOT)
                                .equals("RANKED"));
        player.performCommand(ranked ? "ranked" : "unranked");
    }

    private static void openSettings(Player player) {
        if (player.hasPermission("zpp.settings.open"))
            profile(player).getSettingsGui().open(player);
        else Common.sendLang(player, "COMMAND.SETTINGS.NO-PERMISSION");
    }

    private static void setSpectatorMode(Player player, boolean spectatorMode) {
        profile(player).setSpectatorMode(spectatorMode);
        InventoryManager.getInstance().setLobbyInventory(player, false);
    }

    private static void enableStaffMode(Player player) {
        profile(player).setStaffMode(true);
        PlayerHider.getInstance().toggleStaffVisibility(player);
        InventoryManager.getInstance().setLobbyInventory(player, false);
    }

    private static void disableStaffMode(Player player) {
        Profile profile = profile(player);
        profile.setStaffMode(false);
        profile.setHideFromPlayers(false);
        PlayerHider.getInstance().toggleStaffVisibility(player);

        Spectatable spectatable = SpectatorManager.getInstance().getSpectators().get(player);
        if (spectatable != null) spectatable.removeSpectator(player);
        else InventoryManager.getInstance().setLobbyInventory(player, false);
    }

    private static void toggleHideFromPlayers(Player player) {
        Profile profile = profile(player);
        profile.setHideFromPlayers(!profile.isHideFromPlayers());

        PlayerHider.getInstance().toggleStaffVisibility(player);
        InventoryManager.getInstance().setStaffModeInventory(player);
    }

    private static void leaveParty(Player player) {
        Party party = PartyManager.getInstance().getParty(player);
        if (party == null) return;

        if (ConfigManager.getBoolean("PARTY.LEAVE-CONFIRMATION")) new PartyLeaveConfirmGui().openConfirm(player);
        else party.removeMember(player, false);
    }

    private static void hostPartyGame(Player player) {
        Party party = ledParty(player);
        if (party == null) return;

        if (party.getMembers().size() < 2) Common.sendLang(player, "PARTY.NOT-ENOUGH-PLAYER-FOR-GAME");
        else open(player, GUIType.Party_Events);
    }

    /** The party the player leads; null, with a message for members, when they don't lead one. */
    private static Party ledParty(Player player) {
        Party party = PartyManager.getInstance().getParty(player);
        if (party == null || party.getLeader().equals(player)) return party;

        Common.sendLang(player, "PARTY.NOT-LEADER");
        return null;
    }

    private static void openSpectatorTargets(Player player) {
        if (!Common.checkPermission(player, "zpp.spectate.targets", "SPECTATE.NO-PERMISSIONS")) return;

        if (SpectatorManager.getInstance().getSpectators().get(player) instanceof Match match) {
            new SpectatorTargetsGui(match).open(player);
        }
    }
}

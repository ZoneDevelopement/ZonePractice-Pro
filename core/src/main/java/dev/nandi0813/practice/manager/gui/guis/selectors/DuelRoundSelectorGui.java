package dev.nandi0813.practice.manager.gui.guis.selectors;

import dev.nandi0813.api.Interface.BotSetup;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.bot.BotManager;
import dev.nandi0813.practice.manager.duel.DuelManager;
import dev.nandi0813.practice.manager.duel.DuelRequest;
import dev.nandi0813.practice.manager.duel.DuelSettings;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.party.matchrequest.PartyRequest;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import java.util.List;
import java.util.Objects;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public class DuelRoundSelectorGui extends MatchStarterGui {

    private static int MAX_ROUNDS = ConfigManager.getInt("MATCH-SETTINGS.DUEL.ROUND-SELECTOR.MAX");
    private static int MIN_ROUNDS = ConfigManager.getInt("MATCH-SETTINGS.DUEL.ROUND-SELECTOR.MIN");

    static {
        if (MAX_ROUNDS > 100) MAX_ROUNDS = 100;
        if (MIN_ROUNDS < 1) MIN_ROUNDS = 1;
    }

    private static final ItemStack BACK_TO_ITEM = GUIFile.getGuiItem(
                    "GUIS.KIT-EDITOR.DUEL-ROUND-SELECTOR.ICONS.BACK-TO")
            .get();
    private static final GUIItem ROUND_SELECTOR =
            GUIFile.getGuiItem("GUIS.KIT-EDITOR.DUEL-ROUND-SELECTOR.ICONS.ROUND-SELECTOR");
    private static final GUIItem DUEL_SETTINGS =
            GUIFile.getGuiItem("GUIS.KIT-EDITOR.DUEL-ROUND-SELECTOR.ICONS.DUEL-SETTINGS");
    private static final GUIItem TEAM_SIZE = GUIFile.getGuiItem("GUIS.KIT-EDITOR.DUEL-ROUND-SELECTOR.ICONS.TEAM-SIZE");
    private static final GUIItem SHOW_LADDER =
            GUIFile.getGuiItem("GUIS.KIT-EDITOR.DUEL-ROUND-SELECTOR.ICONS.SHOW-LADDER");
    private static final GUIItem SHOW_ARENA =
            GUIFile.getGuiItem("GUIS.KIT-EDITOR.DUEL-ROUND-SELECTOR.ICONS.SHOW-ARENA");
    private static final ItemStack START_MATCH_ITEM = GUIFile.getGuiItem(
                    "GUIS.KIT-EDITOR.DUEL-ROUND-SELECTOR.ICONS.START-MATCH")
            .get();
    private static final ItemStack TEAM_SETUP_ITEM =
            GUIFile.getGuiItem("GUIS.PARTY.PARTY-SPLIT.ICONS.TEAM-SETUP").get();

    private final Party party;
    private Arena arena;
    private final List<Arena> selectedArenas;
    private final DuelSettings duelSettings = DuelSettings.empty();
    private int rounds;
    private int teamSize = 1;
    private boolean canSelectRounds = true;
    private boolean canEditSettings;

    public DuelRoundSelectorGui(MatchType matchType, Ladder ladder, Arena arena, GUI backTo, @Nullable Party party) {
        this(matchType, ladder, arena == null ? List.of() : List.of(arena), backTo, party);
    }

    public static DuelRoundSelectorGui withArenaPool(
            MatchType matchType, Ladder ladder, List<Arena> selectedArenas, GUI backTo, @Nullable Party party) {
        return new DuelRoundSelectorGui(matchType, ladder, selectedArenas, backTo, party);
    }

    private DuelRoundSelectorGui(
            MatchType matchType, Ladder ladder, List<Arena> selectedArenas, GUI backTo, @Nullable Party party) {
        super(GUIType.DuelRound_Selector, matchType, ladder, backTo);

        this.selectedArenas = selectedArenas == null
                ? List.of()
                : selectedArenas.stream().filter(Objects::nonNull).distinct().toList();
        this.arena = this.selectedArenas.size() == 1 ? this.selectedArenas.getFirst() : null;
        this.party = party;
        this.rounds = matchType == MatchType.BOT ? BotManager.clampWins(ladder.getRounds()) : ladder.getRounds();
        this.canEditSettings = matchType != MatchType.BOT && DuelSettingsGui.isEnabledFor(matchType, ladder);

        this.gui.put(
                1, InventoryUtil.createInventory(GUIFile.getString("GUIS.KIT-EDITOR.DUEL-ROUND-SELECTOR.TITLE"), 1));

        this.build();
    }

    public DuelSettings getDuelSettings() {
        return duelSettings;
    }

    @Override
    public void open(Player player) {
        if (player != null) {
            if (matchType == MatchType.BOT) {
                canSelectRounds = true;
                canEditSettings = false;
            } else if (matchType == MatchType.DUEL) {
                canSelectRounds = player.hasPermission("zpp.duel.selectrounds");
                canEditSettings = DuelSettingsGui.canOpen(player, MatchType.DUEL, ladder);
            } else {
                canSelectRounds = player.hasPermission("zpp.party.selectrounds");
                canEditSettings = DuelSettingsGui.canOpen(player, matchType, ladder);
            }
            update();
        }
        super.open(player);
    }

    @Override
    public void build() {
        Inventory inventory = gui.get(1);

        inventory.setItem(0, BACK_TO_ITEM);

        GUIItem ladderIconItem = SHOW_LADDER.cloneItem();
        if (ladder.getIcon() != null) {
            ladderIconItem.setBaseItem(ladder.getIcon());
        }

        inventory.setItem(
                5, ladderIconItem.replace("%ladder%", ladder.getDisplayName()).get());

        if (arena != null) {
            GUIItem arenaIconItem = SHOW_ARENA.cloneItem();
            if (arena.getIcon() != null) {
                arenaIconItem.setBaseItem(arena.getIcon());
            }

            inventory.setItem(
                    6, arenaIconItem.replace("%arena%", arena.getDisplayName()).get());
        } else if (selectedArenas.size() > 1) {
            GUIItem arenaIconItem = SHOW_ARENA.cloneItem();
            inventory.setItem(
                    6,
                    arenaIconItem
                            .replace("%arena%", DuelRequest.formatFilteredArenaName(selectedArenas))
                            .get());
        }

        inventory.setItem(
                8,
                matchType.equals(MatchType.PARTY_SPLIT)
                                && party != null
                                && party.getMembers().size() > 2
                        ? TEAM_SETUP_ITEM
                        : START_MATCH_ITEM);

        update();
    }

    @Override
    public void update() {
        Inventory inventory = gui.get(1);
        if (canSelectRounds) {
            inventory.setItem(
                    3,
                    ROUND_SELECTOR
                            .cloneItem()
                            .replace("%rounds%", String.valueOf(rounds))
                            .replace("%recommended_rounds%", String.valueOf(ladder.getRounds()))
                            .get());
        } else {
            inventory.setItem(3, null);
        }

        if (matchType != MatchType.BOT && canEditSettings && DuelSettingsGui.isEnabledFor(matchType, ladder)) {
            int modified =
                    duelSettings.getModifiedSettings(ladder, arena, matchType).size();
            GUIItem settingsItem = DUEL_SETTINGS.cloneItem().replace("%modified%", String.valueOf(modified));
            if (modified > 0) settingsItem.setGlowing(true);
            inventory.setItem(4, settingsItem.get());
        } else {
            inventory.setItem(4, null);
        }

        if (matchType == MatchType.BOT)
            inventory.setItem(
                    2,
                    TEAM_SIZE
                            .cloneItem()
                            .replace("%team_size%", String.valueOf(teamSize))
                            .get());

        this.updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);

        Player player = (Player) e.getWhoClicked();
        Party party = PartyManager.getInstance().getParty(player);
        int slot = e.getRawSlot();

        if (slot == 0) {
            backTo.open(player);
        } else if (slot == 3 && canSelectRounds) {
            if (e.isRightClick() && rounds < maxRounds()) {
                this.rounds++;
                this.update();
            } else if (e.isLeftClick() && rounds > MIN_ROUNDS) {
                this.rounds--;
                this.update();
            }
        } else if (slot == 4 && matchType != MatchType.BOT && DuelSettingsGui.canOpen(player, matchType, ladder)) {
            new DuelSettingsGui(matchType, ladder, arena, duelSettings, this).open(player);
        } else if (slot == 2 && matchType == MatchType.BOT) {
            BotManager botManager = ZonePractice.getInstance().getBotManager();
            int maxTeamSize = botManager == null
                    ? BotSetup.MAX_TEAM_SIZE
                    : botManager.maxTeamSize(
                            party == null ? 1 : party.getMembers().size());
            if (e.isRightClick() && teamSize < maxTeamSize) {
                this.teamSize++;
                this.update();
            } else if (e.isLeftClick() && teamSize > 1) {
                this.teamSize--;
                this.update();
            }
        } else if (slot == 8) {
            if (!ladder.isEnabled() || !ladder.getMatchTypes().contains(matchType)) {
                Common.sendLang(player, "DUEL-ROUND-SELECTOR.LADDER-NOT-AVAILABLE");

                GUI ladderSelectorGui = getLadderBackToGui();
                if (ladderSelectorGui != null) {
                    ladderSelectorGui.update();
                    ladderSelectorGui.open(player);
                    return;
                } else {
                    player.closeInventory();
                }
            }

            if (ladder instanceof NormalLadder && ((NormalLadder) ladder).isFrozen()) {
                Common.sendLang(player, "DUEL-ROUND-SELECTOR.LADDER-FROZEN");

                GUI ladderSelectorGui = getLadderBackToGui();
                if (ladderSelectorGui != null) {
                    ladderSelectorGui.update();
                    ladderSelectorGui.open(player);
                    return;
                } else {
                    player.closeInventory();
                }
            }

            if (arena != null && (!arena.isEnabled() || arena.isFrozen())) {
                Common.sendLang(player, "DUEL-ROUND-SELECTOR.ARENA-NOT-AVAILABLE");
                arena = null;
            }

            if (matchType == MatchType.BOT) {
                player.closeInventory();
                BotManager botManager = ZonePractice.getInstance().getBotManager();
                if (botManager == null || !(ladder instanceof NormalLadder normalLadder)) {
                    Common.sendMMMessage(player, LanguageManager.getString("BOT-PRACTICE.UNAVAILABLE"));
                    return;
                }
                botManager.startSelected(player, normalLadder, arena, rounds, teamSize);
                return;
            }

            /*
             * Arena availability is checked in the Duel Request
             */

            /*
             * Duel games arena selector
             */
            if (party == null) {
                Player target =
                        DuelManager.getInstance().getPendingRequestTarget().get(player);

                if (!target.isOnline()) {
                    Common.sendLang(player, "DUEL-ROUND-SELECTOR.ENEMY-OFFLINE");
                    player.closeInventory();
                    return;
                }

                DuelRequest request = selectedArenas.size() > 1
                        ? DuelRequest.withArenaPool(player, target, ladder, selectedArenas, rounds)
                        : new DuelRequest(player, target, ladder, arena, rounds);
                request.setDuelSettings(duelSettings.copy());
                DuelManager.getInstance().sendRequest(request);
                player.closeInventory();
            }
            /*
             * Party games arena selector
             */
            else {
                /*
                 * Own party game arena selector
                 */
                if (!this.matchType.equals(MatchType.PARTY_VS_PARTY)) {
                    if (!party.canStartMatch()) {
                        Common.sendLang(player, "PARTY.CANT-START-MATCH");
                        return;
                    }

                    if (party.getMembers().size() < 2) {
                        player.closeInventory();
                        Common.sendLang(player, "DUEL-ROUND-SELECTOR.PARTY-NOT-ENOUGH-PLAYERS");
                        return;
                    }

                    if (openPartySplitGui(player, party, arena, rounds, duelSettings.copy())) return;

                    Match match = getMatch(party, arena, rounds, duelSettings.copy());
                    if (match == null) {
                        Common.sendLang(player, "PARTY.NO-AVAILABLE-ARENA");
                        return;
                    }

                    party.setMatch(match);
                    match.startMatch();
                }
                /*
                 * Party vs party game arena selector
                 */
                else {
                    Party target = PartyManager.getInstance()
                            .getRequestManager()
                            .getPendingRequestTarget()
                            .get(party);

                    if (!PartyManager.getInstance().getParties().contains(target)) {
                        Common.sendLang(player, "DUEL-ROUND-SELECTOR.ENEMY-PARTY-OFFLINE");
                        GUIManager.getInstance()
                                .searchGUI(GUIType.Party_OtherParties)
                                .open(player);
                        return;
                    }

                    PartyRequest partyRequest = new PartyRequest(party, target, ladder, arena, rounds);
                    partyRequest.setDuelSettings(duelSettings.copy());
                    partyRequest.sendRequest();
                }
            }
        }
    }

    /** Bot matches support at most 10 wins. */
    private int maxRounds() {
        return matchType == MatchType.BOT ? Math.min(MAX_ROUNDS, 10) : MAX_ROUNDS;
    }

    private GUI getLadderBackToGui() {
        GUI target = backTo instanceof ArenaSelectorGui arenaSelectorGui ? arenaSelectorGui.backTo : backTo;
        return target instanceof LadderSelectorGui || target instanceof DuelLadderSelectorGui ? target : null;
    }
}

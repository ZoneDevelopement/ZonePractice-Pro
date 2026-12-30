package dev.nandi0813.practice.manager.gui.guis.party;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.duel.DuelSettings;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partysplit.PartySplit;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.util.LadderUtil;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.ItemCreateUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public class PartySplitGui extends GUI {

    private static final ItemStack FILLER_ITEM =
            GUIFile.getGuiItem("GUIS.PARTY.PARTY-SPLIT.ICONS.FILLER-ITEM").get();

    private static final int BACK_SLOT = 45;
    private static final int RANDOM_SPLIT_SLOT = 49;
    private static final int START_MATCH_SLOT = 50;

    private final Party party;
    private final Ladder ladder;
    private final Arena arena;
    private final int rounds;
    private final DuelSettings duelSettings;
    private final GUI backTo;
    private final Map<Player, TeamEnum> assignments = new LinkedHashMap<>();
    private final Set<Player> spectators = new LinkedHashSet<>();
    private final Map<Integer, Player> headSlots = new LinkedHashMap<>();

    public PartySplitGui(Party party, Ladder ladder, Arena arena, int rounds, GUI backTo) {
        this(party, ladder, arena, rounds, DuelSettings.empty(), backTo);
    }

    public PartySplitGui(
            Party party, Ladder ladder, Arena arena, int rounds, @Nullable DuelSettings duelSettings, GUI backTo) {
        super(GUIType.Party_Split);
        this.party = party;
        this.ladder = ladder;
        this.arena = arena;
        this.rounds = rounds;
        this.duelSettings = duelSettings == null ? DuelSettings.empty() : duelSettings.copy();
        this.backTo = backTo;

        this.gui.put(1, InventoryUtil.createInventory(GUIFile.getString("GUIS.PARTY.PARTY-SPLIT.TITLE"), 6));

        build();
    }

    @Override
    public void build() {
        for (int i = 0; i < gui.get(1).getSize(); i++) {
            gui.get(1).setItem(i, FILLER_ITEM);
        }

        update();
    }

    @Override
    public void update() {
        Inventory inventory = gui.get(1);
        assignments.keySet().retainAll(party.getMembers());
        spectators.retainAll(party.getMembers());

        for (int i = 0; i < 45; i++) {
            inventory.setItem(i, FILLER_ITEM);
        }

        inventory.setItem(
                BACK_SLOT,
                GUIFile.getGuiItem("GUIS.PARTY.PARTY-SPLIT.ICONS.BACK-TO-SELECTOR")
                        .get());
        inventory.setItem(
                RANDOM_SPLIT_SLOT,
                GUIFile.getGuiItem("GUIS.PARTY.PARTY-SPLIT.ICONS.RANDOM-SPLIT").get());
        inventory.setItem(
                START_MATCH_SLOT,
                GUIFile.getGuiItem("GUIS.PARTY.PARTY-SPLIT.ICONS.START-MATCH").get());

        headSlots.clear();
        int slot = 0;
        for (Player member : party.getMembers()) {
            if (slot >= 45) break;

            headSlots.put(slot, member);
            inventory.setItem(slot, getPlayerItem(member));
            slot++;
        }

        updatePlayers();
    }

    private ItemStack getPlayerItem(Player member) {
        GUIItem configItem =
                GUIFile.getGuiItem("GUIS.PARTY.PARTY-SPLIT.ICONS.PLAYER-ITEM." + getPlayerItemIcon(member));

        GUIItem headItem = new GUIItem(ItemCreateUtil.getPlayerHead(member));
        headItem.setName(configItem.getName());
        headItem.setLore(configItem.getLore());
        return headItem.replace("%player%", member.getName()).get();
    }

    private String getPlayerItemIcon(Player member) {
        if (spectators.contains(member)) return "SPECTATOR";

        TeamEnum team = assignments.get(member);
        if (team == null) return "UNASSIGNED";

        return team == TeamEnum.TEAM1 ? "BLUE" : "RED";
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        Party clickParty = PartyManager.getInstance().getParty(player);
        int slot = e.getRawSlot();
        e.setCancelled(true);

        if (clickParty != party || !clickParty.getLeader().equals(player)) return;
        if (slot >= gui.get(1).getSize()) return;

        if (slot == BACK_SLOT) {
            backTo.open(player);
        } else if (slot == RANDOM_SPLIT_SLOT) {
            randomSplit();
            update();
        } else if (slot == START_MATCH_SLOT) {
            startMatch(player);
        } else if (headSlots.containsKey(slot)) {
            Player member = headSlots.get(slot);
            if (!party.getMembers().contains(member)) return;

            if (e.isShiftClick() && e.isLeftClick()) {
                setSpectator(member);
            } else if (e.isShiftClick() && e.isRightClick()) {
                unassign(member);
            } else if (e.isLeftClick()) {
                setTeam(member, TeamEnum.TEAM1);
            } else if (e.isRightClick()) {
                setTeam(member, TeamEnum.TEAM2);
            }
            update();
        }
    }

    private void setTeam(Player member, TeamEnum team) {
        spectators.remove(member);
        assignments.put(member, team);
    }

    private void setSpectator(Player member) {
        assignments.remove(member);
        spectators.add(member);
    }

    private void unassign(Player member) {
        assignments.remove(member);
        spectators.remove(member);
    }

    private void randomSplit() {
        assignments.clear();

        List<Player> fighters = new ArrayList<>(party.getMembers());
        fighters.removeIf(spectators::contains);

        Collections.shuffle(fighters);

        List<Player> team1 = fighters.subList(0, fighters.size() / 2);
        List<Player> team2 = fighters.subList(fighters.size() / 2, fighters.size());
        for (Player member : team1) assignments.put(member, TeamEnum.TEAM1);
        for (Player member : team2) assignments.put(member, TeamEnum.TEAM2);
    }

    private void startMatch(Player player) {
        if (!party.canStartMatch()) {
            Common.sendLang(player, "PARTY.CANT-START-MATCH");
            return;
        }

        assignments.keySet().retainAll(party.getMembers());
        spectators.retainAll(party.getMembers());

        Map<TeamEnum, List<Player>> teamAssignments = null;

        assignUnassignedMembers();

        teamAssignments = buildTeamAssignments();
        if (teamAssignments.get(TeamEnum.TEAM1).isEmpty()
                || teamAssignments.get(TeamEnum.TEAM2).isEmpty()) {
            Common.sendLang(player, "PARTY.PARTY-SPLIT.BOTH-TEAMS-NEEDED");
            return;
        }

        player.closeInventory();

        Arena selectedArena = arena;
        if (selectedArena == null) selectedArena = LadderUtil.getAvailableArena(ladder);
        if (selectedArena == null || selectedArena.getAvailableArena(ladder) == null) {
            Common.sendLang(player, "PARTY.NO-AVAILABLE-ARENA");
            return;
        }

        Match match;
        if (party.getMembers().size() == 2 && spectators.isEmpty()) {
            match = new Duel(ladder, selectedArena, new ArrayList<>(party.getMembers()), false, rounds);
        } else {
            match = new PartySplit(ladder, selectedArena, party, rounds, teamAssignments, new ArrayList<>(spectators));
        }

        match.setDuelSettings(duelSettings);
        party.setMatch(match);
        match.startMatch();
    }

    void assignUnassignedMembers() {
        int fighters = (int)
                party.getMembers().stream().filter(m -> !spectators.contains(m)).count();
        int team1Target = (fighters + 1) / 2;
        for (Player member : party.getMembers()) {
            if (spectators.contains(member) || assignments.containsKey(member)) continue;

            int team1Count = Collections.frequency(assignments.values(), TeamEnum.TEAM1);
            assignments.put(member, team1Count < team1Target ? TeamEnum.TEAM1 : TeamEnum.TEAM2);
        }
    }

    private Map<TeamEnum, List<Player>> buildTeamAssignments() {
        Map<TeamEnum, List<Player>> teamAssignments = new EnumMap<>(TeamEnum.class);
        teamAssignments.put(TeamEnum.TEAM1, new ArrayList<>());
        teamAssignments.put(TeamEnum.TEAM2, new ArrayList<>());

        for (Map.Entry<Player, TeamEnum> entry : assignments.entrySet())
            teamAssignments.get(entry.getValue()).add(entry.getKey());

        return teamAssignments;
    }
}

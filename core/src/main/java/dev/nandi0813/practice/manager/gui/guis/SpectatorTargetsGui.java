package dev.nandi0813.practice.manager.gui.guis;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.interfaces.Team;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.PlayersVsPlayers;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.ItemCreateUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public class SpectatorTargetsGui extends GUI implements InventoryHolder {

    private static final String GUI_PATH = "GUIS.SPECTATOR-TARGETS";

    private final Match match;
    private final Map<Integer, Player> headSlots = new HashMap<>();

    public SpectatorTargetsGui(Match match) {
        super(GUIType.Spectator_Targets);

        this.match = match;

        this.gui.put(1, InventoryUtil.createInventory(this, GUIFile.getString(GUI_PATH + ".TITLE"), getRows(match)));

        build();
    }

    private static int getRows(Match match) {
        return getBodyRows(match) + 2;
    }

    private static int getBodyRows(Match match) {
        if (match instanceof PlayersVsPlayers pvp) {
            int largerTeam = Math.max(
                    pvp.getTeamPlayers(TeamEnum.TEAM1).size(),
                    pvp.getTeamPlayers(TeamEnum.TEAM2).size());
            return SpectatorTargetsLayout.bodyRows(largerTeam, SpectatorTargetsLayout.PER_TEAM_ROW);
        }
        return SpectatorTargetsLayout.bodyRows(match.getPlayers().size(), SpectatorTargetsLayout.PER_FFA_ROW);
    }

    @Override
    public void build() {
        Inventory inventory = this.gui.get(1);

        inventory.clear();
        headSlots.clear();

        List<Player> living = match.getSpectatorTargets();
        if (match instanceof PlayersVsPlayers pvp) {
            buildTeams(inventory, pvp, living);
        } else {
            buildFfa(inventory, living);
        }
    }

    private void buildTeams(Inventory inventory, PlayersVsPlayers pvp, List<Player> living) {
        int slots = getBodyRows(match) * SpectatorTargetsLayout.PER_TEAM_ROW;

        for (int side = 0; side < 2; side++) {
            TeamEnum team = side == 0 ? TeamEnum.TEAM1 : TeamEnum.TEAM2;
            List<Player> roster = getRoster(pvp.getTeamPlayers(team), living);

            // shortcut: teams over 16 players are cut off, add paging if party sizes grow
            for (int i = 0; i < roster.size() && i < slots; i++) {
                Player player = roster.get(i);
                int slot = SpectatorTargetsLayout.teamSlot(side, i);

                if (living.contains(player)) {
                    headSlots.put(slot, player);
                    inventory.setItem(slot, getTargetItem(player));
                } else {
                    inventory.setItem(slot, getDeadItem(player));
                }
            }

            long alive = roster.stream().filter(living::contains).count();
            int headerSlot =
                    side == 0 ? SpectatorTargetsLayout.TEAM1_HEADER_SLOT : SpectatorTargetsLayout.TEAM2_HEADER_SLOT;
            inventory.setItem(
                    headerSlot,
                    GUIFile.getGuiItem(GUI_PATH + ".ICONS." + (side == 0 ? "TEAM1-HEADER" : "TEAM2-HEADER"))
                            .replace("%team%", team.getNameMM())
                            .replace("%alive%", String.valueOf(alive))
                            .replace("%total%", String.valueOf(roster.size()))
                            .get());
        }

        int rows = inventory.getSize() / 9;
        for (int row = 0; row < rows; row++) {
            inventory.setItem(
                    row * 9 + SpectatorTargetsLayout.DIVIDER_COLUMN,
                    GUIFile.getGuiItem(GUI_PATH + ".ICONS.DIVIDER").get());
        }

        fillBorder(inventory, false);
    }

    private void buildFfa(Inventory inventory, List<Player> living) {
        List<Player> roster = getRoster(match.getPlayers(), living);
        int slots = getBodyRows(match) * SpectatorTargetsLayout.PER_FFA_ROW;

        // shortcut: FFA matches over 28 players are cut off, add paging if player counts grow
        for (int i = 0; i < roster.size() && i < slots; i++) {
            Player player = roster.get(i);
            int slot = SpectatorTargetsLayout.ffaSlot(i);

            if (living.contains(player)) {
                headSlots.put(slot, player);
                inventory.setItem(slot, getTargetItem(player));
            } else {
                inventory.setItem(slot, getDeadItem(player));
            }
        }

        fillBorder(inventory, true);
    }

    // Living members first, then the eliminated ones, in roster order.
    private static List<Player> getRoster(List<Player> members, List<Player> living) {
        List<Player> roster = new ArrayList<>();
        for (Player member : members) {
            if (living.contains(member)) roster.add(member);
        }
        for (Player member : members) {
            if (!living.contains(member)) roster.add(member);
        }
        return roster;
    }

    // Team menus only border the top and bottom rows; FFA menus also border both sides.
    private void fillBorder(Inventory inventory, boolean sides) {
        int rows = inventory.getSize() / 9;
        for (int col = 0; col < 9; col++) {
            fillIfEmpty(inventory, col);
            fillIfEmpty(inventory, (rows - 1) * 9 + col);
        }

        if (sides) {
            for (int row = 0; row < rows; row++) {
                fillIfEmpty(inventory, row * 9);
                fillIfEmpty(inventory, row * 9 + 8);
            }
        }
    }

    private static void fillIfEmpty(Inventory inventory, int slot) {
        if (inventory.getItem(slot) == null) {
            inventory.setItem(
                    slot, GUIFile.getGuiItem(GUI_PATH + ".ICONS.FILLER-ITEM").get());
        }
    }

    @Override
    public Inventory getInventory() {
        return gui.get(1);
    }

    // A new gui is built on every open, so there is nothing to update here.
    @Override
    public void update() {}

    private ItemStack getTargetItem(Player target) {
        GUIItem configItem = GUIFile.getGuiItem(GUI_PATH + ".ICONS.TARGET-ITEM");

        GUIItem headItem = new GUIItem(ItemCreateUtil.getPlayerHead(target));
        headItem.setName(configItem.getName());
        headItem.setLore(configItem.getLore());

        return headItem.replace("%player%", target.getName())
                .replace("%team%", getTeam(target).getNameMM())
                .replace("%health%", String.format("%.1f", target.getHealth()))
                .get();
    }

    private ItemStack getDeadItem(Player target) {
        return GUIFile.getGuiItem(GUI_PATH + ".ICONS.DEAD-ITEM")
                .replace("%player%", target.getName())
                .replace("%team%", getTeam(target).getNameMM())
                .get();
    }

    private TeamEnum getTeam(Player target) {
        return match instanceof Team team ? team.getTeam(target) : TeamEnum.FFA;
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);

        Player spectator = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();

        if (slot >= gui.get(1).getSize()) return;

        Player target = headSlots.get(slot);
        if (target == null) return;

        SpectatorManager.getInstance().teleportToTarget(spectator, match, target);
        spectator.closeInventory();
    }
}

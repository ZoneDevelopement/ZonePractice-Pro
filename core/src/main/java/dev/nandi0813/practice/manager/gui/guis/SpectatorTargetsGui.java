package dev.nandi0813.practice.manager.gui.guis;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.interfaces.Team;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.ItemCreateUtil;
import java.util.HashMap;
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
        int rows = (int) Math.ceil(match.getSpectatorTargets().size() / 9.0);
        return Math.clamp(rows, 1, 6);
    }

    @Override
    public void build() {
        Inventory inventory = this.gui.get(1);

        inventory.clear();
        headSlots.clear();

        int slot = 0;
        for (Player target : match.getSpectatorTargets()) {
            if (slot >= inventory.getSize()) break;

            headSlots.put(slot, target);
            inventory.setItem(slot, getTargetItem(target));
            slot++;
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

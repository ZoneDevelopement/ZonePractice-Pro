package dev.nandi0813.practice.manager.gui.guis.leaderboard;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.leaderboard.types.LbSecondaryType;
import dev.nandi0813.practice.manager.queue.QueueModes;
import dev.nandi0813.practice.util.InventoryUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class LadderLeaderboardGui extends GUI {

    private static final long REFRESH_INTERVAL_MS = TimeUnit.MINUTES.toMillis(5);

    /** The menu is shared, so each viewer has their own way back. */
    private final Map<Player, GUI> backTo = new HashMap<>();

    private final boolean elo;
    private final String configPath;
    private long updatedAt;

    protected LadderLeaderboardGui(GUIType type) {
        super(type);
        this.elo = type == GUIType.Leaderboard_ELO;
        this.configPath = "GUIS.STATISTICS." + (elo ? "ELO-LEADERBOARD" : "WIN-LEADERBOARD");
        this.gui.put(1, InventoryUtil.createInventory(GUIFile.getString(configPath + ".TITLE"), 6));
        build();
    }

    @Override
    public void build() {
        update(false);
    }

    @Override
    public void update() {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> update());
            return;
        }

        Inventory inventory = gui.get(1);
        inventory.clear();

        for (int i = 45; i < 54; i++) inventory.setItem(i, GUIManager.getFILLER_ITEM());

        for (NormalLadder ladder : LadderManager.getInstance().getLadders()) {
            if (!ladder.isEnabled()) continue;
            if (!QueueModes.rankedEnabled() && ladder.getWeightClass() == WeightClassType.RANKED) continue;
            if (elo && !QueueModes.canRanked(ladder)) continue;
            if (!ladder.getMatchTypes().contains(MatchType.DUEL)) continue;

            int slot = inventory.firstEmpty();
            if (slot < 0 || slot >= 45) break;
            inventory.setItem(slot, LbGuiUtil.createLbItem(elo ? LbSecondaryType.ELO : LbSecondaryType.WIN, ladder));
        }

        ItemStack fillerItem =
                GUIFile.getGuiItem(configPath + ".ICONS.FILLER-ITEM").get();
        for (int i = 0; i < 45; i++) {
            ItemStack current = inventory.getItem(i);
            if (current == null || current.getType().equals(Material.AIR)) inventory.setItem(i, fillerItem);
        }

        inventory.setItem(
                45, GUIFile.getGuiItem(configPath + ".ICONS.BACK-TO-HUB").get());
        inventory.setItem(49, LbGuiUtil.createLbItem(elo ? LbSecondaryType.ELO : LbSecondaryType.WIN, null));
        inventory.setItem(53, LbGuiUtil.getCacheInfoItem());

        updatePlayers();

        updatedAt = System.currentTimeMillis();
    }

    @Override
    public boolean update(boolean forceRefresh) {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> update(forceRefresh));
            return true;
        }
        if (!forceRefresh && System.currentTimeMillis() - updatedAt < REFRESH_INTERVAL_MS) {
            updatePlayers();
            return false;
        }
        return super.update(forceRefresh);
    }

    public void open(Player player, GUI backTo) {
        open(player);
        this.backTo.put(player, backTo);
    }

    @Override
    public void handleCloseEvent(InventoryCloseEvent e) {
        backTo.remove((Player) e.getPlayer());
    }

    @Override
    public void open(Player player, int page) {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
                if (player.isOnline()) open(player, page);
            });
            return;
        }
        update(false);
        super.open(player, page);
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();

        e.setCancelled(true);

        if (slot == 45) {
            GUI previous = backTo.get(player);
            if (previous != null) previous.open(player);
            else player.closeInventory();
        }
    }
}

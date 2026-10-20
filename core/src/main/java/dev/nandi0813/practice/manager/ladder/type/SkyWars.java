package dev.nandi0813.practice.manager.ladder.type;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.util.MatchUtil;
import dev.nandi0813.practice.manager.fight.util.ChangedBlock;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.CustomConfig;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.LadderHandle;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.util.ItemSerializationUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

@Getter
@Setter
public class SkyWars extends NormalLadder implements CustomConfig, LadderHandle {

    private ItemStack[] skyWarsLoot;
    private static final String SKYWARS_LOOT_PATH = "skywars-loot";

    private boolean fillChests;
    private static final String FILL_CHESTS_PATH = "settings.skywars.fill-chests";

    public SkyWars(String name, LadderType type) {
        super(name, type);
        this.startMove = false;
    }

    @Override
    public boolean isReadyToEnable() {
        return icon != null && kitData.isSet() && !matchTypes.isEmpty() && skyWarsLoot != null;
    }

    @Override
    public void setCustomConfig(YamlConfiguration config) {
        config.set(SKYWARS_LOOT_PATH, ItemSerializationUtil.itemStackArrayToBase64(this.skyWarsLoot));
        config.set(FILL_CHESTS_PATH, fillChests);
    }

    @Override
    public void getCustomConfig(YamlConfiguration config) {
        if (config.isString(SKYWARS_LOOT_PATH))
            this.skyWarsLoot = ItemSerializationUtil.itemStackArrayFromBase64(config.getString(SKYWARS_LOOT_PATH));
        fillChests = config.getBoolean(FILL_CHESTS_PATH, false);
    }

    @Override
    public boolean handleEvents(Event e, Match match) {
        if (e instanceof PlayerInteractEvent) {
            onSkyWarsChestLoot((PlayerInteractEvent) e, match, this);
            return true;
        }
        return false;
    }

    private static void onSkyWarsChestLoot(
            final @NotNull PlayerInteractEvent e, final @NotNull Match match, final @NotNull SkyWars ladder) {
        if (!e.getAction().equals(Action.RIGHT_CLICK_BLOCK)) return;

        Player player = e.getPlayer();
        Block chest = e.getClickedBlock();

        if (chest == null || !chest.getType().equals(Material.CHEST)) return;

        // Chests placed by players this fight are plain storage, never loot chests.
        Material original = match.getFightChange().getOriginalMaterial(chest.getLocation());
        if (original != null && original != Material.CHEST) return;

        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return; // The off-hand event would drop or fill a second time.

        if (match.getCurrentStat(player).isSet()) return;
        if (!match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) return;

        if (ladder.isFillChests()) {
            fillChest(player, chest, match, ladder);
            return;
        }

        List<ItemStack> loot = MatchUtil.getRandomSkyWarsLoot(ladder);
        if (loot.isEmpty()) return;

        for (ItemStack item : loot) {
            if (item != null && !item.getType().equals(Material.AIR))
                match.addEntityChange(player.getWorld().dropItemNaturally(chest.getLocation(), item));
        }

        match.addBlockChange(new ChangedBlock(chest));

        Bukkit.getScheduler()
                .runTaskLater(ZonePractice.getInstance(), () -> chest.setBlockData(Material.AIR.createBlockData()), 2L);
    }

    private static void fillChest(Player player, Block block, Match match, SkyWars ladder) {
        if (!(block.getState(false) instanceof Chest chest)) return;

        // First open this round: remember the original chest for rollback, then scatter the loot.
        match.addBlockChange(new ChangedBlock(block));
        if (match.getFightChange().markChestLooted(block.getLocation())) {
            Inventory chestInventory = chest.getBlockInventory();
            List<Integer> emptySlots = new ArrayList<>();
            for (int slot = 0; slot < chestInventory.getSize(); slot++) {
                ItemStack current = chestInventory.getItem(slot);
                if (current == null || current.getType().isAir()) emptySlots.add(slot);
            }
            Collections.shuffle(emptySlots);

            int index = 0;
            for (ItemStack item : MatchUtil.getRandomSkyWarsLoot(ladder)) {
                if (item == null || item.getType().isAir()) continue;
                if (index >= emptySlots.size()) break;
                chestInventory.setItem(emptySlots.get(index++), item.clone());
            }
        }

        player.openInventory(chest.getInventory());
    }
}

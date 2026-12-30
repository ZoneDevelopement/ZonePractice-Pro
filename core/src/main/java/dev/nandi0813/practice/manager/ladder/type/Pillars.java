package dev.nandi0813.practice.manager.ladder.type;

import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.CustomConfig;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.LadderHandle;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.util.PillarsItemPool;
import dev.nandi0813.practice.util.ItemSerializationUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

@Getter
@Setter
public class Pillars extends NormalLadder implements CustomConfig, LadderHandle {

    private static final String INTERVAL_PATH = "settings.pillars.item-interval";
    private static final String PER_DROP_PATH = "settings.pillars.items-per-drop";
    private static final String EVERYTHING_PATH = "settings.pillars.everything-mode";
    private static final String FALL_DAMAGE_PATH = "settings.pillars.fall-damage";
    private static final String CRAFTING_PATH = "settings.pillars.crafting";
    private static final String ITEMS_PATH = "pillars-items";

    // No field initializers: NormalLadder's constructor loads the config before they would run.
    // Defaults live in getCustomConfig.
    private int itemInterval;
    private int itemsPerDrop;
    private boolean everythingMode;
    private boolean fallDamage;
    private boolean crafting;
    private ItemStack[] pillarsItems;

    public Pillars(String name, LadderType type) {
        super(name, type);
    }

    @Override
    public void setStartMove(boolean startMove) {
        this.startMove = true;
    }

    @Override
    public boolean isReadyToEnable() {
        return icon != null && kitData.isSet() && (everythingMode || hasCustomItems());
    }

    public boolean hasCustomItems() {
        return !getCustomItems().isEmpty();
    }

    private List<ItemStack> getCustomItems() {
        List<ItemStack> items = new ArrayList<>();
        if (pillarsItems == null) return items;
        for (ItemStack item : pillarsItems) if (item != null && !item.getType().isAir()) items.add(item);
        return items;
    }

    @Override
    public void setCustomConfig(YamlConfiguration config) {
        config.set(INTERVAL_PATH, itemInterval);
        config.set(PER_DROP_PATH, itemsPerDrop);
        config.set(EVERYTHING_PATH, everythingMode);
        config.set(FALL_DAMAGE_PATH, fallDamage);
        config.set(CRAFTING_PATH, crafting);
        config.set(
                ITEMS_PATH, pillarsItems == null ? null : ItemSerializationUtil.itemStackArrayToBase64(pillarsItems));
    }

    @Override
    public void getCustomConfig(YamlConfiguration config) {
        itemInterval = Math.min(60, Math.max(1, config.getInt(INTERVAL_PATH, 5)));
        itemsPerDrop = Math.min(10, Math.max(1, config.getInt(PER_DROP_PATH, 1)));
        everythingMode = config.getBoolean(EVERYTHING_PATH, true);
        fallDamage = config.getBoolean(FALL_DAMAGE_PATH, true);
        crafting = config.getBoolean(CRAFTING_PATH, true);
        if (config.isString(ITEMS_PATH))
            pillarsItems = ItemSerializationUtil.itemStackArrayFromBase64(config.getString(ITEMS_PATH));
    }

    /** Called every second of a live round. Gives every alive player their items when the interval is reached. */
    public void giveItems(Match match, int second) {
        if (second <= 0 || second % itemInterval != 0) return;

        for (Player player : new ArrayList<>(match.getPlayers())) {
            Statistic statistic = match.getCurrentStat(player);
            if (statistic == null || statistic.isSet()) continue;

            for (int i = 0; i < itemsPerDrop; i++) {
                ItemStack item = nextItem();
                if (item == null) return;

                for (ItemStack leftover : player.getInventory().addItem(item).values())
                    match.addEntityChange(player.getWorld().dropItemNaturally(player.getLocation(), leftover));
            }
        }
    }

    @Override
    public boolean handleEvents(Event e, Match match) {
        if (e instanceof EntityDamageEvent damageEvent) {
            if (!match.isFallDamageEnabled() && damageEvent.getCause() == EntityDamageEvent.DamageCause.FALL)
                damageEvent.setCancelled(true);
            return true;
        }
        return false;
    }

    private @Nullable ItemStack nextItem() {
        if (everythingMode) return PillarsItemPool.randomItem();

        List<ItemStack> items = getCustomItems();
        if (items.isEmpty()) return null;
        return items.get(ThreadLocalRandom.current().nextInt(items.size())).clone();
    }
}

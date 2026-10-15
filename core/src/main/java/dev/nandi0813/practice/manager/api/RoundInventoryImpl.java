package dev.nandi0813.practice.manager.api;

import dev.nandi0813.api.Interface.RoundInventory;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import java.util.List;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.jetbrains.annotations.Nullable;

public final class RoundInventoryImpl implements RoundInventory {

    private final UUID playerUuid;
    private final int roundNumber;
    private final ItemStack[] contents;
    private final ItemStack[] armor;
    private final double health;
    private final double hunger;
    private final List<PotionEffect> potionEffects;

    private RoundInventoryImpl(int roundNumber, Statistic statistic) {
        this.playerUuid = statistic.getUuid();
        this.roundNumber = roundNumber;
        this.contents = copy(statistic.getEndInventory());
        this.armor = copy(statistic.getEndArmor());
        this.health = statistic.getEndHeart();
        this.hunger = statistic.getEndHunger();
        this.potionEffects = List.copyOf(statistic.getEndPotionEffects());
    }

    /** Returns null when the statistic has no captured inventory yet. */
    public static @Nullable RoundInventory of(int roundNumber, Statistic statistic) {
        if (!statistic.isSet() || statistic.getEndInventory() == null) return null;
        return new RoundInventoryImpl(roundNumber, statistic);
    }

    private static ItemStack[] copy(ItemStack[] items) {
        if (items == null) return new ItemStack[0];
        ItemStack[] copy = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) copy[i] = items[i] == null ? null : items[i].clone();
        return copy;
    }

    @Override
    public UUID getPlayerUuid() {
        return playerUuid;
    }

    @Override
    public int getRoundNumber() {
        return roundNumber;
    }

    @Override
    public ItemStack[] getContents() {
        return copy(contents);
    }

    @Override
    public ItemStack[] getArmor() {
        return copy(armor);
    }

    @Override
    public double getHealth() {
        return health;
    }

    @Override
    public double getHunger() {
        return hunger;
    }

    @Override
    public List<PotionEffect> getPotionEffects() {
        return potionEffects;
    }
}

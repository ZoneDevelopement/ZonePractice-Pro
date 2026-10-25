package dev.nandi0813.practice.manager.fight.util.Stats;

import dev.nandi0813.practice.listener.StatisticListener;
import dev.nandi0813.practice.util.NumberUtil;
import java.util.*;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

@Getter
@Setter
public class Statistic {

    private final UUID uuid;
    private boolean isSet;

    private final Map<Long, Integer> cps = new HashMap<>();
    private double averageCPS = 0.0;
    private int hit = 0;
    private int getHit = 0;
    private int longestCombo = 0;

    private int potionThrown = 0;
    private int potionMissed = 0;

    private int kills = 0;
    private int deaths = 0;

    private double endHeart = 0;
    private double endHunger = 0;
    private List<PotionEffect> endPotionEffects = new ArrayList<>();
    private ItemStack[] endArmor = null;
    private ItemStack[] endInventory = null;

    public Statistic(UUID uuid) {
        this.uuid = uuid;
    }

    public Player getPlayer() {
        return Bukkit.getPlayer(uuid);
    }

    public int getPotionAccuracy() {
        int var1 = potionThrown;
        return var1 == 0 ? 0 : (100 - (int) Math.round(Math.ceil(this.potionMissed / (double) var1 * 100.0D)));
    }

    public void end(boolean dead) {
        end(getPlayer(), dead);
    }

    public void end(Player player, boolean dead) {
        if (isSet) return;
        isSet = true;

        int sumCps = cps.values().stream().mapToInt(Integer::intValue).sum();
        if (sumCps != 0) {
            averageCPS = NumberUtil.roundDouble(sumCps * 1.0 / cps.size());
            if (averageCPS < 2) averageCPS = 0;
        } else averageCPS = 0;

        if (player != null) {
            if (StatisticListener.getCURRENT_COMBO().containsKey(player)) {
                int combo = StatisticListener.getCURRENT_COMBO().get(player);
                if (combo > longestCombo) longestCombo = combo;
            }

            if (!dead) endHeart = NumberUtil.roundDouble(player.getHealth());
            else endHeart = 0;

            endHunger = NumberUtil.roundDouble(player.getFoodLevel());
            endPotionEffects.addAll(player.getActivePotionEffects());
            endArmor = cloneItems(player.getInventory().getArmorContents());
            endInventory = cloneItems(player.getInventory().getContents());

            StatisticListener.getCURRENT_CPS().remove(player);
            StatisticListener.getCPS().remove(player);
            StatisticListener.getCURRENT_COMBO().remove(player);
        }
    }

    private static ItemStack[] cloneItems(ItemStack[] items) {
        return Arrays.stream(items)
                .map(item -> item == null ? null : item.clone())
                .toArray(ItemStack[]::new);
    }
}

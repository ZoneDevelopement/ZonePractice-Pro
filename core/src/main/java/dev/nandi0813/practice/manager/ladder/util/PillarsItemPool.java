package dev.nandi0813.practice.manager.ladder.util;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;
import org.jetbrains.annotations.Nullable;

public enum PillarsItemPool {
    ;

    private static List<String> cachedBlacklist;
    private static List<Material> cachedPool = List.of();

    /** A random item for Everything Mode, or null when the pool is empty. Main thread only. */
    public static @Nullable ItemStack randomItem() {
        List<Material> pool = getPool();
        if (pool.isEmpty()) return null;

        ThreadLocalRandom random = ThreadLocalRandom.current();
        Material material = pool.get(random.nextInt(pool.size()));
        int amount = 1;
        if (material.isBlock()) {
            amount = Math.min(
                    material.getMaxStackSize(),
                    Math.max(1, ConfigManager.getInt("PILLARS.EVERYTHING.BLOCK-AMOUNT", 1)));
        }

        ItemStack item = new ItemStack(material, amount);
        randomizeMeta(item, random);
        return item;
    }

    private static void randomizeMeta(ItemStack item, ThreadLocalRandom random) {
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof PotionMeta potionMeta) {
            PotionType[] types = PotionType.values();
            potionMeta.setBasePotionType(types[random.nextInt(types.length)]);
            item.setItemMeta(potionMeta);
        } else if (meta instanceof EnchantmentStorageMeta bookMeta) {
            List<Enchantment> enchantments = new ArrayList<>();
            Common.getAllEnchantments().forEach(enchantments::add);
            if (enchantments.isEmpty()) return;
            Enchantment enchantment = enchantments.get(random.nextInt(enchantments.size()));
            bookMeta.addStoredEnchant(enchantment, 1 + random.nextInt(enchantment.getMaxLevel()), false);
            item.setItemMeta(bookMeta);
        }
    }

    private static List<Material> getPool() {
        List<String> blacklist = ConfigManager.getConfig().getStringList("PILLARS.EVERYTHING.BLACKLIST");
        if (blacklist.equals(cachedBlacklist)) return cachedPool;

        List<Pattern> patterns = new ArrayList<>();
        for (String entry : blacklist) patterns.add(toPattern(entry));

        List<Material> pool = new ArrayList<>();
        for (Material material : Material.values()) {
            String name = material.name();
            if (name.startsWith("LEGACY_") || material.isAir() || !material.isItem()) continue;
            if (patterns.stream().anyMatch(pattern -> pattern.matcher(name).matches())) continue;
            pool.add(material);
        }

        cachedBlacklist = blacklist;
        cachedPool = List.copyOf(pool);
        return cachedPool;
    }

    /** Material name with * as a wildcard, case-insensitive. */
    private static Pattern toPattern(String entry) {
        String upper = entry.trim().toUpperCase(Locale.ROOT);
        return Pattern.compile(
                Arrays.stream(upper.split("\\*", -1)).map(Pattern::quote).collect(Collectors.joining(".*")));
    }
}

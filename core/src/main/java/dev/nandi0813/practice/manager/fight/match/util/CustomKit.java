package dev.nandi0813.practice.manager.fight.match.util;

import java.util.HashMap;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

@Getter
@Setter
public class CustomKit {

    private ItemStack book;
    private ItemStack[] inventory;
    private ItemStack[] armor;
    private ItemStack[] extra;
    /** The player's own ender chest layout, null when not customised. */
    private ItemStack[] enderChest;

    public CustomKit(ItemStack book, ItemStack[] inventory, ItemStack[] extra) {
        this(book, inventory, null, extra);
    }

    public CustomKit(ItemStack book, ItemStack[] inventory, ItemStack[] armor, ItemStack[] extra) {
        this.book = book;
        this.inventory = inventory;
        this.armor = armor;
        this.extra = extra;
    }

    /** True when both hold the same items with the same amounts, ignoring slot order. */
    public static boolean sameItems(@Nullable ItemStack[] layout, @Nullable ItemStack[] ladderDefault) {
        if (layout == null || ladderDefault == null) return false;
        return countItems(layout).equals(countItems(ladderDefault));
    }

    private static Map<ItemStack, Integer> countItems(ItemStack[] items) {
        Map<ItemStack, Integer> counts = new HashMap<>();
        for (ItemStack item : items) {
            if (item == null || item.getType().isAir()) continue;
            counts.merge(item.asOne(), item.getAmount(), Integer::sum);
        }
        return counts;
    }
}

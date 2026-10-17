package dev.nandi0813.practice.manager.inventory.inventoryitem;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.inventory.ItemStack;

@Setter
@Getter
public class InvArmor {

    private ItemStack helmet;
    private ItemStack chestplate;
    private ItemStack leggings;
    private ItemStack boots;

    private static boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir();
    }

    private static ItemStack orNull(ItemStack item) {
        return isEmpty(item) ? null : item;
    }

    public ItemStack[] getArmorContent() {
        return new ItemStack[] {orNull(this.boots), orNull(this.leggings), orNull(this.chestplate), orNull(this.helmet)
        };
    }

    public void setArmorContent(ItemStack[] armorContent) {
        this.boots = armorContent != null && armorContent.length > 0 ? armorContent[0] : null;
        this.leggings = armorContent != null && armorContent.length > 1 ? armorContent[1] : null;
        this.chestplate = armorContent != null && armorContent.length > 2 ? armorContent[2] : null;
        this.helmet = armorContent != null && armorContent.length > 3 ? armorContent[3] : null;
    }

    public boolean isNull() {
        return isEmpty(this.helmet) && isEmpty(this.chestplate) && isEmpty(this.leggings) && isEmpty(this.boots);
    }
}

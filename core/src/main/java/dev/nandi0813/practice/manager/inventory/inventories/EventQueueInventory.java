package dev.nandi0813.practice.manager.inventory.inventories;

import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.interfaces.Event;
import dev.nandi0813.practice.manager.inventory.Inventory;
import dev.nandi0813.practice.manager.inventory.inventoryitem.HotbarItems;
import dev.nandi0813.practice.manager.inventory.inventoryitem.InvItem;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.StringUtil;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class EventQueueInventory extends Inventory {

    public EventQueueInventory() {
        super(InventoryType.EVENT_QUEUE, HotbarItems.eventQueue());
    }

    // Only the leave item is shown, EXTRA items are not.
    @Override
    protected void set(Player player) {
        InvItem leaveItem = invItems.getLast();
        Event event = EventManager.getInstance().getEventByPlayer(player);
        if (leaveItem.getSlot() == -1 || event == null) return;

        ItemStack item = leaveItem.getItem().clone();
        ItemMeta itemMeta = item.getItemMeta();
        String displayName = Common.serializeComponentToLegacyString(itemMeta.displayName());
        itemMeta.displayName(Common.noItalic(Common.legacyToComponent(
                StringUtil.CC(displayName.replace("%event%", event.getType().getName())))));
        item.setItemMeta(itemMeta);

        player.getInventory().setItem(leaveItem.getSlot(), item);
    }
}

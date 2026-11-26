package dev.nandi0813.practice.manager.inventory.inventoryitem.lobbyitems;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.util.RematchRequest;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.inventory.inventoryitem.InvItem;
import dev.nandi0813.practice.util.ItemCreateUtil;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class RematchInvItem extends InvItem {

    private static final String PATH = "LOBBY-BASIC.NORMAL.REMATCH";
    private static final NamespacedKey REMATCH_ITEM_KEY =
            new NamespacedKey(ZonePractice.getInstance(), "zpp-rematch-item");

    public RematchInvItem() {
        super(getItemStack(PATH + ".ITEM"), getInt(PATH + ".SLOT"));
    }

    public ItemStack createItem(Player opponent) {
        return createItem(opponent, opponent != null ? opponent.getName() : "");
    }

    /** The rematch item for an opponent name; {@code opponent} may be null, for example for a bot. */
    public ItemStack createItem(Player opponent, String opponentName) {
        GUIItem guiItem = InventoryManager.getInstance()
                .getGuiItem(PATH + ".ITEM")
                .replace("%opponent_head%", opponent != null ? "<head:" + opponent.getName() + ">" : "")
                .replace("%opponent%", opponentName);

        if (opponent != null && InventoryManager.getInstance().getConfig().getBoolean(PATH + ".OPPONENT-HEAD")) {
            guiItem.setBaseItem(ItemCreateUtil.getPlayerHead(opponent));
        }

        ItemStack item = guiItem.get();
        if (item == null) return null;

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(REMATCH_ITEM_KEY, PersistentDataType.BOOLEAN, true);
            item.setItemMeta(meta);
        }
        return item;
    }

    public static boolean isRematchItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(REMATCH_ITEM_KEY, PersistentDataType.BOOLEAN);
    }

    @Override
    public void handleClickEvent(Player player) {
        RematchRequest rematchRequest = MatchManager.getInstance().getRematchRequest(player);

        if (rematchRequest != null) rematchRequest.sendRematchRequest(player);
        else if (ZonePractice.getInstance().getBotManager() != null)
            ZonePractice.getInstance().getBotManager().rematch(player);
    }
}

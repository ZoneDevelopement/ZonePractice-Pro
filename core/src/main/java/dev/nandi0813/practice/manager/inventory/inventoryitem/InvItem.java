package dev.nandi0813.practice.manager.inventory.inventoryitem;

import dev.nandi0813.practice.manager.inventory.InventoryManager;
import java.util.function.Consumer;
import java.util.function.Predicate;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class InvItem {

    @Getter
    private final String path;

    @Getter
    private final ItemStack item;

    @Getter
    private final int slot;

    private final Consumer<Player> click;
    private final Predicate<Player> visible;

    public InvItem(String path, Consumer<Player> click) {
        this(path, click, player -> true);
    }

    public InvItem(String path, Consumer<Player> click, Predicate<Player> visible) {
        this.path = path;
        this.item = InventoryManager.getInstance().getGuiItem(path + ".ITEM").get();
        this.slot = InventoryManager.getInstance().getInt(path + ".SLOT");
        this.click = click;
        this.visible = visible;
    }

    public boolean isVisible(Player player) {
        return visible.test(player);
    }

    public void handleClickEvent(Player player) {
        click.accept(player);
    }
}

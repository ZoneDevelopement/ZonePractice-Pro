package dev.nandi0813.practice.manager.fight.match.util;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

// shortcut: elytras dropped during the delay stay broken, restore only scans the inventory; track Item entities if
// players notice.
public enum ElytraStartDelay {
    ;

    private static final NamespacedKey DAMAGE_KEY =
            new NamespacedKey(ZonePractice.getInstance(), "elytra_start_damage");
    private static final NamespacedKey UNBREAKABLE_KEY =
            new NamespacedKey(ZonePractice.getInstance(), "elytra_start_unbreakable");

    /** Breaks the player's elytras if the match's elytra start delay is still running. */
    public static void groundIfDelayed(Player player) {
        Match match = MatchManager.getInstance().getPlayerMatches().get(player);
        if (match == null) return;

        int delay = match.getLadder().getElytraStartDelay();
        Round round = match.getCurrentRound();
        if (delay <= 0 || round == null) return;

        if (round.getRoundStatus() == RoundStatus.START
                || (round.getRoundStatus() == RoundStatus.LIVE && round.getDurationTime() <= delay)) ground(player);
    }

    /** Sets every elytra in the inventory to 1 durability left, remembering the original damage. */
    public static void ground(Player player) {
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (item == null || item.getType() != Material.ELYTRA) continue;

            ItemMeta meta = item.getItemMeta();
            if (!(meta instanceof Damageable damageable)) continue;

            PersistentDataContainer container = meta.getPersistentDataContainer();
            if (container.has(DAMAGE_KEY, PersistentDataType.INTEGER)) continue;

            container.set(DAMAGE_KEY, PersistentDataType.INTEGER, damageable.getDamage());
            container.set(UNBREAKABLE_KEY, PersistentDataType.BYTE, (byte) (meta.isUnbreakable() ? 1 : 0));

            int max = damageable.hasMaxDamage()
                    ? damageable.getMaxDamage()
                    : item.getType().getMaxDurability();
            damageable.setDamage(max - 1);
            // An unbreakable elytra still glides at max damage, so it has to be breakable too.
            meta.setUnbreakable(false);
            item.setItemMeta(meta);
            inventory.setItem(i, item);
        }
    }

    /** Puts the original durability back on every grounded elytra of the player. */
    public static void restore(Player player) {
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (restoreItem(item)) inventory.setItem(i, item);
        }

        ItemStack cursor = player.getItemOnCursor();
        if (restoreItem(cursor)) player.setItemOnCursor(cursor);

        player.updateInventory();
    }

    /** Restores one grounded elytra in place. Returns true if the item changed. */
    private static boolean restoreItem(ItemStack item) {
        if (item == null || item.getType() != Material.ELYTRA) return false;

        ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof Damageable damageable)) return false;

        PersistentDataContainer container = meta.getPersistentDataContainer();
        if (!container.has(DAMAGE_KEY, PersistentDataType.INTEGER)) return false;

        damageable.setDamage(container.get(DAMAGE_KEY, PersistentDataType.INTEGER));
        meta.setUnbreakable(container.get(UNBREAKABLE_KEY, PersistentDataType.BYTE) == 1);
        container.remove(DAMAGE_KEY);
        container.remove(UNBREAKABLE_KEY);
        item.setItemMeta(meta);
        return true;
    }
}

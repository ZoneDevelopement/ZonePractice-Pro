package dev.nandi0813.practice.manager.fight.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.match.util.ElytraStartDelay;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ElytraStartDelayTest extends PluginTestBase {

    @Test
    void groundThenRestoreKeepsDurabilityAndUnbreakable() {
        PlayerMock player = join("ElytraGroundPlayer");
        player.getInventory().setChestplate(elytra(50, false));
        player.getInventory().setItem(9, elytra(0, true));
        player.getInventory().setItem(0, sword(5));

        ElytraStartDelay.ground(player);

        int max = Material.ELYTRA.getMaxDurability();
        assertEquals(max - 1, damage(player.getInventory().getChestplate()));
        assertFalse(unbreakable(player.getInventory().getChestplate()));
        assertEquals(max - 1, damage(player.getInventory().getItem(9)));
        assertFalse(unbreakable(player.getInventory().getItem(9)));
        assertEquals(5, damage(player.getInventory().getItem(0)));

        ElytraStartDelay.restore(player);

        assertEquals(50, damage(player.getInventory().getChestplate()));
        assertTrue(unbreakable(player.getInventory().getItem(9)));
        assertTrue(player.getInventory()
                .getItem(9)
                .getItemMeta()
                .getPersistentDataContainer()
                .getKeys()
                .isEmpty());
        assertTrue(player.getInventory()
                .getChestplate()
                .getItemMeta()
                .getPersistentDataContainer()
                .getKeys()
                .isEmpty());
        assertEquals(5, damage(player.getInventory().getItem(0)));

        quit(player);
    }

    @Test
    void elytraReturnsAfterDelay() {
        NormalLadder ladder = Fixtures.ladder("ElytraDelay", LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.setElytraStartDelay(2);
        Arena arena = Fixtures.arena("ElytraDelayArena", ladder);
        PlayerMock a = join("ElytraDelayA");
        PlayerMock b = join("ElytraDelayB");
        Duel match = new Duel(ladder, arena, List.of(a, b), false, 2);
        match.startMatch();
        a.getInventory().setItem(0, elytra(50, false));
        ElytraStartDelay.ground(a);

        int max = Material.ELYTRA.getMaxDurability();
        tickUntil(() -> match.getStatus() == MatchStatus.LIVE, 300, "match live");
        assertEquals(max - 1, damage(a.getInventory().getItem(0)));

        tickUntil(() -> damage(a.getInventory().getItem(0)) == 50, 80, "elytra durability restored");

        quit(a);
        quit(b);
        tickUntil(() -> arena.isAvailable(), 600, "arena available after rollback");
    }

    @Test
    void noDelayLeavesKitUntouched() {
        NormalLadder ladder = Fixtures.ladder("ElytraNoDelay", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("ElytraNoDelayArena", ladder);
        PlayerMock a = join("ElytraNoDelayA");
        PlayerMock b = join("ElytraNoDelayB");
        Duel match = new Duel(ladder, arena, List.of(a, b), false, 2);
        match.startMatch();
        a.getInventory().setItem(0, elytra(50, false));

        ElytraStartDelay.groundIfDelayed(a);

        assertEquals(50, damage(a.getInventory().getItem(0)));

        quit(a);
        quit(b);
        tickUntil(() -> arena.isAvailable(), 600, "arena available after rollback");
    }

    private static ItemStack elytra(int damage, boolean unbreakable) {
        ItemStack item = new ItemStack(Material.ELYTRA);
        Damageable meta = (Damageable) item.getItemMeta();
        meta.setDamage(damage);
        meta.setUnbreakable(unbreakable);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack sword(int damage) {
        ItemStack item = new ItemStack(Material.DIAMOND_SWORD);
        Damageable meta = (Damageable) item.getItemMeta();
        meta.setDamage(damage);
        item.setItemMeta(meta);
        return item;
    }

    private static int damage(ItemStack item) {
        return ((Damageable) item.getItemMeta()).getDamage();
    }

    private static boolean unbreakable(ItemStack item) {
        return item.getItemMeta().isUnbreakable();
    }
}

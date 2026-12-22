package dev.nandi0813.practice.manager.fight.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import java.lang.ref.WeakReference;
import java.lang.reflect.Proxy;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

final class PersistentTagUtilTest extends PluginTestBase {

    private static Spectatable fight() {
        return (Spectatable) Proxy.newProxyInstance(
                Spectatable.class.getClassLoader(), new Class<?>[] {Spectatable.class}, (proxy, method, args) -> null);
    }

    // In its own method, so the test's stack frame never holds the fight.
    private static WeakReference<Spectatable> tagWithFight(Block block) {
        Spectatable fight = fight();
        PersistentTagUtil.setBlockTag(block, "leak_test", fight);
        assertSame(fight, PersistentTagUtil.getBlockTag(block, "leak_test", Spectatable.class));
        return new WeakReference<>(fight);
    }

    @Test
    void unclearedTagsDoNotKeepAFightInMemory() throws InterruptedException {
        World world = server.addSimpleWorld("tag-leak");
        Block fightBlock = world.getBlockAt(0, 64, 0);
        Block itemBlock = world.getBlockAt(1, 64, 0);
        PersistentTagUtil.setBlockTag(itemBlock, "leak_test", new ItemStack(Material.STONE, 3));
        WeakReference<Spectatable> fight = tagWithFight(fightBlock);

        for (int i = 0; i < 100 && fight.get() != null; i++) {
            System.gc();
            Thread.sleep(10);
        }

        assertNull(fight.get(), "the tag released the fight");
        assertNull(PersistentTagUtil.getBlockTag(fightBlock, "leak_test", Spectatable.class));
        assertEquals(
                3,
                PersistentTagUtil.getBlockTag(itemBlock, "leak_test", ItemStack.class)
                        .getAmount(),
                "values only the tag owns are kept");
    }
}

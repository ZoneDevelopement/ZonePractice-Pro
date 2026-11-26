package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.BotProvider;
import dev.nandi0813.practice.manager.api.BotRegistryImpl;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.StubBotProvider;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BotEligibilityTest extends PluginTestBase {

    private static final BotProvider STUB = new StubBotProvider(false);

    @BeforeEach
    void registerStubProvider() {
        BotRegistryImpl.getInstance().register(plugin, STUB);
    }

    @AfterEach
    void unregisterStubProvider() {
        BotRegistryImpl.getInstance().unregister(STUB);
    }

    @Test
    void kitIsNotCheckedWithoutProvider() {
        BotRegistryImpl.getInstance().unregister(STUB);
        NormalLadder ladder = eligibleLadder("bot-no-provider");
        ladder.getKitData().getStorage()[1] = new ItemStack(Material.DIAMOND_AXE);
        assertNull(plugin.getBotManager().ladderDenial(ladder));
    }

    @Test
    void throwingProviderMarksItemUnsupported() {
        BotProvider throwing = new StubBotProvider(true);
        BotRegistryImpl.getInstance().unregister(STUB);
        BotRegistryImpl.getInstance().register(plugin, throwing);
        try {
            NormalLadder ladder = eligibleLadder("bot-throwing-provider");
            ladder.getKitData().getStorage()[1] = new ItemStack(Material.ENDER_PEARL);
            assertEquals(
                    "UNSUPPORTED-KIT",
                    plugin.getBotManager().ladderDenial(ladder).errorKey());
        } finally {
            BotRegistryImpl.getInstance().unregister(throwing);
            BotRegistryImpl.getInstance().register(plugin, STUB);
        }
    }

    @Test
    void pearlsAreSupportedAndUnsupportedItemsAreCollectedAcrossKitSections() {
        NormalLadder ladder = eligibleLadder("bot-pearls");
        ladder.getKitData().getStorage()[1] = new ItemStack(Material.ENDER_PEARL);
        assertNull(plugin.getBotManager().ladderDenial(ladder));

        ladder.getKitData().getStorage()[2] = new ItemStack(Material.DIAMOND_AXE);
        ladder.getKitData().getArmor()[0] = new ItemStack(Material.FISHING_ROD);
        ladder.getKitData().getExtra()[0] = new ItemStack(Material.DIAMOND_AXE);
        BotManager.Denial denial = plugin.getBotManager().ladderDenial(ladder);
        assertEquals("UNSUPPORTED-KIT", denial.errorKey());
        assertTrue(denial.details().contains("diamond axe, fishing rod"));
        assertEquals(1, denial.details().split("diamond axe", -1).length - 1);
    }

    @Test
    void potionDenialNamesPoisonAndAllowsHealing() {
        NormalLadder ladder = eligibleLadder("bot-potions");
        ItemStack heal = new ItemStack(Material.POTION);
        PotionMeta healMeta = (PotionMeta) heal.getItemMeta();
        healMeta.setBasePotionType(PotionType.HEALING);
        heal.setItemMeta(healMeta);
        ladder.getKitData().getStorage()[1] = heal;
        assertNull(plugin.getBotManager().ladderDenial(ladder));

        ItemStack poison = new ItemStack(Material.SPLASH_POTION);
        PotionMeta poisonMeta = (PotionMeta) poison.getItemMeta();
        poisonMeta.setBasePotionType(PotionType.STRONG_POISON);
        poison.setItemMeta(poisonMeta);
        ladder.getKitData().getStorage()[2] = poison;
        assertTrue(plugin.getBotManager().ladderDenial(ladder).details().contains("poison"));
    }

    @Test
    void ladderDenialsKeepLegacyKeysAndNameTheReason() {
        NormalLadder ladder = eligibleLadder("bot-ladder-reasons");
        ladder.setFrozen(true);
        assertEquals("INVALID-LADDER", plugin.getBotManager().validateLadder(ladder));
        assertEquals(
                "LADDER-FROZEN", plugin.getBotManager().ladderDenial(ladder).messageKey());
        ladder.setFrozen(false);
        ladder.getMatchTypes().remove(MatchType.BOT);
        assertEquals("LADDER-DISABLED-FOR-BOTS", plugin.getBotManager().validateLadder(ladder));
        assertEquals(
                "BOTS-DISABLED", plugin.getBotManager().ladderDenial(ladder).messageKey());
        ladder.getMatchTypes().add(MatchType.BOT);
        ladder.setAttackCooldownModifier(1.5);
        assertEquals("UNSUPPORTED-LADDER-SETTINGS", plugin.getBotManager().validateLadder(ladder));
        assertEquals("HIT-DELAY", plugin.getBotManager().ladderDenial(ladder).messageKey());
    }

    @Test
    void arenaDenialDistinguishesAssignmentFrozenBuildBusyAndRegion() {
        NormalLadder ladder = eligibleLadder("bot-arena-reasons");
        Arena arena = Fixtures.arena("bot-arena-valid", ladder);
        makeSpawnsSafe(arena);
        arena.setFrozen(true);
        assertEquals(
                "ARENA-FROZEN",
                plugin.getBotManager().arenaDenial(ladder, arena).messageKey());
        arena.setFrozen(false);
        Arena build = Fixtures.buildArena("bot-arena-build", ladder);
        var buildDenial = plugin.getBotManager().arenaDenial(ladder, build);
        assertTrue(buildDenial == null || !"ARENA-BUILD".equals(buildDenial.messageKey()));
        arena.setAvailable(false);
        assertEquals(
                "ARENA-BUSY", plugin.getBotManager().arenaDenial(ladder, arena).messageKey());
        arena.setAvailable(true);
        arena.setCuboid(null);
        assertEquals(
                "ARENA-REGION",
                plugin.getBotManager().arenaDenial(ladder, arena).messageKey());
        Arena unsafe = Fixtures.arena("bot-arena-unsafe", ladder);
        makeSpawnsSafe(unsafe);
        unsafe.getPosition1().clone().subtract(0, 1, 0).getBlock().setType(Material.AIR);
        assertEquals(
                "ARENA-SPAWN-UNSAFE",
                plugin.getBotManager().arenaDenial(ladder, unsafe).messageKey());
        Arena unassigned = Fixtures.arena("bot-arena-unassigned");
        assertEquals(
                "ARENA-UNASSIGNED",
                plugin.getBotManager().arenaDenial(ladder, unassigned).messageKey());
        assertEquals(
                "ARENA-MISSING",
                plugin.getBotManager().arenaDenial(ladder, null).messageKey());
        assertEquals("INVALID-LADDER", plugin.getBotManager().validateLadder(null));
        assertEquals("LADDER-MISSING", plugin.getBotManager().ladderDenial(null).messageKey());
        assertEquals(
                "ARENA-UNASSIGNED",
                plugin.getBotManager().arenaDenial(null, unassigned).messageKey());
    }

    @Test
    void idleArenaWithUnloadedSpawnChunksIsPickedAndLoaded() {
        NormalLadder ladder = eligibleLadder("bot-arena-unloaded");
        Arena arena = Fixtures.arena("bot-arena-unloaded", ladder);
        makeSpawnsSafe(arena);
        World world = arena.getPosition1().getWorld();
        for (Location spawn : new Location[] {arena.getPosition1(), arena.getPosition2()}) {
            world.unloadChunk(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4, true);
            assertFalse(world.isChunkLoaded(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4));
        }
        assertNull(plugin.getBotManager().arenaDenial(ladder, arena));
        assertEquals(arena, plugin.getBotManager().pickArena(ladder));
        for (Location spawn : new Location[] {arena.getPosition1(), arena.getPosition2()}) {
            assertTrue(world.isChunkLoaded(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4));
        }
    }

    @Test
    void pickArenaSpreadsOverEveryEligibleArena() {
        NormalLadder ladder = eligibleLadder("bot-arena-random");
        Arena first = Fixtures.arena("bot-arena-random-a", ladder);
        Arena second = Fixtures.arena("bot-arena-random-b", ladder);
        makeSpawnsSafe(first);
        makeSpawnsSafe(second);
        Set<Arena> picked = new HashSet<>();
        for (int i = 0; i < 60; i++) picked.add(plugin.getBotManager().pickArena(ladder));
        assertEquals(Set.of(first, second), picked);
    }

    @Test
    void failureMessageIncludesKitDetailsAndChosenArenaName() {
        NormalLadder ladder = eligibleLadder("bot-failure-message");
        ladder.getKitData().getStorage()[1] = new ItemStack(Material.DIAMOND_AXE);
        assertTrue(plugin.getBotManager()
                .failureMessage("UNSUPPORTED-KIT", ladder, null)
                .contains("diamond axe"));
        Arena arena = Fixtures.arena("bot-failure-arena");
        assertTrue(plugin.getBotManager()
                .failureMessage("INVALID-ARENA", ladder, arena)
                .contains(arena.getName()));
        assertFalse(plugin.getBotManager()
                .failureMessage("INVALID-ARENA", ladder, arena)
                .contains("%arena%"));
    }

    @Test
    void buildLadderIsEligible() {
        NormalLadder ladder = Fixtures.ladder("bot-build-ladder", LadderType.BUILD, WeightClassType.UNRANKED);
        ladder.getMatchTypes().add(MatchType.BOT);
        assertNull(plugin.getBotManager().validateLadder(ladder));
    }

    private static NormalLadder eligibleLadder(String name) {
        NormalLadder ladder = Fixtures.ladder(name, LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.getMatchTypes().add(MatchType.BOT);
        return ladder;
    }

    private static void makeSpawnsSafe(Arena arena) {
        for (var spawn : new org.bukkit.Location[] {arena.getPosition1(), arena.getPosition2()}) {
            spawn.getWorld().getChunkAt(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4);
            spawn.clone().subtract(0, 1, 0).getBlock().setType(Material.STONE);
            spawn.getBlock().setType(Material.AIR);
            spawn.clone().add(0, 1, 0).getBlock().setType(Material.AIR);
        }
    }
}

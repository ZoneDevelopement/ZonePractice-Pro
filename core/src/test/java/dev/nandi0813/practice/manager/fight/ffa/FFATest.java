package dev.nandi0813.practice.manager.fight.ffa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.command.ffa.arguments.LeaveArg;
import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.sidebar.adapter.AdapterUtil;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class FFATest extends PluginTestBase {

    static NormalLadder ladder;
    static FFAArena arena;
    static FFA ffa;

    @BeforeAll
    static void setUpArena() {
        ladder = Fixtures.ladder("FSword", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.ffaArena("FArena", ladder);
        ffa = arena.getFfa();
    }

    private static PlayerMock joinFfa(String name) {
        PlayerMock p = join(name);
        p.performCommand("ffa join FArena");
        tick(2);
        return p;
    }

    private static Profile profile(PlayerMock p) {
        return ProfileManager.getInstance().getProfile(p);
    }

    @Test
    void joinPutsThePlayerInTheArenaWithTheKit() {
        PlayerMock p = joinFfa("FfaA1");
        assertTrue(ffa.getPlayers().containsKey(p));
        assertEquals(ProfileStatus.FFA, profile(p).getStatus());
        assertTrue(arena.getCuboid().contains(p.getLocation()), "teleported into arena");
        assertTrue(
                Arrays.stream(p.getInventory().getContents())
                        .anyMatch(i -> i != null && i.getType() == Material.DIAMOND_SWORD),
                "kit given");
        quit(p);
    }

    @Test
    void killCountsForTheKillerAndTheVictimStays() {
        PlayerMock a = joinFfa("FfaA2");
        PlayerMock b = joinFfa("FfaB2");
        b.simulateDamage(1000, a);
        tick(5);
        assertEquals(1, profile(a).getStats().getLadderStat(ladder).getKills());
        assertEquals(1, profile(b).getStats().getLadderStat(ladder).getDeaths());
        assertTrue(ffa.getPlayers().containsKey(b), "victim respawns in FFA");
        quit(a);
        quit(b);
    }

    @Test
    void healthResetKeepsTheFallDistanceOfAMaceKill() {
        FFAArena resetArena = Fixtures.ffaArena("FArenaMace", ladder);
        resetArena.setEnabled(false);
        resetArena.setHealthResetOnKill(true);
        resetArena.setEnabled(true);
        resetArena.getFfa().open();

        PlayerMock a = join("FfaMace1");
        PlayerMock b = join("FfaMace2");
        a.performCommand("ffa join FArenaMace");
        b.performCommand("ffa join FArenaMace");
        tick(2);

        a.getInventory().setItemInMainHand(new ItemStack(Material.MACE));
        a.setFallDistance(5);
        b.simulateDamage(1000, a);
        assertEquals(5, a.getFallDistance(), "vanilla still needs it for the smash and wind burst");

        tick(5);
        a.getInventory().setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));
        a.setFallDistance(5);
        b.simulateDamage(1000, a);
        assertEquals(0, a.getFallDistance(), "other kills reset it");
        quit(a);
        quit(b);
    }

    @Test
    void leaveReturnsToTheLobbyAndClearsState() {
        PlayerMock p = joinFfa("FfaA3");
        p.performCommand("ffa leave");
        tick(2);
        assertFalse(ffa.getPlayers().containsKey(p));
        assertFalse(ffa.getFightPlayers().containsKey(p));
        assertFalse(ffa.getStatistics().containsKey(p));
        assertEquals(ProfileStatus.LOBBY, profile(p).getStatus());
        quit(p);
    }

    @Test
    void quitInCombatCountsAsAKill() {
        PlayerMock a = joinFfa("FfaA4");
        PlayerMock b = joinFfa("FfaB4");
        b.simulateDamage(1, a);
        tick(1);
        assertTrue(ffa.isFfaInCombat(b), "combat tagged");
        quit(b);
        assertEquals(1, profile(a).getStats().getLadderStat(ladder).getKills());
        assertFalse(ffa.getPlayers().containsKey(b));
        assertFalse(ffa.getFightPlayers().containsKey(b));
        assertFalse(ffa.getStatistics().containsKey(b));
        quit(a);
    }

    @Test
    void leaveIsBlockedInCombat() {
        PlayerMock a = joinFfa("FfaA5");
        PlayerMock b = joinFfa("FfaB5");
        b.simulateDamage(1, a);
        tick(1);
        b.performCommand("ffa leave");
        tick(2);
        assertTrue(ffa.getPlayers().containsKey(b), "leave blocked while in combat");
        quit(a);
        quit(b);
    }

    @Test
    void teleportToAnotherWorldLeavesTheFfa() {
        PlayerMock p = joinFfa("FfaTp1");
        World other = server.addSimpleWorld("ffa-tp-other");
        p.teleport(new Location(other, 0, 64, 0));
        tick(1);
        assertFalse(ffa.getPlayers().containsKey(p), "teleport to another world leaves the FFA");
        assertEquals(other, p.getWorld());
        quit(p);
    }

    @Test
    void teleportOutsideTheCuboidInTheSameWorldIsBlocked() {
        PlayerMock p = joinFfa("FfaTp2");
        Location far = p.getLocation().clone().add(500, 0, 0);
        p.teleport(far);
        tick(1);
        assertTrue(ffa.getPlayers().containsKey(p), "same-world teleport outside the arena does not leave");
        assertTrue(p.getLocation().distance(far) > 1, "teleport outside the arena is cancelled");
        p.performCommand("ffa leave");
        tick(2);
        quit(p);
    }

    @Test
    void teleportToAnotherWorldBlockedInCombat() {
        PlayerMock a = joinFfa("FfaA6");
        PlayerMock b = joinFfa("FfaB6");
        b.simulateDamage(1, a);
        tick(1);
        World other = server.addSimpleWorld("ffa-tp-combat");
        b.teleport(new Location(other, 0, 64, 0));
        tick(2);
        assertTrue(ffa.getPlayers().containsKey(b), "teleport to another world blocked while in combat");
        quit(a);
        quit(b);
    }

    @Test
    void pickupBlockedWhenArenaDisallows() {
        FFAArena pickArena = Fixtures.ffaArena("FArenaPick", ladder);
        pickArena.setEnabled(false);
        pickArena.setAllowPickupItems(false);
        pickArena.setEnabled(true);
        pickArena.getFfa().open();

        PlayerMock p = join("FfaP1");
        p.performCommand("ffa join FArenaPick");
        tick(2);
        Item item = p.getWorld().dropItem(p.getLocation(), new ItemStack(Material.STONE));
        EntityPickupItemEvent event = new EntityPickupItemEvent(p, item, 0);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled(), "pickup blocked by the arena setting");
        quit(p);
    }

    @Test
    void protectArenaBlocksTurnsOffBreakAll() {
        NormalLadder breakLadder = Fixtures.ladder("FBuildProt", LadderType.BUILD, WeightClassType.UNRANKED);
        breakLadder.setBreakAllBlocks(true);

        FFAArena protectedArena = Fixtures.ffaArena("FProtArena", breakLadder);
        protectedArena.setEnabled(false);
        protectedArena.setBuild(true);
        protectedArena.setProtectArenaBlocks(true);
        protectedArena.setEnabled(true);
        protectedArena.getFfa().open();

        FFAArena openArena = Fixtures.ffaArena("FOpenArena", breakLadder);
        openArena.setEnabled(false);
        openArena.setBuild(true);
        openArena.setEnabled(true);
        openArena.getFfa().open();

        PlayerMock protectedPlayer = join("FfaProt1");
        protectedPlayer.performCommand("ffa join FProtArena");
        tick(2);
        assertFalse(protectedArena.getFfa().isBreakAllBlocks(), "protected arena ignores break all blocks");

        PlayerMock openPlayer = join("FfaProt2");
        openPlayer.performCommand("ffa join FOpenArena");
        tick(2);
        assertTrue(openArena.getFfa().isBreakAllBlocks(), "unprotected arena keeps break all blocks");

        protectedPlayer.performCommand("ffa leave");
        openPlayer.performCommand("ffa leave");
        tick(2);
        quit(protectedPlayer);
        quit(openPlayer);
    }

    @Test
    void protectArenaBlocksIsSaved() {
        FFAArena saveArena = Fixtures.ffaArena("FProtSave", ladder);
        saveArena.setEnabled(false);
        saveArena.setProtectArenaBlocks(true);
        saveArena.setData();
        assertTrue(saveArena.getArenaFile().getConfig().getBoolean("protectArenaBlocks"));
    }

    @Test
    void sidebarLinesForAPlayerWhoLeftDoNotThrow() {
        PlayerMock p = joinFfa("FfaSb");
        p.performCommand("ffa leave");
        tick(2);
        Component line = Component.text("%ladder% %kills%");
        assertSame(line, AdapterUtil.replaceFFAPlaceholders(p, line, ffa));
        quit(p);
    }

    @Test
    void spawnChunksHeldWhileThePlayerIsInside() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        Location spawn = arena.getFfaPositions().getFirst();
        int cx = spawn.getBlockX() >> 4;
        int cz = spawn.getBlockZ() >> 4;
        PlayerMock p = joinFfa("FfaChunk");
        assertTrue(world.hasPluginTicket(cx, cz), "spawn chunk ticketed while a player is inside");
        p.performCommand("ffa leave");
        tick(2);
        assertFalse(world.hasPluginTicket(cx, cz), "spawn chunk released once the arena is empty");
        quit(p);
    }

    @Test
    void joinWaitsForSpawnChunks() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        Location spawn = arena.getFfaPositions().getFirst();
        world.unloadChunk(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4, false);
        world.setDeferAsyncLoads(true);
        try {
            PlayerMock p = join("FfaWait");
            p.performCommand("ffa join FArena");
            tick(2);
            assertFalse(ffa.getPlayers().containsKey(p), "waits in the lobby while the spawn chunks load");
            assertFalse(arena.getCuboid().contains(p.getLocation()), "not teleported before the chunks load");

            world.completeAsyncLoads();
            tick(100);
            assertTrue(ffa.getPlayers().containsKey(p), "enters once the spawn chunks are loaded");
            p.performCommand("ffa leave");
            tick(2);
            quit(p);
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
    }

    @Test
    void pendingJoinCancelledByAnotherActivity() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        Location spawn = arena.getFfaPositions().getFirst();
        world.unloadChunk(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4, false);
        world.setDeferAsyncLoads(true);
        try {
            PlayerMock p = join("FfaSwitch");
            p.performCommand("ffa join FArena");
            tick(2);
            assertTrue(ffa.isJoining(p), "waits for the spawn chunks");
            profile(p).setStatus(ProfileStatus.QUEUE);
            world.completeAsyncLoads();
            tick(20);
            assertFalse(ffa.getPlayers().containsKey(p), "join cancelled once the player started another activity");
            assertFalse(ffa.isJoining(p), "pending join removed");
            profile(p).setStatus(ProfileStatus.LOBBY);
            quit(p);
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
    }

    @Test
    void leaveCancelsPendingJoin() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        Location spawn = arena.getFfaPositions().getFirst();
        world.unloadChunk(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4, false);
        world.setDeferAsyncLoads(true);
        try {
            PlayerMock p = join("FfaLeave");
            p.performCommand("ffa join FArena");
            tick(2);
            assertTrue(ffa.isJoining(p), "waits for the spawn chunks");
            p.performCommand("ffa leave");
            tick(2);
            assertFalse(ffa.isJoining(p), "leave cancels the pending join");
            world.completeAsyncLoads();
            tick(20);
            assertFalse(ffa.getPlayers().containsKey(p), "cancelled join never enters the arena");
            quit(p);
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
    }

    @Test
    void leaveAndRejoinKeepsTheNewJoin() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        Location spawn = arena.getFfaPositions().getFirst();
        world.unloadChunk(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4, false);
        world.setDeferAsyncLoads(true);
        try {
            PlayerMock p = join("FfaRejoin");
            p.performCommand("ffa join FArena");
            tick(195);
            LeaveArg.run(p);
            p.performCommand("ffa join FArena");
            tick(10);
            assertTrue(ffa.isJoining(p), "the old join's timeout does not cancel the new join");

            world.completeAsyncLoads();
            tickUntil(() -> ffa.getPlayers().containsKey(p), 100, "rejoined player enters the arena");
            p.performCommand("ffa leave");
            tick(2);
            quit(p);
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
    }

    @Test
    void joinTimesOutWhenChunksNeverLoad() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        Location spawn = arena.getFfaPositions().getFirst();
        int cx = spawn.getBlockX() >> 4;
        int cz = spawn.getBlockZ() >> 4;
        world.unloadChunk(cx, cz, false);
        world.setDeferAsyncLoads(true);
        try {
            PlayerMock p = join("FfaTimeout");
            p.performCommand("ffa join FArena");
            tick(205);
            assertFalse(ffa.getPlayers().containsKey(p), "the join is abandoned after the timeout");
            assertFalse(world.hasPluginTicket(cx, cz), "no ticket on the spawn chunk once the join is abandoned");
            quit(p);
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
    }

    @Test
    void safeSpotProtectsBlocksExplosionsAndPvP() {
        NormalLadder buildLadder = Fixtures.ladder("FfaSafeBuild", LadderType.BUILD, WeightClassType.UNRANKED);
        buildLadder.setBreakAllBlocks(true);
        FFAArena safeArena = Fixtures.ffaArena("FfaSafeArena", buildLadder);
        safeArena.getFfa().close(null);
        safeArena.setEnabled(false);
        safeArena.setBuild(true);
        safeArena.setMapBlowable(true);
        Location spawn = safeArena.getFfaPositions().getFirst();
        safeArena.setSafeSpotCorner1(spawn.clone().add(-2, -1, -2));
        safeArena.setSafeSpotCorner2(spawn.clone().add(2, 3, 2));
        safeArena.setStaticBorder(true);
        safeArena.setData();
        safeArena.getArenaFile().reloadFile();
        safeArena.getData();
        assertTrue(safeArena.isStaticBorder());
        assertTrue(safeArena.isInSafeSpot(spawn));

        safeArena.setEnabled(true);
        safeArena.getFfa().open();
        assertNotNull(safeArena.getFfa().getBorder(), "static border should initialize when FFA opens");

        PlayerMock a = join("FfaSafeA");
        PlayerMock b = join("FfaSafeB");
        PlayerMock outsider = join("FfaOutsider");
        a.performCommand("ffa join FfaSafeArena");
        b.performCommand("ffa join FfaSafeArena");
        tick(5);

        // Tablist/visibility scoping: FFA player hides outsider, sees teammate in same FFA.
        assertFalse(a.canSee(outsider), "FFA player should hide non-FFA players");
        assertTrue(a.canSee(b), "FFA player should see other players in the same FFA");

        // Safe spot blocks break & explosion & PvP damage.
        Block safeBlock = spawn.getBlock();
        safeBlock.setType(Material.STONE);
        BlockBreakEvent breakEvent = new BlockBreakEvent(safeBlock, a);
        Bukkit.getPluginManager().callEvent(breakEvent);
        assertTrue(breakEvent.isCancelled(), "cannot break blocks in FFA safe spot");

        List<Block> exploded = new ArrayList<>(List.of(safeBlock));
        EntityExplodeEvent explodeEvent =
                new EntityExplodeEvent(a, spawn, exploded, 4.0F, org.bukkit.ExplosionResult.DESTROY);
        Bukkit.getPluginManager().callEvent(explodeEvent);
        assertFalse(explodeEvent.blockList().contains(safeBlock), "explosions cannot break safe spot blocks");

        a.teleport(spawn);
        b.teleport(spawn);
        EntityDamageByEntityEvent hit = new EntityDamageByEntityEvent(
                a,
                b,
                EntityDamageEvent.DamageCause.ENTITY_ATTACK,
                org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.PLAYER_ATTACK)
                        .withDirectEntity(a)
                        .withCausingEntity(a)
                        .build(),
                4.0);
        Bukkit.getPluginManager().callEvent(hit);
        assertTrue(hit.isCancelled(), "PvP damage must be cancelled inside FFA safe spot");

        // Static border blocks leaving the arena horizontally.
        Location inside = safeArena.getCuboid().getCenter();
        Location outside = inside.clone().add(safeArena.getCuboid().getSizeX() + 5, 0, 0);
        assertTrue(safeArena.getFfa().getBorder().blocksMove(inside, outside));

        a.performCommand("ffa leave");
        tick(2);
        assertFalse(b.canSee(a), "remaining FFA player should hide player who left FFA");

        quit(a);
        quit(b);
        quit(outsider);
    }
}

package dev.nandi0813.practice.manager.fight.util;

import static dev.nandi0813.practice.util.PermanentConfig.FIGHT_ENTITY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent;
import com.destroystokyo.paper.event.entity.ExperienceOrbMergeEvent;
import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.ExplosionResult;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ThrownExpBottle;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.Event;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityTargetEvent.TargetReason;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.ExpBottleEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class MatchItemIsolationTest extends PluginTestBase {

    static NormalLadder ladder;
    static Arena arena;
    static NormalLadder buildLadder;
    static Arena buildArena;

    private static int round;
    private PlayerMock a, b, c, d;
    private Match first, second;

    @BeforeAll
    static void setUpLaddersAndArenas() {
        ladder = Fixtures.ladder("IsoBasic", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("IsoArena", ladder);
        buildLadder = Fixtures.ladder("IsoBuild", LadderType.BUILD, WeightClassType.UNRANKED);
        buildArena = Fixtures.buildArena("IsoBuildArena", buildLadder);
    }

    @BeforeEach
    void startTwoMatchesOnTheSameArena() {
        round++;
        a = join("IsoA" + round);
        b = join("IsoB" + round);
        c = join("IsoC" + round);
        d = join("IsoD" + round);
        first = new Duel(ladder, arena, List.of(a, b), false, 2);
        first.startMatch();
        second = new Duel(ladder, arena, List.of(c, d), false, 2);
        second.startMatch();
        tickUntil(
                () -> first.getStatus() == MatchStatus.LIVE && second.getStatus() == MatchStatus.LIVE,
                300,
                "both matches live");
    }

    @AfterEach
    void endBothMatches() {
        for (PlayerMock player : List.of(a, b, c, d)) quit(player);
        tickUntil(
                () -> !MatchManager.getInstance().getLiveMatches().contains(first)
                        && !MatchManager.getInstance().getLiveMatches().contains(second),
                600,
                "both matches ended");
        tickUntil(() -> arena.isAvailable(), 600, "arena available after rollback");
    }

    private static <T extends Entity> T spawnTagged(Class<T> type, Match match) {
        Location location = arena.getPosition1();
        T entity = location.getWorld().spawn(location, type);
        BlockUtil.setMetadata(entity, FIGHT_ENTITY, match);
        return entity;
    }

    private static <T extends Projectile> T launch(Class<T> type, PlayerMock shooter) {
        Location location = arena.getPosition1();
        T projectile = location.getWorld().spawn(location, type);
        projectile.setShooter(shooter);
        fire(new ProjectileLaunchEvent(projectile));
        return projectile;
    }

    private static List<ExperienceOrb> orbsTagged(Match match) {
        return arena.getPosition1().getWorld().getEntitiesByClass(ExperienceOrb.class).stream()
                .filter(orb -> match == BlockUtil.getMetadata(orb, FIGHT_ENTITY, Match.class))
                .toList();
    }

    private static void fire(Event event) {
        server.getPluginManager().callEvent(event);
    }

    @Test
    void expBottleSpawnsOneTaggedOrbForOwnMatch() {
        ThrownExpBottle bottle = spawnTagged(ThrownExpBottle.class, first);
        ExpBottleEvent event = new ExpBottleEvent(bottle, 10);
        fire(event);
        assertEquals(0, event.getExperience(), "bottle no longer grants xp directly");
        List<ExperienceOrb> orbs = orbsTagged(first);
        assertEquals(1, orbs.size(), "one orb tagged with the throwing match");
        assertEquals(10, orbs.get(0).getExperience(), "orb carries the bottle xp");
    }

    @Test
    void foreignPlayerCannotPickUpOrb() {
        ExperienceOrb orb = spawnTagged(ExperienceOrb.class, first);
        PlayerPickupExperienceEvent foreign = new PlayerPickupExperienceEvent(c, orb);
        fire(foreign);
        assertTrue(foreign.isCancelled(), "foreign match cannot collect the orb");
        PlayerPickupExperienceEvent own = new PlayerPickupExperienceEvent(a, orb);
        fire(own);
        assertFalse(own.isCancelled(), "throwing match can collect the orb");
    }

    @Test
    void orbDoesNotTargetForeignPlayer() {
        ExperienceOrb orb = spawnTagged(ExperienceOrb.class, first);
        EntityTargetLivingEntityEvent foreign = new EntityTargetLivingEntityEvent(orb, c, TargetReason.CLOSEST_PLAYER);
        fire(foreign);
        assertTrue(foreign.isCancelled(), "orb ignores foreign player");
        EntityTargetLivingEntityEvent own = new EntityTargetLivingEntityEvent(orb, a, TargetReason.CLOSEST_PLAYER);
        fire(own);
        assertFalse(own.isCancelled(), "orb may target own player");
    }

    @Test
    void orbsFromDifferentMatchesDoNotMerge() {
        ExperienceOrb orbFirst = spawnTagged(ExperienceOrb.class, first);
        ExperienceOrb orbSecond = spawnTagged(ExperienceOrb.class, second);
        ExperienceOrbMergeEvent foreign = new ExperienceOrbMergeEvent(orbFirst, orbSecond);
        fire(foreign);
        assertTrue(foreign.isCancelled(), "orbs of different matches do not merge");
        ExperienceOrb another = spawnTagged(ExperienceOrb.class, first);
        ExperienceOrbMergeEvent own = new ExperienceOrbMergeEvent(orbFirst, another);
        fire(own);
        assertFalse(own.isCancelled(), "orbs of the same match merge");
    }

    @Test
    void launchTagsWindAndBottleWithShooterMatch() {
        WindCharge wind = launch(WindCharge.class, a);
        assertEquals(first, BlockUtil.getMetadata(wind, FIGHT_ENTITY, Match.class), "wind tagged with shooter match");
        ThrownExpBottle bottle = launch(ThrownExpBottle.class, a);
        assertEquals(
                first, BlockUtil.getMetadata(bottle, FIGHT_ENTITY, Match.class), "bottle tagged with shooter match");
    }

    @Test
    void windKnockbackOnlyHitsOwnMatch() {
        WindCharge wind = launch(WindCharge.class, a);
        EntityKnockbackByEntityEvent shooterForeign =
                new EntityKnockbackByEntityEvent(c, a, EntityKnockbackEvent.Cause.EXPLOSION, 1.0F, new Vector(0, 1, 0));
        fire(shooterForeign);
        assertTrue(shooterForeign.isCancelled(), "foreign player is not pushed by shooter's explosion");
        EntityKnockbackByEntityEvent shooterOwn =
                new EntityKnockbackByEntityEvent(b, a, EntityKnockbackEvent.Cause.EXPLOSION, 1.0F, new Vector(0, 1, 0));
        fire(shooterOwn);
        assertFalse(shooterOwn.isCancelled(), "own match player is pushed by shooter's explosion");
        EntityKnockbackByEntityEvent windForeign = new EntityKnockbackByEntityEvent(
                c, wind, EntityKnockbackEvent.Cause.EXPLOSION, 1.0F, new Vector(0, 1, 0));
        fire(windForeign);
        assertTrue(windForeign.isCancelled(), "foreign player is not pushed by the wind charge");
        EntityKnockbackByEntityEvent windOwn = new EntityKnockbackByEntityEvent(
                a, wind, EntityKnockbackEvent.Cause.EXPLOSION, 1.0F, new Vector(0, 1, 0));
        fire(windOwn);
        assertFalse(windOwn.isCancelled(), "own player is pushed by the wind charge");
        EntityKnockbackByEntityEvent attack = new EntityKnockbackByEntityEvent(
                c, a, EntityKnockbackEvent.Cause.ENTITY_ATTACK, 1.0F, new Vector(0, 1, 0));
        fire(attack);
        assertFalse(attack.isCancelled(), "non-explosion knockback is left alone");
    }

    @Test
    void windNeverTriggersArenaBlocks() {
        WindCharge wind = spawnTagged(WindCharge.class, first);
        Location location = arena.getPosition1();
        List<Block> blocks = new ArrayList<>(List.of(location.getBlock()));
        EntityExplodeEvent event = new EntityExplodeEvent(wind, location, blocks, 0f, ExplosionResult.TRIGGER_BLOCK);
        fire(event);
        assertTrue(event.blockList().isEmpty(), "wind burst triggers no arena blocks");
    }

    @Test
    void buildMatchWindIsUntouched() {
        PlayerMock e = join("IsoE" + round), f = join("IsoF" + round);
        try {
            Match buildMatch = new Duel(buildLadder, buildArena, List.<Player>of(e, f), false, 2);
            WindCharge wind = spawnTagged(WindCharge.class, buildMatch);
            EntityKnockbackByEntityEvent event = new EntityKnockbackByEntityEvent(
                    c, wind, EntityKnockbackEvent.Cause.EXPLOSION, 1.0F, new Vector(0, 1, 0));
            fire(event);
            assertFalse(event.isCancelled(), "build match wind is left to vanilla behaviour");
        } finally {
            quit(e);
            quit(f);
        }
    }
}

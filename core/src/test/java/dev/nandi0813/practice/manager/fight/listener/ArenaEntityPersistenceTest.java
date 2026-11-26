package dev.nandi0813.practice.manager.fight.listener;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ArenaEntityPersistenceTest extends PluginTestBase {

    static NormalLadder build;
    static Arena arena;

    @BeforeAll
    static void setUpLadderAndArena() {
        build = Fixtures.ladder("EntBuild", LadderType.BUILD, WeightClassType.UNRANKED);
        arena = Fixtures.buildArena("EntArena", build);
    }

    private static Match startMatch(NormalLadder ladder, PlayerMock a, PlayerMock b) {
        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        return m;
    }

    @Test
    void entitySpawnedInsideALiveFightIsNonPersistent() {
        PlayerMock a = join("EntA1");
        PlayerMock b = join("EntB1");
        Match m = startMatch(build, a, b);

        // MockBukkit does not fire EntityAddToWorldEvent on spawn, so the listener is called directly.
        ArenaEntityPersistenceListener listener = new ArenaEntityPersistenceListener();

        Location inside = arena.getPosition1().clone().add(2, 1, 3);
        ArmorStand insideStand = inside.getWorld().spawn(inside, ArmorStand.class);
        listener.onAdd(new EntityAddToWorldEvent(insideStand, inside.getWorld()));
        assertFalse(insideStand.isPersistent(), "entity inside a live fight is non-persistent");

        Location outside = arena.getPosition1().clone().add(0, 40, 0);
        ArmorStand outsideStand = outside.getWorld().spawn(outside, ArmorStand.class);
        listener.onAdd(new EntityAddToWorldEvent(outsideStand, outside.getWorld()));
        assertTrue(outsideStand.isPersistent(), "entity outside every cuboid stays persistent");

        loserEnds(m, b, a);
        quit(a);
        quit(b);
    }

    private static void loserEnds(Match m, PlayerMock loser, PlayerMock winner) {
        loser.damage(1000, winner);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 600, "match end");
        tickUntil(() -> m.getArena().isAvailable(), 600, "arena available after rollback");
    }
}

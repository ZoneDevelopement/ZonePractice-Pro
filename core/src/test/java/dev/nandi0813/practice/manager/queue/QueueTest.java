package dev.nandi0813.practice.manager.queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class QueueTest extends PluginTestBase {

    static NormalLadder sword, axe, noArena, disabled;

    @BeforeAll
    static void setUpLadders() {
        sword = Fixtures.ladder("QSword", LadderType.BASIC, WeightClassType.UNRANKED);
        axe = Fixtures.ladder("QAxe", LadderType.BASIC, WeightClassType.UNRANKED);
        noArena = Fixtures.ladder("QNoArena", LadderType.BASIC, WeightClassType.UNRANKED);
        disabled = Fixtures.ladder("QDisabled", LadderType.BASIC, WeightClassType.UNRANKED);
        disabled.setEnabled(false);
        Fixtures.arena("QSwordArena", sword);
        Fixtures.arena("QAxeArena", axe);
    }

    @Test
    void twoPlayersOnTheSameLadderStartAMatch() {
        PlayerMock a = join("QueueA1");
        PlayerMock b = join("QueueB1");
        QueueManager.getInstance().createUnrankedQueue(a, sword);
        QueueManager.getInstance().createUnrankedQueue(b, sword);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        assertSame(
                MatchManager.getInstance().getPlayerMatches().get(a),
                MatchManager.getInstance().getPlayerMatches().get(b));
        assertNull(QueueManager.getInstance().getQueue(a));
        assertNull(QueueManager.getInstance().getQueue(b));
        assertEquals(
                ProfileStatus.MATCH, ProfileManager.getInstance().getProfile(a).getStatus());
        assertEquals(
                ProfileStatus.MATCH, ProfileManager.getInstance().getProfile(b).getStatus());
        quit(a);
        quit(b);
        tickUntil(
                () -> !MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        || !MatchManager.getInstance().getPlayerMatches().containsKey(b),
                400,
                "match cleanup");
    }

    @Test
    void differentLaddersDoNotMatch() {
        PlayerMock a = join("QueueA2");
        PlayerMock b = join("QueueB2");
        QueueManager.getInstance().createUnrankedQueue(a, sword);
        QueueManager.getInstance().createUnrankedQueue(b, axe);
        tick(100);
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(a));
        assertNotNull(QueueManager.getInstance().getQueue(a));
        assertNotNull(QueueManager.getInstance().getQueue(b));
        QueueManager.getInstance().leaveAllQueues(a);
        QueueManager.getInstance().leaveAllQueues(b);
        assertNull(QueueManager.getInstance().getQueue(a));
        assertNull(QueueManager.getInstance().getQueue(b));
        quit(a);
        quit(b);
    }

    @Test
    void quitWhileQueuedRemovesTheQueue() {
        PlayerMock a = join("QueueA3");
        QueueManager.getInstance().createUnrankedQueue(a, sword);
        assertNotNull(QueueManager.getInstance().getQueue(a));
        quit(a);
        assertTrue(QueueManager.getInstance().getQueues().stream()
                .noneMatch(q -> q.getPlayer().equals(a)));
    }

    @Test
    void disabledLadderIsRejected() {
        PlayerMock a = join("QueueA4");
        QueueManager.getInstance().createUnrankedQueue(a, disabled);
        assertNull(QueueManager.getInstance().getQueue(a));
        quit(a);
    }

    @Test
    void noArenaEndsBothQueues() {
        PlayerMock a = join("QueueA5");
        PlayerMock b = join("QueueB5");
        QueueManager.getInstance().createUnrankedQueue(a, noArena);
        QueueManager.getInstance().createUnrankedQueue(b, noArena);
        tickUntil(
                () -> QueueManager.getInstance().getQueue(a) == null
                        && QueueManager.getInstance().getQueue(b) == null,
                200,
                "queues ended");
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(a));
        assertEquals(
                ProfileStatus.LOBBY, ProfileManager.getInstance().getProfile(a).getStatus());
        quit(a);
        quit(b);
    }
}

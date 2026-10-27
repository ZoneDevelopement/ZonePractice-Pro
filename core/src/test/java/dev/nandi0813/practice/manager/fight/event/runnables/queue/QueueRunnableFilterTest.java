package dev.nandi0813.practice.manager.fight.event.runnables.queue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.util.NumberUtil;
import org.junit.jupiter.api.Test;

final class QueueRunnableFilterTest {

    @Test
    void rankedMatchReceivesWhenRankedFlagIsTrue() {
        assertTrue(NumberUtil.receivesInMatch(true, true, false));
    }

    @Test
    void rankedMatchDoesNotReceiveWhenRankedFlagIsFalse() {
        assertFalse(NumberUtil.receivesInMatch(true, false, true));
    }

    @Test
    void unrankedMatchReceivesWhenUnrankedFlagIsTrue() {
        assertTrue(NumberUtil.receivesInMatch(false, false, true));
    }

    @Test
    void unrankedMatchDoesNotReceiveWhenUnrankedFlagIsFalse() {
        assertFalse(NumberUtil.receivesInMatch(false, true, false));
    }
}

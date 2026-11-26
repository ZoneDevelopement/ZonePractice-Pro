package dev.nandi0813.practice.manager.profile.group;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class GroupLimitTest {

    @Test
    void hasLeftIsFalseOnlyWhenNothingLeft() {
        assertFalse(Group.hasLeft(0));
        assertTrue(Group.hasLeft(3));
        assertTrue(Group.hasLeft(-1));
    }

    @Test
    void consumeDecrementsButKeepsUnlimited() {
        assertEquals(2, Group.consume(3));
        assertEquals(0, Group.consume(0));
        assertEquals(-1, Group.consume(-1));
    }

    @Test
    void addExtendsButKeepsUnlimited() {
        assertEquals(5, Group.add(2, 3));
        assertEquals(-1, Group.add(-1, 3));
    }
}

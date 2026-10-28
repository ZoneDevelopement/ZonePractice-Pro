package dev.nandi0813.practice.manager.follow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class FollowManagerTest {

    private static final UUID FOLLOWER = UUID.randomUUID();
    private static final UUID FOLLOWER2 = UUID.randomUUID();
    private static final UUID TARGET = UUID.randomUUID();
    private static final UUID TARGET2 = UUID.randomUUID();

    private final FollowManager manager = FollowManager.getInstance();

    @AfterEach
    void reset() {
        manager.unfollow(FOLLOWER);
        manager.unfollow(FOLLOWER2);
    }

    @Test
    void followStoresTarget() {
        manager.follow(FOLLOWER, TARGET);

        assertTrue(manager.isFollowing(FOLLOWER));
        assertEquals(TARGET, manager.getTarget(FOLLOWER));
    }

    @Test
    void followingNewTargetReplacesOldOne() {
        manager.follow(FOLLOWER, TARGET);
        manager.follow(FOLLOWER, TARGET2);

        assertEquals(TARGET2, manager.getTarget(FOLLOWER));
        assertEquals(List.of(), manager.getFollowers(TARGET));
        assertEquals(List.of(FOLLOWER), manager.getFollowers(TARGET2));
    }

    @Test
    void getFollowersReturnsAllFollowersOfTarget() {
        manager.follow(FOLLOWER, TARGET);
        manager.follow(FOLLOWER2, TARGET);

        List<UUID> followers = manager.getFollowers(TARGET);
        assertEquals(2, followers.size());
        assertTrue(followers.contains(FOLLOWER));
        assertTrue(followers.contains(FOLLOWER2));
    }

    @Test
    void unfollowReturnsOldTargetAndClearsIt() {
        manager.follow(FOLLOWER, TARGET);

        assertEquals(TARGET, manager.unfollow(FOLLOWER));
        assertFalse(manager.isFollowing(FOLLOWER));
        assertNull(manager.getTarget(FOLLOWER));
        assertEquals(List.of(), manager.getFollowers(TARGET));
    }

    @Test
    void unfollowReturnsNullWhenNotFollowing() {
        assertNull(manager.unfollow(FOLLOWER));
        assertFalse(manager.isFollowing(FOLLOWER));
    }
}

package dev.nandi0813.practice.manager.follow;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FollowManager {

    private static FollowManager instance;

    public static FollowManager getInstance() {
        if (instance == null) instance = new FollowManager();
        return instance;
    }

    // Follower -> followed player.
    private final Map<UUID, UUID> targets = new ConcurrentHashMap<>();

    private FollowManager() {}

    public void follow(UUID follower, UUID target) {
        targets.put(follower, target);
    }

    /** Returns the removed target, or null if the follower wasn't following anyone. */
    public UUID unfollow(UUID follower) {
        return targets.remove(follower);
    }

    public UUID getTarget(UUID follower) {
        return targets.get(follower);
    }

    public boolean isFollowing(UUID follower) {
        return targets.containsKey(follower);
    }

    public List<UUID> getFollowers(UUID target) {
        List<UUID> followers = new ArrayList<>();
        targets.forEach((follower, followed) -> {
            if (followed.equals(target)) followers.add(follower);
        });
        return followers;
    }
}

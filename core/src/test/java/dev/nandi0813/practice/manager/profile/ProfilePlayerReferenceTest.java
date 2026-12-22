package dev.nandi0813.practice.manager.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.leaderboard.Leaderboard;
import dev.nandi0813.practice.manager.leaderboard.LeaderboardManager;
import dev.nandi0813.practice.manager.leaderboard.types.LbMainType;
import dev.nandi0813.practice.manager.leaderboard.types.LbSecondaryType;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.Map;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ProfilePlayerReferenceTest extends PluginTestBase {

    @Test
    void quittingReleasesTheLivePlayer() {
        PlayerMock p = join("RefQuit");
        Profile profile = ProfileManager.getInstance().getProfile(p);
        Leaderboard leaderboard = new Leaderboard(LbMainType.GLOBAL, LbSecondaryType.KILLS, null, Map.of(p, 7));
        LeaderboardManager.getInstance().getLeaderboards().add(leaderboard);

        quit(p);
        tick(50);

        assertFalse(profile.getPlayer() instanceof Player, "profile holds the offline player");
        assertTrue(leaderboard.getList().keySet().stream().noneMatch(Player.class::isInstance));
        assertEquals(7, leaderboard.getList().get(profile.getPlayer()));
        assertEquals(1, leaderboard.positionOf(p.getUniqueId()));
    }
}

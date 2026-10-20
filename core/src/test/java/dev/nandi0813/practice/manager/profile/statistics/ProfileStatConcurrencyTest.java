package dev.nandi0813.practice.manager.profile.statistics;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.Iterator;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ProfileStatConcurrencyTest extends PluginTestBase {

    // LeaderboardManager iterates ladderStats off the main thread while getLadderStat adds entries on it.
    @Test
    void addingLadderStatDuringIterationDoesNotThrow() {
        PlayerMock player = join("ConcPlayer");
        ProfileStat stats = ProfileManager.getInstance().getProfile(player).getStats();

        NormalLadder first = Fixtures.ladder("ConcurrentA", LadderType.SUMO, WeightClassType.UNRANKED);
        NormalLadder second = Fixtures.ladder("ConcurrentB", LadderType.SUMO, WeightClassType.UNRANKED);
        stats.getLadderStat(first);
        stats.getLadderStat(second);
        assertTrue(stats.getLadderStats().size() >= 2, "ladder stats populated before iteration");

        Iterator<NormalLadder> iterator = stats.getLadderStats().keySet().iterator();
        iterator.next();

        NormalLadder third = Fixtures.ladder("ConcurrentC", LadderType.SUMO, WeightClassType.UNRANKED);
        stats.getLadderStat(third);

        assertDoesNotThrow(
                () -> {
                    while (iterator.hasNext()) iterator.next();
                },
                "iteration continues after a ladder stat is added");
        quit(player);
    }

    @Test
    void nullLadderReturnsEmptyStatsWithoutStoringIt() {
        PlayerMock player = join("ConcNullPlayer");
        ProfileStat stats = ProfileManager.getInstance().getProfile(player).getStats();
        int before = stats.getLadderStats().size();

        assertNotNull(stats.getLadderStat(null), "null ladder returns stats");
        assertEquals(before, stats.getLadderStats().size(), "null ladder is not stored");
        quit(player);
    }
}

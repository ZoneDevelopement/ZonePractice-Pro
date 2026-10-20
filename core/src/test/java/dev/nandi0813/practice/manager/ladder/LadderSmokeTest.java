package dev.nandi0813.practice.manager.ladder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class LadderSmokeTest extends PluginTestBase {

    @ParameterizedTest
    @EnumSource(LadderType.class)
    void duelStartsAndEndsOnEveryLadder(LadderType type) {
        NormalLadder ladder = Fixtures.ladder("Smk" + type.ordinal(), type, WeightClassType.UNRANKED);
        Arena arena = Fixtures.ladderArena("SmkA" + type.ordinal(), ladder);
        PlayerMock a = join("SmkPA" + type.ordinal());
        PlayerMock b = join("SmkPB" + type.ordinal());

        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 400, "match live");

        quit(b);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 600, "match end");
        tickUntil(() -> arena.isAvailable(), 600, "arena available");
        assertEquals(
                ProfileStatus.LOBBY, ProfileManager.getInstance().getProfile(a).getStatus());
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(a));
        quit(a);
    }
}

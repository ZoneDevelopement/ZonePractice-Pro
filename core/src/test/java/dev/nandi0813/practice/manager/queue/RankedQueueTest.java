package dev.nandi0813.practice.manager.queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class RankedQueueTest extends PluginTestBase {

    static NormalLadder ladder;

    @BeforeAll
    static void setUpLadderAndArena() {
        ladder = Fixtures.ladder("RSword", LadderType.BASIC, WeightClassType.RANKED);
        Fixtures.arena("RArena", ladder);
    }

    private static Profile profile(PlayerMock player) {
        return ProfileManager.getInstance().getProfile(player);
    }

    @Test
    void belowMinimumDivisionIsRejected() {
        PlayerMock a = join("RankA1");
        QueueManager.getInstance().createRankedQueue(a, ladder);
        assertNull(QueueManager.getInstance().getQueue(a));
        quit(a);
    }

    @Test
    void rankedWinMovesEloAndUsesADailyMatch() {
        PlayerMock a = join("RankA2");
        PlayerMock b = join("RankB2");
        a.addAttachment(plugin, "zpp.bypass.ranked.requirements", true);
        b.addAttachment(plugin, "zpp.bypass.ranked.requirements", true);
        int rankedLeft = profile(a).getRankedLeft();
        QueueManager.getInstance().createRankedQueue(a, ladder);
        QueueManager.getInstance().createRankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                400,
                "ranked match start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "live");
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        int elo = LadderManager.getDEFAULT_ELO();
        assertEquals(elo + 16, profile(a).getStats().getLadderStat(ladder).getElo());
        assertEquals(elo - 16, profile(b).getStats().getLadderStat(ladder).getElo());
        assertEquals(1, profile(a).getStats().getLadderStat(ladder).getRankedWins());
        assertEquals(rankedLeft - 1, profile(a).getRankedLeft());
        quit(a);
        quit(b);
    }
}

package dev.nandi0813.practice.util.placeholderapi;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class HeadPlaceholderTest extends PluginTestBase {

    static NormalLadder ladder;
    static PlayerExpansion expansion;

    @BeforeAll
    static void setUpLadderAndArena() {
        ladder = Fixtures.ladder("HSword", LadderType.BASIC, WeightClassType.UNRANKED);
        Fixtures.arena("HArena", ladder);
        expansion = new PlayerExpansion("zpp");
    }

    private static Match startDuel(PlayerMock a, PlayerMock b) {
        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        return MatchManager.getInstance().getPlayerMatches().get(a);
    }

    @Test
    void headPlaceholdersReturnHeadTags() {
        PlayerMock a = join("HeadA");
        PlayerMock b = join("HeadB");
        PlayerMock lobby = join("HeadC");
        Match m = startDuel(a, b);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");

        assertEquals("<head:HeadC>", expansion.onRequest(lobby, "player_head"));
        assertEquals("", expansion.onRequest(lobby, "opponent_head"));
        assertEquals("<head:HeadB>", expansion.onRequest(a, "opponent_head"));
        assertEquals("<head:HeadA>", expansion.onRequest(b, "opponent_head"));

        quit(a);
        quit(b);
        quit(lobby);
    }
}

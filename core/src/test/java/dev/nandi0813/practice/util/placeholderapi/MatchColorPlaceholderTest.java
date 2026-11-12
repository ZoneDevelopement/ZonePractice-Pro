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

final class MatchColorPlaceholderTest extends PluginTestBase {

    static NormalLadder ladder;
    static PlayerExpansion expansion;

    @BeforeAll
    static void setUpLadderAndArena() {
        ladder = Fixtures.ladder("MSword", LadderType.BASIC, WeightClassType.UNRANKED);
        Fixtures.arena("MArena", ladder);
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
    void duelOpponentsSeeEnemyColorAndSelfSeesAllyColor() {
        PlayerMock a = join("MColA");
        PlayerMock b = join("MColB");
        PlayerMock lobby = join("MColC");
        Match m = startDuel(a, b);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");

        assertEquals("<red>", expansion.onPlaceholderRequest(a, b, "match_color"));
        assertEquals("<red>", expansion.onPlaceholderRequest(b, a, "match_color"));
        assertEquals("<green>", expansion.onPlaceholderRequest(a, a, "match_color"));
        assertEquals("", expansion.onPlaceholderRequest(lobby, a, "match_color"));
        assertEquals("", expansion.onPlaceholderRequest(a, lobby, "match_color"));

        quit(a);
        quit(b);
        quit(lobby);
    }
}

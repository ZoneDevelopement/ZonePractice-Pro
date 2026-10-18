package dev.nandi0813.practice.manager.duel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class DuelRequestTest extends PluginTestBase {

    static NormalLadder ladder;
    static Arena arena;

    @BeforeAll
    static void setUpLadderAndArena() {
        ladder = Fixtures.ladder("DRSword", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("DRArena", ladder);
    }

    @Test
    void acceptedRequestStartsADuel() {
        PlayerMock a = join("DReqA1");
        PlayerMock b = join("DReqB1");
        DuelManager.getInstance().sendRequest(new DuelRequest(a, b, ladder, arena, 1));
        b.performCommand("accept DReqA1");
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "duel start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        quit(a);
        quit(b);
    }

    @Test
    void acceptWithoutRequestDoesNothing() {
        PlayerMock a = join("DReqA2");
        PlayerMock b = join("DReqB2");
        b.performCommand("accept DReqA2");
        tick(20);
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(b));
        quit(a);
        quit(b);
    }

    @Test
    void requestExpires() {
        PlayerMock a = join("DReqA3");
        PlayerMock b = join("DReqB3");
        DuelManager.getInstance().sendRequest(new DuelRequest(a, b, ladder, arena, 1));
        assertTrue(DuelManager.getInstance().isRequested(a, b));
        tick(20 * ConfigManager.getInt("MATCH-SETTINGS.DUEL.INVITATION-EXPIRY") + 5);
        assertFalse(DuelManager.getInstance().isRequested(a, b));
        b.performCommand("accept DReqA3");
        tick(20);
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(b));
        quit(a);
        quit(b);
    }

    @Test
    void duelCommandSenderQuitClearsPendingTarget() {
        PlayerMock a = join("DReqA4");
        PlayerMock b = join("DReqB4");
        a.addAttachment(plugin, "zpp.duel", true);
        a.performCommand("duel DReqB4");
        assertEquals(b, DuelManager.getInstance().getPendingRequestTarget().get(a));
        quit(a);
        assertFalse(DuelManager.getInstance().getPendingRequestTarget().containsKey(a));
        quit(b);
    }

    @Test
    void targetQuitClearsPendingTarget() {
        PlayerMock a = join("DReqA5");
        PlayerMock b = join("DReqB5");
        a.addAttachment(plugin, "zpp.duel", true);
        a.performCommand("duel DReqB5");
        quit(b);
        assertFalse(DuelManager.getInstance().getPendingRequestTarget().containsValue(b));
        quit(a);
    }
}

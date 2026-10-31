package dev.nandi0813.practice.manager.ladder.type;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.interfaces.Team;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class GhastPvpMatchTest extends PluginTestBase {

    @Test
    void ghastsSpawnKeepTeamsAliveAndAreRemovedAfterTheMatch() {
        var ladder = Fixtures.ladder("GhastMatch", LadderType.GHAST_PVP, WeightClassType.UNRANKED);
        Arena arena = Fixtures.ladderArena("GhastArena", ladder);
        PlayerMock a = join("GhA");
        PlayerMock b = join("GhB");

        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");

        List<HappyGhast> ghasts = arena.getPosition1().getWorld().getEntitiesByClass(HappyGhast.class).stream()
                .filter(g -> g.isValid())
                .toList();
        assertEquals(2, ghasts.size(), "one ghast per team");
        for (HappyGhast ghast : ghasts)
            assertEquals(100.0, ghast.getAttribute(Attribute.MAX_HEALTH).getValue(), 1e-9);
        assertTrue(m.getCurrentRound().getBedStatus().get(TeamEnum.TEAM1));
        assertTrue(m.getCurrentRound().getBedStatus().get(TeamEnum.TEAM2));

        Team team = (Team) m;
        Player team1 = team.getTeam(a) == TeamEnum.TEAM1 ? a : b;
        Player team2 = team1 == a ? b : a;

        // The TEAM2 ghast spawns just behind the TEAM2 spawn, so it is the one nearest to position 2.
        HappyGhast enemyGhast = ghasts.stream()
                .min((x, y) -> Double.compare(
                        x.getLocation().distanceSquared(arena.getPosition2()),
                        y.getLocation().distanceSquared(arena.getPosition2())))
                .orElseThrow();
        enemyGhast.damage(1000, team1);
        tickUntil(() -> !m.getCurrentRound().getBedStatus().get(TeamEnum.TEAM2), 100, "enemy ghast killed");
        assertTrue(m.getCurrentRound().getBedStatus().get(TeamEnum.TEAM1));

        team2.damage(1000, team1);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        assertFalse(ghasts.stream().anyMatch(HappyGhast::isValid), "ghasts removed after the match");
        quit(a);
        quit(b);
    }
}

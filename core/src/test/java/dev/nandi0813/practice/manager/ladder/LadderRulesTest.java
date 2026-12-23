package dev.nandi0813.practice.manager.ladder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.util.BedLocation;
import dev.nandi0813.practice.manager.arena.util.PortalLocation;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.interfaces.PlayerWinner;
import dev.nandi0813.practice.manager.fight.match.interfaces.Team;
import dev.nandi0813.practice.manager.fight.util.BedUtil;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.ladder.type.Boxing;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Blocks;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class LadderRulesTest extends PluginTestBase {

    private static Match startDuel(NormalLadder ladder, PlayerMock a, PlayerMock b) {
        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 400, "match live");
        return m;
    }

    private static void awaitMatchEnd(Match m) {
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 600, "match end");
    }

    private static int unrankedWins(NormalLadder ladder, PlayerMock player) {
        return ProfileManager.getInstance()
                .getProfile(player)
                .getStats()
                .getLadderStat(ladder)
                .getUnRankedWins();
    }

    @Test
    void sumoWaterKillsAndEndsTheDuel() {
        NormalLadder ladder = Fixtures.ladder("RSumoWater", LadderType.SUMO, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("RSumoWaterA", ladder);
        PlayerMock a = join("RuleA1");
        PlayerMock b = join("RuleB1");
        Match m = startDuel(ladder, a, b);
        assertTrue(arena.getCuboid().contains(b.getLocation()), "b teleported into arena");

        b.getLocation().getBlock().setType(Material.WATER);
        b.simulatePlayerMove(b.getLocation());
        awaitMatchEnd(m);

        assertEquals(1, unrankedWins(ladder, a), "a wins by water kill");
        quit(a);
        quit(b);
    }

    @Test
    void sumoHitsDealNoDamage() {
        NormalLadder ladder = Fixtures.ladder("RSumoHits", LadderType.SUMO, WeightClassType.UNRANKED);
        Fixtures.arena("RSumoHitsA", ladder);
        PlayerMock a = join("RuleA2");
        PlayerMock b = join("RuleB2");
        Match m = startDuel(ladder, a, b);

        b.simulateDamage(5, a);
        assertEquals(b.getMaxHealth(), b.getHealth(), "sumo hit deals no damage");
        assertTrue(MatchManager.getInstance().getLiveMatches().contains(m), "match still live");

        quit(b);
        awaitMatchEnd(m);
        quit(a);
    }

    @Test
    void boxingEndsAtTheWinHit() {
        Boxing ladder = (Boxing) Fixtures.ladder("RBoxing", LadderType.BOXING, WeightClassType.UNRANKED);
        ladder.setBoxingWinHit(40);
        Arena arena = Fixtures.arena("RBoxingA", ladder);
        PlayerMock a = join("RuleA3");
        PlayerMock b = join("RuleB3");
        Match m = startDuel(ladder, a, b);
        Round round = m.getCurrentRound();
        assertTrue(arena.getCuboid().contains(b.getLocation()), "b teleported into arena");

        for (int i = 0; i < 39; i++) b.simulateDamage(1, a);
        assertEquals(RoundStatus.LIVE, round.getRoundStatus(), "round live after 39 hits");

        b.simulateDamage(1, a);
        tickUntil(() -> round.getRoundStatus() != RoundStatus.LIVE, 100, "round ends on the win hit");
        awaitMatchEnd(m);
        assertEquals(1, unrankedWins(ladder, a), "a wins on the 40th hit");
        quit(a);
        quit(b);
    }

    @Disabled("MockBukkit: BedUtil.getBedLocation casts block.getState().getBlockData() to Bed, but MockBukkit returns"
            + " BlockDataMock, so the bed break cannot run.")
    @Test
    void bedWarsRespawnsWhileTheBedStands() {
        NormalLadder ladder = Fixtures.ladder("RBedWars", LadderType.BEDWARS, WeightClassType.UNRANKED);
        Arena arena = Fixtures.ladderArena("RBedWarsA", ladder);
        PlayerMock a = join("RuleA4");
        PlayerMock b = join("RuleB4");
        Match m = startDuel(ladder, a, b);
        Round round = m.getCurrentRound();

        BedLocation bedLoc1 = arena.getBedLoc1();
        BedLocation bedLoc2 = arena.getBedLoc2();
        BedUtil.placeBed(bedLoc1.getLocation(), bedLoc1.getFacing());
        BedUtil.placeBed(bedLoc2.getLocation(), bedLoc2.getFacing());

        TeamEnum bTeam = ((Team) m).getTeam(b);
        BedLocation bTeamBed = bTeam == TeamEnum.TEAM1 ? bedLoc1 : bedLoc2;

        b.damage(1000, a);
        tickUntil(() -> round.getTempKill(b) != null, 40, "b temp dead");
        assertTrue(MatchManager.getInstance().getLiveMatches().contains(m), "match still live while bed stands");
        assertEquals(RoundStatus.LIVE, round.getRoundStatus(), "round still live");
        assertTrue(round.getBedStatus().get(bTeam), "b's bed still standing");

        Blocks.breakBlock(a, bTeamBed.getBlock());
        assertFalse(round.getBedStatus().get(bTeam), "b's bed destroyed by a");

        tickUntil(() -> round.getTempKill(b) == null, 1200, "b respawned");
        b.damage(1000, a);
        awaitMatchEnd(m);
        assertEquals(1, unrankedWins(ladder, a), "a wins after b's bed is gone");
        quit(a);
        quit(b);
    }

    @Test
    void bridgesOpponentPortalScoresARound() {
        NormalLadder ladder = Fixtures.ladder("RBridgesWin", LadderType.BRIDGES, WeightClassType.UNRANKED);
        Arena arena = Fixtures.ladderArena("RBridgesWinA", ladder);
        PlayerMock a = join("RuleA5");
        PlayerMock b = join("RuleB5");
        Match m = startDuel(ladder, a, b);
        Round round = m.getCurrentRound();
        assertTrue(arena.getCuboid().contains(a.getLocation()), "a teleported into arena");

        PortalLocation opponentPortal =
                ((Team) m).getTeam(a) == TeamEnum.TEAM1 ? arena.getPortalLoc2() : arena.getPortalLoc1();
        a.teleport(opponentPortal.getCenter());
        a.simulatePlayerMove(a.getLocation());

        tickUntil(() -> round.getRoundStatus() != RoundStatus.LIVE, 100, "round ends in the opponent portal");
        assertEquals(a, ((PlayerWinner) round).getRoundWinner(), "opponent portal scores the round for a");
        quit(b);
        awaitMatchEnd(m);
        quit(a);
    }

    @Test
    void bridgesOwnPortalKillsTheMover() {
        NormalLadder ladder = Fixtures.ladder("RBridgesOwn", LadderType.BRIDGES, WeightClassType.UNRANKED);
        Arena arena = Fixtures.ladderArena("RBridgesOwnA", ladder);
        PlayerMock a = join("RuleA6");
        PlayerMock b = join("RuleB6");
        Match m = startDuel(ladder, a, b);
        Round round = m.getCurrentRound();
        assertTrue(arena.getCuboid().contains(a.getLocation()), "a teleported into arena");

        PortalLocation ownPortal =
                ((Team) m).getTeam(a) == TeamEnum.TEAM1 ? arena.getPortalLoc1() : arena.getPortalLoc2();
        a.teleport(ownPortal.getCenter());
        a.simulatePlayerMove(a.getLocation());

        tickUntil(() -> round.getTempKill(a) != null, 40, "a temp dead after own portal");
        assertEquals(RoundStatus.LIVE, round.getRoundStatus(), "round still live after own portal");
        assertTrue(MatchManager.getInstance().getLiveMatches().contains(m), "match still live");
        quit(b);
        awaitMatchEnd(m);
        quit(a);
    }

    @Test
    void bridgesRespawnKeepsKitEffects() {
        NormalLadder ladder = Fixtures.ladder("RBridgesFx", LadderType.BRIDGES, WeightClassType.UNRANKED);
        ladder.getKitData()
                .setEffects(new ArrayList<>(
                        List.of(new PotionEffect(PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 0))));
        Fixtures.ladderArena("RBridgesFxA", ladder);
        PlayerMock a = join("RuleA9");
        PlayerMock b = join("RuleB9");
        Match m = startDuel(ladder, a, b);
        Round round = m.getCurrentRound();
        tickUntil(
                () -> round.getRoundStatus() == RoundStatus.LIVE && a.hasPotionEffect(PotionEffectType.SPEED),
                100,
                "round live with kit effect");

        a.damage(1000, b);
        tickUntil(() -> round.getTempKill(a) != null, 40, "a temp dead");
        tickUntil(() -> round.getTempKill(a) == null, 1200, "a respawned");
        tick(5);
        assertTrue(a.hasPotionEffect(PotionEffectType.SPEED), "kit effect back after respawn");
        quit(b);
        awaitMatchEnd(m);
        quit(a);
    }

    @Test
    void spleefWaterEliminates() {
        NormalLadder ladder = Fixtures.ladder("RSpleef", LadderType.SPLEEF, WeightClassType.UNRANKED);
        Fixtures.ladderArena("RSpleefA", ladder);
        PlayerMock a = join("RuleA7");
        PlayerMock b = join("RuleB7");
        Match m = startDuel(ladder, a, b);

        b.getLocation().getBlock().setType(Material.WATER);
        b.simulatePlayerMove(b.getLocation());
        awaitMatchEnd(m);

        assertEquals(1, unrankedWins(ladder, a), "a wins when b falls into water");
        quit(a);
        quit(b);
    }
}

package dev.nandi0813.practice.manager.division;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.ladder.util.LadderUtil;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.statistics.LadderStats;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class DivisionTest extends PluginTestBase {

    static NormalLadder ladder;

    @BeforeAll
    static void setUpLadder() {
        ladder = Fixtures.ladder("DSword", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        Fixtures.arena("DArena", ladder);
    }

    private static Profile profile(PlayerMock player) {
        return ProfileManager.getInstance().getProfile(player);
    }

    private static void setStats(Profile profile, int experience, int wins, int elo) {
        profile.getStats().setExperience(experience);
        LadderStats stats = profile.getStats().getLadderStat(ladder);
        stats.setUnRankedWins(wins);
        stats.setElo(elo);
    }

    private static String division(Profile profile) {
        return DivisionManager.getInstance().getDivision(profile).getConfigName();
    }

    private static Division byName(String configName) {
        return DivisionManager.getInstance().getDivisions().stream()
                .filter(d -> d.getConfigName().equals(configName))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void newPlayerStartsAtRecruit() {
        PlayerMock p = join("DivA1");
        assertEquals("RECRUIT", profile(p).getStats().getDivision().getConfigName());
        quit(p);
    }

    @Test
    void meetingEveryRequirementPromotes() {
        PlayerMock p = join("DivA2");
        Profile profile = profile(p);
        setStats(profile, 1000, 10, 1050);
        assertEquals("SILVER1", division(profile));
        quit(p);
    }

    @Test
    void eachRequirementGatesTheDivision() {
        PlayerMock p = join("DivA3");
        Profile profile = profile(p);
        setStats(profile, 999, 10, 1050);
        assertEquals("RECRUIT", division(profile));
        setStats(profile, 1000, 9, 1050);
        assertEquals("RECRUIT", division(profile));
        setStats(profile, 1000, 10, 1049);
        assertEquals("RECRUIT", division(profile));
        quit(p);
    }

    @Test
    void maxStatsReachTheTopDivision() {
        PlayerMock p = join("DivA4");
        Profile profile = profile(p);
        setStats(profile, 1_000_000_000, 1_000_000_000, 1_000_000_000);
        List<Division> all = DivisionManager.getInstance().getDivisions();
        assertEquals(all.get(all.size() - 1).getConfigName(), division(profile));
        quit(p);
    }

    @Test
    void progressIsRelativeToThePreviousDivision() {
        PlayerMock p = join("DivA5");
        Profile profile = profile(p);
        setStats(profile, 1500, 15, 1075);
        Division silver2 = byName("SILVER2");
        assertEquals(50.0, DivisionUtil.getExperienceProgress(profile, silver2));
        assertEquals(50.0, DivisionUtil.getWinProgress(profile, silver2));
        assertEquals(50.0, DivisionUtil.getEloProgress(profile, silver2));
        assertEquals(50.0, DivisionUtil.getDivisionProgress(profile, silver2));
        quit(p);
    }

    @Test
    void neighboursAndWeight() {
        List<Division> all = DivisionManager.getInstance().getDivisions();
        DivisionManager dm = DivisionManager.getInstance();
        assertNull(dm.getPreviousDivision(all.get(0)));
        assertEquals(all.get(1), dm.getNextDivision(all.get(0)));
        assertNull(dm.getNextDivision(all.get(all.size() - 1)));
        assertEquals(1, dm.getDivisionWeight(byName("RECRUIT")));
        assertEquals(2, dm.getDivisionWeight(byName("SILVER1")));
    }

    @Test
    void rankedMinimumChecksExperienceAndWinsOnly() {
        PlayerMock p = join("DivA6");
        Profile profile = profile(p);
        setStats(profile, 1999, 20, 0);
        assertFalse(DivisionManager.getInstance().meetsMinimumForRanked(profile));
        setStats(profile, 2000, 19, 0);
        assertFalse(DivisionManager.getInstance().meetsMinimumForRanked(profile));
        setStats(profile, 2000, 20, 0);
        assertTrue(DivisionManager.getInstance().meetsMinimumForRanked(profile));
        quit(p);
    }

    @Test
    void togglingALadderRefreshesStoredDivisions() {
        NormalLadder gap = Fixtures.ladder("DGap", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        PlayerMock p = join("DivGap");
        Profile profile = profile(p);
        profile.getStats().setExperience(1000);
        profile.getStats().getLadderStat(gap).setUnRankedWins(10);
        profile.getStats().getLadderStat(gap).setElo(1100);
        ProfileManager.getInstance().loadProfileInfo(profile);
        assertEquals("SILVER1", profile.getStats().getDivision().getConfigName());

        LadderUtil.disableLadder(gap);
        assertEquals("RECRUIT", profile.getStats().getDivision().getConfigName());

        LadderUtil.enableLadder(gap);
        assertEquals("SILVER1", profile.getStats().getDivision().getConfigName());
        LadderUtil.disableLadder(gap);
        quit(p);
    }

    @Test
    void matchWinPromotesAndAnnouncesTheDivision() {
        PlayerMock a = join("DivA7");
        PlayerMock b = join("DivB7");
        setStats(profile(a), 1000, 9, 1050);
        assertEquals("RECRUIT", profile(a).getStats().getDivision().getConfigName());
        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                400,
                "match start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "live");
        messages(a);
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        tick(5);
        assertEquals("SILVER1", profile(a).getStats().getDivision().getConfigName());
        assertTrue(messages(a).stream().anyMatch(s -> s.contains("You have reached Silver I")), "promotion message");
        quit(a);
        quit(b);
    }
}

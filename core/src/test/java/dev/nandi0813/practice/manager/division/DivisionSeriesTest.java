package dev.nandi0813.practice.manager.division;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class DivisionSeriesTest extends PluginTestBase {

    private static final List<String> SERIES_KEYS = List.of(
            "SERIES.PROMOTION",
            "SERIES.DEFENSE",
            "SERIES.WINS-NEEDED",
            "SERIES.MAX-LOSSES",
            "SERIES.FAIL-ELO-MULTIPLIER",
            "SERIES.SUCCESS-BONUS-PERCENT",
            "SERIES.TARGET-DIVISION-QUEUE");

    static NormalLadder ladder;

    private final Map<String, Object> savedConfig = new HashMap<>();

    @BeforeAll
    static void setUpLadder() {
        ladder = Fixtures.ladder("SeriesSword", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        Fixtures.arena("SeriesArena", ladder);
    }

    @BeforeEach
    void saveSeriesConfig() {
        for (String key : SERIES_KEYS)
            savedConfig.put(key, DivisionManager.getInstance().getConfig().get(key));
    }

    @AfterEach
    void restoreSeriesConfig() {
        for (String key : SERIES_KEYS) DivisionManager.getInstance().getConfig().set(key, savedConfig.get(key));
    }

    private static void enableSeries(boolean promotion, boolean defense) {
        DivisionManager.getInstance().getConfig().set("SERIES.PROMOTION", promotion);
        DivisionManager.getInstance().getConfig().set("SERIES.DEFENSE", defense);
    }

    private static Profile profile(PlayerMock player) {
        return ProfileManager.getInstance().getProfile(player);
    }

    private static void setStats(Profile profile, int experience, int wins, int elo) {
        profile.getStats().setExperience(experience);
        profile.getStats().getLadderStat(ladder).setUnRankedWins(wins);
        profile.getStats().getLadderStat(ladder).setElo(elo);
        profile.getStats().setDivision(DivisionManager.getInstance().getDivision(profile));
    }

    private static Division byName(String configName) {
        return DivisionManager.getInstance().getDivisions().stream()
                .filter(d -> d.getConfigName().equals(configName))
                .findFirst()
                .orElseThrow();
    }

    private static int adjust(Profile profile, int change, boolean won) {
        return DivisionSeriesManager.getInstance().adjust(profile, ladder, change, won);
    }

    private static void applyDelta(Profile profile, int delta) {
        profile.getStats().getLadderStat(ladder).increaseElo(delta);
    }

    private static DivisionSeries series(Profile profile) {
        return profile.getStats().getDivisionSeries();
    }

    @Test
    void featureOffLeavesTheChangeUnchanged() {
        PlayerMock p = join("SerA1");
        Profile profile = profile(p);
        setStats(profile, 1000, 10, 1040);

        assertEquals(20, adjust(profile, 20, true));
        assertNull(series(profile));
        quit(p);
    }

    @Test
    void reachingTheNextDivisionStartsAPromotionSeries() {
        enableSeries(true, false);
        PlayerMock p = join("SerB1");
        Profile profile = profile(p);
        setStats(profile, 1000, 10, 1040);

        int delta = adjust(profile, 20, true);
        assertEquals(DivisionSeries.Type.PROMOTION, series(profile).getType());
        assertEquals("SILVER1", series(profile).getDivision());
        applyDelta(profile, delta);
        assertEquals(1049, profile.getStats().getGlobalElo());
        quit(p);
    }

    @Test
    void promotionSeriesWinsCountWithoutEloUntilTheThirdWin() {
        enableSeries(true, false);
        PlayerMock p = join("SerC1");
        Profile profile = profile(p);
        setStats(profile, 1000, 10, 1040);
        applyDelta(profile, adjust(profile, 20, true));

        assertEquals(0, adjust(profile, 15, true));
        assertEquals(1, series(profile).getWins());
        assertEquals(1049, profile.getStats().getGlobalElo());
        assertEquals(0, adjust(profile, 15, true));
        assertEquals(2, series(profile).getWins());

        // Bonus: 25% of the 1050 gap to RECRUIT (0 Elo) is 262.5, rounded to 263.
        int delta = adjust(profile, 15, true);
        applyDelta(profile, delta);
        assertEquals(1050 + 263, profile.getStats().getGlobalElo());
        assertNull(series(profile));
        assertEquals(byName("SILVER1"), DivisionManager.getInstance().getDivision(profile));
        quit(p);
    }

    @Test
    void secondLossFailsAPromotionSeriesWithAScaledLoss() {
        enableSeries(true, false);
        PlayerMock p = join("SerD1");
        Profile profile = profile(p);
        setStats(profile, 1000, 10, 1040);
        applyDelta(profile, adjust(profile, 20, true));

        assertEquals(0, adjust(profile, -10, false));
        assertEquals(1, series(profile).getLosses());
        assertEquals(-25, adjust(profile, -10, false));
        assertNull(series(profile));
        quit(p);
    }

    @Test
    void droppingBelowTheDivisionStartsADefenseAndTwoLossesFailIt() {
        enableSeries(false, true);
        PlayerMock p = join("SerE1");
        Profile profile = profile(p);
        setStats(profile, 1000, 10, 1050);

        applyDelta(profile, adjust(profile, -10, false));
        assertEquals(DivisionSeries.Type.DEFENSE, series(profile).getType());
        assertEquals("SILVER1", series(profile).getDivision());
        assertEquals(1050, profile.getStats().getGlobalElo());

        assertEquals(0, adjust(profile, -10, false));
        assertEquals(1, series(profile).getLosses());
        applyDelta(profile, adjust(profile, -10, false));
        assertTrue(profile.getStats().getGlobalElo() < 1050);
        assertNull(series(profile));
        quit(p);
    }

    @Test
    void promotionNeedsTheNextDivisionExperience() {
        enableSeries(true, false);
        PlayerMock p = join("SerF1");
        Profile profile = profile(p);
        setStats(profile, 999, 10, 1040);

        assertEquals(20, adjust(profile, 20, true));
        assertNull(series(profile));
        quit(p);
    }

    @Test
    void seriesSurvivesASaveAndLoad() {
        enableSeries(true, false);
        PlayerMock p = join("SerG1");
        Profile profile = profile(p);
        profile.getStats().setDivisionSeries(new DivisionSeries(DivisionSeries.Type.PROMOTION, "SILVER1"));
        series(profile).setWins(2);
        series(profile).setLosses(1);

        profile.getStats().setData(false);
        profile.getStats().setDivisionSeries(null);
        profile.getStats().getData();

        assertEquals(DivisionSeries.Type.PROMOTION, series(profile).getType());
        assertEquals("SILVER1", series(profile).getDivision());
        assertEquals(2, series(profile).getWins());
        assertEquals(1, series(profile).getLosses());

        profile.getFile().getConfig().set("division-series.type", "BOGUS");
        profile.getStats().getData();
        assertNull(series(profile));
        quit(p);
    }

    @Test
    void seriesPlayerOnlyMeetsTheSeriesDivisionInsideTheQueueWindow() {
        enableSeries(true, false);
        PlayerMock p = join("SerH1");
        PlayerMock q = join("SerH2");
        Profile self = profile(p);
        Profile other = profile(q);
        setStats(other, 0, 0, 0);
        self.getStats().setDivisionSeries(new DivisionSeries(DivisionSeries.Type.PROMOTION, "SILVER1"));

        DivisionSeriesManager manager = DivisionSeriesManager.getInstance();
        assertFalse(manager.allowsOpponent(self, 5, other));
        assertTrue(manager.allowsOpponent(self, 15, other));
        assertTrue(manager.allowsOpponent(other, 5, self));

        setStats(other, 1000, 10, 1050);
        assertTrue(manager.allowsOpponent(self, 5, other));

        DivisionManager.getInstance().getConfig().set("SERIES.TARGET-DIVISION-QUEUE", 0);
        setStats(other, 0, 0, 0);
        assertTrue(manager.allowsOpponent(self, 5, other));
        quit(p);
        quit(q);
    }
}

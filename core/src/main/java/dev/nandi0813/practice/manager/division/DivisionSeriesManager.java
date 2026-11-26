package dev.nandi0813.practice.manager.division;

import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.queue.Queue;
import dev.nandi0813.practice.util.Common;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class DivisionSeriesManager {

    private static DivisionSeriesManager instance;

    public static DivisionSeriesManager getInstance() {
        if (instance == null) instance = new DivisionSeriesManager();
        return instance;
    }

    private DivisionSeriesManager() {}

    /**
     * Returns the signed Elo change to apply to {@code ladder} for a ranked duel result.
     * {@code change} is the normal change (negative for a loss) and is returned unchanged when no series applies.
     */
    public int adjust(Profile profile, NormalLadder ladder, int change, boolean won) {
        if (!isEnabled()) return change;

        DivisionSeries series = getSeries(profile);
        if (series == null) {
            return won ? startPromotion(profile, ladder, change) : startDefense(profile, ladder, change);
        }
        if (!isSeriesEnabled(series.getType())) return change;

        if (won) series.setWins(series.getWins() + 1);
        else series.setLosses(series.getLosses() + 1);

        if (series.getWins() >= winsNeeded()) return succeed(profile, ladder, series);
        if (series.getLosses() > maxLosses()) return fail(profile, ladder, series, change);

        send(
                profile,
                "MATCH.DIVISION-SERIES.PROGRESS",
                "%wins%",
                String.valueOf(series.getWins()),
                "%losses%",
                String.valueOf(series.getLosses()),
                "%wins_needed%",
                String.valueOf(winsNeeded()),
                "%losses_to_fail%",
                String.valueOf(maxLosses() + 1));
        return 0;
    }

    /**
     * Whether a queued player may be matched with {@code other}. Players in a series only meet players of the
     * series division during the first {@code SERIES.TARGET-DIVISION-QUEUE} seconds in queue.
     */
    public boolean allowsOpponent(Queue self, Queue other) {
        int secondsInQueue = (int) ((System.currentTimeMillis() - self.getStartedAt()) / 1000);
        return allowsOpponent(self.getProfile(), secondsInQueue, other.getProfile());
    }

    boolean allowsOpponent(Profile self, int selfSecondsInQueue, Profile other) {
        if (!isEnabled()) return true;

        int window = config().getInt("SERIES.TARGET-DIVISION-QUEUE");
        if (window <= 0 || selfSecondsInQueue >= window) return true;

        DivisionSeries series = getSeries(self);
        if (series == null || !isSeriesEnabled(series.getType())) return true;

        Division otherDivision = other.getStats().getDivision();
        return otherDivision != null && otherDivision.getConfigName().equals(series.getDivision());
    }

    /** The series of {@code profile}, or null. A series whose division no longer exists is cleared. */
    public DivisionSeries getSeries(Profile profile) {
        DivisionSeries series = profile.getStats().getDivisionSeries();
        if (series != null && findDivision(series.getDivision()) == null) {
            profile.getStats().setDivisionSeries(null);
            return null;
        }
        return series;
    }

    private int startPromotion(Profile profile, NormalLadder ladder, int change) {
        if (!isSeriesEnabled(DivisionSeries.Type.PROMOTION)) return change;

        Division current = profile.getStats().getDivision();
        Division next = DivisionManager.getInstance().getNextDivision(current);
        if (next == null) return change;

        int oldGlobal = profile.getStats().getGlobalElo();
        int newGlobal = profile.getStats().getGlobalEloWith(ladder, change);
        if (!(oldGlobal < next.getElo() && next.getElo() <= newGlobal)) return change;
        if (profile.getStats().getExperience() < next.getExperience()) return change;
        if (DivisionManager.getInstance().isCOUNT_BY_WINS()
                && profile.getStats().getGlobalWins() < next.getWin()) return change;

        profile.getStats().setDivisionSeries(new DivisionSeries(DivisionSeries.Type.PROMOTION, next.getConfigName()));
        send(
                profile,
                "MATCH.DIVISION-SERIES.PROMOTION-START",
                "%division%",
                next.getFullName(),
                "%wins_needed%",
                String.valueOf(winsNeeded()),
                "%losses_to_fail%",
                String.valueOf(maxLosses() + 1));
        return profile.getStats().eloDeltaForGlobal(ladder, next.getElo() - 1);
    }

    private int startDefense(Profile profile, NormalLadder ladder, int change) {
        if (!isSeriesEnabled(DivisionSeries.Type.DEFENSE)) return change;

        Division current = profile.getStats().getDivision();
        Division previous = DivisionManager.getInstance().getPreviousDivision(current);
        if (previous == null) return change;

        int oldGlobal = profile.getStats().getGlobalElo();
        int newGlobal = profile.getStats().getGlobalEloWith(ladder, change);
        if (!(oldGlobal >= current.getElo() && current.getElo() > newGlobal)) return change;

        profile.getStats().setDivisionSeries(new DivisionSeries(DivisionSeries.Type.DEFENSE, current.getConfigName()));
        send(
                profile,
                "MATCH.DIVISION-SERIES.DEFENSE-START",
                "%division%",
                current.getFullName(),
                "%previous%",
                previous.getFullName(),
                "%wins_needed%",
                String.valueOf(winsNeeded()),
                "%losses_to_fail%",
                String.valueOf(maxLosses() + 1));
        return profile.getStats().eloDeltaForGlobal(ladder, current.getElo());
    }

    private int succeed(Profile profile, NormalLadder ladder, DivisionSeries series) {
        Division target = findDivision(series.getDivision());
        Division below = DivisionManager.getInstance().getPreviousDivision(target);
        int gap = below == null ? 0 : target.getElo() - below.getElo();
        int bonus = (int) Math.round(successBonusPercent() / 100.0 * gap);

        int delta = profile.getStats().eloDeltaForGlobal(ladder, target.getElo() + bonus);
        profile.getStats().setDivisionSeries(null);

        String key = series.getType() == DivisionSeries.Type.PROMOTION
                ? "MATCH.DIVISION-SERIES.PROMOTION-SUCCESS"
                : "MATCH.DIVISION-SERIES.DEFENSE-SUCCESS";
        send(profile, key, "%division%", target.getFullName());
        return delta;
    }

    private int fail(Profile profile, NormalLadder ladder, DivisionSeries series, int change) {
        Division target = findDivision(series.getDivision());
        int scaled = (int) Math.round(change * failEloMultiplier());
        profile.getStats().setDivisionSeries(null);

        if (series.getType() == DivisionSeries.Type.PROMOTION) {
            send(profile, "MATCH.DIVISION-SERIES.PROMOTION-FAILED", "%elo%", String.valueOf(Math.abs(scaled)));
            return scaled;
        }

        int delta = Math.min(scaled, profile.getStats().eloDeltaForGlobal(ladder, target.getElo() - 1));
        Division previous = DivisionManager.getInstance().getPreviousDivision(target);
        send(
                profile,
                "MATCH.DIVISION-SERIES.DEFENSE-FAILED",
                "%previous%",
                (previous == null ? target : previous).getFullName());
        return delta;
    }

    private static boolean isEnabled() {
        return DivisionManager.getInstance().isDivisionsEnabled()
                && DivisionManager.getInstance().isCOUNT_BY_ELO();
    }

    private static boolean isSeriesEnabled(DivisionSeries.Type type) {
        return isEnabled()
                && config().getBoolean(type == DivisionSeries.Type.PROMOTION ? "SERIES.PROMOTION" : "SERIES.DEFENSE");
    }

    private static int winsNeeded() {
        return config().getInt("SERIES.WINS-NEEDED");
    }

    private static int maxLosses() {
        return config().getInt("SERIES.MAX-LOSSES");
    }

    private static double failEloMultiplier() {
        return config().getDouble("SERIES.FAIL-ELO-MULTIPLIER");
    }

    private static double successBonusPercent() {
        return config().getDouble("SERIES.SUCCESS-BONUS-PERCENT");
    }

    private static YamlConfiguration config() {
        return DivisionManager.getInstance().getConfig();
    }

    private static Division findDivision(String configName) {
        for (Division division : DivisionManager.getInstance().getDivisions())
            if (division.getConfigName().equals(configName)) return division;
        return null;
    }

    private static void send(Profile profile, String key, String... replacements) {
        Player player = profile.getOnlinePlayer();
        if (player == null || !player.isOnline()) return;
        Common.sendLang(player, key, replacements);
    }
}

package dev.nandi0813.practice.manager.profile.statistics;

import dev.nandi0813.practice.manager.division.Division;
import dev.nandi0813.practice.manager.division.DivisionManager;
import dev.nandi0813.practice.manager.division.DivisionSeries;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileFile;
import dev.nandi0813.practice.util.NumberUtil;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.configuration.file.YamlConfiguration;

public class ProfileStat {

    private final Profile profile;
    private final ProfileFile profileFile;
    private final YamlConfiguration config;

    @Getter
    private final Map<NormalLadder, LadderStats> ladderStats = new ConcurrentHashMap<>();

    @Getter
    @Setter
    private int winStreak = 0;

    @Getter
    @Setter
    private int bestWinStreak = 0;

    @Getter
    @Setter
    private int loseStreak = 0;

    @Getter
    @Setter
    private int bestLoseStreak = 0;

    @Getter
    private int killStreak = 0;

    @Getter
    @Setter
    private int bestKillStreak = 0;

    @Getter
    @Setter
    private Division division;

    @Getter
    @Setter
    private int experience = 0;

    @Getter
    @Setter
    private DivisionSeries divisionSeries;

    public ProfileStat(Profile profile) {
        this.profile = profile;
        this.profileFile = profile.getFile();
        this.config = profileFile.getConfig();
    }

    public LadderStats getLadderStat(NormalLadder ladder) {
        if (ladder == null) return new LadderStats(config);
        return ladderStats.computeIfAbsent(ladder, l -> new LadderStats(config));
    }

    public void createLadderStat(NormalLadder ladder) {
        if (ladder != null) ladderStats.computeIfAbsent(ladder, l -> new LadderStats(config));
    }

    public void increaseWinStreak(NormalLadder ladder, boolean ranked) {
        LadderStats ladderStat = getLadderStat(ladder);
        ladderStat.increaseWinStreak(ranked);

        this.winStreak++;
        this.loseStreak = 0;

        if (this.winStreak > this.bestWinStreak) {
            this.bestWinStreak = this.winStreak;
        }
    }

    public void increaseLoseStreak(NormalLadder ladder, boolean ranked) {
        LadderStats ladderStat = getLadderStat(ladder);
        ladderStat.increaseLoseStreak(ranked);

        this.loseStreak++;
        this.winStreak = 0;

        if (this.loseStreak > this.bestLoseStreak) {
            this.bestLoseStreak = this.loseStreak;
        }
    }

    public void increaseKillStreak(NormalLadder ladder) {
        this.killStreak++;

        if (this.killStreak > this.bestKillStreak) {
            this.bestKillStreak = this.killStreak;
        }

        getLadderStat(ladder).updateBestKillStreak(this.killStreak);
    }

    public void resetKillStreak() {
        this.killStreak = 0;
    }

    public void setData(boolean save) {
        setConfigIntIfNonZero("experience", experience);
        if (divisionSeries == null) {
            config.set("division-series", null);
        } else {
            config.set("division-series.type", divisionSeries.getType().name());
            config.set("division-series.division", divisionSeries.getDivision());
            config.set("division-series.wins", divisionSeries.getWins());
            config.set("division-series.losses", divisionSeries.getLosses());
        }
        setConfigIntIfNonZero("winStreak", winStreak);
        setConfigIntIfNonZero("bestWinStreak", bestWinStreak);
        setConfigIntIfNonZero("loseStreak", loseStreak);
        setConfigIntIfNonZero("bestLoseStreak", bestLoseStreak);
        setConfigIntIfNonZero("bestKillStreak", bestKillStreak);

        for (NormalLadder ladder : LadderManager.getInstance().getLadders()) {
            getLadderStat(ladder).setData(ladder.getName().toLowerCase(), ladder.isRanked());
        }

        if (save) profileFile.saveFile();
    }

    private void setConfigIntIfNonZero(String path, int value) {
        if (value != 0) config.set(path, value);
        else config.set(path, null);
    }

    public void getData() {
        setExperience(getConfigInt("experience"));
        setDivisionSeries(getConfigDivisionSeries());
        setWinStreak(getConfigInt("winStreak"));
        setBestWinStreak(getConfigInt("bestWinStreak"));
        setLoseStreak(getConfigInt("loseStreak"));
        setBestLoseStreak(getConfigInt("bestLoseStreak"));
        setBestKillStreak(getConfigInt("bestKillStreak"));

        for (NormalLadder ladder : LadderManager.getInstance().getLadders()) {
            LadderStats ladderStat = new LadderStats(config);
            ladderStat.getData(ladder.getName().toLowerCase(), ladder.isRanked());
            ladderStats.put(ladder, ladderStat);
        }
    }

    private int getConfigInt(String path) {
        return config.isInt(path) ? config.getInt(path) : 0;
    }

    private DivisionSeries getConfigDivisionSeries() {
        String type = config.getString("division-series.type");
        if (type == null) return null;

        DivisionSeries series;
        try {
            series =
                    new DivisionSeries(DivisionSeries.Type.valueOf(type), config.getString("division-series.division"));
        } catch (IllegalArgumentException e) {
            return null;
        }
        series.setWins(getConfigInt("division-series.wins"));
        series.setLosses(getConfigInt("division-series.losses"));
        return series;
    }

    public void loadDefaultStats(NormalLadder ladder) {
        LadderStats ladderStat = getLadderStat(ladder);
        ladderStat.reset();

        this.setDivision(DivisionManager.getInstance().getDivision(profile));
        this.divisionSeries = null;
    }

    public double getLadderRatio(NormalLadder ladder, boolean ranked) {
        LadderStats ladderStat = getLadderStat(ladder);

        if ((ranked && !ladder.isRanked()) || (!ranked && !ladder.isUnranked())) return 0;

        int w = ranked ? ladderStat.getRankedWins() : ladderStat.getUnRankedWins();
        int l = ranked ? ladderStat.getRankedLosses() : ladderStat.getUnRankedLosses();

        if (l == 0) return w;
        return NumberUtil.roundDouble((double) w / l);
    }

    public double getOverallRatio(NormalLadder ladder) {
        LadderStats ladderStat = getLadderStat(ladder);

        int w = 0;
        if (ladder.isUnranked()) w += ladderStat.getUnRankedWins();
        if (ladder.isRanked()) w += ladderStat.getRankedWins();

        int l = 0;
        if (ladder.isUnranked()) l += ladderStat.getUnRankedLosses();
        if (ladder.isRanked()) l += ladderStat.getRankedLosses();

        if (l == 0) return w;
        return NumberUtil.roundDouble((double) w / l);
    }

    public int getGlobalElo() {
        int returnElo = 0;
        int count = 0;

        for (NormalLadder ladder : ladderStats.keySet()) {
            LadderStats ladderStat = getLadderStat(ladder);

            if (ladder.isEnabled() && ladder.isRanked()) {
                returnElo += ladderStat.getElo();
                count++;
            }
        }

        if (count == 0) return 0;
        return (returnElo / count);
    }

    /** Elo change for {@code ladder} that makes {@link #getGlobalElo()} exactly {@code targetGlobal}; 0 if the ladder isn't counted. */
    public int eloDeltaForGlobal(NormalLadder ladder, int targetGlobal) {
        int sum = 0;
        int count = 0;
        boolean counted = false;

        for (NormalLadder l : ladderStats.keySet()) {
            if (l.isEnabled() && l.isRanked()) {
                sum += getLadderStat(l).getElo();
                count++;
                if (l == ladder) counted = true;
            }
        }

        return counted ? targetGlobal * count - sum : 0;
    }

    /** Global Elo as if the Elo of {@code ladder} were changed by {@code change}. */
    public int getGlobalEloWith(NormalLadder ladder, int change) {
        int sum = 0;
        int count = 0;

        for (NormalLadder l : ladderStats.keySet()) {
            if (l.isEnabled() && l.isRanked()) {
                sum += getLadderStat(l).getElo() + (l == ladder ? change : 0);
                count++;
            }
        }

        if (count == 0) return 0;
        return sum / count;
    }

    public int getWins(boolean ranked) {
        int wins = 0;
        if (ranked)
            for (NormalLadder ladder : ladderStats.keySet()) {
                LadderStats ladderStat = getLadderStat(ladder);

                if (ladder.isEnabled() && ladder.isRanked()) {
                    wins += ladderStat.getRankedWins();
                }
            }
        else
            for (NormalLadder ladder : ladderStats.keySet()) {
                LadderStats ladderStat = getLadderStat(ladder);

                if (ladder.isEnabled()) {
                    wins += ladderStat.getUnRankedWins();
                }
            }
        return wins;
    }

    public int getLosses(boolean ranked) {
        int losses = 0;
        if (ranked)
            for (NormalLadder ladder : ladderStats.keySet()) {
                LadderStats ladderStat = getLadderStat(ladder);

                if (ladder.isEnabled() && ladder.isRanked()) {
                    losses += ladderStat.getRankedLosses();
                }
            }
        else
            for (NormalLadder ladder : ladderStats.keySet()) {
                LadderStats ladderStat = getLadderStat(ladder);

                if (ladder.isEnabled()) {
                    losses += ladderStat.getUnRankedLosses();
                }
            }
        return losses;
    }

    public double getRatio(boolean ranked) {
        int w = getWins(ranked);
        int l = getLosses(ranked);

        if (l == 0) return w;
        return NumberUtil.roundDouble((double) w / l);
    }

    public int getGlobalWins() {
        return getWins(false) + getWins(true);
    }

    public int getGlobalLosses() {
        return getLosses(false) + getLosses(true);
    }

    public double getGlobalRatio() {
        int w = getGlobalWins();
        int l = getGlobalLosses();

        if (l == 0) return w;
        return NumberUtil.roundDouble((double) w / l);
    }

    public double getWinrate(boolean ranked) {
        int total = getWins(ranked) + getLosses(ranked);
        if (total == 0) return 0;
        return NumberUtil.roundDouble((double) getWins(ranked) * 100 / total);
    }

    public double getGlobalWinrate() {
        int total = getGlobalWins() + getGlobalLosses();
        if (total == 0) return 0;
        return NumberUtil.roundDouble((double) getGlobalWins() * 100 / total);
    }

    public int getKills() {
        int kills = 0;
        for (NormalLadder ladder : ladderStats.keySet()) {
            LadderStats ladderStat = getLadderStat(ladder);

            if (ladder.isEnabled()) {
                kills += ladderStat.getKills();
            }
        }
        return kills;
    }

    public int getDeaths() {
        int deaths = 0;
        for (NormalLadder ladder : ladderStats.keySet()) {
            LadderStats ladderStat = getLadderStat(ladder);

            if (ladder.isEnabled()) {
                deaths += ladderStat.getDeaths();
            }
        }
        return deaths;
    }

    public double getGlobalKdr() {
        int k = getKills();
        int d = getDeaths();

        if (d == 0) return k;
        return NumberUtil.roundDouble((double) k / d);
    }
}

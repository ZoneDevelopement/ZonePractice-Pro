package dev.nandi0813.practice.manager.division;

import dev.nandi0813.api.Event.Match.MatchEndEvent;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigFile;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.queue.QueueModes;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

@Getter
public class DivisionManager extends ConfigFile implements Listener {

    private final boolean COUNT_BY_WINS;
    private final boolean COUNT_BY_ELO;

    /** With ranked off there is no elo, so divisions count wins instead. */
    public boolean isCOUNT_BY_ELO() {
        return COUNT_BY_ELO && QueueModes.rankedEnabled();
    }

    public boolean isCOUNT_BY_WINS() {
        return COUNT_BY_WINS || (COUNT_BY_ELO && !QueueModes.rankedEnabled());
    }

    private static DivisionManager instance;

    public static DivisionManager getInstance() {
        if (instance == null) instance = new DivisionManager();
        return instance;
    }

    private final boolean divisionsEnabled = ConfigManager.getBoolean("DIVISIONS.ENABLED");
    private final boolean newDivisionMessageEnabled = ConfigManager.getBoolean("DIVISIONS.NEW-DIVISION-MESSAGE");
    private Division minimumForRanked;

    private final List<Division> divisions = new ArrayList<>();

    private DivisionManager() {
        super("", "divisions");
        this.reloadFile();

        boolean COUNT_BY_WINS = this.getBoolean("REQUIRE.WINS");
        boolean COUNT_BY_ELO = this.getBoolean("REQUIRE.ELO");
        if (!COUNT_BY_WINS && !COUNT_BY_ELO) {
            COUNT_BY_WINS = true;
        }
        this.COUNT_BY_WINS = COUNT_BY_WINS;
        this.COUNT_BY_ELO = COUNT_BY_ELO;

        Bukkit.getPluginManager().registerEvents(this, ZonePractice.getInstance());
    }

    public void reloadRanks() {
        this.reloadFile();
        divisions.clear();
        this.getData();

        this.setDivisions();
    }

    public void setDivisions() {
        for (Profile profile : ProfileManager.getInstance().getProfiles().values()) {
            profile.getStats().setDivision(this.getDivision(profile));
        }
    }

    public Division getDivision(final Profile profile) {
        int experience = profile.getStats().getExperience();
        int wins = profile.getStats().getGlobalWins();
        int elo = profile.getStats().getGlobalElo();

        for (int i = 0; i < this.divisions.size(); i++) {
            Division division = this.divisions.get(i);
            Division nextDivision;
            try {
                nextDivision = this.divisions.get(i + 1);
            } catch (IndexOutOfBoundsException e) {
                nextDivision = null;
            }

            boolean meetsExperience = division.getExperience() <= experience;
            boolean meetsWins = !isCOUNT_BY_WINS() || division.getWin() <= wins;
            boolean meetsElo = !isCOUNT_BY_ELO() || division.getElo() <= elo;

            if (meetsExperience && meetsWins && meetsElo) {
                if (nextDivision == null) {
                    return division;
                } else {
                    boolean nextExperience = nextDivision.getExperience() > experience;
                    boolean nextWins = isCOUNT_BY_WINS() && nextDivision.getWin() > wins;
                    boolean nextElo = isCOUNT_BY_ELO() && nextDivision.getElo() > elo;

                    if (nextExperience || nextWins || nextElo) {
                        return division;
                    }
                }
            }
        }

        return null;
    }

    public Division getDivisionByElo(int elo) {
        Division bestMatch = null;
        for (Division division : this.divisions) {
            if (division.getElo() <= elo && (bestMatch == null || division.getElo() >= bestMatch.getElo())) {
                bestMatch = division;
            }
        }
        return bestMatch;
    }

    public Division getNextDivision(final Profile profile) {
        return getDivision(profile.getStats().getDivision());
    }

    public Division getNextDivision(final Division division) {
        return getDivision(division);
    }

    private Division getDivision(Division division) {
        if (division == null) return null;

        int index = this.divisions.indexOf(division);
        if (index == -1) return null;

        if (index + 1 >= this.divisions.size()) return null;
        return this.divisions.get(index + 1);
    }

    public Division getPreviousDivision(final Division division) {
        if (division == null) return null;

        int index = this.divisions.indexOf(division);
        if (index == -1) return null;

        if (index - 1 < 0) return null;
        return this.divisions.get(index - 1);
    }

    public int getDivisionWeight(final Division division) {
        if (division == null) return 0;

        if (division.getWeight() != -1) {
            return division.getWeight();
        }

        int index = this.divisions.indexOf(division);
        if (index == -1) return 0;

        return index + 1;
    }

    public boolean meetsMinimumForRanked(final Profile profile) {
        if (profile == null || this.minimumForRanked == null) {
            return true;
        }

        // Check against the minimum division's REQUIREMENTS, NOT ranked ELO
        // (ranked elo is only achievable by playing ranked, which is locked behind this check)
        int experience = profile.getStats().getExperience();
        int wins = profile.getStats().getGlobalWins();

        // Check experience requirement
        if (experience < this.minimumForRanked.getExperience()) {
            return false;
        }

        // Check wins requirement (only if wins are counted)
        if (this.isCOUNT_BY_WINS() && wins < this.minimumForRanked.getWin()) {
            return false;
        }

        // NOTE: We deliberately do NOT check ELO here, because:
        // - Global ELO only comes from ranked matches
        // - Ranked is locked behind this check
        // - This would create an infinite loop
        // Players can unlock ranked with experience/wins, then earn ranked elo

        return true;
    }

    public void sendRankedRequirement(Player player, Profile profile) {
        if (profile == null || this.minimumForRanked == null) return;

        int currentExp = profile.getStats().getExperience();
        int requiredExp = this.minimumForRanked.getExperience();
        int currentWins = profile.getStats().getGlobalWins();
        int requiredWins = this.minimumForRanked.getWin();

        Common.sendMMMessage(player, "");
        Common.sendLang(player, "COMMAND.QUEUES.RANKED.PROGRESS-HEADER");

        // Experience progress
        int expProgress = requirementPercent(currentExp, requiredExp);
        Common.sendLang(
                player,
                "COMMAND.QUEUES.RANKED.PROGRESS-EXP",
                "%current%",
                String.valueOf(currentExp),
                "%required%",
                String.valueOf(requiredExp),
                "%percent%",
                String.valueOf(expProgress));

        // Wins progress (if wins are counted)
        if (this.isCOUNT_BY_WINS()) {
            int winsProgress = requirementPercent(currentWins, requiredWins);
            Common.sendLang(
                    player,
                    "COMMAND.QUEUES.RANKED.PROGRESS-WINS",
                    "%current%",
                    String.valueOf(currentWins),
                    "%required%",
                    String.valueOf(requiredWins),
                    "%percent%",
                    String.valueOf(winsProgress));
        }

        Common.sendMMMessage(player, "");
    }

    private static int requirementPercent(int current, int required) {
        return required <= 0 ? 100 : Math.min(100, (int) ((double) current / required * 100));
    }

    @Override
    public void setData() {}

    @Override
    public void getData() {
        int count = 0;
        for (String divisionConfigName :
                config.getConfigurationSection("DIVISIONS").getKeys(false)) {
            if (count == 28) break;

            Division division =
                    new Division(divisionConfigName, config.getConfigurationSection("DIVISIONS." + divisionConfigName));
            if (!division.isValid()) continue;

            divisions.add(division);

            count++;
        }

        divisions.sort(new DivisionComparator());
        this.minimumForRanked = getDivisionByConfigName(ConfigManager.getString("DIVISIONS.MIN-DIVISION-FOR-RANKED"));
    }

    private Division getDivisionByConfigName(final String divisionConfigName) {
        for (Division division : this.divisions)
            if (division.getConfigName().equalsIgnoreCase(divisionConfigName)) return division;
        return null;
    }

    @EventHandler
    public void onMatchEnd(MatchEndEvent e) {
        Match match = (Match) e.getMatch();
        if (match.getType() == MatchType.BOT) return;
        if (match.isUnrecorded()) return;
        if (!(match.getLadder() instanceof NormalLadder)) {
            return;
        }

        int expReceived = match.getDuration();

        for (Player player : match.getPlayers()) {
            Profile profile = ProfileManager.getInstance().getProfile(player);
            profile.getStats().setExperience(profile.getStats().getExperience() + expReceived);

            Common.sendLang(player, "MATCH.EXP-RECEIVED", "%exp%", String.valueOf(expReceived));

            Division oldDivision = profile.getStats().getDivision();
            Division newDivision = this.getDivision(profile);

            if (oldDivision != newDivision) {
                profile.getStats().setDivision(newDivision);

                if (this.newDivisionMessageEnabled && oldDivision != null && newDivision != null) {
                    Common.sendLang(
                            player,
                            "MATCH.REACHED-NEW-DIVISION",
                            "%newDivision_fullName%",
                            newDivision.getFullName(),
                            "%newDivision_shortName%",
                            newDivision.getShortName(),
                            "%oldDivision_fullName%",
                            oldDivision.getFullName(),
                            "%oldDivision_shortName%",
                            oldDivision.getShortName());

                    if (newDivision == this.minimumForRanked && QueueModes.rankedEnabled()) {
                        Common.sendLang(
                                player,
                                "MATCH.DUEL.RANKED-REQUIREMENT-REACHED",
                                "%newDivision_fullName%",
                                newDivision.getFullName(),
                                "%newDivision_shortName%",
                                newDivision.getShortName());
                    }
                }
            }
        }
    }
}

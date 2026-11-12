package dev.nandi0813.practice.util.placeholderapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.division.Division;
import dev.nandi0813.practice.manager.division.DivisionManager;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.statistics.LadderStats;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class LadderPlaceholderTest extends PluginTestBase {

    @Test
    void currentMatchLadderPlaceholdersResolveForEachTarget() {
        NormalLadder ladder = Fixtures.ladder("LphMatch", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        Arena arena = Fixtures.arena("LphMatchArena", ladder);
        PlayerMock first = join("LphFirst");
        PlayerMock second = join("LphSecond");
        PlayerMock spectator = join("LphSpectator");
        PlayerMock outside = join("LphOutside");
        MatchManager matchManager = MatchManager.getInstance();
        SpectatorManager spectatorManager = SpectatorManager.getInstance();
        Duel duel = new Duel(ladder, arena, List.of(first, second), false, 1);
        PlayerExpansion zpp = new PlayerExpansion("zpp");
        PlayerExpansion zppro = new PlayerExpansion("zppro");
        try {
            Profile firstProfile = ProfileManager.getInstance().getProfile(first);
            Profile secondProfile = ProfileManager.getInstance().getProfile(second);
            assertEquals("RECRUIT", firstProfile.getStats().getDivision().getConfigName());
            firstProfile.getStats().getLadderStat(ladder).setElo(1050);
            secondProfile.getStats().getLadderStat(ladder).setElo(1100);
            matchManager.getPlayerMatches().put(first, duel);
            matchManager.getPlayerMatches().put(second, duel);
            spectatorManager.getSpectators().put(spectator, duel);

            Division firstDivision = DivisionManager.getInstance().getDivisionByElo(1050);
            Division secondDivision = DivisionManager.getInstance().getDivisionByElo(1100);
            assertEquals(ladder.getDisplayName(), zpp.onRequest(first, "match_ladder_name"));
            assertEquals("1050", zpp.onRequest(first, "match_ladder_elo"));
            assertEquals(firstDivision.getFullName(), zpp.onRequest(first, "match_ladder_division_full"));
            assertEquals(firstDivision.getShortName(), zpp.onRequest(first, "match_ladder_division_short"));
            assertEquals(ladder.getDisplayName(), zppro.onRequest(second, "match_ladder_name"));
            assertEquals("1100", zppro.onRequest(second, "match_ladder_elo"));
            assertEquals(secondDivision.getFullName(), zppro.onRequest(second, "match_ladder_division_full"));
            assertEquals(secondDivision.getShortName(), zppro.onRequest(second, "match_ladder_division_short"));

            for (String suffix : List.of("name", "elo", "division_full", "division_short")) {
                assertEquals("", zpp.onRequest(outside, "match_ladder_" + suffix));
                assertEquals("", zpp.onRequest(spectator, "match_ladder_" + suffix));
            }
            assertNull(zpp.onRequest(outside, "match_ladder_unknown"));
            assertNull(zpp.onRequest(first, "match_ladder_name_extra"));
            assertNull(zpp.onRequest(first, "match_ladder_name_"));
            assertNull(zppro.onRequest(first, "best_ladder_elo_extra"));

            UUID firstUuid = first.getUniqueId();
            matchManager.getPlayerMatches().remove(first);
            quit(first);
            OfflinePlayer offline = server.getOfflinePlayer(firstUuid);
            assertEquals("", zpp.onRequest(offline, "match_ladder_name"));
            assertNull(zpp.onRequest(server.getOfflinePlayer(UUID.randomUUID()), "match_ladder_name"));
        } finally {
            matchManager.getPlayerMatches().remove(first);
            matchManager.getPlayerMatches().remove(second);
            spectatorManager.getSpectators().remove(spectator);
            LadderManager.getInstance().getLadders().remove(ladder);
            ArenaManager.getInstance().getArenaList().remove(arena);
            if (first.isOnline()) quit(first);
            if (second.isOnline()) quit(second);
            if (spectator.isOnline()) quit(spectator);
            if (outside.isOnline()) quit(outside);
        }
    }

    @Test
    void unrankedCurrentLadderOnlyResolvesName() {
        NormalLadder ladder = Fixtures.ladder("LphUnranked", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("LphUnrankedArena", ladder);
        PlayerMock first = join("LphUnrankedA");
        PlayerMock second = join("LphUnrankedB");
        MatchManager matchManager = MatchManager.getInstance();
        Duel duel = new Duel(ladder, arena, List.of(first, second), false, 1);
        try {
            matchManager.getPlayerMatches().put(first, duel);
            assertEquals(ladder.getDisplayName(), new PlayerExpansion("zpp").onRequest(first, "match_ladder_name"));
            for (String suffix : List.of("elo", "division_full", "division_short")) {
                assertEquals("", new PlayerExpansion("zpp").onRequest(first, "match_ladder_" + suffix));
            }
        } finally {
            matchManager.getPlayerMatches().remove(first);
            matchManager.getPlayerMatches().remove(second);
            LadderManager.getInstance().getLadders().remove(ladder);
            ArenaManager.getInstance().getArenaList().remove(arena);
            quit(first);
            quit(second);
        }
    }

    @Test
    void bestLadderPlaceholdersSelectPlayedEnabledRankedLadder() {
        NormalLadder disabled = Fixtures.ladder("LphDisabled", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        NormalLadder unranked = Fixtures.ladder("LphUnrankedBest", LadderType.BASIC, WeightClassType.UNRANKED);
        NormalLadder unplayed = Fixtures.ladder("LphUnplayed", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        NormalLadder lossOnly = Fixtures.ladder("LphLossOnly", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        NormalLadder tieBeta = Fixtures.ladder("LphTieBeta", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        NormalLadder tieAlpha = Fixtures.ladder("LphTieAlpha", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        PlayerMock player = join("LphBest");
        List<NormalLadder> fixtures = List.of(disabled, unranked, unplayed, lossOnly, tieBeta, tieAlpha);
        PlayerExpansion expansion = new PlayerExpansion("zppro");
        try {
            disabled.setEnabled(false);
            Profile profile = ProfileManager.getInstance().getProfile(player);
            LadderStats disabledStats = profile.getStats().getLadderStat(disabled);
            disabledStats.setRankedWins(1);
            disabledStats.setElo(3000);
            LadderStats unrankedStats = profile.getStats().getLadderStat(unranked);
            unrankedStats.setRankedWins(1);
            unrankedStats.setElo(3000);
            profile.getStats().getLadderStat(unplayed).setElo(3000);
            LadderStats lossStats = profile.getStats().getLadderStat(lossOnly);
            lossStats.setRankedLosses(1);
            lossStats.setElo(1400);
            LadderStats betaStats = profile.getStats().getLadderStat(tieBeta);
            betaStats.setRankedWins(1);
            betaStats.setElo(1500);
            LadderStats alphaStats = profile.getStats().getLadderStat(tieAlpha);
            alphaStats.setRankedWins(1);
            alphaStats.setElo(1500);

            Division alphaDivision = DivisionManager.getInstance().getDivisionByElo(1500);
            assertEquals(tieAlpha.getDisplayName(), expansion.onRequest(player, "best_ladder_name"));
            assertEquals("1500", expansion.onRequest(player, "best_ladder_elo"));
            assertEquals(alphaDivision.getFullName(), expansion.onRequest(player, "best_ladder_division_full"));
            assertEquals(alphaDivision.getShortName(), expansion.onRequest(player, "best_ladder_division_short"));

            tieAlpha.setEnabled(false);
            assertEquals(tieBeta.getDisplayName(), expansion.onRequest(player, "best_ladder_name"));
            betaStats.setRankedWins(0);
            betaStats.setRankedLosses(0);
            assertEquals(lossOnly.getDisplayName(), expansion.onRequest(player, "best_ladder_name"));
            lossStats.setRankedLosses(0);
            for (String suffix : List.of("name", "elo", "division_full", "division_short")) {
                assertEquals("", expansion.onRequest(player, "best_ladder_" + suffix));
            }
        } finally {
            LadderManager.getInstance().getLadders().removeAll(fixtures);
            quit(player);
        }
    }

    @Test
    void bestLadderDivisionsCanBeMissingWhileNameAndEloRemain() {
        NormalLadder ladder = Fixtures.ladder("LphNoDiv", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        PlayerMock player = join("LphNoDivPlayer");
        DivisionManager divisionManager = DivisionManager.getInstance();
        List<Division> originalDivisions = new ArrayList<>(divisionManager.getDivisions());
        try {
            LadderStats stats =
                    ProfileManager.getInstance().getProfile(player).getStats().getLadderStat(ladder);
            stats.setRankedWins(1);
            stats.setElo(1600);
            divisionManager.getDivisions().clear();

            PlayerExpansion expansion = new PlayerExpansion("zpp");
            assertEquals(ladder.getDisplayName(), expansion.onRequest(player, "best_ladder_name"));
            assertEquals("1600", expansion.onRequest(player, "best_ladder_elo"));
            assertEquals("", expansion.onRequest(player, "best_ladder_division_full"));
            assertEquals("", expansion.onRequest(player, "best_ladder_division_short"));
        } finally {
            divisionManager.getDivisions().clear();
            divisionManager.getDivisions().addAll(originalDivisions);
            LadderManager.getInstance().getLadders().remove(ladder);
            quit(player);
        }
    }

    @Test
    void divisionByEloUsesGreatestThresholdAndLaterDuplicate() {
        DivisionManager manager = DivisionManager.getInstance();
        List<Division> originalDivisions = new ArrayList<>(manager.getDivisions());
        try {
            Division top = division("TOP", 1200);
            Division duplicateFirst = division("DUPLICATE_FIRST", 1000);
            Division minimum = division("MINIMUM", 800);
            Division duplicateLater = division("DUPLICATE_LATER", 1000);
            manager.getDivisions().clear();
            manager.getDivisions().addAll(List.of(top, duplicateFirst, minimum, duplicateLater));

            assertNull(manager.getDivisionByElo(799));
            assertEquals(minimum, manager.getDivisionByElo(800));
            assertEquals(duplicateLater, manager.getDivisionByElo(1000));
            assertEquals(duplicateLater, manager.getDivisionByElo(1100));
            assertEquals(top, manager.getDivisionByElo(1200));
        } finally {
            manager.getDivisions().clear();
            manager.getDivisions().addAll(originalDivisions);
        }
    }

    private static Division division(String name, int elo) {
        YamlConfiguration config = new YamlConfiguration();
        config.set("DATA.COLOR", "<gold>");
        config.set("DATA.NAME.FULL", "%color%" + name);
        config.set("DATA.NAME.SHORT", "%color%" + name);
        config.set("DATA.ICON-MATERIAL", "IRON_INGOT");
        config.set("REQUIREMENTS.EXPERIENCE", 0);
        config.set("REQUIREMENTS.WINS", 0);
        config.set("REQUIREMENTS.ELO", elo);
        return new Division(name, config);
    }
}

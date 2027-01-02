package dev.nandi0813.practice.manager.leaderboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.gui.guis.leaderboard.LbGuiUtil;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.leaderboard.types.LbMainType;
import dev.nandi0813.practice.manager.leaderboard.types.LbSecondaryType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.statistics.LadderStats;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class LeaderboardManagerTest extends PluginTestBase {

    private static List<String> names(LbSecondaryType type, NormalLadder ladder) {
        LeaderboardManager manager = LeaderboardManager.getInstance();
        manager.updateLB(LbMainType.LADDER, type, ladder);
        tickUntil(() -> manager.searchLB(LbMainType.LADDER, type, ladder) != null, 200, "leaderboard built");
        return manager.searchLB(LbMainType.LADDER, type, ladder).getList().keySet().stream()
                .map(OfflinePlayer::getName)
                .toList();
    }

    private static void stats(PlayerMock player, NormalLadder ladder, int unrankedWins, int rankedWins) {
        LadderStats stats =
                ProfileManager.getInstance().getProfile(player).getStats().getLadderStat(ladder);
        stats.setUnRankedWins(unrankedWins);
        stats.setRankedWins(rankedWins);
    }

    @Test
    void sortsByTheSumOfBothQueuesAndSkipsEloOnUnrankedLadders() {
        NormalLadder ladder = Fixtures.ladder("LBTEST", LadderType.BASIC, WeightClassType.UNRANKED);
        PlayerMock low = join("LbLow");
        PlayerMock high = join("LbHigh");
        stats(low, ladder, 5, 0);
        stats(high, ladder, 1, 7);

        assertEquals(List.of("LbHigh", "LbLow"), names(LbSecondaryType.WIN, ladder));
        assertTrue(names(LbSecondaryType.ELO, ladder).isEmpty());

        List<String> lore = LbGuiUtil.createLbItem(LbSecondaryType.WIN, ladder).getItemMeta().lore().stream()
                .map(PlainTextComponentSerializer.plainText()::serialize)
                .toList();
        assertTrue(lore.get(1).contains("LbHigh") && lore.get(1).contains("8"), lore.toString());
        assertEquals(12, lore.size(), "10 places and 2 separator lines");
        quit(high);
        quit(low);
    }
}

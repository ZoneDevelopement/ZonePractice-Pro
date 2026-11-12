package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotRound;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.gui.guis.MatchStatsGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class MatchStatsSnapshotTest extends PluginTestBase {

    @Test
    void suppliedPlayerSnapshotClonesItemsAndEndsOnlyOnce() {
        Player player = join("SnapshotSource");
        UUID logicalId = UUID.randomUUID();
        Statistic statistic = new Statistic(logicalId);
        ItemStack inventoryItem = new ItemStack(Material.DIAMOND);
        ItemStack armorItem = new ItemStack(Material.IRON_HELMET);
        player.getInventory().setItem(0, inventoryItem);
        player.getInventory().setHelmet(armorItem);
        player.setHealth(12);

        statistic.end(player, false);
        inventoryItem.setType(Material.DIRT);
        armorItem.setType(Material.DIRT);
        assertEquals(Material.DIAMOND, statistic.getEndInventory()[0].getType());
        assertEquals(Material.IRON_HELMET, statistic.getEndArmor()[3].getType());
        assertEquals(12, statistic.getEndHeart());

        statistic.end(player, true);
        assertEquals(Material.DIAMOND, statistic.getEndInventory()[0].getType());
        assertEquals(12, statistic.getEndHeart());

        Statistic dead = new Statistic(UUID.randomUUID());
        dead.end(player, true);
        assertEquals(0, dead.getEndHeart());
        quit((org.mockbukkit.mockbukkit.entity.PlayerMock) player);
    }

    @Test
    void botGuiRefreshesWithCompletedRoundsAndUsesExplicitName() {
        Player player = join("SnapshotHuman");
        BotMatch match = createMatch(player, 3);
        UUID botId = UUID.randomUUID();
        addRound(match, 1, botId, true);

        MatchStatsGui gui = new MatchStatsGui(match, botId, "Practice Bot");
        assertTrue(gui.getGui().containsKey(1));

        addRound(match, 2, botId, true);
        addRound(match, 3, botId, false);
        gui.update();

        assertTrue(gui.getGui().containsKey(2));
        assertFalse(gui.getGui().containsKey(3));
        gui.open(player, 2);
        tick(2);
        assertTrue(player.getOpenInventory().getTitle().contains("Practice Bot"));
        quit((org.mockbukkit.mockbukkit.entity.PlayerMock) player);
    }

    @Test
    void ordinaryConstructorUsesPlayersName() {
        Player player = join("SnapshotNamedPlayer");
        BotMatch match = createMatch(player, 1);
        addRound(match, 1, player.getUniqueId(), true);

        MatchStatsGui gui = new MatchStatsGui(match, player.getUniqueId());
        gui.open(player);
        tick(2);

        assertTrue(player.getOpenInventory().getTitle().contains("SnapshotNamedPlayer"));
        quit((org.mockbukkit.mockbukkit.entity.PlayerMock) player);
    }

    private BotMatch createMatch(Player player, int rounds) {
        NormalLadder ladder = Fixtures.ladder("snapshot", LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.setRounds(rounds);
        Arena arena = Fixtures.arena("snapshot", ladder);
        return new BotMatch(
                ZonePractice.getInstance().getBotManager(),
                player,
                ladder,
                arena,
                UUID.randomUUID(),
                1,
                null,
                new BotOptions("test", Map.of()),
                200,
                600);
    }

    private void addRound(BotMatch match, int roundNumber, UUID uuid, boolean completed) {
        Round round = new BotRound(match, roundNumber);
        Statistic statistic = new Statistic(uuid);
        statistic.setSet(completed);
        round.getStatistics().put(uuid, statistic);
        match.getRounds().put(roundNumber, round);
    }
}

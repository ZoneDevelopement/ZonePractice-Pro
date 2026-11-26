package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.api.Interface.BotProvider;
import dev.nandi0813.practice.manager.api.BotRegistryImpl;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.StubBotProvider;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class BotLimitsTest extends PluginTestBase {

    private static final BotOptions OPTIONS = new BotOptions("test", Map.of());

    @Test
    void maxTeamSizeFollowsBotsPerMatch() {
        assertEquals(1, maxTeamSizeWith(1, 1));
        assertEquals(4, maxTeamSizeWith(7, 1));
        assertEquals(2, maxTeamSizeWith(3, 1));
    }

    @Test
    void teamNeedingMoreBotsThanPerMatchLimitIsRefused() {
        BotProvider stub = new StubBotProvider(false, 3, 32);
        BotRegistryImpl.getInstance().register(plugin, stub);
        try {
            Player human = join("LimitPerMatch");
            NormalLadder ladder = eligibleLadder("bot-limit-per-match");
            Arena arena = Fixtures.arena("bot-limit-per-match-arena", ladder);
            makeSpawnsSafe(arena);
            // A 4v4 team with one human needs 7 bots; the limit is 3.
            assertEquals(
                    "TOO-MANY-BOTS",
                    plugin.getBotManager()
                            .start(List.of(human), ladder, arena, 1, 4, OPTIONS, true)
                            .errorKey());
        } finally {
            BotRegistryImpl.getInstance().unregister(stub);
        }
    }

    @Test
    void totalBotLimitCountsBotsOfRunningMatches() throws ReflectiveOperationException {
        BotProvider stub = new StubBotProvider(false, 7, 1);
        BotRegistryImpl.getInstance().register(plugin, stub);
        Map<UUID, BotMatch> active = activeMatches();
        Player running = join("LimitRunning");
        Player waiting = join("LimitWaiting");
        NormalLadder ladder = eligibleLadder("bot-limit-total");
        Arena arena = Fixtures.arena("bot-limit-total-arena", ladder);
        makeSpawnsSafe(arena);
        // A 1v1 match fields 1 bot, which already fills the total limit of 1.
        BotMatch match = new BotMatch(
                plugin.getBotManager(), running, ladder, arena, UUID.randomUUID(), 1, null, OPTIONS, 200, 600);
        active.put(running.getUniqueId(), match);
        try {
            assertEquals(
                    "CAPACITY",
                    plugin.getBotManager()
                            .start(List.of(waiting), ladder, arena, 1, 1, OPTIONS, true)
                            .errorKey());
        } finally {
            active.remove(running.getUniqueId(), match);
            BotRegistryImpl.getInstance().unregister(stub);
        }
    }

    private static int maxTeamSizeWith(int maxBotsPerMatch, int humans) {
        BotProvider stub = new StubBotProvider(false, maxBotsPerMatch, 32);
        BotRegistryImpl.getInstance().register(plugin, stub);
        try {
            return plugin.getBotManager().maxTeamSize(humans);
        } finally {
            BotRegistryImpl.getInstance().unregister(stub);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<UUID, BotMatch> activeMatches() throws ReflectiveOperationException {
        Field field = BotManager.class.getDeclaredField("active");
        field.setAccessible(true);
        return (Map<UUID, BotMatch>) field.get(plugin.getBotManager());
    }

    private static NormalLadder eligibleLadder(String name) {
        NormalLadder ladder = Fixtures.ladder(name, LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.getMatchTypes().add(MatchType.BOT);
        return ladder;
    }

    private static void makeSpawnsSafe(Arena arena) {
        for (Location spawn : new Location[] {arena.getPosition1(), arena.getPosition2()}) {
            spawn.getWorld().getChunkAt(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4);
            spawn.clone().subtract(0, 1, 0).getBlock().setType(Material.STONE);
            spawn.getBlock().setType(Material.AIR);
            spawn.clone().add(0, 1, 0).getBlock().setType(Material.AIR);
        }
    }
}

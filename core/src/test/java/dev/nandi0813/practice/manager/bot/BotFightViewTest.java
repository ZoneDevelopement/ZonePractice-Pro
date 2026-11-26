package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.BotFightView;
import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BotFightViewTest extends PluginTestBase {

    private BotManager manager;
    private BotMatch match;
    private Player player;
    private Object fightView;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        player = join("BotViewHuman");
        manager = ZonePractice.getInstance().getBotManager();
        NormalLadder ladder = Fixtures.ladder("bot-view", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("bot-view", ladder);
        arena.getCuboid().getWorld().getChunkAt(arena.getPosition1()).load();
        arena.setDeadZone(false);
        match = new BotMatch(
                manager, player, ladder, arena, UUID.randomUUID(), 1, null, new BotOptions("test", Map.of()), 200, 600);
        activeMatches().put(player.getUniqueId(), match);
        match.startNextRound();
        setState(BotMatch.State.COUNTDOWN);
        Method slots = BotMatch.class.getDeclaredMethod("getSlots");
        slots.setAccessible(true);
        Object slot = ((List<?>) slots.invoke(match)).getFirst();
        Field view = slot.getClass().getDeclaredField("view");
        view.setAccessible(true);
        fightView = view.get(slot);
    }

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        match.getGateController().stop();
        activeMatches().remove(player.getUniqueId(), match);
    }

    @Test
    void viewListsTheHumanAsOnlyEnemy() {
        BotFightView view = (BotFightView) fightView;
        assertEquals(1, view.getTeam());
        assertEquals(List.of(player), view.getEnemies());
        assertTrue(view.getAllies().isEmpty());
        assertThrows(
                UnsupportedOperationException.class, () -> view.getEnemies().add(player));
    }

    @SuppressWarnings("unchecked")
    private Map<UUID, BotMatch> activeMatches() throws ReflectiveOperationException {
        Field field = BotManager.class.getDeclaredField("active");
        field.setAccessible(true);
        return (Map<UUID, BotMatch>) field.get(manager);
    }

    private void setState(BotMatch.State state) throws ReflectiveOperationException {
        Field field = BotMatch.class.getDeclaredField("state");
        field.setAccessible(true);
        field.set(match, state);
    }
}

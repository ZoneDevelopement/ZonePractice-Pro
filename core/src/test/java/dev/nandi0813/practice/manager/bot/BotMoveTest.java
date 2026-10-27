package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BotMoveTest extends PluginTestBase {

    private BotManager manager;
    private BotMatch match;
    private NormalLadder ladder;
    private Player player;
    private Arena arena;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        player = join("BotMoveHuman");
        manager = ZonePractice.getInstance().getBotManager();
        ladder = Fixtures.ladder("bot-move", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("bot-move", ladder);
        arena.getCuboid().getWorld().getChunkAt(arena.getPosition1()).load();
        arena.setDeadZone(false);
        match = new BotMatch(
                manager, player, ladder, arena, UUID.randomUUID(), 1, null, new BotOptions("test", Map.of()), 200, 600);
        activeMatches().put(player.getUniqueId(), match);
    }

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        match.getGateController().stop();
        activeMatches().remove(player.getUniqueId(), match);
    }

    @Test
    void countdownWithStartMoveAllowsMovement() throws ReflectiveOperationException {
        ladder.setStartMove(true);
        setState(BotMatch.State.COUNTDOWN);
        Location to = move();
        assertEquals(arena.getPosition1().getX() + 1, to.getX());
    }

    @Test
    void countdownWithoutStartMoveKeepsPosition() throws ReflectiveOperationException {
        ladder.setStartMove(false);
        setState(BotMatch.State.COUNTDOWN);
        Location to = move();
        assertEquals(arena.getPosition1().getX(), to.getX());
    }

    @Test
    void roundEndAllowsMovement() throws ReflectiveOperationException {
        ladder.setStartMove(false);
        setState(BotMatch.State.ROUND_END);
        Location to = move();
        assertEquals(arena.getPosition1().getX() + 1, to.getX());
    }

    @Test
    void resettingKeepsPosition() throws ReflectiveOperationException {
        ladder.setStartMove(true);
        setState(BotMatch.State.RESETTING);
        Location to = move();
        assertEquals(arena.getPosition1().getX(), to.getX());
    }

    @Test
    void countdownWithStartMoveCanMoveButIsNotLive() throws ReflectiveOperationException {
        ladder.setStartMove(true);
        setState(BotMatch.State.COUNTDOWN);
        BotFightView view = fightView();
        assertTrue(view.canMove());
        assertFalse(view.isLive());
    }

    @Test
    void countdownWithoutStartMoveCannotMove() throws ReflectiveOperationException {
        ladder.setStartMove(false);
        setState(BotMatch.State.COUNTDOWN);
        assertFalse(fightView().canMove());
    }

    @Test
    void liveCanMove() throws ReflectiveOperationException {
        setState(BotMatch.State.LIVE);
        assertTrue(fightView().canMove());
    }

    private BotFightView fightView() throws ReflectiveOperationException {
        Method slots = BotMatch.class.getDeclaredMethod("getSlots");
        slots.setAccessible(true);
        Object slot = ((List<?>) slots.invoke(match)).getFirst();
        Field view = slot.getClass().getDeclaredField("view");
        view.setAccessible(true);
        return (BotFightView) view.get(slot);
    }

    /** Moves the human one block along X from the arena spawn and returns the destination after the handler. */
    private Location move() {
        Location from = arena.getPosition1().clone();
        Location to = from.clone().add(1, 0, 0);
        PlayerMoveEvent event = new PlayerMoveEvent(player, from, to);
        manager.onMove(event);
        return event.getTo();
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

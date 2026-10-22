package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.gate.Gate;
import dev.nandi0813.practice.manager.arena.gate.GateAnimation;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotRound;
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
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BotGateTest extends PluginTestBase {

    private BotManager manager;
    private BotMatch match;
    private Player player;
    private Arena arena;
    private Object fightView;
    private Object oldParticles;
    private Object oldDuration;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        player = join("BotGateHuman");
        manager = ZonePractice.getInstance().getBotManager();
        NormalLadder ladder = Fixtures.ladder("bot-gate", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("bot-gate", ladder);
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
        oldParticles = ConfigManager.getConfig().get("ARENA.GATES.PARTICLES");
        oldDuration = ConfigManager.getConfig().get("ARENA.GATES.DURATION");
        ConfigManager.getConfig().set("ARENA.GATES.PARTICLES", false);
        ConfigManager.getConfig().set("ARENA.GATES.DURATION", 20);
    }

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        match.getGateController().stop();
        activeMatches().remove(player.getUniqueId(), match);
        ConfigManager.getConfig().set("ARENA.GATES.PARTICLES", oldParticles);
        ConfigManager.getConfig().set("ARENA.GATES.DURATION", oldDuration);
    }

    @Test
    void countdownWaitsUntilGateAnimationFinishes() throws ReflectiveOperationException {
        addSolidGate(GateAnimation.RISE);
        match.getGateController().prepare();

        enterLive();
        assertEquals(BotMatch.State.COUNTDOWN, match.getState());
        assertEquals(RoundStatus.START, match.getCurrentRound().getRoundStatus());
        assertFalse(isFightViewLive());

        tick(21);
        enterLive();
        assertEquals(BotMatch.State.COUNTDOWN, match.getState());
        assertFalse(isFightViewLive());

        tick(1);
        enterLive();
        assertEquals(BotMatch.State.LIVE, match.getState());
        assertEquals(RoundStatus.LIVE, match.getCurrentRound().getRoundStatus());
        assertTrue(isFightViewLive());
    }

    @Test
    void instantAndEmptyGatesDoNotDelayLive() throws ReflectiveOperationException {
        addSolidGate(GateAnimation.INSTANT);
        match.getGateController().prepare();
        enterLive();
        assertEquals(BotMatch.State.LIVE, match.getState());

        setState(BotMatch.State.COUNTDOWN);
        setCurrentRound(new BotRound(match, 2));
        arena.getGates().clear();
        match.getGateController().prepare();
        enterLive();
        assertEquals(BotMatch.State.LIVE, match.getState());
    }

    @Test
    void stopCancelsOpeningTasksBeforeTheNextRound() throws ReflectiveOperationException {
        addSolidGate(GateAnimation.RISE);
        match.getGateController().prepare();
        enterLive();
        assertTrue(match.getGateController().isOpening());

        match.getGateController().stop();
        assertFalse(match.getGateController().isOpening());
        tick(23);

        setState(BotMatch.State.COUNTDOWN);
        setCurrentRound(new BotRound(match, 2));
        match.getGateController().prepare();
        enterLive();
        assertTrue(match.getGateController().isOpening());
        tick(21);
        assertTrue(match.getGateController().isOpening());
        tick(1);
        assertFalse(match.getGateController().isOpening());
    }

    private void addSolidGate(GateAnimation animation) {
        arena.setGateAnimation(animation);
        BlockData[] blocks = {Material.STONE.createBlockData()};
        arena.getGates()
                .add(new Gate(
                        arena.getCuboid().getWorld(),
                        arena.getPosition1().getBlockX(),
                        arena.getPosition1().getBlockY() + 2,
                        arena.getPosition1().getBlockZ(),
                        arena.getPosition1().getBlockX(),
                        arena.getPosition1().getBlockY() + 2,
                        arena.getPosition1().getBlockZ(),
                        blocks));
    }

    private void enterLive() throws ReflectiveOperationException {
        Method method = BotMatch.class.getDeclaredMethod("enterLive");
        method.setAccessible(true);
        method.invoke(match);
    }

    private boolean isFightViewLive() throws ReflectiveOperationException {
        Method method = fightView.getClass().getDeclaredMethod("isLive");
        method.setAccessible(true);
        return (boolean) method.invoke(fightView);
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

    private void setCurrentRound(BotRound round) throws ReflectiveOperationException {
        Field field = BotMatch.class.getDeclaredField("currentRound");
        field.setAccessible(true);
        field.set(match, round);
    }
}

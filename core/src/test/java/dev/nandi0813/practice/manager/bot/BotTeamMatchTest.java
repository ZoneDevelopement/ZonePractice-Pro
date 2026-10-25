package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Event.Match.BotMatchEndEvent;
import dev.nandi0813.api.Interface.BotFightView;
import dev.nandi0813.api.Interface.BotOpponent;
import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestPlayer;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BotTeamMatchTest extends PluginTestBase {

    private static int bodyCounter;

    private BotManager manager;
    private BotMatch match;
    private Arena arena;
    private PlayerMock humanA;
    private PlayerMock humanB;
    private final List<PlayerMock> bodies = new ArrayList<>();
    private final List<BotIdentity.Token> tokens = new ArrayList<>();

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        humanA = join("TeamHumanA");
        humanB = join("TeamHumanB");
        manager = ZonePractice.getInstance().getBotManager();
        NormalLadder ladder = Fixtures.ladder("bot-team", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("bot-team", ladder);
        arena.setDeadZone(false);
        arena.getCuboid().getWorld().getChunkAt(arena.getPosition1()).load();
        UUID sessionId = UUID.randomUUID();
        match = new BotMatch(
                manager,
                List.of(humanA, humanB),
                ladder,
                arena,
                sessionId,
                2,
                3,
                null,
                new BotOptions("test", Map.of()),
                200,
                600);
        for (PlayerMock human : List.of(humanA, humanB)) {
            ProfileManager.getInstance().getProfile(human).setStatus(ProfileStatus.MATCH);
            human.teleport(arena.getPosition1());
        }
        setField("profileChangedToMatch", true);
        setField("state", BotMatch.State.LIVE);
        match.setStatus(MatchStatus.START);
        MatchManager matches = MatchManager.getInstance();
        matches.getMatches().put(match.getId(), match);
        matches.getLiveMatches().add(match);
        for (PlayerMock human : List.of(humanA, humanB)) {
            managerActive().put(human.getUniqueId(), match);
            matches.getPlayerMatches().put(human, match);
        }
        match.startNextRound();
        for (int i = 0; i < 4; i++) {
            PlayerMock body = new BodyPlayer(server, "TeamBody" + ++bodyCounter);
            server.addPlayer(body);
            tick(2);
            body.teleport(i == 0 ? arena.getPosition1() : arena.getPosition2());
            bodies.add(body);
        }
        // Managed players have no profile, so register the tokens after the last tick of the fixture.
        // BotIdentity.reserve refuses ids that already have a player, so the tokens are registered directly.
        for (int i = 0; i < 4; i++) {
            PlayerMock body = bodies.get(i);
            BotIdentity.Token token = new BotIdentity.Token(sessionId, body.getUniqueId(), 1);
            owners().put(token.playerId(), token);
            tokens.add(token);
            manager.bodySpawned(token.playerId(), match);
            hook(i, new TestOpponent(body), token);
        }
    }

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        MatchManager matches = MatchManager.getInstance();
        for (PlayerMock human : List.of(humanA, humanB)) {
            matches.getPlayerMatches().remove(human, match);
            managerActive().remove(human.getUniqueId(), match);
        }
        matches.getMatches().remove(match.getId(), match);
        matches.getLiveMatches().remove(match);
        for (BotIdentity.Token token : tokens) {
            BotIdentity.release(token);
            manager.bodyRemoved(token.playerId(), match);
        }
        for (PlayerMock body : bodies) {
            if (body.isOnline()) quit(body);
        }
        quit(humanB);
        quit(humanA);
    }

    @Test
    void slotsAreBuiltPerTeam() throws ReflectiveOperationException {
        List<?> slots = slots();
        assertEquals(4, slots.size());
        int team0 = 0;
        int team1 = 0;
        for (int i = 0; i < slots.size(); i++) {
            assertEquals(i + 1, slotField(slots.get(i), "index"));
            if ((int) slotField(slots.get(i), "team") == 0) team0++;
            else team1++;
        }
        assertEquals(1, team0);
        assertEquals(3, team1);
        assertEquals(match.getSessionId(), slotField(slots.get(1), "statsId"));
    }

    @Test
    void viewsListEnemiesAndAllies() throws ReflectiveOperationException {
        BotFightView filler = view(0);
        assertEquals(0, filler.getTeam());
        assertEquals(List.of(bodies.get(1), bodies.get(2), bodies.get(3)), filler.getEnemies());
        assertEquals(List.of(humanA, humanB), filler.getAllies());

        BotFightView enemy = view(1);
        assertEquals(1, enemy.getTeam());
        assertEquals(List.of(humanA, humanB, bodies.get(0)), enemy.getEnemies());
        assertEquals(List.of(bodies.get(2), bodies.get(3)), enemy.getAllies());
    }

    @Test
    void teammatesCannotDamageEachOther() {
        EntityDamageByEntityEvent friendly =
                new EntityDamageByEntityEvent(humanA, humanB, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 1.0);
        Bukkit.getPluginManager().callEvent(friendly);
        assertTrue(friendly.isCancelled());

        EntityDamageByEntityEvent hostile =
                new EntityDamageByEntityEvent(humanA, bodies.get(1), EntityDamageEvent.DamageCause.ENTITY_ATTACK, 1.0);
        Bukkit.getPluginManager().callEvent(hostile);
        assertFalse(hostile.isCancelled());
    }

    @Test
    void roundEndsOnlyWhenATeamIsWipedOut() throws ReflectiveOperationException {
        assertTrue(match.markRoundDeath(humanA.getUniqueId()));
        match.resolveRoundDeaths();
        assertEquals(BotMatch.State.LIVE, match.getState());
        assertTrue(match.getDeadThisRound().contains(humanA.getUniqueId()));
        tickUnmanaged(3);
        assertTrue(humanA.getAllowFlight());
        assertFalse(view(1).getEnemies().contains(humanA));
        assertEquals(0, match.getBotWins());

        assertTrue(match.markRoundDeath(humanB.getUniqueId()));
        assertTrue(match.markRoundDeath(tokens.get(0).playerId()));
        match.resolveRoundDeaths();
        assertEquals(BotMatch.State.ROUND_END, match.getState());
        assertEquals(1, match.getBotWins());
    }

    @Test
    void botDeathRemovesTheBodyForTheRound() throws ReflectiveOperationException {
        UUID deadId = tokens.get(2).playerId();
        assertTrue(match.markRoundDeath(deadId));
        match.resolveRoundDeaths();
        assertEquals(BotMatch.State.LIVE, match.getState());
        assertNull(slotField(slots().get(2), "actor"));
        Statistic statistic = match.getCurrentRound().getStatistics().get(slotField(slots().get(2), "statsId"));
        assertNotNull(statistic);
        assertTrue(statistic.isSet());
        assertEquals(3, match.getActors().size());
    }

    @Test
    void wipedBotTeamLosesBodiesAndSurvivorsIdleAtRoundEnd() throws ReflectiveOperationException {
        for (int i = 1; i <= 3; i++)
            assertTrue(match.markRoundDeath(tokens.get(i).playerId()));
        match.resolveRoundDeaths();
        assertEquals(BotMatch.State.ROUND_END, match.getState());
        for (int i = 1; i <= 3; i++) assertNull(slotField(slots().get(i), "actor"));

        TestOpponent survivor = (TestOpponent) slotField(slots().get(0), "actor");
        setField("roundEndTicks", 100);
        survivor.ticks = 0;
        survivor.idles = 0;
        // Runs the match tick directly: the scheduler would also fire the join tasks of the fixture bodies.
        for (int i = 0; i < 3; i++) match.run();
        assertEquals(0, survivor.ticks);
        assertTrue(survivor.idles > 0);
    }

    @Test
    void eliminatedHumanCannotDealOrTakeDamage() throws ReflectiveOperationException {
        assertTrue(match.markRoundDeath(humanA.getUniqueId()));
        match.resolveRoundDeaths();
        assertTrue(match.isEliminated(humanA.getUniqueId()));
        assertFalse(match.isEliminated(humanB.getUniqueId()));

        EntityDamageByEntityEvent outgoing =
                new EntityDamageByEntityEvent(humanA, bodies.get(1), EntityDamageEvent.DamageCause.ENTITY_ATTACK, 1.0);
        Bukkit.getPluginManager().callEvent(outgoing);
        assertTrue(outgoing.isCancelled());

        EntityDamageEvent incoming = new EntityDamageEvent(humanA, EntityDamageEvent.DamageCause.CUSTOM, 1.0);
        Bukkit.getPluginManager().callEvent(incoming);
        assertTrue(incoming.isCancelled());
    }

    @Test
    void crystalExplosionDamagesBotsLikeEnvironmentDamage() throws ReflectiveOperationException {
        EnderCrystal crystal = arena.getPosition1().getWorld().spawn(arena.getPosition1(), EnderCrystal.class);
        EntityDamageByEntityEvent enemy = new EntityDamageByEntityEvent(
                crystal, bodies.get(1), EntityDamageEvent.DamageCause.ENTITY_EXPLOSION, 1.0);
        Bukkit.getPluginManager().callEvent(enemy);
        assertFalse(enemy.isCancelled());

        EntityDamageByEntityEvent ally = new EntityDamageByEntityEvent(
                crystal, bodies.get(0), EntityDamageEvent.DamageCause.ENTITY_EXPLOSION, 1.0);
        Bukkit.getPluginManager().callEvent(ally);
        assertFalse(ally.isCancelled());

        assertTrue(match.markRoundDeath(humanA.getUniqueId()));
        match.resolveRoundDeaths();
        EntityDamageByEntityEvent eliminated =
                new EntityDamageByEntityEvent(crystal, humanA, EntityDamageEvent.DamageCause.ENTITY_EXPLOSION, 1.0);
        Bukkit.getPluginManager().callEvent(eliminated);
        assertTrue(eliminated.isCancelled());
        crystal.remove();
    }

    @Test
    void liveFightersCanBreakCrystalsInsideTheArenaButEliminatedOnesCannot() throws ReflectiveOperationException {
        EnderCrystal crystal = arena.getPosition1().getWorld().spawn(arena.getPosition1(), EnderCrystal.class);
        EntityDamageByEntityEvent body =
                new EntityDamageByEntityEvent(bodies.get(1), crystal, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 1.0);
        Bukkit.getPluginManager().callEvent(body);
        assertFalse(body.isCancelled());

        EntityDamageByEntityEvent human =
                new EntityDamageByEntityEvent(humanB, crystal, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 1.0);
        Bukkit.getPluginManager().callEvent(human);
        assertFalse(human.isCancelled());

        assertTrue(match.markRoundDeath(humanA.getUniqueId()));
        match.resolveRoundDeaths();
        EntityDamageByEntityEvent eliminated =
                new EntityDamageByEntityEvent(humanA, crystal, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 1.0);
        Bukkit.getPluginManager().callEvent(eliminated);
        assertTrue(eliminated.isCancelled());
        crystal.remove();
    }

    @Test
    void eliminatedHumanIsNotKnockedBack() throws ReflectiveOperationException {
        assertTrue(match.markRoundDeath(humanA.getUniqueId()));
        match.resolveRoundDeaths();
        EntityKnockbackEvent eliminated =
                new EntityKnockbackEvent(humanA, EntityKnockbackEvent.Cause.EXPLOSION, new Vector(0, 1, 0));
        Bukkit.getPluginManager().callEvent(eliminated);
        assertTrue(eliminated.isCancelled());

        EntityKnockbackEvent live =
                new EntityKnockbackEvent(humanB, EntityKnockbackEvent.Cause.EXPLOSION, new Vector(0, 1, 0));
        Bukkit.getPluginManager().callEvent(live);
        assertFalse(live.isCancelled());
    }

    @Test
    void closingALiveMatchFiresOneMatchEndEvent() throws ReflectiveOperationException {
        setField("startedLive", true);
        setField("humanWins", 2);
        setField("botWins", 1);
        List<BotMatchEndEvent> fired = new ArrayList<>();
        Listener listener = new Listener() {
            @EventHandler
            public void onEnd(BotMatchEndEvent event) {
                fired.add(event);
            }
        };
        Bukkit.getPluginManager().registerEvents(listener, ZonePractice.getInstance());
        try {
            match.close(false, BotPracticeResult.Reason.HUMAN_WIN);
        } finally {
            HandlerList.unregisterAll(listener);
        }
        assertEquals(1, fired.size());
        assertEquals(match, fired.get(0).getMatch());
        assertEquals(BotMatchEndEvent.Outcome.HUMAN_WIN, fired.get(0).getOutcome());
        assertEquals(2, fired.get(0).getHumanRounds());
        assertEquals(1, fired.get(0).getBotRounds());
    }

    @SuppressWarnings("unchecked")
    private static Map<UUID, BotIdentity.Token> owners() throws ReflectiveOperationException {
        Field field = BotIdentity.class.getDeclaredField("OWNERS");
        field.setAccessible(true);
        return (Map<UUID, BotIdentity.Token>) field.get(null);
    }

    private void tickUnmanaged(int ticks) throws ReflectiveOperationException {
        for (BotIdentity.Token token : tokens) owners().remove(token.playerId());
        tick(ticks);
        for (BotIdentity.Token token : tokens) owners().put(token.playerId(), token);
    }

    private BotFightView view(int slotIndex) {
        try {
            return (BotFightView) slotField(slots().get(slotIndex), "view");
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private List<?> slots() throws ReflectiveOperationException {
        Method method = BotMatch.class.getDeclaredMethod("getSlots");
        method.setAccessible(true);
        return (List<?>) method.invoke(match);
    }

    private static Object slotField(Object slot, String name) throws ReflectiveOperationException {
        Field field = slot.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(slot);
    }

    private void hook(int index, BotOpponent actor, BotIdentity.Token token) throws ReflectiveOperationException {
        Method method =
                BotMatch.class.getDeclaredMethod("setSlotActor", int.class, BotOpponent.class, BotIdentity.Token.class);
        method.setAccessible(true);
        method.invoke(match, index, actor, token);
    }

    private void setField(String name, Object value) throws ReflectiveOperationException {
        Field field = BotMatch.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(match, value);
    }

    @SuppressWarnings("unchecked")
    private Map<UUID, BotMatch> managerActive() throws ReflectiveOperationException {
        Field active = BotManager.class.getDeclaredField("active");
        active.setAccessible(true);
        return (Map<UUID, BotMatch>) active.get(manager);
    }

    private static final class BodyPlayer extends TestPlayer {
        private boolean removed;

        private BodyPlayer(ServerMock server, String name) {
            super(server, name);
        }

        @Override
        public boolean isValid() {
            return !removed && super.isValid();
        }
    }

    private static final class TestOpponent implements BotOpponent {
        private final PlayerMock player;
        private int ticks;
        private int idles;

        private TestOpponent(PlayerMock player) {
            this.player = player;
        }

        @Override
        public Player getPlayer() {
            return player;
        }

        @Override
        public void tick(BotFightView view) {
            ticks++;
        }

        @Override
        public void pause() {}

        @Override
        public void idle() {
            idles++;
        }

        @Override
        public void show(Player viewer) {}

        @Override
        public void hide(Player viewer) {}

        @Override
        public void remove() {
            // Dropping the body from the server lets the match see it as removed.
            try {
                owners().remove(player.getUniqueId());
            } catch (ReflectiveOperationException failure) {
                throw new IllegalStateException(failure);
            }
            player.disconnect();
            if (player instanceof BodyPlayer body) body.removed = true;
            server.unregisterEntity(player);
        }
    }
}

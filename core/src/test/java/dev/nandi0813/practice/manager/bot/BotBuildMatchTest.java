package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.BotFightView;
import dev.nandi0813.api.Interface.BotOpponent;
import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.testkit.Blocks;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestPlayer;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

@Tag("plugin")
class BotBuildMatchTest extends PluginTestBase {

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
        humanA = join("BuildHumanA");
        humanB = join("BuildHumanB");
        manager = ZonePractice.getInstance().getBotManager();
        NormalLadder ladder = Fixtures.ladder("bot-build", LadderType.BUILD, WeightClassType.UNRANKED);
        arena = Fixtures.buildArena("bot-build", ladder);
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
            PlayerMock body = new BodyPlayer(server, "BuildBody" + ++bodyCounter);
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
    void bodyBlocksAreTrackedAndRolledBack() throws ReflectiveOperationException {
        PlayerMock body = bodies.get(1);
        Location inside = arena.getPosition1().clone().add(2, 1, 3);
        Location outside = arena.getPosition1().clone().add(60, 0, 0);

        match.getCurrentRound().setRoundStatus(RoundStatus.LIVE);
        assertTrue(match.isBuild());
        assertNotNull(match.getCurrentStat(body));

        BlockPlaceEvent placed = Blocks.place(body, Material.STONE, inside);
        assertFalse(placed.isCancelled(), "body placement inside the cuboid allowed");
        assertEquals(Material.STONE, inside.getBlock().getType());

        BlockPlaceEvent rejected = Blocks.place(body, Material.STONE, outside);
        assertTrue(rejected.isCancelled(), "body placement outside the cuboid cancelled");

        Method reset = BotMatch.class.getDeclaredMethod("resetForNextRound");
        reset.setAccessible(true);
        reset.invoke(match);
        assertEquals(Material.AIR, inside.getBlock().getType(), "body block rolled back between rounds");
    }

    @SuppressWarnings("unchecked")
    private static Map<UUID, BotIdentity.Token> owners() throws ReflectiveOperationException {
        Field field = BotIdentity.class.getDeclaredField("OWNERS");
        field.setAccessible(true);
        return (Map<UUID, BotIdentity.Token>) field.get(null);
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

    private record TestOpponent(PlayerMock player) implements BotOpponent {
        @Override
        public Player getPlayer() {
            return player;
        }

        @Override
        public void tick(BotFightView view) {}

        @Override
        public void pause() {}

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

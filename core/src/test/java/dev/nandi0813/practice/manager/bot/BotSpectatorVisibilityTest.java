package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.BotFightView;
import dev.nandi0813.api.Interface.BotOpponent;
import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.gui.guis.SpectatorMenuGui;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestPlayer;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BotSpectatorVisibilityTest extends PluginTestBase {

    private static int bodyCounter;
    private BotManager manager;
    private Arena arena;
    private PlayerMock firstFighter;
    private PlayerMock secondFighter;
    private PlayerMock spectator;
    private PlayerMock lobbyTwo;
    private final List<BotMatch> matches = new ArrayList<>();
    private final List<PlayerMock> bodies = new ArrayList<>();
    private final List<BotIdentity.Token> tokens = new ArrayList<>();

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        firstFighter = join("BotVisFirst");
        secondFighter = join("BotVisSecond");
        spectator = join("BotVisSpectator");
        lobbyTwo = join("BotVisLobbyTwo");
        manager = ZonePractice.getInstance().getBotManager();
        var ladder = Fixtures.ladder("bot-vis", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("bot-vis", ladder);
        arena.setDeadZone(false);
        arena.getCuboid().getWorld().getChunkAt(arena.getPosition1()).load();
        startMatch(firstFighter, ladder, UUID.randomUUID());
        startMatch(secondFighter, ladder, UUID.randomUUID());
        registerBody(0);
        registerBody(1);
        enterLive(matches.get(0));
        enterLive(matches.get(1));
    }

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        for (BotMatch match : matches) {
            if (match.getState() != BotMatch.State.CLOSED) match.endMatch();
            if (match.getTicker() != null) match.getTicker().cancel();
        }
        tick(1);
        for (BotIdentity.Token token : tokens) {
            owners().remove(token.playerId(), token);
            BotIdentity.release(token);
            manager.bodyRemoved(token.playerId(), matches.get(tokenIndex(token)));
        }
        for (PlayerMock body : bodies) {
            if (body.isOnline()) {
                if (body instanceof BodyPlayer fixtureBody) fixtureBody.removed = true;
                body.disconnect();
                server.unregisterEntity(body);
            }
        }
        for (PlayerMock player : List.of(lobbyTwo, spectator, secondFighter, firstFighter)) {
            if (player.isOnline()) quit(player);
        }
    }

    @Test
    void startupHidesOutsidersAndOtherMatch() {
        assertFalse(firstFighter.canSee(spectator));
        assertFalse(firstFighter.canSee(lobbyTwo));
        assertFalse(firstFighter.canSee(secondFighter));
        assertFalse(firstFighter.canSee(bodies.get(1)));
        assertTrue(firstFighter.canSee(firstFighter));
        PlayerHider.getInstance().showPlayer(firstFighter, bodies.get(0));
        assertTrue(firstFighter.canSee(bodies.get(0)));
    }

    @Test
    void liveMatchAppearsAndGuiClickStartsSpectating() {
        BotMatch match = matches.get(0);
        SpectatorMenuGui gui = spectatorMenu();
        assertTrue(gui.getIcons().containsValue(match));
        gui.open(spectator, 1);
        tick(2);
        ItemStack icon = gui.getIcons().entrySet().stream()
                .filter(entry -> entry.getValue() == match)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow();
        int slot = gui.getGui().get(1).first(icon);
        PlayerHider.getInstance().showPlayer(firstFighter, spectator);
        InventoryClickEvent event = new InventoryClickEvent(
                spectator.getOpenInventory(),
                InventoryType.SlotType.CONTAINER,
                slot,
                ClickType.LEFT,
                InventoryAction.PICKUP_ALL);
        Bukkit.getPluginManager().callEvent(event);
        assertSame(match, SpectatorManager.getInstance().getSpectators().get(spectator));
        assertTrue(match.getSpectators().contains(spectator));
        assertEquals(
                ProfileStatus.SPECTATE,
                ProfileManager.getInstance().getProfile(spectator).getStatus());
        assertTrue(spectator.canSee(firstFighter));
        assertTrue(spectator.canSee(bodies.get(0)));
        assertFalse(spectator.canSee(secondFighter));
        assertFalse(firstFighter.canSee(spectator));
        match.endMatch();
        assertFalse(match.getSpectators().contains(spectator));
        assertNull(SpectatorManager.getInstance().getSpectators().get(spectator));
        assertFalse(MatchManager.getInstance().getLiveMatches().contains(match));
        assertFalse(MatchManager.getInstance().getMatches().containsValue(match));
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsValue(match));
        assertNull(manager.getMatch(firstFighter.getUniqueId()));
    }

    @Test
    void liveBodyIsSpectatorTarget() {
        assertTrue(matches.get(0).getSpectatorTargets().contains(bodies.get(0)));
    }

    @Test
    void closedMatchDisappearsWithoutSpectators() {
        BotMatch ending = matches.get(1);
        ending.endMatch();
        assertFalse(spectatorMenu().getIcons().containsValue(ending));
        assertFalse(MatchManager.getInstance().getLiveMatches().contains(ending));
        assertFalse(MatchManager.getInstance().getMatches().containsValue(ending));
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsValue(ending));
        assertNull(manager.getMatch(secondFighter.getUniqueId()));
    }

    private void startMatch(
            PlayerMock human,
            dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder ladder,
            UUID session)
            throws ReflectiveOperationException {
        BotMatch match = new BotMatch(
                manager, human, ladder, arena, session, 1, null, new BotOptions("test", Map.of()), 200, 600);
        managerActive().put(human.getUniqueId(), match);
        matches.add(match);
        match.startMatch();
        assertEquals(MatchStatus.START, match.getStatus());
        match.getTicker().cancel();
    }

    private void registerBody(int index) throws ReflectiveOperationException {
        PlayerMock body = new BodyPlayer(server, "BotVisBody" + ++bodyCounter);
        server.addPlayer(body);
        tick(2);
        bodies.add(body);
        BotMatch match = matches.get(index);
        BotIdentity.Token token = new BotIdentity.Token(match.getSessionId(), body.getUniqueId(), 1);
        owners().put(token.playerId(), token);
        tokens.add(token);
        manager.bodySpawned(token.playerId(), match);
        TestOpponent actor = new TestOpponent(body);
        hook(match, actor, token);
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer == match.getHuman()) actor.show(viewer);
            else actor.hide(viewer);
        }
    }

    private static void enterLive(BotMatch match) throws ReflectiveOperationException {
        Method method = BotMatch.class.getDeclaredMethod("enterLive");
        method.setAccessible(true);
        method.invoke(match);
    }

    private static SpectatorMenuGui spectatorMenu() {
        return SpectatorManager.getInstance().getSpectatorMenuGui();
    }

    private int tokenIndex(BotIdentity.Token token) {
        return tokens.indexOf(token);
    }

    private static void hook(BotMatch match, BotOpponent actor, BotIdentity.Token token)
            throws ReflectiveOperationException {
        Method method =
                BotMatch.class.getDeclaredMethod("setSlotActor", int.class, BotOpponent.class, BotIdentity.Token.class);
        method.setAccessible(true);
        method.invoke(match, 0, actor, token);
    }

    @SuppressWarnings("unchecked")
    private static Map<UUID, BotIdentity.Token> owners() throws ReflectiveOperationException {
        Field field = BotIdentity.class.getDeclaredField("OWNERS");
        field.setAccessible(true);
        return (Map<UUID, BotIdentity.Token>) field.get(null);
    }

    @SuppressWarnings("unchecked")
    private Map<UUID, BotMatch> managerActive() throws ReflectiveOperationException {
        Field field = BotManager.class.getDeclaredField("active");
        field.setAccessible(true);
        return (Map<UUID, BotMatch>) field.get(manager);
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

        private TestOpponent(PlayerMock player) {
            this.player = player;
        }

        @Override
        public Player getPlayer() {
            return player;
        }

        @Override
        public void tick(BotFightView view) {}

        @Override
        public void pause() {}

        @Override
        public void idle() {}

        @Override
        public void show(Player viewer) {
            viewer.showPlayer(plugin, player);
        }

        @Override
        public void hide(Player viewer) {
            viewer.hidePlayer(plugin, player);
        }

        @Override
        public void remove() {
            try {
                owners().remove(player.getUniqueId());
            } catch (ReflectiveOperationException failure) {
                throw new IllegalStateException(failure);
            }
            if (player instanceof BodyPlayer body) body.removed = true;
            player.disconnect();
            server.unregisterEntity(player);
        }
    }
}

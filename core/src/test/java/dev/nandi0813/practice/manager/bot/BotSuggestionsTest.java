package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Event.Match.MatchRoundStartEvent;
import dev.nandi0813.api.Interface.BotFightView;
import dev.nandi0813.api.Interface.BotOpponent;
import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.api.Interface.BotProvider;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.api.BotRegistryImpl;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.border.ShrinkingBorder;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.gui.guis.selectors.LadderSelectorGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.nametag.NametagManager;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestPlayer;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BotSuggestionsTest extends PluginTestBase {

    private BotManager manager;
    private Player player;
    private NormalLadder ladder;
    private Arena arena;
    private SpawningProvider provider;
    private BotMatch match;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        player = join("BotSuggestHuman");
        manager = ZonePractice.getInstance().getBotManager();
        ladder = Fixtures.ladder("bot-suggest", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("bot-suggest", ladder);
        // In production the bot arena lease loads the arena and the chunk ring around it before spawning.
        World world = arena.getCuboid().getWorld();
        for (int cx = (arena.getCuboid().getLowerX() >> 4) - 1;
                cx <= (arena.getCuboid().getUpperX() >> 4) + 1;
                cx++)
            for (int cz = (arena.getCuboid().getLowerZ() >> 4) - 1;
                    cz <= (arena.getCuboid().getUpperZ() >> 4) + 1;
                    cz++) world.getChunkAt(cx, cz);
        arena.setDeadZone(false);
        provider = new SpawningProvider();
        BotRegistryImpl.getInstance().register(plugin, provider);
    }

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        if (match != null) {
            if (match.getState() != BotMatch.State.CLOSED) match.close(false);
            if (match.getTicker() != null) match.getTicker().cancel();
            activeMatches().remove(player.getUniqueId(), match);
        }
        BotRegistryImpl.getInstance().unregister(provider);
    }

    @Test
    void staticBorderRunsWhileLiveAndStopsOnClose() throws ReflectiveOperationException {
        arena.setStaticBorder(true);
        newMatch();
        assertNull(match.getCurrentRound().getBorder());

        enterLive();
        assertEquals(BotMatch.State.LIVE, match.getState());
        assertNotNull(match.getCurrentRound().getBorder());

        var round = match.getCurrentRound();
        match.close(false);
        assertNull(round.getBorder());
    }

    @Test
    void noBorderWhenStaticBorderIsOff() throws ReflectiveOperationException {
        arena.setStaticBorder(false);
        newMatch();

        enterLive();
        assertEquals(BotMatch.State.LIVE, match.getState());
        assertNull(match.getCurrentRound().getBorder());
    }

    @Test
    void healthBelowNameAddsAndRemovesBotBody() throws ReflectiveOperationException {
        ladder.setHealthBelowName(true);
        startSpawningMatch();
        UUID bodyId = awaitBody();
        assertTrue(NametagManager.getInstance().isBelowNameUser(bodyId));

        match.close(false);
        assertFalse(NametagManager.getInstance().isBelowNameUser(bodyId));
    }

    @Test
    void healthBelowNameOffNeverTracksBotBody() throws ReflectiveOperationException {
        ladder.setHealthBelowName(false);
        startSpawningMatch();
        UUID bodyId = awaitBody();
        assertFalse(NametagManager.getInstance().isBelowNameUser(bodyId));
    }

    @Test
    void staticBorderBlocksBotBodyMoves() throws ReflectiveOperationException {
        arena.setStaticBorder(true);
        Player body = startLiveMatch();
        Location inside = arena.getPosition1().clone();

        PlayerMoveEvent leaving =
                new PlayerMoveEvent(body, inside, inside.clone().add(40, 0, 0));
        Bukkit.getPluginManager().callEvent(leaving);
        assertTrue(leaving.isCancelled());

        PlayerMoveEvent staying =
                new PlayerMoveEvent(body, inside, inside.clone().add(1, 0, 0));
        Bukkit.getPluginManager().callEvent(staying);
        assertFalse(staying.isCancelled());
    }

    @Test
    void staticBorderPullsBodyBackInside() throws ReflectiveOperationException {
        arena.setStaticBorder(true);
        Player body = startLiveMatch();
        body.teleport(arena.getPosition1().clone().add(40, 0, 0));
        tick(2);

        ShrinkingBorder border = match.getCurrentRound().getBorder();
        assertNull(border.clampInside(body.getLocation()));
    }

    @Test
    void staticBorderClampsPointsBackInsideAndStopsWithTheRound() throws ReflectiveOperationException {
        arena.setStaticBorder(true);
        startLiveMatch();
        ShrinkingBorder border = match.getCurrentRound().getBorder();
        Location inside = arena.getPosition1().clone();
        assertNull(border.clampInside(inside));

        Location outside = inside.clone().add(40, 0, 0);
        Location clamped = border.clampInside(outside);
        assertNotNull(clamped);
        assertTrue(clamped.getX() < outside.getX());
        assertEquals(outside.getZ(), clamped.getZ());
        assertEquals(outside.getY(), clamped.getY());

        match.close(false);
        assertNull(border.clampInside(outside));
    }

    @Test
    void botSelectorHidesLaddersWithoutBotType() {
        ladder.getMatchTypes().add(MatchType.BOT);
        ladder.setDisplayName("suggest-bot-ladder");
        NormalLadder plain = Fixtures.ladder("suggest-plain-ladder", LadderType.BASIC, WeightClassType.UNRANKED);
        plain.setDisplayName("suggest-plain-ladder");

        LadderSelectorGui botGui = new LadderSelectorGui(
                ProfileManager.getInstance().getProfile(join("BotSuggestSelector")), MatchType.BOT);
        assertTrue(hasItem(botGui.getGui().get(1), ladder.getDisplayName()));
        assertFalse(hasItem(botGui.getGui().get(1), plain.getDisplayName()));
    }

    @Test
    void liveRoundFiresMatchRoundStartOnce() throws ReflectiveOperationException {
        List<MatchRoundStartEvent> fired = new ArrayList<>();
        Listener listener = new Listener() {
            @EventHandler
            public void onRoundStart(MatchRoundStartEvent event) {
                if (event.getMatch() == match) fired.add(event);
            }
        };
        Bukkit.getPluginManager().registerEvents(listener, ZonePractice.getInstance());
        try {
            startLiveMatch();
        } finally {
            HandlerList.unregisterAll(listener);
        }
        assertEquals(1, fired.size());
        assertEquals(1, fired.get(0).getRound());
    }

    private void newMatch() throws ReflectiveOperationException {
        match = new BotMatch(
                manager, player, ladder, arena, UUID.randomUUID(), 1, null, new BotOptions("test", Map.of()), 200, 600);
        activeMatches().put(player.getUniqueId(), match);
        match.startNextRound();
    }

    // Starts the match through the real spawn path; the ticker keeps running so the round spawns its bodies.
    private void startSpawningMatch() throws ReflectiveOperationException {
        prepareSpawnFloor();
        match = new BotMatch(
                manager,
                player,
                ladder,
                arena,
                UUID.randomUUID(),
                1,
                provider,
                new BotOptions("test", Map.of()),
                200,
                600);
        activeMatches().put(player.getUniqueId(), match);
        match.startMatch();
    }

    private UUID awaitBody() {
        tickUntil(() -> !provider.spawned.isEmpty(), 400, "bot body spawned");
        return provider.spawned.getFirst();
    }

    // Spawns the body and waits for the start countdown, so the match is live with its body in place.
    private Player startLiveMatch() throws ReflectiveOperationException {
        startSpawningMatch();
        UUID bodyId = awaitBody();
        tickUntil(() -> match.getState() == BotMatch.State.LIVE, 400, "match live");
        return Bukkit.getPlayer(bodyId);
    }

    // Both spawns need solid ground and free space above them to pass the spawn check.
    private void prepareSpawnFloor() {
        for (Location position : List.of(arena.getPosition1(), arena.getPosition2())) {
            Location feet = position.clone();
            feet.getBlock().setType(Material.AIR);
            feet.clone().add(0, 1, 0).getBlock().setType(Material.AIR);
            feet.clone().subtract(0, 1, 0).getBlock().setType(Material.STONE);
        }
    }

    private void enterLive() throws ReflectiveOperationException {
        setState(BotMatch.State.COUNTDOWN);
        Method method = BotMatch.class.getDeclaredMethod("enterLive");
        method.setAccessible(true);
        method.invoke(match);
    }

    private void setState(BotMatch.State state) throws ReflectiveOperationException {
        Field field = BotMatch.class.getDeclaredField("state");
        field.setAccessible(true);
        field.set(match, state);
    }

    @SuppressWarnings("unchecked")
    private Map<UUID, BotMatch> activeMatches() throws ReflectiveOperationException {
        Field field = BotManager.class.getDeclaredField("active");
        field.setAccessible(true);
        return (Map<UUID, BotMatch>) field.get(manager);
    }

    private static boolean hasItem(org.bukkit.inventory.Inventory inventory, String displayName) {
        return Arrays.stream(inventory.getContents())
                .anyMatch(item ->
                        item != null && item.getItemMeta().getDisplayName().contains(displayName));
    }

    private static final class SpawningProvider implements BotProvider {

        private final List<UUID> spawned = new ArrayList<>();

        @Override
        public String getId() {
            return "test-spawning";
        }

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public String getUnavailableReason() {
            return null;
        }

        @Override
        public BotOptions getDefaultOptions() {
            return new BotOptions("Test", Map.of());
        }

        @Override
        public String getSetupCommand() {
            return "botpractice";
        }

        @Override
        public boolean isSupportedItem(ItemStack item) {
            return true;
        }

        @Override
        public BotOpponent spawn(UUID entityId, Location location, BotOptions options) {
            BodyPlayer body = new BodyPlayer(server, "BotSuggestBody" + spawned.size(), entityId);
            server.addPlayer(body);
            body.teleport(location);
            spawned.add(entityId);
            return new TestOpponent(body);
        }
    }

    private static final class BodyPlayer extends TestPlayer {
        private boolean removed;

        private BodyPlayer(ServerMock server, String name, UUID uuid) {
            super(server, name, uuid);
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
            if (player instanceof BodyPlayer body) body.removed = true;
            player.disconnect();
            server.unregisterEntity(player);
        }
    }
}

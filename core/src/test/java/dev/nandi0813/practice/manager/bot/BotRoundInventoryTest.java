package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.BotOpponent;
import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BotRoundInventoryTest extends PluginTestBase {

    private BotManager manager;
    private BotMatch match;
    private PlayerMock human;
    private PlayerMock body;
    private Profile profile;
    private Object oldRetention;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        human = join("BotInventoryHuman");
        body = join("BotInventoryBody");
        manager = ZonePractice.getInstance().getBotManager();
        NormalLadder ladder = Fixtures.ladder("bot-inventory", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("bot-inventory", ladder);
        match = new BotMatch(
                manager, human, ladder, arena, UUID.randomUUID(), 2, null, new BotOptions("test", Map.of()), 200, 600);
        profile = ProfileManager.getInstance().getProfile(human);
        profile.setStatus(ProfileStatus.MATCH);
        setField(BotMatch.class, match, "profileChangedToMatch", true);
        setField(BotMatch.class, match, "state", BotMatch.State.LIVE);
        match.setStatus(MatchStatus.START);
        managerActive().put(human.getUniqueId(), match);
        MatchManager matches = MatchManager.getInstance();
        matches.getMatches().put(match.getId(), match);
        matches.getLiveMatches().add(match);
        matches.getPlayerMatches().put(human, match);
        match.startNextRound();
        setActor(body);
        oldRetention = ConfigManager.getConfig().get("MATCH-SETTINGS.MATCH-STATISTIC.REMOVE-AFTER");
    }

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        MatchManager matches = MatchManager.getInstance();
        if (match != null) {
            matches.getPlayerMatches().remove(human, match);
            matches.getMatches().remove(match.getId(), match);
            matches.getLiveMatches().remove(match);
            managerActive().remove(human.getUniqueId(), match);
        }
        ConfigManager.getConfig().set("MATCH-SETTINGS.MATCH-STATISTIC.REMOVE-AFTER", oldRetention);
        quit(body);
        quit(human);
    }

    @Test
    void completedRoundsKeepInventoryLinksAndExpireAfterRetention() throws ReflectiveOperationException {
        human.getInventory().setItem(0, new ItemStack(Material.DIAMOND));
        body.getInventory().setItem(0, new ItemStack(Material.IRON_INGOT));
        assertTrue(match.finishRound(false));

        Statistic humanStats = match.getCurrentRound()
                .getStatistics()
                .get(ProfileManager.getInstance().getUuids().get(human));
        Statistic botStats = match.getCurrentRound().getStatistics().get(match.getSessionId());
        assertEquals(Material.DIAMOND, humanStats.getEndInventory()[0].getType());
        ItemStack capturedBodyItem = body.getInventory().getItem(0);
        assertNotSame(capturedBodyItem, botStats.getEndInventory()[0]);
        capturedBodyItem.setType(Material.DIRT);
        assertEquals(Material.IRON_INGOT, botStats.getEndInventory()[0].getType());
        assertEquals(0, humanStats.getEndHeart());
        assertTrue(botStats.isSet());
        assertTrue(match.getMatchStatsGuis().containsKey(match.getSessionId()));
        assertTrue(match.getMatchStatsGuis()
                .containsKey(ProfileManager.getInstance().getUuids().get(human)));

        java.util.List<String> commands = new java.util.ArrayList<>();
        Component message;
        while ((message = human.nextComponentMessage()) != null) commands.addAll(clickCommands(message));
        assertTrue(commands.contains("/matchinv " + match.getId() + " "
                + ProfileManager.getInstance().getUuids().get(human) + " 1"));
        assertTrue(commands.contains("/matchinv " + match.getId() + " " + match.getSessionId() + " 1"));
        assertTrue(server.dispatchCommand(human, "matchinv " + match.getId() + " " + match.getSessionId() + " 1"));
        tick(2);
        assertEquals(
                match.getMatchStatsGuis().get(match.getSessionId()).getGui().get(1),
                human.getOpenInventory().getTopInventory());
        Inventory blockedInventory = Bukkit.createInventory(null, 9);
        human.openInventory(blockedInventory);
        assertTrue(human.getOpenInventory().getTopInventory() != blockedInventory);
        assertTrue(server.dispatchCommand(
                human,
                "matchinv " + match.getId() + " "
                        + ProfileManager.getInstance().getUuids().get(human) + " 1"));
        tick(2);
        assertEquals(
                match.getMatchStatsGuis()
                        .get(ProfileManager.getInstance().getUuids().get(human))
                        .getGui()
                        .get(1),
                human.getOpenInventory().getTopInventory());

        setField(BotMatch.class, match, "state", BotMatch.State.LIVE);
        match.startNextRound();
        PlayerMock replacementBody = join("BotInventoryReplacement");
        setActor(replacementBody);
        human.getInventory().setItem(0, new ItemStack(Material.GOLD_INGOT));
        replacementBody.getInventory().setItem(0, new ItemStack(Material.GOLD_NUGGET));
        assertTrue(match.finishRound(true));
        assertEquals(Material.DIAMOND, humanStats.getEndInventory()[0].getType());
        assertEquals(Material.IRON_INGOT, botStats.getEndInventory()[0].getType());
        assertTrue(match.getMatchStatsGuis().get(match.getSessionId()).getGui().containsKey(2));

        Method finishRound = BotMatch.class.getDeclaredMethod(
                "finishRound",
                Class.forName("dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch$RoundOutcome"));
        finishRound.setAccessible(true);
        Object draw = java.util.Arrays.stream(finishRound.getParameterTypes()[0].getEnumConstants())
                .filter(value -> value.toString().equals("DRAW"))
                .findFirst()
                .orElseThrow();
        setField(BotMatch.class, match, "state", BotMatch.State.LIVE);
        match.startNextRound();
        setActor(replacementBody);
        finishRound.invoke(match, draw);
        Statistic drawHumanStats = match.getCurrentRound()
                .getStatistics()
                .get(ProfileManager.getInstance().getUuids().get(human));
        Statistic drawBotStats = match.getCurrentRound().getStatistics().get(match.getSessionId());
        assertEquals(0, drawHumanStats.getEndHeart());
        assertEquals(0, drawBotStats.getEndHeart());

        ConfigManager.getConfig().set("MATCH-SETTINGS.MATCH-STATISTIC.REMOVE-AFTER", 1);
        setActor(null);
        match.endMatch();
        assertEquals(BotMatch.State.CLOSED, match.getState());
        assertTrue(MatchManager.getInstance().getMatches().containsKey(match.getId()));
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(human));
        assertFalse(MatchManager.getInstance().getLiveMatches().contains(match));
        tick(21);
        assertFalse(MatchManager.getInstance().getMatches().containsKey(match.getId()));
        quit(replacementBody);
    }

    @Test
    void unfinishedRoundWithoutInventoryPagesIsNotRetained() throws ReflectiveOperationException {
        setActor(null);
        setField(BotMatch.class, match, "state", BotMatch.State.FINISHING);
        Method retryClose = BotMatch.class.getDeclaredMethod("retryClose");
        retryClose.setAccessible(true);
        retryClose.invoke(match);
        assertEquals(BotMatch.State.CLOSED, match.getState());
        assertFalse(MatchManager.getInstance().getMatches().containsKey(match.getId()));
        assertTrue(match.getRounds().isEmpty());
        assertTrue(match.getMatchStatsGuis().isEmpty());
    }

    private void setActor(PlayerMock player) throws ReflectiveOperationException {
        Method hook = BotMatch.class.getDeclaredMethod(
                "setSlotActor",
                int.class,
                BotOpponent.class,
                dev.nandi0813.practice.manager.bot.BotIdentity.Token.class);
        hook.setAccessible(true);
        hook.invoke(match, 0, player == null ? null : new TestOpponent(player), null);
    }

    private Map<UUID, BotMatch> managerActive() throws ReflectiveOperationException {
        Field active = BotManager.class.getDeclaredField("active");
        active.setAccessible(true);
        return (Map<UUID, BotMatch>) active.get(manager);
    }

    private static void setField(Class<?> owner, Object target, String name, Object value)
            throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static java.util.List<String> clickCommands(Component component) {
        java.util.List<String> commands = new java.util.ArrayList<>();
        collectCommands(component, commands);
        return commands;
    }

    private static void collectCommands(Component component, java.util.List<String> commands) {
        ClickEvent click = component.clickEvent();
        if (click != null && click.action() == ClickEvent.Action.RUN_COMMAND) commands.add(click.value());
        component.children().forEach(child -> collectCommands(child, commands));
    }

    private record TestOpponent(PlayerMock player) implements BotOpponent {
        @Override
        public Player getPlayer() {
            return player;
        }

        @Override
        public void tick(dev.nandi0813.api.Interface.BotFightView view) {}

        @Override
        public void pause() {}

        @Override
        public void show(Player viewer) {}

        @Override
        public void hide(Player viewer) {}

        @Override
        public void remove() {}
    }
}

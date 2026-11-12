package dev.nandi0813.practice.listener;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.command.privatemessage.PrivateMessageCommand;
import dev.nandi0813.practice.command.singlecommands.LeaveCommand;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.command.defaults.BukkitCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class PlayerCommandPreprocessTest extends PluginTestBase {

    private static LeaveCommand leaveCommand;
    private static PrivateMessageCommand privateMessageCommand;
    private static Duel leaveTestDuel;

    private final List<PlayerMock> players = new ArrayList<>();
    private String savedConfig;

    @BeforeAll
    static void registerCommands() {
        leaveCommand = new LeaveCommand();
        server.getCommandMap().register("leave", leaveCommand);
        privateMessageCommand = new PrivateMessageCommand("zpp-test-message", new String[0]) {
            @Override
            public void executeCommand(CommandSender sender, String label, String[] args) {}

            @Override
            public List<String> onTabComplete(CommandSender sender, String[] args) {
                return List.of();
            }
        };
        server.getCommandMap().register("zpp-test", privateMessageCommand);
    }

    @BeforeEach
    void enableWhitelist() {
        YamlConfiguration config = ConfigManager.getConfig();
        savedConfig = config.saveToString();
        config.set("COMMAND-FILTER.ENABLED", true);
        config.set("COMMAND-FILTER.MODE", "WHITELIST");
        config.set("COMMAND-FILTER.COMMANDS", List.of());
        config.set("MATCH-SETTINGS.LEAVE-COMMAND.ENABLED", true);
    }

    @AfterEach
    void cleanup() throws Exception {
        if (leaveTestDuel != null) {
            for (PlayerMock player : players) {
                if (player.isOnline()) quit(player);
            }
            tickUntil(() -> leaveTestDuel.getArena().isAvailable(), 600, "leave test arena available");
            LadderManager.getInstance().getLadders().remove(leaveTestDuel.getLadder());
            ArenaManager.getInstance().getArenaList().remove(leaveTestDuel.getArena());
            leaveTestDuel = null;
        }
        for (PlayerMock player : players) {
            Profile profile = ProfileManager.getInstance().getProfile(player);
            if (profile != null && profile.getStatus() == ProfileStatus.MATCH) {
                profile.setStatus(ProfileStatus.LOBBY);
            }
            if (player.isOnline()) quit(player);
        }
        players.clear();
        ConfigManager.getConfig().loadFromString(savedConfig);
    }

    @Test
    void whitelistsDynamicallyRegisteredLeaveAliasesForNonOpPlayers() {
        PlayerMock player = inMatchStatus("LeaveWhitelist");

        assertFalse(player.isOp());
        assertFalse(player.hasPermission("zpp.bypass.commands"));
        assertAllowed(player, "/leave");
        assertAllowed(player, "/LEAVE");
        assertAllowed(player, "/leave:leave");
    }

    @Test
    void whitelistsPrivateMessageCommandWhileInMatch() {
        PlayerMock player = inMatchStatus("MessageWhitelist");

        assertAllowed(player, "/zpp-test-message");
    }

    @Test
    void foreignCommandWithSameNameIsNotWhitelisted() {
        PlayerMock player = inMatchStatus("ForeignLeave");
        BukkitCommand foreignLeave = new BukkitCommand("leave") {
            @Override
            public boolean execute(CommandSender sender, String commandLabel, String[] args) {
                return true;
            }
        };
        server.getCommandMap().register("foreign", foreignLeave);

        assertBlocked(player, "/foreign:leave");
    }

    @Test
    void explicitBlacklistStillBlocksBothLeaveForms() {
        PlayerMock player = inMatchStatus("LeaveBlacklist");
        ConfigManager.getConfig().set("COMMAND-FILTER.MODE", "BLACKLIST");
        ConfigManager.getConfig().set("COMMAND-FILTER.COMMANDS", List.of("leave"));

        assertBlocked(player, "/leave");
        assertBlocked(player, "/leave:leave");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void leaveCommandRespectsUnrankedAndRankedRestrictions(boolean ranked) {
        NormalLadder ladder =
                Fixtures.ladder("LeaveFilter" + ranked, LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        Arena arena = Fixtures.arena("LeaveFilterArena" + ranked, ladder);
        PlayerMock first = joined("LeaveFilterA" + ranked);
        PlayerMock second = joined("LeaveFilterB" + ranked);
        Duel duel = new Duel(ladder, arena, List.of(first, second), ranked, 1);
        leaveTestDuel = duel;

        duel.startMatch();
        tickUntil(() -> duel.getStatus() == MatchStatus.LIVE, 300, "duel live");

        PlayerCommandPreprocessEvent event = fire(first, "/leave");
        assertFalse(event.isCancelled(), "whitelisted leave command passes the fight filter");
        assertSame(leaveCommand, server.getCommandMap().getCommand("leave"), "leave command is registered");
        assertTrue(ProfileManager.getInstance().getProfile(first).getStatus() == ProfileStatus.MATCH);
        assertFalse(first.hasPermission("zpp.bypass.commands"));
        assertTrue(ConfigManager.getBoolean("MATCH-SETTINGS.LEAVE-COMMAND.WEIGHT-CLASS.UNRANKED"));
        assertSame(duel, MatchManager.getInstance().getLiveMatchByPlayer(first), "player match lookup");
        assertTrue(server.getCommandMap().dispatch(first, "leave"), "leave command dispatched");

        if (ranked) {
            assertTrue(duel.getPlayers().contains(first), "ranked leave remains restricted by default");
        } else {
            assertFalse(duel.getPlayers().contains(first), "unranked leave is allowed by default");
        }
    }

    private PlayerMock inMatchStatus(String name) {
        PlayerMock player = joined(name);
        ProfileManager.getInstance().getProfile(player).setStatus(ProfileStatus.MATCH);
        return player;
    }

    private PlayerMock joined(String name) {
        PlayerMock player = join(name);
        player.setOp(false);
        players.add(player);
        return player;
    }

    private static void assertAllowed(PlayerMock player, String message) {
        assertFalse(fire(player, message).isCancelled(), message + " should be whitelisted");
    }

    private static void assertBlocked(PlayerMock player, String message) {
        assertTrue(fire(player, message).isCancelled(), message + " should be blocked");
    }

    private static PlayerCommandPreprocessEvent fire(PlayerMock player, String message) {
        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(player, message);
        server.getPluginManager().callEvent(event);
        return event;
    }
}

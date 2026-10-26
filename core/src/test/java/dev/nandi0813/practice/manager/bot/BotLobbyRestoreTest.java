package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BotLobbyRestoreTest extends PluginTestBase {

    private BotManager manager;
    private BotMatch match;
    private Player player;
    private Profile profile;
    private Location originalLobby;
    private Location lobby;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        player = join("BotLobbyRestore");
        manager = ZonePractice.getInstance().getBotManager();
        NormalLadder ladder = Fixtures.ladder("bot-lobby-restore", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("bot-lobby-restore", ladder);
        match = new BotMatch(
                manager, player, ladder, arena, UUID.randomUUID(), 1, null, new BotOptions("test", Map.of()), 200, 600);
        profile = ProfileManager.getInstance().getProfile(player);
        profile.setStatus(ProfileStatus.MATCH);
        setField(BotMatch.class, match, "profileChangedToMatch", true);
        setField(BotMatch.class, match, "state", BotMatch.State.LIVE);
        match.setStatus(MatchStatus.START);
        activeMatches().put(player.getUniqueId(), match);
        MatchManager.getInstance().getMatches().put(match.getId(), match);
        MatchManager.getInstance().getPlayerMatches().put(player, match);
        match.startNextRound();
        assertNotNull(match.getCurrentRound());
        lobby = new Location(player.getWorld(), -300, 80, 120, 35, 10);
        originalLobby = ServerManager.getLobby();
        setField(ServerManager.class, null, "lobby", lobby);
        player.teleport(arena.getPosition1());
    }

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        if (match != null) {
            MatchManager matches = MatchManager.getInstance();
            matches.getPlayerMatches().remove(player, match);
            matches.getMatches().remove(match.getId(), match);
            activeMatches().remove(player.getUniqueId(), match);
        }
        setField(ServerManager.class, null, "lobby", originalLobby);
    }

    @Test
    void endMatchRestoresLobbyAndClearsMatchState() throws ReflectiveOperationException {
        player.getInventory().setItem(0, new ItemStack(Material.DIAMOND_SWORD));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 1200, 1));

        match.endMatch();

        assertEquals(lobby, player.getLocation());
        assertEquals(ProfileStatus.LOBBY, profile.getStatus());
        assertFalse(player.getInventory().getItem(0).getType() == Material.DIAMOND_SWORD);
        assertTrue(player.getActivePotionEffects().isEmpty());
        assertEquals(BotMatch.State.CLOSED, match.getState());
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(player));
        assertFalse(MatchManager.getInstance().getMatches().containsKey(match.getId()));
    }

    @Test
    void staleClosePreservesNewerMatchRegistrationAndPlayerState() throws ReflectiveOperationException {
        NormalLadder ladder = Fixtures.ladder("bot-lobby-newer", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("bot-lobby-newer", ladder);
        BotMatch newer = new BotMatch(
                manager, player, ladder, arena, UUID.randomUUID(), 1, null, new BotOptions("test", Map.of()), 200, 600);
        MatchManager.getInstance().getPlayerMatches().put(player, newer);
        Location before = player.getLocation().clone();
        player.getInventory().setItem(0, new ItemStack(Material.DIAMOND_SWORD));

        match.endMatch();

        assertEquals(newer, MatchManager.getInstance().getPlayerMatches().get(player));
        assertEquals(ProfileStatus.MATCH, profile.getStatus());
        assertEquals(before, player.getLocation());
        assertEquals(Material.DIAMOND_SWORD, player.getInventory().getItem(0).getType());
        MatchManager.getInstance().getPlayerMatches().remove(player, newer);
    }

    @Test
    void quitCloseClearsRegistrationWithoutTeleporting() throws ReflectiveOperationException {
        Location before = player.getLocation().clone();

        match.close(true);

        assertEquals(before, player.getLocation());
        assertEquals(BotMatch.State.CLOSED, match.getState());
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(player));
        assertFalse(MatchManager.getInstance().getMatches().containsKey(match.getId()));
    }

    @SuppressWarnings("unchecked")
    private Map<UUID, BotMatch> activeMatches() throws ReflectiveOperationException {
        Field field = BotManager.class.getDeclaredField("active");
        field.setAccessible(true);
        return (Map<UUID, BotMatch>) field.get(manager);
    }

    private static void setField(Class<?> owner, Object target, String name, Object value)
            throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}

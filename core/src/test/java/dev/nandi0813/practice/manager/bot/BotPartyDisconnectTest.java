package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BotPartyDisconnectTest extends PluginTestBase {
    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void quitReturnsOnlyRemainingHumanToLobby(int departingIndex) throws Exception {
        verifyDisconnect(departingIndex, false, false);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void kickReturnsOnlyRemainingHumanToLobby(int departingIndex) throws Exception {
        verifyDisconnect(departingIndex, true, false);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void cancelledKickLeavesMatchLive(int departingIndex) throws Exception {
        verifyDisconnect(departingIndex, true, true);
    }

    private void verifyDisconnect(int departingIndex, boolean kick, boolean cancelled) throws Exception {
        Player first = join("BotPartyA"), second = join("BotPartyB");
        List<Player> humans = List.of(first, second);
        Player departing = humans.get(departingIndex), remaining = humans.get(1 - departingIndex);
        BotManager manager = ZonePractice.getInstance().getBotManager();
        NormalLadder ladder = Fixtures.ladder("bot-party-disconnect", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("bot-party-disconnect", ladder);
        BotMatch match = new BotMatch(
                manager,
                humans,
                ladder,
                arena,
                UUID.randomUUID(),
                1,
                2,
                null,
                new BotOptions("test", Map.of()),
                200,
                600);
        Location originalLobby = ServerManager.getLobby();
        Location lobby = new Location(first.getWorld(), -300, 80, 120, 35, 10);
        setField(ServerManager.class, null, "lobby", lobby);
        MatchManager matches = MatchManager.getInstance();
        Map<UUID, BotMatch> active = activeMatches(manager);
        try {
            for (Player player : humans) {
                Profile profile = ProfileManager.getInstance().getProfile(player);
                player.teleport(arena.getPosition1());
                player.getInventory().setItem(0, new ItemStack(Material.DIAMOND_SWORD));
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 1200, 1));
                setField(BotMatch.class, match, "profileChangedToMatch", true);
                active.put(player.getUniqueId(), match);
                matches.getPlayerMatches().put(player, match);
                profile.setStatus(ProfileStatus.MATCH);
            }
            setField(BotMatch.class, match, "state", BotMatch.State.LIVE);
            match.setStatus(MatchStatus.START);
            matches.getMatches().put(match.getId(), match);
            matches.getLiveMatches().add(match);
            assertEquals(
                    ProfileStatus.MATCH,
                    ProfileManager.getInstance().getProfile(first).getStatus());
            assertEquals(
                    ProfileStatus.MATCH,
                    ProfileManager.getInstance().getProfile(second).getStatus());
            Location departureLocation = departing.getLocation().clone();
            if (kick) {
                PlayerKickEvent event = new PlayerKickEvent(departing, "test", "test");
                event.setCancelled(cancelled);
                Bukkit.getPluginManager().callEvent(event);
            } else Bukkit.getPluginManager().callEvent(new PlayerQuitEvent(departing, "test"));
            if (cancelled) {
                assertEquals(BotMatch.State.LIVE, match.getState());
                assertEquals(match, matches.getPlayerMatches().get(departing));
                return;
            }
            assertEquals(BotMatch.State.CLOSED, match.getState());
            assertEquals(departureLocation, departing.getLocation());
            assertEquals(
                    Material.DIAMOND_SWORD, departing.getInventory().getItem(0).getType());
            assertEquals(lobby, remaining.getLocation());
            assertEquals(
                    ProfileStatus.LOBBY,
                    ProfileManager.getInstance().getProfile(remaining).getStatus());
            assertEquals(
                    ProfileStatus.OFFLINE,
                    ProfileManager.getInstance().getProfile(departing).getStatus());
            assertFalse(remaining.getInventory().getItem(0).getType() == Material.DIAMOND_SWORD);
            assertEquals(0, remaining.getActivePotionEffects().size());
            assertFalse(matches.getPlayerMatches().containsKey(first));
            assertFalse(matches.getPlayerMatches().containsKey(second));
            assertFalse(matches.getMatches().containsKey(match.getId()));
            assertFalse(matches.getLiveMatches().contains(match));
            assertFalse(active.containsKey(first.getUniqueId()));
            assertFalse(active.containsKey(second.getUniqueId()));
            match.closeForDisconnect(departing);
            assertEquals(BotMatch.State.CLOSED, match.getState());
        } finally {
            if (match.getState() != BotMatch.State.CLOSED) match.close(false);
            for (Player player : humans) {
                matches.getPlayerMatches().remove(player, match);
                active.remove(player.getUniqueId(), match);
            }
            matches.getMatches().remove(match.getId(), match);
            matches.getLiveMatches().remove(match);
            setField(ServerManager.class, null, "lobby", originalLobby);
            quit((org.mockbukkit.mockbukkit.entity.PlayerMock) first);
            quit((org.mockbukkit.mockbukkit.entity.PlayerMock) second);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<UUID, BotMatch> activeMatches(BotManager manager) throws Exception {
        Field field = BotManager.class.getDeclaredField("active");
        field.setAccessible(true);
        return (Map<UUID, BotMatch>) field.get(manager);
    }

    private static void setField(Class<?> owner, Object target, String name, Object value) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}

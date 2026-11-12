package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.listener.EPCountdownListener;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import io.papermc.paper.event.player.PlayerItemCooldownEvent;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BotPearlTest extends PluginTestBase {

    private BotManager manager;
    private BotMatch match;
    private Player player;
    private Arena arena;
    private EPCountdownListener cooldownListener;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        player = join("BotPearlHuman");
        manager = ZonePractice.getInstance().getBotManager();
        NormalLadder ladder = Fixtures.ladder("bot-pearl", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("bot-pearl", ladder);
        arena.getCuboid().getWorld().getChunkAt(arena.getPosition1()).load();
        arena.setDeadZone(false);
        match = new BotMatch(
                manager, player, ladder, arena, UUID.randomUUID(), 1, null, new BotOptions("test", Map.of()), 200, 600);
        setState(BotMatch.State.LIVE);
        activeMatches().put(player.getUniqueId(), match);
        cooldownListener = new EPCountdownListener();
    }

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        if (manager != null && player != null) activeMatches().remove(player.getUniqueId());
    }

    @Test
    void cooldownUsesLadderSecondsAndBlocksZeroOrNonLive() throws ReflectiveOperationException {
        match.getLadder().setEnderPearlCooldown(3.5);
        PlayerItemCooldownEvent live = cooldownEvent(player);
        cooldownListener.onEnderPearlCooldownSet(live);
        assertEquals(70, live.getCooldown());
        assertFalse(live.isCancelled());

        match.getLadder().setEnderPearlCooldown(0);
        PlayerItemCooldownEvent zero = cooldownEvent(player);
        cooldownListener.onEnderPearlCooldownSet(zero);
        assertTrue(zero.isCancelled());

        match.getLadder().setEnderPearlCooldown(3.5);
        setState(BotMatch.State.COUNTDOWN);
        PlayerItemCooldownEvent countdown = cooldownEvent(player);
        cooldownListener.onEnderPearlCooldownSet(countdown);
        assertTrue(countdown.isCancelled());

        Player unrelated = join("BotPearlUnrelated");
        PlayerItemCooldownEvent untouched = cooldownEvent(unrelated);
        cooldownListener.onEnderPearlCooldownSet(untouched);
        assertEquals(20, untouched.getCooldown());
        assertFalse(untouched.isCancelled());
    }

    @Test
    void pearlTeleportAllowsOnlyLiveLocationsInsideArenaAndBorder() throws ReflectiveOperationException {
        Location from = arena.getPosition1().clone().add(0, 1, 0);
        Location inside = arena.getPosition1().clone().add(1, 1, 0);
        loadChunk(inside);
        PlayerTeleportEvent valid = teleport(from, inside, PlayerTeleportEvent.TeleportCause.ENDER_PEARL);
        manager.onPearlTeleport(valid);
        assertFalse(valid.isCancelled());

        Location outside = inside.clone().add(50, 0, 0);
        loadChunk(outside);
        assertCancelled(from, outside, PlayerTeleportEvent.TeleportCause.ENDER_PEARL);

        World otherWorld = server.addSimpleWorld("bot-pearl-other");
        Location crossWorld = new Location(otherWorld, inside.getX(), inside.getY(), inside.getZ());
        loadChunk(crossWorld);
        assertCancelled(from, crossWorld, PlayerTeleportEvent.TeleportCause.ENDER_PEARL);

        PlayerTeleportEvent missing = teleport(from, null, PlayerTeleportEvent.TeleportCause.ENDER_PEARL);
        manager.onPearlTeleport(missing);
        assertTrue(missing.isCancelled());

        arena.setDeadZone(true);
        arena.setDeadZoneValue(65);
        Location belowDeadZone = inside.clone();
        belowDeadZone.setY(64.5);
        loadChunk(belowDeadZone);
        assertCancelled(from, belowDeadZone, PlayerTeleportEvent.TeleportCause.ENDER_PEARL);
        arena.setDeadZone(false);

        setState(BotMatch.State.COUNTDOWN);
        assertCancelled(from, inside, PlayerTeleportEvent.TeleportCause.ENDER_PEARL);

        PlayerTeleportEvent pluginTeleport = teleport(from, outside, PlayerTeleportEvent.TeleportCause.PLUGIN);
        manager.onPearlTeleport(pluginTeleport);
        assertFalse(pluginTeleport.isCancelled());
    }

    private static PlayerItemCooldownEvent cooldownEvent(Player player) {
        return new PlayerItemCooldownEvent(player, Material.ENDER_PEARL, NamespacedKey.minecraft("ender_pearl"), 20);
    }

    private PlayerTeleportEvent teleport(Location from, Location to, PlayerTeleportEvent.TeleportCause cause) {
        return new PlayerTeleportEvent(player, from, to, cause);
    }

    private void assertCancelled(Location from, Location to, PlayerTeleportEvent.TeleportCause cause) {
        PlayerTeleportEvent event = teleport(from, to, cause);
        manager.onPearlTeleport(event);
        assertTrue(event.isCancelled());
    }

    private void loadChunk(Location location) {
        location.getWorld().getChunkAt(location).load();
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

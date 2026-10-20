package dev.nandi0813.practice.listener;

import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Arrow;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

final class ProjectileLaunchTest extends PluginTestBase {

    @Test
    void arrowWithoutFightOutsideLobbyIsKept() {
        World world = ArenaWorldUtil.getArenasWorld();
        Location lobby = ServerManager.getLobby();
        Assumptions.assumeTrue(lobby == null || !world.equals(lobby.getWorld()), "lobby is in the test arena world");

        Arrow arrow = world.spawn(new Location(world, 50000, 64, 0), Arrow.class);
        server.getPluginManager().callEvent(new ProjectileHitEvent(arrow));
        assertFalse(arrow.isDead(), "arrow outside lobby world is not removed");
    }
}

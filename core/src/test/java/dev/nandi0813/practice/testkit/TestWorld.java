package dev.nandi0813.practice.testkit;

import org.bukkit.WorldCreator;
import org.bukkit.plugin.Plugin;
import org.mockbukkit.mockbukkit.world.WorldMock;

public class TestWorld extends WorldMock {

    public TestWorld(WorldCreator creator) {
        super(creator);
    }

    // MockBukkit doesn't implement chunk tickets; arenas add them when enabled.
    @Override
    public boolean addPluginChunkTicket(int x, int z, Plugin plugin) {
        return true;
    }

    @Override
    public boolean removePluginChunkTicket(int x, int z, Plugin plugin) {
        return true;
    }

    @Override
    public void removePluginChunkTickets(Plugin plugin) {}
}

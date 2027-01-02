package dev.nandi0813.practice.testkit;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.WorldCreator;
import org.bukkit.inventory.meta.ItemMeta;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.OfflinePlayerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.inventory.ItemFactoryMock;
import org.mockbukkit.mockbukkit.world.WorldBorderMock;

public class TestServer extends ServerMock {

    private final File worldContainer;

    private final ItemFactoryMock itemFactory = new ItemFactoryMock() {
        @Override
        public ItemMeta getItemMeta(Material material) {
            return material.isAir() ? null : super.getItemMeta(material);
        }
    };

    public TestServer() {
        try {
            worldContainer = Files.createTempDirectory("zpp-worlds").toFile();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public File getWorldContainer() {
        return worldContainer;
    }

    @Override
    public double[] getTPS() {
        return new double[] {20.0, 20.0, 20.0};
    }

    // MockBukkit throws for the meta of air; a real server returns null, which the kit editor relies on.
    @Override
    public ItemFactoryMock getItemFactory() {
        return itemFactory;
    }

    @Override
    public World createWorld(WorldCreator creator) {
        TestWorld world = new TestWorld(creator);
        addWorld(world);
        return world;
    }

    // MockBukkit doesn't implement world borders; the border logic only needs a settable one.
    @Override
    public WorldBorder createWorldBorder() {
        return new WorldBorderMock(getWorlds().isEmpty() ? null : getWorlds().getFirst());
    }

    // MockBukkit keeps returning the live player after a quit; Paper returns a separate offline object.
    @Override
    public OfflinePlayer getOfflinePlayer(UUID uuid) {
        OfflinePlayer player = super.getOfflinePlayer(uuid);
        return player instanceof PlayerMock && !player.isOnline()
                ? new OfflinePlayerMock(uuid, player.getName())
                : player;
    }

    @Override
    public PlayerMock addPlayer(String name) {
        TestPlayer player = new TestPlayer(this, name);
        addPlayer(player);
        return player;
    }
}

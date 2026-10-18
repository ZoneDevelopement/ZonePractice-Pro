package dev.nandi0813.practice.testkit;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

public class TestServer extends ServerMock {

    private final File worldContainer;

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
    public PlayerMock addPlayer(String name) {
        TestPlayer player = new TestPlayer(this, name);
        addPlayer(player);
        return player;
    }
}

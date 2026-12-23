package dev.nandi0813.practice.manager.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Bukkit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class GuiOpenRegistrationTest extends PluginTestBase {

    private PlayerMock player;
    private GUI gui;

    @BeforeEach
    void setUp() {
        player = join("GuiOpenTest");
        gui = GUIManager.getInstance().searchGUI(GUIType.Setup_Hub);
        assertNotNull(gui, "Setup_Hub GUI is registered");
    }

    @AfterEach
    void tearDown() {
        if (player.isOnline()) quit(player);
    }

    @Test
    void registersOpenGui() {
        gui.open(player);
        tick(3);

        assertEquals(gui, GUIManager.getInstance().getOpenGUI().get(player));
    }

    @Test
    void replacedWithinDelayIsNotRegistered() {
        gui.open(player);
        player.openInventory(Bukkit.createInventory(null, 27));
        tick(3);

        assertNull(GUIManager.getInstance().getOpenGUI().get(player), "stale entry would cancel clicks");
    }
}

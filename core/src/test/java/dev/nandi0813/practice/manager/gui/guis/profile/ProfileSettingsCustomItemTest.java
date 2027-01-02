package dev.nandi0813.practice.manager.gui.guis.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ProfileSettingsCustomItemTest extends PluginTestBase {

    private static final String PATH = "GUIS.PLAYER-SETTINGS.CUSTOM-ITEMS.TEST";
    private static final int SLOT = 32;

    private static String value;
    private PlayerMock player;

    @BeforeAll
    static void registerCommand() {
        server.getCommandMap().register("zpp-test", new Command("test") {
            @Override
            public boolean execute(CommandSender sender, String label, String[] args) {
                if (args[0].equals("on")) value = "yes";
                if (args[0].equals("off")) value = "no";
                return true;
            }
        });
    }

    @BeforeEach
    void setUp() {
        player = join("CustomItem");
        value = "no";
        YamlConfiguration config = GUIFile.getConfig();
        config.set(PATH + ".SLOT", SLOT);
        config.set(PATH + ".PLACEHOLDER", "%test%");
        config.set(PATH + ".ENABLED-VALUE", "yes");
        config.set(PATH + ".STATES.ENABLED.MATERIAL", "LIME_DYE");
        config.set(PATH + ".STATES.ENABLED.COMMAND", "test off");
        config.set(PATH + ".STATES.DISABLED.MATERIAL", "GRAY_DYE");
        config.set(PATH + ".STATES.DISABLED.COMMAND", "test on");
    }

    @AfterEach
    void tearDown() {
        GUIFile.getConfig().set(PATH, null);
        quit(player);
    }

    private ProfileSettingsGui gui() {
        return new ProfileSettingsGui(ProfileManager.getInstance().getProfile(player)) {
            @Override
            protected String resolvePlaceholder(String placeholder) {
                return value;
            }
        };
    }

    private static Material shown(ProfileSettingsGui gui) {
        return gui.getGui().get(1).getItem(SLOT).getType();
    }

    @Test
    void showsTheRealStateAndRunsItsCommand() {
        ProfileSettingsGui gui = gui();
        assertEquals(Material.GRAY_DYE, shown(gui));

        gui.open(player);
        tick(3);
        player.simulateInventoryClick(player.getOpenInventory(), ClickType.LEFT, SLOT);
        tick(8);
        assertEquals("yes", value);
        assertEquals(Material.LIME_DYE, shown(gui));

        // The default CLOSE-ON-CLICK closed the menu.
        gui.open(player);
        tick(3);
        player.simulateInventoryClick(player.getOpenInventory(), ClickType.LEFT, SLOT);
        tick(8);
        assertEquals("no", value);
        assertEquals(Material.GRAY_DYE, shown(gui));
    }

    @Test
    void readsTheStateAgainWhenOpened() {
        ProfileSettingsGui gui = gui();
        assertEquals(Material.GRAY_DYE, shown(gui));

        value = "YES";
        gui.open(player);
        assertEquals(Material.LIME_DYE, shown(gui));
    }

    @Test
    void failedCommandKeepsTheState() {
        GUIFile.getConfig().set(PATH + ".STATES.DISABLED.COMMAND", "test broken");
        ProfileSettingsGui gui = gui();
        gui.open(player);
        tick(3);
        player.simulateInventoryClick(player.getOpenInventory(), ClickType.LEFT, SLOT);
        tick(8);
        assertEquals(Material.GRAY_DYE, shown(gui));
    }

    @Test
    void skipsIncompleteButtonsAndKeepsPlainOnes() {
        GUIFile.getConfig().set(PATH + ".STATES.DISABLED", null);
        assertFalse(gui().getCustomItems().containsKey(SLOT));

        GUIFile.getConfig().set(PATH, null);
        GUIFile.getConfig().set(PATH + ".SLOT", SLOT);
        GUIFile.getConfig().set(PATH + ".MATERIAL", "COMPASS");
        GUIFile.getConfig().set(PATH + ".COMMAND", "test on");
        ProfileSettingsGui gui = gui();
        assertEquals(Material.COMPASS, shown(gui));
        gui.open(player);
        tick(3);
        player.simulateInventoryClick(player.getOpenInventory(), ClickType.LEFT, SLOT);
        tick(3);
        assertEquals("yes", value);
    }
}

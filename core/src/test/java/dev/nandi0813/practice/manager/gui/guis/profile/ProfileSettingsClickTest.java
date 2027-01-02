package dev.nandi0813.practice.manager.gui.guis.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.cooldown.CooldownObject;
import dev.nandi0813.practice.util.cooldown.PlayerCooldown;
import java.util.List;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ProfileSettingsClickTest extends PluginTestBase {

    private static final int DUEL_REQUEST = 10;
    private static final int SIDEBAR = 11;
    private static final int PRIVATE_MESSAGE = 13;
    private static final int HIDE_PLAYERS = 14;

    private PlayerMock player;
    private Profile profile;
    private ProfileSettingsGui gui;

    @BeforeEach
    void setUp() {
        player = join("SettingsClick");
        profile = ProfileManager.getInstance().getProfile(player);
        gui = new ProfileSettingsGui(profile);
        gui.open(player);
        tick(3);
        messages(player);
    }

    @AfterEach
    void tearDown() {
        quit(player);
    }

    private void click(int slot) {
        gui.handleClickEvent(new InventoryClickEvent(
                player.getOpenInventory(),
                InventoryType.SlotType.CONTAINER,
                slot,
                ClickType.LEFT,
                InventoryAction.PICKUP_ALL));
    }

    private void permission(String setting, boolean value) {
        player.addAttachment(plugin, "zpp.settings." + setting, value);
    }

    private static List<String> lang(String key) {
        return List.of(PlainTextComponentSerializer.plainText()
                .serialize(Common.deserializeMiniMessage(LanguageManager.getString(key))));
    }

    @Test
    void missingPermissionKeepsTheSettingAndSendsItsMessage() {
        permission("duelrequest", false);
        permission("privatemessage", false);
        boolean duel = profile.isDuelRequest();
        boolean messages = profile.isPrivateMessages();

        click(DUEL_REQUEST);
        assertEquals(lang("PROFILE.NO-PERMISSION"), messages(player));
        click(PRIVATE_MESSAGE);
        assertEquals(lang("PROFILE.PRIVATE-MSG-OFF"), messages(player));

        assertEquals(duel, profile.isDuelRequest());
        assertEquals(messages, profile.isPrivateMessages());
        assertFalse(PlayerCooldown.isActive(player, CooldownObject.PLAYER_SETTINGS));
    }

    @Test
    void sidebarCannotBeToggledWhenDisabledForTheServer() {
        permission("scoreboard", true);
        boolean sidebar = profile.isSidebar();
        ConfigManager.getConfig().set("SIDEBAR.ENABLED", false);
        try {
            click(SIDEBAR);
        } finally {
            ConfigManager.getConfig().set("SIDEBAR.ENABLED", true);
        }

        assertEquals(lang("PROFILE.SIDEBAR-GLOBALLY-DISABLED"), messages(player));
        assertEquals(sidebar, profile.isSidebar());
        assertFalse(PlayerCooldown.isActive(player, CooldownObject.PLAYER_SETTINGS));
    }

    @Test
    void hidingPlayersShowsTheDisabledIconAndStartsTheCooldown() {
        permission("playerhide", true);
        player.addAttachment(plugin, "zpp.bypass.cooldown", false);
        assertFalse(profile.isHidePlayers());

        click(HIDE_PLAYERS);

        assertTrue(profile.isHidePlayers());
        assertEquals(
                GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.HIDE-PLAYERS.DISABLED")
                        .get(),
                gui.getGui().get(1).getItem(HIDE_PLAYERS));
        assertTrue(PlayerCooldown.isActive(player, CooldownObject.PLAYER_SETTINGS));
    }
}

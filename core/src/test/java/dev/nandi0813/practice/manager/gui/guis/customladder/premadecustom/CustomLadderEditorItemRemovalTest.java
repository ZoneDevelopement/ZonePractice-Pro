package dev.nandi0813.practice.manager.gui.guis.customladder.premadecustom;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.HashMap;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class CustomLadderEditorItemRemovalTest extends PluginTestBase {

    private static final String KEY = "KIT-EDITOR.ALLOW-ITEM-REMOVAL";

    @Test
    void defaultIsFalse() {
        assertFalse(ConfigManager.getBoolean(KEY));
    }

    @Test
    void dropFromStorageCancelledByDefault() {
        InventoryClickEvent event = dropFromStorage("KitEditorRemoveDefault");

        assertTrue(event.isCancelled());
    }

    @Test
    void dropFromStorageAllowedWhenConfigured() {
        boolean previous = ConfigManager.getBoolean(KEY);
        ConfigManager.getConfig().set(KEY, true);
        try {
            InventoryClickEvent event = dropFromStorage("KitEditorRemoveAllowed");

            assertFalse(event.isCancelled());
        } finally {
            ConfigManager.getConfig().set(KEY, previous);
        }
    }

    private static InventoryClickEvent dropFromStorage(String name) {
        NormalLadder ladder = Fixtures.ladder(name, LadderType.BASIC, WeightClassType.UNRANKED);
        PlayerMock player = join(name);
        Profile profile = ProfileManager.getInstance().getProfile(player);
        profile.getUnrankedCustomKits().computeIfAbsent(ladder, l -> new HashMap<>());
        CustomLadderEditorGui gui = new CustomLadderEditorGui(profile, ladder, 1, false, null);
        gui.open(player);
        tick(2);

        // Raw slot 60 is the player's storage (the top inventory has 54 slots).
        InventoryClickEvent event = new InventoryClickEvent(
                player.getOpenInventory(),
                InventoryType.SlotType.CONTAINER,
                60,
                ClickType.DROP,
                InventoryAction.DROP_ONE_SLOT);
        gui.handleClickEvent(event);

        quit(player);
        return event;
    }
}

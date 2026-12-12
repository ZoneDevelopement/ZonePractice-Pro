package dev.nandi0813.practice.manager.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.guis.leaderboard.LbGuiUtil;
import dev.nandi0813.practice.manager.gui.guis.leaderboard.LbSelectorGui;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class QueueModesGuiTest extends PluginTestBase {

    private static final int SWITCH_SLOT = 4;

    private String savedConfig;

    @BeforeEach
    void saveConfig() {
        savedConfig = ConfigManager.getConfig().saveToString();
    }

    @AfterEach
    void restoreConfig() throws Exception {
        ConfigManager.getConfig().loadFromString(savedConfig);
        gui(GUIType.Queue_Unranked).update(true);
        gui(GUIType.Queue_Ranked).update(true);
    }

    @Test
    void rankedOffHidesRankedLoreInProfileStats() {
        YamlConfiguration config = ConfigManager.getConfig();
        PlayerMock player = join("QMGuiLore");
        ItemStack before =
                LbGuiUtil.createProfileAllStatItem(ProfileManager.getInstance().getProfile(player));
        assertFalse(lore(before).isEmpty());

        config.set("QUEUE.RANKED.ENABLED", false);
        ItemStack after =
                LbGuiUtil.createProfileAllStatItem(ProfileManager.getInstance().getProfile(player));
        for (String line : lore(after)) {
            assertFalse(line.toLowerCase().contains("elo"), line);
            assertFalse(
                    line.toLowerCase().contains("ranked") && !line.toLowerCase().contains("unranked"), line);
        }
        quit(player);
    }

    @Test
    void rankedOffRemovesSwitchItemFromUnrankedQueueGui() {
        YamlConfiguration config = ConfigManager.getConfig();
        config.set("QUEUE.COMBINED.SWITCH-ENABLED", true);
        config.set("QUEUE.UNRANKED.SELECTOR-GUI.SIZE", 6);
        config.set("QUEUE.UNRANKED.SELECTOR-GUI.SWITCH-MODE-SLOT", SWITCH_SLOT);
        ItemStack switchItem =
                GUIFile.getGuiItem("GUIS.UNRANKED-GUI.ICONS.SWITCH-TO-RANKED").get();
        assertNotNull(switchItem);

        PlayerMock player = join("QMGuiSwitch");
        player.setOp(true);
        gui(GUIType.Queue_Unranked).update(true);
        gui(GUIType.Queue_Unranked).open(player);
        tick(3);
        assertEquals(switchItem, player.getOpenInventory().getTopInventory().getItem(SWITCH_SLOT));
        player.closeInventory();

        config.set("QUEUE.RANKED.ENABLED", false);
        gui(GUIType.Queue_Unranked).update(true);
        gui(GUIType.Queue_Unranked).open(player);
        tick(3);
        assertNotEquals(switchItem, player.getOpenInventory().getTopInventory().getItem(SWITCH_SLOT));
        player.closeInventory();
        quit(player);
    }

    @Test
    void rankedOffHidesEloFromDivisionItemLore() {
        ConfigManager.getConfig().set("QUEUE.RANKED.ENABLED", false);
        PlayerMock player = join("QMGuiDiv");
        new LbSelectorGui(player, ProfileManager.getInstance().getProfile(player)).open(player);
        tick(3);
        ItemStack item = player.getOpenInventory().getTopInventory().getItem(22);
        assertNotNull(item);
        for (String line : lore(item)) assertFalse(line.toLowerCase().contains("elo"), line);
        player.closeInventory();
        quit(player);
    }

    // ChooseQueueTypeGui back target (Queue_Ranked when unranked is off) is not asserted: backTargets is private.

    private static GUI gui(GUIType type) {
        return GUIManager.getInstance().searchGUI(type);
    }

    private static List<String> lore(ItemStack item) {
        List<Component> lore = item.getItemMeta().lore();
        return lore == null
                ? List.of()
                : lore.stream()
                        .map(c -> PlainTextComponentSerializer.plainText().serialize(c))
                        .toList();
    }
}

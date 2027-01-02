package dev.nandi0813.practice.manager.gui;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import dev.nandi0813.api.Interface.BotProvider;
import dev.nandi0813.api.Interface.QueueMenuButton;
import dev.nandi0813.practice.manager.api.BotRegistryImpl;
import dev.nandi0813.practice.manager.api.QueueMenuRegistryImpl;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.queue.Queue;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.StubBotProvider;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class QueueLayoutTest extends PluginTestBase {

    private static final BotProvider BOT_STUB = new StubBotProvider(false);

    private static NormalLadder direct;
    private static NormalLadder extra;
    private static int playerCounter;

    private final List<PlayerMock> players = new ArrayList<>();
    private String savedConfig;

    @BeforeAll
    static void createLadders() {
        direct = Fixtures.ladder("LayoutDirect", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        direct.setIcon(new ItemStack(Material.GOLDEN_SWORD));
        extra = Fixtures.ladder("LayoutExtra", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        extra.setIcon(new ItemStack(Material.DIAMOND_AXE));
        Fixtures.arena("LayoutArena", direct, extra);
    }

    @BeforeEach
    void configureLayout() {
        YamlConfiguration config = ConfigManager.getConfig();
        savedConfig = config.saveToString();
        config.set("QUEUE.COMBINED.ENABLED", true);
        config.set("QUEUE.COMBINED.SWITCH-ENABLED", true);
        config.set("QUEUE.UNRANKED.CUSTOM-KIT.ENABLED", false);
        for (String mode : List.of("UNRANKED", "RANKED")) {
            String path = "QUEUE." + mode + ".SELECTOR-GUI";
            config.set(path + ".SIZE", 6);
            config.set(path + ".QUICK-MATCH-ENABLED", true);
            config.set(path + ".QUICK-MATCH-SLOT", 45);
            config.set(path + ".SWITCH-MODE-SLOT", 4);
            config.set(path + ".CATEGORY-SELECTOR-SLOTS", null);
            config.set(path + ".CATEGORIES", null);
            config.set(path + ".CATEGORY-SELECTOR-SLOTS.HOME", 0);
            config.set(path + ".CATEGORY-SELECTOR-SLOTS.EXTRA", 27);
            config.set(path + ".CATEGORIES.HOME.DISPLAY-NAME", "Home");
            config.set(path + ".CATEGORIES.HOME.LADDERS", List.of(direct.getName()));
            config.set(path + ".CATEGORIES.HOME.LADDER-SLOTS", List.of(20));
            config.set(path + ".CATEGORIES.EXTRA.DISPLAY-NAME", "Extra modes");
            config.set(path + ".CATEGORIES.EXTRA.ICON-MATERIAL", "BOOK");
            config.set(path + ".CATEGORIES.EXTRA.SELECTED-ICON-MATERIAL", "ENCHANTED_BOOK");
            config.set(path + ".CATEGORIES.EXTRA.LADDERS", List.of(extra.getName()));
            config.set(path + ".CATEGORIES.EXTRA.LADDER-SLOTS", List.of(21));
        }
        refreshQueues();
    }

    @AfterEach
    void restoreConfiguration() throws Exception {
        for (PlayerMock player : players) {
            player.closeInventory();
            quit(player);
        }
        ConfigManager.getConfig().loadFromString(savedConfig);
        refreshQueues();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void hiddenCategorySlotQueuesVisibleLadder(boolean ranked) {
        String path = selectorPath(ranked);
        ConfigManager.getConfig().set(path + ".CATEGORY-SELECTOR-SLOTS.HOME", 20);
        ConfigManager.getConfig().set(path + ".CATEGORIES.HOME.ICON-DISABLED", true);
        GUI gui = queueGui(ranked);
        gui.update(true);
        PlayerMock player = open(ranked);
        assertEquals(Material.GOLDEN_SWORD, itemType(player.getOpenInventory().getTopInventory(), 20));

        click(player, 20);

        Queue queue = QueueManager.getInstance().getQueue(player);
        assertNotNull(queue, "hidden category selector must not intercept the ladder click");
        assertSame(direct, queue.getLadder());
        assertEquals(ranked, queue.isRanked());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void arbitraryCategoriesAndModeSwitchWork(boolean ranked) {
        PlayerMock player = open(ranked);
        Inventory home = player.getOpenInventory().getTopInventory();
        assertEquals(Material.GOLDEN_SWORD, itemType(home, 20));
        assertEquals(Material.BOOK, itemType(home, 27));

        click(player, 27);

        GUI gui = queueGui(ranked);
        assertEquals(2, gui.getInGuiPlayers().get(player));
        Inventory secondPage = player.getOpenInventory().getTopInventory();
        assertEquals(Material.ENCHANTED_BOOK, itemType(secondPage, 27));
        assertEquals(Material.DIAMOND_AXE, itemType(secondPage, 21));
        assertEquals(Material.GRAY_STAINED_GLASS_PANE, itemType(secondPage, 20));

        click(player, 4);

        GUI switched = queueGui(!ranked);
        assertSame(switched, GUIManager.getInstance().getOpenGUI().get(player));
        assertEquals(2, switched.getInGuiPlayers().get(player));
        assertEquals(Material.DIAMOND_AXE, itemType(player.getOpenInventory().getTopInventory(), 21));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void navigationSlotsRemainControlsDuringLiveUpdates(boolean ranked) {
        String home = selectorPath(ranked) + ".CATEGORIES.HOME";
        ConfigManager.getConfig()
                .set(
                        home + ".LADDERS",
                        List.of(direct.getName(), direct.getName(), direct.getName(), direct.getName()));
        ConfigManager.getConfig().set(home + ".LADDER-SLOTS", List.of(27, 4, 45, 53));
        queueGui(ranked).update(true);
        PlayerMock player = open(ranked);
        Inventory inventory = player.getOpenInventory().getTopInventory();
        List<Material> initial = controlTypes(inventory);

        tick(40);

        List<Material> expected = List.of(
                Material.BOOK,
                ranked ? Material.WOODEN_SWORD : Material.IRON_SWORD,
                Material.NETHER_STAR,
                Material.BLACK_STAINED_GLASS_PANE);
        assertAll(
                () -> assertEquals(expected, initial, "navigation controls after rendering"),
                () -> assertEquals(expected, controlTypes(inventory), "navigation controls after live update"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void botPracticeIconShownWhenAvailable(boolean ranked) {
        BotRegistryImpl.getInstance().register(plugin, BOT_STUB);
        try {
            queueGui(ranked).update(true);
            PlayerMock player = open(ranked);
            assertEquals(
                    Material.ZOMBIE_HEAD, itemType(player.getOpenInventory().getTopInventory(), 47));
        } finally {
            BotRegistryImpl.getInstance().unregister(BOT_STUB);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void botPracticeSlotShowsFillerWhenUnavailable(boolean ranked) {
        queueGui(ranked).update(true);
        PlayerMock player = open(ranked);
        assertEquals(
                Material.BLACK_STAINED_GLASS_PANE,
                itemType(player.getOpenInventory().getTopInventory(), 47));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void selectedCategoryHidesItsSelector(boolean ranked) {
        String path = selectorPath(ranked);
        ConfigManager.getConfig().set(path + ".CATEGORY-SELECTOR-SLOTS.EXTRA", 31);
        ConfigManager.getConfig().set(path + ".CATEGORIES.EXTRA.LADDER-SLOTS", List.of(31));
        ConfigManager.getConfig().set(path + ".CATEGORIES.EXTRA.HIDE-WHEN-SELECTED", true);
        queueGui(ranked).update(true);
        PlayerMock player = open(ranked);
        assertEquals(Material.BOOK, itemType(player.getOpenInventory().getTopInventory(), 31));

        click(player, 31);

        assertEquals(2, queueGui(ranked).getInGuiPlayers().get(player));
        assertEquals(
                Material.DIAMOND_AXE,
                itemType(player.getOpenInventory().getTopInventory(), 31),
                "ladder takes the hidden selector slot");

        click(player, 31);

        Queue queue = QueueManager.getInstance().getQueue(player);
        assertNotNull(queue, "ladder click on the freed slot must queue the player");
        assertSame(extra, queue.getLadder());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void addonButtonTakesFreeSlotsOnly(boolean ranked) {
        QueueMenuRegistryImpl registry = QueueMenuRegistryImpl.getInstance();
        List<Boolean> clicks = new ArrayList<>();
        try {
            registry.register(plugin, button("free", 20, ranked, clicks)); // slot of a ladder
            registry.register(plugin, button("taken", 45, ranked, clicks)); // quick match
            registry.register(plugin, button("other_menu", 51, !ranked, clicks));

            PlayerMock player = open(ranked);
            Inventory inventory = player.getOpenInventory().getTopInventory();
            assertEquals(Material.BLAZE_POWDER, itemType(inventory, 20));
            assertEquals(Material.NETHER_STAR, itemType(inventory, 45));
            assertEquals(Material.GRAY_STAINED_GLASS_PANE, itemType(inventory, 51));

            click(player, 20);
            assertEquals(List.of(ranked), clicks);
            assertNull(QueueManager.getInstance().getQueue(player));

            registry.unregisterAll(plugin);
            click(player, 20);
            assertEquals(1, clicks.size(), "a removed button does nothing in an open menu");
            player.closeInventory();
            assertEquals(
                    Material.GOLDEN_SWORD,
                    itemType(open(ranked).getOpenInventory().getTopInventory(), 20));
        } finally {
            registry.unregisterAll(plugin);
        }
    }

    private static QueueMenuButton button(String id, int slot, boolean shownInRanked, List<Boolean> clicks) {
        return new QueueMenuButton() {
            @Override
            public String getId() {
                return id;
            }

            @Override
            public int getSlot() {
                return slot;
            }

            @Override
            public ItemStack getIcon(boolean ranked) {
                return ranked == shownInRanked ? new ItemStack(Material.BLAZE_POWDER) : null;
            }

            @Override
            public void onClick(Player player, boolean ranked) {
                clicks.add(ranked);
            }
        };
    }

    private PlayerMock open(boolean ranked) {
        PlayerMock player = join("Layout" + playerCounter++);
        players.add(player);
        player.setOp(true);
        queueGui(ranked).open(player);
        tick(3);
        return player;
    }

    private static void click(PlayerMock player, int slot) {
        player.simulateInventoryClick(player.getOpenInventory(), ClickType.LEFT, slot);
        tick(3);
    }

    private static List<Material> controlTypes(Inventory inventory) {
        return List.of(
                itemType(inventory, 27), itemType(inventory, 4), itemType(inventory, 45), itemType(inventory, 53));
    }

    private static Material itemType(Inventory inventory, int slot) {
        ItemStack item = inventory.getItem(slot);
        assertNotNull(item, "item in slot " + slot);
        return item.getType();
    }

    private static String selectorPath(boolean ranked) {
        return "QUEUE." + (ranked ? "RANKED" : "UNRANKED") + ".SELECTOR-GUI";
    }

    private static GUI queueGui(boolean ranked) {
        return GUIManager.getInstance().searchGUI(ranked ? GUIType.Queue_Ranked : GUIType.Queue_Unranked);
    }

    private static void refreshQueues() {
        queueGui(false).update(true);
        queueGui(true).update(true);
    }
}

package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.api.BotRegistryImpl;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.gui.guis.selectors.ArenaSelectorGui;
import dev.nandi0813.practice.manager.gui.guis.selectors.DuelRoundSelectorGui;
import dev.nandi0813.practice.manager.gui.guis.selectors.LadderSelectorGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.StubBotProvider;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BotSelectorTest extends PluginTestBase {

    private static final StubBotProvider STUB = new StubBotProvider(false);

    @BeforeEach
    void registerProvider() {
        BotRegistryImpl.getInstance().register(plugin, STUB);
    }

    @AfterEach
    void unregisterProvider() {
        BotRegistryImpl.getInstance().unregister(STUB);
    }

    @Test
    void botLadderSelectorShowsUnsupportedAndDisabledLaddersWithReasons() {
        NormalLadder unsupported = ladder("selector-unsupported");
        unsupported.getKitData().getStorage()[1] = new ItemStack(Material.DIAMOND_AXE);
        NormalLadder disabled = ladder("selector-bot-disabled");
        disabled.getMatchTypes().remove(MatchType.BOT);
        NormalLadder unavailableToDuel =
                Fixtures.ladder("selector-no-duel", LadderType.BASIC, WeightClassType.UNRANKED);
        unavailableToDuel.getMatchTypes().remove(MatchType.DUEL);
        unsupported.setDisplayName("selector-unsupported");
        disabled.setDisplayName("selector-bot-disabled");
        unavailableToDuel.setDisplayName("selector-no-duel");
        var botPlayer = join("SelectorBot");
        LadderSelectorGui botGui =
                new LadderSelectorGui(ProfileManager.getInstance().getProfile(botPlayer), MatchType.BOT);
        String unsupportedLore =
                loreFor(botGui.getGui().get(1), unsupported.getDisplayName()).toLowerCase();
        String disabledLore = loreFor(botGui.getGui().get(1), disabled.getDisplayName());
        assertTrue(unsupportedLore.contains("diamond axe"));
        assertTrue(disabledLore.toLowerCase().contains("bot"));

        var duelPlayer = join("SelectorDuel");
        LadderSelectorGui duelGui =
                new LadderSelectorGui(ProfileManager.getInstance().getProfile(duelPlayer), MatchType.DUEL);
        assertFalse(hasItem(duelGui.getGui().get(1), unavailableToDuel.getDisplayName()));
    }

    @Test
    void botArenaSelectorShowsBusyAndFrozenAssignedArenasWithReasons() {
        NormalLadder ladder = ladder("selector-arena-ladder");
        Arena busy = Fixtures.arena("selector-busy", ladder);
        busy.setAvailable(false);
        Arena frozen = Fixtures.arena("selector-frozen", ladder);
        frozen.setFrozen(true);
        busy.setDisplayName("selector-busy");
        frozen.setDisplayName("selector-frozen");

        ArenaSelectorGui botGui = new ArenaSelectorGui(
                ladder,
                MatchType.BOT,
                new LadderSelectorGui(ProfileManager.getInstance().getProfile(join("SelectorArena")), MatchType.BOT));
        String busyLore = loreFor(botGui.getGui().get(1), busy.getDisplayName()).toLowerCase();
        String frozenLore =
                loreFor(botGui.getGui().get(1), frozen.getDisplayName()).toLowerCase();
        assertTrue(busyLore.contains("busy") || busyLore.contains("available"));
        assertTrue(frozenLore.contains("frozen"));

        PlayerMock clicker = join("SelectorArenaClick");
        clicker.setOp(true);
        botGui.open(clicker);
        tick(3);
        org.bukkit.inventory.Inventory opened = clicker.getOpenInventory().getTopInventory();
        int busySlot = findItemSlot(opened, busy.getDisplayName());
        assertTrue(busySlot >= 0);
        clicker.simulateInventoryClick(clicker.getOpenInventory(), ClickType.LEFT, busySlot);
        assertTrue(messages(clicker).stream().anyMatch(message -> {
            String normalized = message.toLowerCase();
            return normalized.contains("selector-busy") && normalized.contains("busy");
        }));
        assertTrue(clicker.getOpenInventory().getTopInventory() == opened);

        ArenaSelectorGui duelGui = new ArenaSelectorGui(
                ladder,
                MatchType.DUEL,
                new LadderSelectorGui(
                        ProfileManager.getInstance().getProfile(join("SelectorArenaDuel")), MatchType.DUEL));
        assertFalse(hasItem(duelGui.getGui().get(1), busy.getDisplayName()));
    }

    @Test
    void roundSelectorTeamSizeClampsBetweenOneAndFour() {
        NormalLadder ladder = ladder("selector-team");
        PlayerMock clicker = join("SelectorTeam");
        DuelRoundSelectorGui botGui = new DuelRoundSelectorGui(
                MatchType.BOT,
                ladder,
                null,
                new LadderSelectorGui(ProfileManager.getInstance().getProfile(clicker), MatchType.BOT),
                null);
        clicker.setOp(true);
        botGui.open(clicker);
        tick(3);
        assertTrue(teamSizeName(botGui).contains("Team size: 1"));

        for (int i = 0; i < 5; i++) clicker.simulateInventoryClick(clicker.getOpenInventory(), ClickType.RIGHT, 2);
        assertTrue(teamSizeName(botGui).contains("Team size: 4"));

        for (int i = 0; i < 5; i++) clicker.simulateInventoryClick(clicker.getOpenInventory(), ClickType.LEFT, 2);
        assertTrue(teamSizeName(botGui).contains("Team size: 1"));

        DuelRoundSelectorGui duelGui = new DuelRoundSelectorGui(
                MatchType.DUEL,
                ladder,
                null,
                new LadderSelectorGui(
                        ProfileManager.getInstance().getProfile(join("SelectorTeamDuel")), MatchType.DUEL),
                null);
        ItemStack duelSlot = duelGui.getGui().get(1).getItem(2);
        assertTrue(duelSlot == null || duelSlot.getType().isAir());
    }

    private static String teamSizeName(DuelRoundSelectorGui gui) {
        return gui.getGui().get(1).getItem(2).getItemMeta().getDisplayName().replaceAll("§.", "");
    }

    private static NormalLadder ladder(String name) {
        NormalLadder ladder = Fixtures.ladder(name, LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.getMatchTypes().add(MatchType.BOT);
        ladder.setDisplayName(name);
        return ladder;
    }

    private static String loreFor(org.bukkit.inventory.Inventory inventory, String displayName) {
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.getItemMeta().getDisplayName().contains(displayName)) {
                return String.valueOf(item.getItemMeta().getLore());
            }
        }
        return "";
    }

    private static boolean hasItem(org.bukkit.inventory.Inventory inventory, String displayName) {
        return inventory.getContents().length > 0
                && java.util.Arrays.stream(inventory.getContents())
                        .anyMatch(item -> item != null
                                && item.getItemMeta().getDisplayName().contains(displayName));
    }

    private static int findItemSlot(org.bukkit.inventory.Inventory inventory, String displayName) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item != null && item.getItemMeta().getDisplayName().contains(displayName)) return slot;
        }
        return -1;
    }
}

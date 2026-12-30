package dev.nandi0813.practice.manager.duel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.environment.ArenaTime;
import dev.nandi0813.practice.manager.arena.environment.ArenaWeather;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.guis.selectors.DuelRoundSelectorGui;
import dev.nandi0813.practice.manager.gui.guis.selectors.DuelSettingsGui;
import dev.nandi0813.practice.manager.gui.guis.selectors.LadderSelectorGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import java.util.Map;
import org.bukkit.GameMode;
import org.bukkit.WeatherType;
import org.bukkit.attribute.Attribute;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class DuelSettingsTest extends PluginTestBase {

    static NormalLadder basicLadder;
    static NormalLadder buildLadder;
    static NormalLadder sumoLadder;
    static NormalLadder boxingLadder;
    static NormalLadder bedWarsLadder;
    static NormalLadder spleefLadder;
    static Arena basicArena;

    @BeforeAll
    static void setUpFixtures() {
        basicLadder = Fixtures.ladder("DSBasic", LadderType.BASIC, WeightClassType.UNRANKED);
        buildLadder = Fixtures.ladder("DSBuild", LadderType.BUILD, WeightClassType.UNRANKED);
        sumoLadder = Fixtures.ladder("DSSumo", LadderType.SUMO, WeightClassType.UNRANKED);
        boxingLadder = Fixtures.ladder("DSBoxing", LadderType.BOXING, WeightClassType.UNRANKED);
        bedWarsLadder = Fixtures.ladder("DSBedWars", LadderType.BEDWARS, WeightClassType.UNRANKED);
        spleefLadder = Fixtures.ladder("DSSpleef", LadderType.SPLEEF, WeightClassType.UNRANKED);
        basicArena = Fixtures.arena("DSBasicArena", basicLadder);
    }

    @Test
    void ladderTypeFilteringIsLogical() {
        List<DuelSettingType> basicDuel = DuelSettingType.applicableSettings(basicLadder, MatchType.DUEL);
        assertTrue(basicDuel.contains(DuelSettingType.GAMEMODE));
        assertTrue(basicDuel.contains(DuelSettingType.NATURAL_REGEN));
        assertTrue(basicDuel.contains(DuelSettingType.HEARTS));
        assertTrue(basicDuel.contains(DuelSettingType.FALL_DAMAGE));
        assertTrue(basicDuel.contains(DuelSettingType.WORLD_BORDER_TIME));
        assertFalse(basicDuel.contains(DuelSettingType.RESET_BUILD_AFTER_ROUND));
        assertFalse(basicDuel.contains(DuelSettingType.PROTECT_ARENA_BLOCKS));
        assertFalse(basicDuel.contains(DuelSettingType.EXPLOSION_BREAK_BLOCKS));
        assertFalse(basicDuel.contains(DuelSettingType.BLOCK_DROP_ITEMS));
        assertFalse(basicDuel.contains(DuelSettingType.TNT_AUTO_IGNITE));
        assertFalse(basicDuel.contains(DuelSettingType.EXPLOSIVE_BEDS));
        assertFalse(basicDuel.contains(DuelSettingType.SIPHON));

        List<DuelSettingType> basicParty = DuelSettingType.applicableSettings(basicLadder, MatchType.PARTY_SPLIT);
        assertTrue(basicParty.contains(DuelSettingType.SIPHON));

        List<DuelSettingType> buildDuel = DuelSettingType.applicableSettings(buildLadder, MatchType.DUEL);
        assertFalse(buildDuel.contains(DuelSettingType.GAMEMODE));
        assertTrue(buildDuel.contains(DuelSettingType.RESET_BUILD_AFTER_ROUND));
        assertTrue(buildDuel.contains(DuelSettingType.PROTECT_ARENA_BLOCKS));
        assertTrue(buildDuel.contains(DuelSettingType.EXPLOSION_BREAK_BLOCKS));
        assertTrue(buildDuel.contains(DuelSettingType.BLOCK_DROP_ITEMS));
        assertTrue(buildDuel.contains(DuelSettingType.TNT_AUTO_IGNITE));
        assertTrue(buildDuel.contains(DuelSettingType.EXPLOSIVE_BEDS));

        List<DuelSettingType> sumoDuel = DuelSettingType.applicableSettings(sumoLadder, MatchType.DUEL);
        assertTrue(sumoDuel.contains(DuelSettingType.MATCH_TIME));
        assertTrue(sumoDuel.contains(DuelSettingType.WEATHER));
        assertTrue(sumoDuel.contains(DuelSettingType.GAMEMODE));
        assertTrue(sumoDuel.contains(DuelSettingType.START_COUNTDOWN));
        assertFalse(sumoDuel.contains(DuelSettingType.NATURAL_REGEN));
        assertFalse(sumoDuel.contains(DuelSettingType.HEARTS));
        assertFalse(sumoDuel.contains(DuelSettingType.FALL_DAMAGE));
        assertFalse(sumoDuel.contains(DuelSettingType.DAMAGE_INCREASE));
        assertFalse(sumoDuel.contains(DuelSettingType.WORLD_BORDER_TIME));
        assertFalse(sumoDuel.contains(DuelSettingType.GLOW_TIME));
        assertFalse(sumoDuel.contains(DuelSettingType.ITEM_DROPS));

        List<DuelSettingType> boxingDuel = DuelSettingType.applicableSettings(boxingLadder, MatchType.DUEL);
        assertTrue(boxingDuel.contains(DuelSettingType.HIT_DELAY));
        assertTrue(boxingDuel.contains(DuelSettingType.DAMAGE_TICKS));
        assertFalse(boxingDuel.contains(DuelSettingType.HEARTS));
        assertFalse(boxingDuel.contains(DuelSettingType.NATURAL_REGEN));

        List<DuelSettingType> bedWarsDuel = DuelSettingType.applicableSettings(bedWarsLadder, MatchType.DUEL);
        assertTrue(bedWarsDuel.contains(DuelSettingType.SIPHON));
        assertFalse(bedWarsDuel.contains(DuelSettingType.EXPLOSIVE_BEDS));
        assertFalse(bedWarsDuel.contains(DuelSettingType.GAMEMODE));
        assertFalse(bedWarsDuel.contains(DuelSettingType.WORLD_BORDER_TIME));

        List<DuelSettingType> spleefDuel = DuelSettingType.applicableSettings(spleefLadder, MatchType.DUEL);
        assertFalse(spleefDuel.contains(DuelSettingType.DAMAGE_TICKS));
        assertFalse(spleefDuel.contains(DuelSettingType.HIT_DELAY));
        assertFalse(spleefDuel.contains(DuelSettingType.RESET_BUILD_AFTER_ROUND));
        assertFalse(spleefDuel.contains(DuelSettingType.BLOCK_DROP_ITEMS));

        assertTrue(
                DuelSettingType.applicableSettings(basicLadder, MatchType.BOT).isEmpty());
    }

    @Test
    void duelSettingsGuiTogglesResetsAndRunsCustomItems() {
        PlayerMock player = join("DSGuiPlayer");
        player.addAttachment(plugin, "zpp.duel.selectrounds", true);
        player.addAttachment(plugin, "zpp.duel.settings", true);

        GUIFile.getConfig().set("GUIS.DUEL-SETTINGS.CUSTOM-ITEMS.TEST_BTN.ENABLED", true);
        GUIFile.getConfig().set("GUIS.DUEL-SETTINGS.CUSTOM-ITEMS.TEST_BTN.SLOT", 51);
        GUIFile.getConfig().set("GUIS.DUEL-SETTINGS.CUSTOM-ITEMS.TEST_BTN.NAME", "<green>Test");
        GUIFile.getConfig().set("GUIS.DUEL-SETTINGS.CUSTOM-ITEMS.TEST_BTN.MATERIAL", "EMERALD");
        GUIFile.getConfig().set("GUIS.DUEL-SETTINGS.CUSTOM-ITEMS.TEST_BTN.COMMAND", "divisions");
        GUIFile.getConfig().set("GUIS.DUEL-SETTINGS.CUSTOM-ITEMS.TEST_BTN.EXECUTOR", "PLAYER");
        GUIFile.getConfig().set("GUIS.DUEL-SETTINGS.CUSTOM-ITEMS.TEST_BTN.CLOSE-ON-CLICK", false);

        try {
            LadderSelectorGui back =
                    new LadderSelectorGui(ProfileManager.getInstance().getProfile(player), MatchType.DUEL);
            DuelRoundSelectorGui roundGui =
                    new DuelRoundSelectorGui(MatchType.DUEL, basicLadder, basicArena, back, null);
            roundGui.open(player);
            tick(3);

            // Slot 2 remains empty for non-bot duels; slot 4 holds Duel Settings.
            ItemStack slot2 = roundGui.getGui().get(1).getItem(2);
            assertTrue(slot2 == null || slot2.getType().isAir());
            assertNotNull(roundGui.getGui().get(1).getItem(4));

            // Click slot 4 -> opens DuelSettingsGui
            player.simulateInventoryClick(player.getOpenInventory(), ClickType.LEFT, 4);
            tick(3);
            assertTrue(GUIManager.getInstance().getOpenGUI().get(player) instanceof DuelSettingsGui);
            DuelSettingsGui settingsGui =
                    (DuelSettingsGui) GUIManager.getInstance().getOpenGUI().get(player);

            // Custom item is rendered at slot 51.
            assertNotNull(settingsGui.getGui().get(1).getItem(51));

            // Find NATURAL_REGEN and HEARTS slots and modify them.
            int regenSlot = findSlot(settingsGui, DuelSettingType.NATURAL_REGEN);
            int heartsSlot = findSlot(settingsGui, DuelSettingType.HEARTS);
            assertTrue(regenSlot >= 0);
            assertTrue(heartsSlot >= 0);
            assertEquals(-1, findSlot(settingsGui, DuelSettingType.TNT_AUTO_IGNITE));

            player.simulateInventoryClick(player.getOpenInventory(), ClickType.LEFT, regenSlot);
            player.simulateInventoryClick(player.getOpenInventory(), ClickType.RIGHT, heartsSlot);
            tick(2);

            assertFalse(roundGui.getDuelSettings().resolveNaturalRegen(basicLadder));
            assertEquals(basicLadder.getHearts() + 1, roundGui.getDuelSettings().resolveHearts(basicLadder));
            assertEquals(
                    2,
                    roundGui.getDuelSettings()
                            .getModifiedSettings(basicLadder, basicArena, MatchType.DUEL)
                            .size());

            // Click Reset to Defaults (slot 49)
            player.simulateInventoryClick(player.getOpenInventory(), ClickType.LEFT, 49);
            tick(2);
            assertFalse(roundGui.getDuelSettings().hasChanges(basicLadder, basicArena, MatchType.DUEL));
            assertNull(roundGui.getDuelSettings().getHearts());
        } finally {
            GUIFile.getConfig().set("GUIS.DUEL-SETTINGS.CUSTOM-ITEMS.TEST_BTN", null);
            quit(player);
        }
    }

    @Test
    void duelRequestAppliesSettingsOverridesToLiveMatchAndRestoresOnEnd() {
        PlayerMock a = join("DSLiveA");
        PlayerMock b = join("DSLiveB");

        DuelSettings settings = DuelSettings.empty();
        settings.setMatchTime(ArenaTime.NIGHT);
        settings.setWeather(ArenaWeather.RAIN);
        settings.setLocatorBar(true);
        settings.setNaturalRegen(false);
        settings.setHungerLoss(false);
        settings.setStartingSaturation(8);
        settings.setHearts(15);
        settings.setFallDamage(false);
        settings.setDamageIncrease(20);
        settings.setDamageTicks(10);
        settings.setGameMode(GameMode.ADVENTURE);
        settings.setCrafting(true);
        settings.setItemDrops(false);
        settings.setRemoveEmptyBottles(false);
        settings.setStartCountdown(0);

        DuelRequest request = new DuelRequest(a, b, basicLadder, basicArena, 1);
        request.setDuelSettings(settings);
        assertFalse(request.formatModifiedSettingsSummary().isBlank());

        DuelManager.getInstance().sendRequest(request);
        b.performCommand("accept DSLiveA");

        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "duel start");
        Match match = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> match.getStatus() == MatchStatus.LIVE, 300, "match live");
        tick(5);

        assertFalse(match.isRegenEnabled());
        assertFalse(match.isHungerEnabled());
        assertFalse(match.isFallDamageEnabled());
        assertEquals(20, match.getEffectiveDamageIncrease());
        assertTrue(match.isCraftingEnabled());
        assertFalse(match.isItemDropsEnabled());
        assertFalse(match.isRemoveEmptyBottlesEnabled());
        assertEquals(15, match.getEffectiveHearts());
        assertEquals(10, match.getEffectiveDamageTicks());
        assertEquals(GameMode.ADVENTURE, match.getEffectiveGameMode());

        assertEquals(30.0, a.getAttribute(Attribute.MAX_HEALTH).getBaseValue(), 0.01);
        assertEquals(8.0f, a.getSaturation(), 0.01f);
        assertEquals(10, a.getMaximumNoDamageTicks());
        assertEquals(GameMode.ADVENTURE, a.getGameMode());
        assertEquals(ArenaTime.NIGHT.getTicks(), a.getPlayerTime());
        assertEquals(WeatherType.DOWNFALL, a.getPlayerWeather());

        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(match), 400, "match end");
        tick(5);

        // Player state restored on return to lobby.
        assertEquals(DuelSettings.DEFAULT_DAMAGE_TICKS, a.getMaximumNoDamageTicks());
        assertEquals(GameMode.SURVIVAL, a.getGameMode());

        quit(a);
        quit(b);
    }

    @Test
    void perLadderDuelSettingsToggleHidesAndPersists() {
        PlayerMock player = join("DSTogglePlayer");
        player.addAttachment(plugin, "zpp.duel.selectrounds", true);
        player.addAttachment(plugin, "zpp.duel.settings", true);

        NormalLadder toggleLadder = Fixtures.ladder("DSToggleLadder", LadderType.BASIC, WeightClassType.UNRANKED);
        assertTrue(toggleLadder.isDuelSettings());
        assertTrue(DuelSettingsGui.canOpen(player, MatchType.DUEL, toggleLadder));

        toggleLadder.setDuelSettings(false);
        toggleLadder.setData();
        toggleLadder.setDuelSettings(true);
        toggleLadder.getData();
        assertFalse(toggleLadder.isDuelSettings());
        assertFalse(DuelSettingsGui.canOpen(player, MatchType.DUEL, toggleLadder));

        LadderSelectorGui back =
                new LadderSelectorGui(ProfileManager.getInstance().getProfile(player), MatchType.DUEL);
        DuelRoundSelectorGui roundGui = new DuelRoundSelectorGui(MatchType.DUEL, toggleLadder, null, back, null);
        roundGui.open(player);
        tick(3);

        ItemStack slot4 = roundGui.getGui().get(1).getItem(4);
        assertTrue(slot4 == null || slot4.getType().isAir());

        player.simulateInventoryClick(player.getOpenInventory(), ClickType.LEFT, 4);
        tick(3);
        assertFalse(GUIManager.getInstance().getOpenGUI().get(player) instanceof DuelSettingsGui);

        quit(player);
    }

    private static int findSlot(DuelSettingsGui gui, DuelSettingType target) {
        for (Map.Entry<Integer, DuelSettingType> entry : gui.getSettingSlots().entrySet()) {
            if (entry.getValue() == target) return entry.getKey();
        }
        return -1;
    }
}

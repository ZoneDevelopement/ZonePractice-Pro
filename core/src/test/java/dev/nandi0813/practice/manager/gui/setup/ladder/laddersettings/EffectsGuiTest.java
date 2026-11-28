package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.util.KitData;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class EffectsGuiTest extends PluginTestBase {

    @Test
    void applyClickCyclesLevelDurationAndRemoval() {
        List<PotionEffect> effects = EffectsGui.applyClick(new ArrayList<>(), PotionEffectType.SPEED, ClickType.LEFT);
        assertEquals(1, effects.size());
        assertEquals(0, effects.getFirst().getAmplifier());
        assertTrue(effects.getFirst().isInfinite());

        effects = EffectsGui.applyClick(effects, PotionEffectType.SPEED, ClickType.LEFT);
        assertEquals(1, effects.getFirst().getAmplifier());

        effects = EffectsGui.applyClick(effects, PotionEffectType.SPEED, ClickType.RIGHT);
        assertEquals(0, effects.getFirst().getAmplifier());

        effects = EffectsGui.applyClick(effects, PotionEffectType.SPEED, ClickType.SHIFT_LEFT);
        assertEquals(EffectsGui.STEP_TICKS, effects.getFirst().getDuration());

        effects = EffectsGui.applyClick(effects, PotionEffectType.SPEED, ClickType.SHIFT_LEFT);
        assertEquals(2 * EffectsGui.STEP_TICKS, effects.getFirst().getDuration());

        effects = EffectsGui.applyClick(effects, PotionEffectType.SPEED, ClickType.SHIFT_RIGHT);
        assertEquals(EffectsGui.STEP_TICKS, effects.getFirst().getDuration());

        effects = EffectsGui.applyClick(effects, PotionEffectType.SPEED, ClickType.SHIFT_RIGHT);
        assertTrue(effects.getFirst().isInfinite());

        effects = EffectsGui.applyClick(effects, PotionEffectType.SPEED, ClickType.RIGHT);
        assertTrue(effects.isEmpty());

        assertTrue(EffectsGui.applyClick(new ArrayList<>(), PotionEffectType.SPEED, ClickType.RIGHT)
                .isEmpty());
    }

    @Test
    void clickingAnEffectSlotEditsTheLadderKit() {
        Fixture f = open("EffectsClickKit", false);

        InventoryClickEvent event = click(f, f.gui().getTypes().indexOf(PotionEffectType.SPEED), ClickType.LEFT);

        assertEquals(1, f.ladder().getKitData().getEffects().size());
        PotionEffect effect = f.ladder().getKitData().getEffects().getFirst();
        assertEquals(PotionEffectType.SPEED, effect.getType());
        assertEquals(0, effect.getAmplifier());
        assertTrue(event.isCancelled());

        quit(f.player());
    }

    @Test
    void enabledLadderIsNotEdited() {
        Fixture f = open("EffectsClickEnabled", true);

        InventoryClickEvent event = click(f, f.gui().getTypes().indexOf(PotionEffectType.SPEED), ClickType.LEFT);

        assertTrue(f.ladder().getKitData().getEffects().isEmpty());
        assertTrue(event.isCancelled());

        quit(f.player());
    }

    @Test
    void savingNoEffectsRemovesTheStoredList() {
        YamlConfiguration config = new YamlConfiguration();
        KitData kitData = new KitData();

        kitData.setEffects(List.of(new PotionEffect(PotionEffectType.SPEED, 600, 0)));
        kitData.saveData(config, null);
        assertTrue(config.isSet("effects"));

        kitData.setEffects(new ArrayList<>());
        kitData.saveData(config, null);
        assertFalse(config.isSet("effects"));
    }

    private static Fixture open(String name, boolean enabled) {
        NormalLadder ladder = Fixtures.ladder(name, LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.setEnabled(enabled);
        LadderSetupManager.getInstance().buildLadderSetupGUIs(ladder);
        EffectsGui gui = (EffectsGui) LadderSetupManager.getGUI(ladder, GUIType.Ladder_Effects);
        PlayerMock player = join(name);
        gui.open(player);
        return new Fixture(ladder, gui, player);
    }

    private static InventoryClickEvent click(Fixture f, int slot, ClickType type) {
        InventoryClickEvent event = new InventoryClickEvent(
                f.player().getOpenInventory(),
                InventoryType.SlotType.CONTAINER,
                slot,
                type,
                type.isShiftClick() ? InventoryAction.MOVE_TO_OTHER_INVENTORY : InventoryAction.PICKUP_ALL);
        f.gui().handleClickEvent(event);
        return event;
    }

    private record Fixture(NormalLadder ladder, EffectsGui gui, PlayerMock player) {}
}

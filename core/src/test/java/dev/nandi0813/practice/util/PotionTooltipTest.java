package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.testkit.PluginTestBase;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.PotionContents;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

final class PotionTooltipTest extends PluginTestBase {

    @Test
    void hidesPotionContents() {
        ItemStack potion = new ItemStack(Material.POTION);
        potion.setData(
                DataComponentTypes.POTION_CONTENTS,
                PotionContents.potionContents().build());

        ItemCreateUtil.hidePotionContents(potion);

        assertTrue(potion.getData(DataComponentTypes.TOOLTIP_DISPLAY)
                .hiddenComponents()
                .contains(DataComponentTypes.POTION_CONTENTS));
    }

    @Test
    void keepsAlreadyHiddenComponents() {
        ItemStack potion = new ItemStack(Material.POTION);
        potion.setData(
                DataComponentTypes.POTION_CONTENTS,
                PotionContents.potionContents().build());
        potion.setData(
                DataComponentTypes.TOOLTIP_DISPLAY,
                TooltipDisplay.tooltipDisplay()
                        .addHiddenComponents(DataComponentTypes.ATTRIBUTE_MODIFIERS)
                        .build());

        ItemCreateUtil.hidePotionContents(potion);

        TooltipDisplay display = potion.getData(DataComponentTypes.TOOLTIP_DISPLAY);
        assertTrue(display.hiddenComponents().contains(DataComponentTypes.ATTRIBUTE_MODIFIERS));
        assertTrue(display.hiddenComponents().contains(DataComponentTypes.POTION_CONTENTS));
    }

    @Test
    void ignoresItemsWithoutPotionContents() {
        ItemStack stone = new ItemStack(Material.STONE);

        ItemCreateUtil.hidePotionContents(stone);

        assertFalse(stone.hasData(DataComponentTypes.TOOLTIP_DISPLAY));
    }
}

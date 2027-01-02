package dev.nandi0813.practice.manager.gui.guis.cosmetics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

final class CosmeticsHubGuiLoreTest {

    @Test
    void blankOptionalTextDoesNotAddLoreOrSeparator() {
        List<String> lore = new ArrayList<>(List.of("<gray>Base lore"));
        List<String> optional = new ArrayList<>();

        CosmeticsHubLoreUtil.addOptionalLoreLine(optional, "", "%value%", "Enabled");
        CosmeticsHubLoreUtil.addOptionalLoreLine(optional, "<gray>Active: %value%", "%value%", " ");
        CosmeticsHubLoreUtil.appendOptionalLore(lore, optional);

        assertTrue(optional.isEmpty());
        assertEquals(List.of("<gray>Base lore"), lore);
    }

    @Test
    void nonEmptyOptionalTextGetsOneSeparator() {
        List<String> lore = new ArrayList<>(List.of("<gray>Base lore"));
        List<String> optional = new ArrayList<>();

        CosmeticsHubLoreUtil.addOptionalLoreLine(optional, "<gray>Active: %value%", "%value%", "Enabled");
        CosmeticsHubLoreUtil.appendOptionalLore(lore, optional);

        assertEquals(List.of("<gray>Base lore", "", "<gray>Active: Enabled"), lore);
    }

    @Test
    void doesNotAddDuplicateSeparatorWhenBaseLoreAlreadyEndsWithOne() {
        List<String> lore = new ArrayList<>(List.of("<gray>Base lore", ""));
        List<String> optional = new ArrayList<>(List.of("<gray>Active: Enabled"));

        CosmeticsHubLoreUtil.appendOptionalLore(lore, optional);

        assertEquals(List.of("<gray>Base lore", "", "<gray>Active: Enabled"), lore);
    }
}

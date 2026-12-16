package dev.nandi0813.practice.manager.playerkit.guis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.ladder.abstraction.playercustom.CustomLadder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class KitEffectsGuiTest extends PluginTestBase {

    @Test
    void editsTheCustomKitEffects() {
        PlayerMock player = join("KitEffectsEdit");
        CustomLadder customLadder = firstCustomLadder(player);
        KitEffectsGUI gui = new KitEffectsGUI(customLadder, null);
        gui.open(player);
        tick(2);
        int slot = gui.getTypes().indexOf(PotionEffectType.SPEED);

        gui.handleClickEvent(click(player, slot, ClickType.LEFT));

        assertEquals(1, customLadder.getKitData().getEffects().size());
        PotionEffect effect = customLadder.getKitData().getEffects().getFirst();
        assertEquals(PotionEffectType.SPEED, effect.getType());
        assertEquals(0, effect.getAmplifier());
        assertTrue(effect.isInfinite());

        gui.handleClickEvent(click(player, slot, ClickType.RIGHT));

        assertTrue(customLadder.getKitData().getEffects().isEmpty());

        quit(player);
    }

    private static CustomLadder firstCustomLadder(PlayerMock player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile.getCustomLadders().isEmpty())
            profile.getCustomLadders().add(new CustomLadder(profile, "player-custom-kit.0", 1));
        return profile.getCustomLadders().getFirst();
    }

    private static InventoryClickEvent click(PlayerMock player, int slot, ClickType type) {
        return new InventoryClickEvent(
                player.getOpenInventory(), InventoryType.SlotType.CONTAINER, slot, type, InventoryAction.PICKUP_ALL);
    }
}

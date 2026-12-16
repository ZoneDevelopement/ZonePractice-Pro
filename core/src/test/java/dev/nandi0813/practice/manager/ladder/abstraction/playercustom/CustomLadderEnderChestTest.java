package dev.nandi0813.practice.manager.ladder.abstraction.playercustom;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class CustomLadderEnderChestTest extends PluginTestBase {

    @Test
    void enderChestSurvivesSaveAndLoad() {
        PlayerMock player = join("CustomLadderEcPlayer");
        Profile profile = ProfileManager.getInstance().getProfile(player);
        String path = "player-custom-kit.ender-chest-test";

        CustomLadder customLadder = new CustomLadder(profile, path, 1);
        ItemStack[] enderChest = new ItemStack[27];
        enderChest[4] = new ItemStack(Material.EMERALD, 3);
        customLadder.getKitData().setEnderChest(enderChest);
        customLadder.setData();

        CustomLadder loaded = new CustomLadder(profile, path, 1);
        ItemStack saved = loaded.getKitData().getEnderChest()[4];
        assertEquals(Material.EMERALD, saved.getType());
        assertEquals(3, saved.getAmount());

        quit(player);
    }
}

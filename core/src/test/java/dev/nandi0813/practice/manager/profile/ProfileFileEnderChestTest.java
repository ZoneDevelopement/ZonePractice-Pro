package dev.nandi0813.practice.manager.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.nandi0813.practice.manager.fight.match.util.CustomKit;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ProfileFileEnderChestTest extends PluginTestBase {

    @Test
    void customKitEnderChestSurvivesSaveAndLoad() {
        NormalLadder ladder = Fixtures.ladder("EcRoundTrip", LadderType.BASIC, WeightClassType.UNRANKED);
        PlayerMock player = join("EcRoundTripPlayer");
        Profile profile = ProfileManager.getInstance().getProfile(player);

        ItemStack[] layout = new ItemStack[27];
        layout[7] = new ItemStack(Material.GOLD_INGOT, 3);
        CustomKit kit = new CustomKit(null, new ItemStack[36], new ItemStack[4], new ItemStack[1]);
        kit.setEnderChest(layout);
        profile.getUnrankedCustomKits().put(ladder, new HashMap<>(Map.of(1, kit)));

        profile.getFile().setData();
        profile.getUnrankedCustomKits().put(ladder, new HashMap<>());
        profile.getFile().getData();

        CustomKit loaded = profile.getUnrankedCustomKits().get(ladder).get(1);
        assertEquals(Material.GOLD_INGOT, loaded.getEnderChest()[7].getType());
        assertEquals(3, loaded.getEnderChest()[7].getAmount());

        quit(player);
    }

    @Test
    void missingEnderChestKeyLoadsAsNull() {
        NormalLadder ladder = Fixtures.ladder("EcMissingKey", LadderType.BASIC, WeightClassType.UNRANKED);
        PlayerMock player = join("EcMissingKeyPlayer");
        Profile profile = ProfileManager.getInstance().getProfile(player);

        CustomKit kit = new CustomKit(null, new ItemStack[36], new ItemStack[4], new ItemStack[1]);
        profile.getUnrankedCustomKits().put(ladder, new HashMap<>(Map.of(1, kit)));

        profile.getFile().setData();
        profile.getUnrankedCustomKits().put(ladder, new HashMap<>());
        profile.getFile().getData();

        assertNull(profile.getUnrankedCustomKits().get(ladder).get(1).getEnderChest());

        quit(player);
    }
}

package dev.nandi0813.practice.manager.gui.guis.cosmetics.armortrim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.cosmetics.CosmeticsData;
import dev.nandi0813.practice.manager.profile.cosmetics.CosmeticsPermissionManager;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorSlot;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorTrimTier;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.lang.reflect.Field;
import java.util.List;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class TrimSelectionGuiTest extends PluginTestBase {

    private static final int FIRST_SLOT = 10;

    // MockBukkit's trim registries list no keys, so the plugin registers no trims at boot.
    @BeforeAll
    static void registerTrims() throws ReflectiveOperationException {
        register("REGISTERED_PATTERNS", TrimPattern.COAST);
        register("REGISTERED_MATERIALS", TrimMaterial.GOLD);
    }

    @SuppressWarnings("unchecked")
    private static void register(String field, Object trim) throws ReflectiveOperationException {
        Field list = CosmeticsPermissionManager.class.getDeclaredField(field);
        list.setAccessible(true);
        ((List<Object>) list.get(null)).add(trim);
    }

    private static void click(PlayerMock player, GUI gui) {
        gui.open(player);
        tick(3);
        gui.handleClickEvent(new InventoryClickEvent(
                player.getOpenInventory(),
                InventoryType.SlotType.CONTAINER,
                FIRST_SLOT,
                ClickType.LEFT,
                InventoryAction.PICKUP_ALL));
    }

    @Test
    void needsTierAndTrimPermission() {
        PlayerMock player = join("TrimSelect");
        Profile profile = ProfileManager.getInstance().getProfile(player);
        CosmeticsData data = profile.getCosmeticsData();
        ArmorTrimTier tier = data.getActiveTier();
        TrimPattern pattern = TrimPattern.COAST;
        TrimMaterial material = TrimMaterial.GOLD;
        GUI patterns = new PatternSelectionGui(profile, ArmorSlot.BOOTS, null);
        GUI materials = new MaterialSelectionGui(profile, ArmorSlot.BOOTS, null);
        String node = "zpp.cosmetics.armortrim.";
        messages(player);

        player.addAttachment(plugin, node + "pattern." + CosmeticsPermissionManager.getTrimId(pattern), true);
        click(player, patterns);
        assertEquals(1, messages(player).size());
        assertNull(data.getPattern(tier, ArmorSlot.BOOTS));

        player.addAttachment(plugin, tier.getPermissionNode(), true);
        click(player, patterns);
        assertSame(pattern, data.getPattern(tier, ArmorSlot.BOOTS));

        click(player, materials);
        assertEquals(1, messages(player).size());
        assertNull(data.getMaterial(tier, ArmorSlot.BOOTS));

        player.addAttachment(plugin, node + "material." + CosmeticsPermissionManager.getTrimId(material), true);
        click(player, materials);
        assertSame(material, data.getMaterial(tier, ArmorSlot.BOOTS));
        quit(player);
    }
}

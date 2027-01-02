package dev.nandi0813.practice.manager.gui.guis.cosmetics.shield;

import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.cosmetics.preset.CosmeticPresetManager;
import dev.nandi0813.practice.manager.profile.cosmetics.preset.ShieldPreset;
import dev.nandi0813.practice.manager.profile.cosmetics.shield.ShieldLayout;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Banner;
import org.bukkit.block.BlockState;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

/**
 * Static utility for applying shield layout designs to ItemStacks and player inventories.
 */
public final class ShieldCosmeticsUtil {

    private ShieldCosmeticsUtil() {}

    /**
     * Applies the active layout of the player's profile to every SHIELD item in their inventory.
     * Called on join and whenever the active layout changes.
     */
    public static void applyShieldToPlayer(Player player) {
        if (player == null) return;
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null || profile.getCosmeticsData() == null) return;

        ShieldPreset preset = CosmeticPresetManager.getActiveShieldPreset(player, profile.getCosmeticsData());
        ShieldLayout active =
                preset != null ? preset.layout() : profile.getCosmeticsData().getActiveShieldLayout();

        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType() != Material.SHIELD) continue;
            if (active != null) {
                applyLayoutToItem(item, active);
            }
            // No active layout → leave the shield completely untouched (plain default look)
        }
        player.updateInventory();
    }

    /** Removes the design from the shields the player holds, after the active layout is taken off. */
    static void clearShields(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType() != Material.SHIELD) continue;
            item.resetData(DataComponentTypes.BASE_COLOR);
            item.resetData(DataComponentTypes.BANNER_PATTERNS);
        }
        applyShieldToPlayer(player);
    }

    /** Applies a ShieldLayout to a shield ItemStack using the BlockStateMeta API. */
    public static void applyLayoutToItem(ItemStack shield, ShieldLayout layout) {
        if (shield == null || shield.getType() != Material.SHIELD || layout == null) return;

        var meta = shield.getItemMeta();
        if (!(meta instanceof BlockStateMeta bsm)) return;

        BlockState bs = bsm.getBlockState();
        if (!(bs instanceof Banner banner)) return;

        banner.setBaseColor(layout.getBaseColor() != null ? layout.getBaseColor() : DyeColor.WHITE);
        banner.setPatterns(new ArrayList<>());
        for (ShieldLayout.PatternLayer layer : layout.getLayers()) {
            banner.addPattern(new Pattern(layer.color(), layer.pattern()));
        }
        bsm.setBlockState(banner);
        shield.setItemMeta(bsm);
    }

    /** The layout at the index, or null when it was deleted. */
    static ShieldLayout getLayout(Profile profile, int index) {
        List<ShieldLayout> layouts = profile.getCosmeticsData().getShieldLayouts();
        return index < 0 || index >= layouts.size() ? null : layouts.get(index);
    }

    /** LIGHT_BLUE becomes "Light blue". */
    static String formatName(String raw) {
        String lower = raw.replace('_', ' ').toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    static String patternName(PatternType pattern) {
        if (pattern == null) return "Unknown";

        NamespacedKey key = RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.BANNER_PATTERN)
                .getKey(pattern);
        return formatName(key != null ? key.getKey() : String.valueOf(pattern));
    }

    static Material wool(DyeColor color) {
        return Material.valueOf(color.name() + "_WOOL");
    }

    static Material banner(DyeColor color) {
        return Material.valueOf(color.name() + "_BANNER");
    }
}

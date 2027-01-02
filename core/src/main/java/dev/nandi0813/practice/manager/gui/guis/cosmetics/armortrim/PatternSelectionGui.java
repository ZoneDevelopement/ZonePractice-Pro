package dev.nandi0813.practice.manager.gui.guis.cosmetics.armortrim;

import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.cosmetics.CosmeticsPermissionManager;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorSlot;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorTrimTier;
import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.inventory.meta.trim.TrimPattern;

public class PatternSelectionGui extends TrimSelectionGui<TrimPattern> {

    private static final Layout LAYOUT = Layout.load("Pattern");

    public PatternSelectionGui(Profile profile, ArmorSlot armorSlot, GUI backToGui) {
        super(
                GUIType.Cosmetics_Pattern_Selection,
                profile,
                armorSlot,
                backToGui,
                LAYOUT,
                "Pattern",
                "<aqua>%pattern_name% Pattern");
    }

    @Override
    protected List<TrimPattern> getOptions() {
        return CosmeticsPermissionManager.getRegisteredPatterns();
    }

    @Override
    protected String getId(TrimPattern pattern) {
        return CosmeticsPermissionManager.getTrimId(pattern);
    }

    @Override
    protected TrimPattern getSelected(ArmorTrimTier tier) {
        return profile.getCosmeticsData().getPattern(tier, armorSlot);
    }

    @Override
    protected void select(ArmorTrimTier tier, TrimPattern pattern) {
        profile.getCosmeticsData().setPattern(tier, armorSlot, pattern);
    }

    @Override
    protected Material getIcon(String id) {
        String name = id.toUpperCase(Locale.ROOT);
        return resolveMaterial(
                name + "_ARMOR_TRIM_SMITHING_TEMPLATE", resolveMaterial(name + "_SMITHING_TEMPLATE", Material.PAPER));
    }
}

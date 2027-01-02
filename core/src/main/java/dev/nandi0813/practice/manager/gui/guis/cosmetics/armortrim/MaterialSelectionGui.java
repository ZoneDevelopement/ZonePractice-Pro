package dev.nandi0813.practice.manager.gui.guis.cosmetics.armortrim;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.cosmetics.CosmeticsPermissionManager;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorSlot;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorTrimTier;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.meta.trim.TrimMaterial;

public class MaterialSelectionGui extends TrimSelectionGui<TrimMaterial> {

    private static final Layout LAYOUT = Layout.load("Material");

    public MaterialSelectionGui(Profile profile, ArmorSlot armorSlot, GUI backToGui) {
        super(
                GUIType.Cosmetics_Material_Selection,
                profile,
                armorSlot,
                backToGui,
                LAYOUT,
                "Material",
                "<gold>%material_name% Material");
    }

    @Override
    protected List<TrimMaterial> getOptions() {
        return CosmeticsPermissionManager.getRegisteredMaterials();
    }

    @Override
    protected String getId(TrimMaterial material) {
        return CosmeticsPermissionManager.getTrimId(material);
    }

    @Override
    protected TrimMaterial getSelected(ArmorTrimTier tier) {
        return profile.getCosmeticsData().getMaterial(tier, armorSlot);
    }

    @Override
    protected void select(ArmorTrimTier tier, TrimMaterial material) {
        profile.getCosmeticsData().setMaterial(tier, armorSlot, material);
    }

    @Override
    protected Material getIcon(String id) {
        String name = id.toUpperCase();
        String configured =
                GUIFile.getConfig().getString("GUIS.COSMETICS.MATERIAL-SELECTION.MATERIAL-ICONS." + name, "");
        Material fallback = switch (id) {
            case "lapis" -> Material.LAPIS_LAZULI;
            case "amethyst" -> Material.AMETHYST_SHARD;
            case "resin" -> resolveMaterial("RESIN_BRICK", Material.BRICK);
            default -> resolveMaterial(name + "_INGOT", resolveMaterial(name, Material.NETHER_STAR));
        };
        return resolveMaterial(configured, fallback);
    }
}

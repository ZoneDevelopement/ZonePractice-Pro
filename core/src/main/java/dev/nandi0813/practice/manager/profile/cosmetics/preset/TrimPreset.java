package dev.nandi0813.practice.manager.profile.cosmetics.preset;

import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorSlot;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.inventory.meta.trim.ArmorTrim;

public record TrimPreset(String id, String name, Material icon, Map<ArmorSlot, ArmorTrim> trims) {

    public String permission() {
        return "zpp.cosmetics.preset.trim." + id;
    }
}

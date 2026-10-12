package dev.nandi0813.practice.manager.profile.cosmetics;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorSlot;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorTrimTier;
import dev.nandi0813.practice.manager.profile.cosmetics.deatheffect.DeathEffect;
import dev.nandi0813.practice.manager.profile.cosmetics.shield.ShieldLayout;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;

@Getter
@Setter
public class CosmeticsData {

    public enum LobbyItemType {
        NONE,
        ELYTRA,
        WIND_CHARGE,
        TRIDENT,
        SPEAR;

        public String getPermissionNode() {
            return "zpp.cosmetics.lobby." + name().toLowerCase();
        }

        public static LobbyItemType fromName(String name, LobbyItemType fallback) {
            if (name == null) {
                return fallback;
            }

            try {
                return valueOf(name.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return fallback;
            }
        }

        public static LobbyItemType getDefault() {
            return fromName(ConfigManager.getString("PLAYER.LOBBY-COSMETICS.DEFAULT-LOBBY-COSMETIC"), NONE);
        }
    }

    private ArmorTrimTier activeTier = ArmorTrimTier.LEATHER;
    private DeathEffect deathEffect = DeathEffect.NONE;
    private LobbyItemType lobbyItemType = LobbyItemType.getDefault();
    private Boolean lobbyItemInOffHand;
    private String trimPresetId;
    private String shieldPresetId;

    private final List<ShieldLayout> shieldLayouts = new ArrayList<>();
    private int activeShieldLayoutIndex = -1;

    private final Map<ArmorTrimTier, Map<ArmorSlot, SlotData>> tierData = new EnumMap<>(ArmorTrimTier.class);

    public CosmeticsData() {
        for (ArmorTrimTier tier : ArmorTrimTier.values()) {
            Map<ArmorSlot, SlotData> bySlot = new EnumMap<>(ArmorSlot.class);
            for (ArmorSlot armorSlot : ArmorSlot.values()) bySlot.put(armorSlot, new SlotData());
            tierData.put(tier, bySlot);
        }
    }

    public TrimPattern getPattern(ArmorTrimTier tier, ArmorSlot slot) {
        if (slot == null) return null;
        return getSlotData(tier, slot).pattern;
    }

    public TrimMaterial getMaterial(ArmorSlot slot) {
        return getMaterial(activeTier, slot);
    }

    public TrimMaterial getMaterial(ArmorTrimTier tier, ArmorSlot slot) {
        if (slot == null) return null;
        return getSlotData(tier, slot).material;
    }

    public void setPattern(ArmorTrimTier tier, ArmorSlot slot, TrimPattern pattern) {
        if (slot == null) return;
        getSlotData(tier, slot).pattern = pattern;
    }

    public void setMaterial(ArmorSlot slot, TrimMaterial material) {
        setMaterial(activeTier, slot, material);
    }

    public void setMaterial(ArmorTrimTier tier, ArmorSlot slot, TrimMaterial material) {
        if (slot == null) return;
        getSlotData(tier, slot).material = material;
    }

    private SlotData getSlotData(ArmorTrimTier tier, ArmorSlot slot) {
        ArmorTrimTier resolvedTier = tier == null ? ArmorTrimTier.LEATHER : tier;
        Map<ArmorSlot, SlotData> bySlot = tierData.get(resolvedTier);
        if (bySlot == null) {
            bySlot = new EnumMap<>(ArmorSlot.class);
            tierData.put(resolvedTier, bySlot);
        }

        return bySlot.computeIfAbsent(slot, _ -> new SlotData());
    }

    public ShieldLayout getActiveShieldLayout() {
        if (activeShieldLayoutIndex < 0 || activeShieldLayoutIndex >= shieldLayouts.size()) return null;
        return shieldLayouts.get(activeShieldLayoutIndex);
    }

    public void setDeathEffect(DeathEffect deathEffect) {
        this.deathEffect = deathEffect == null ? DeathEffect.NONE : deathEffect;
    }

    public void setLobbyItemType(LobbyItemType lobbyItemType) {
        this.lobbyItemType = lobbyItemType == null ? LobbyItemType.NONE : lobbyItemType;
    }

    public void setShieldLayouts(List<ShieldLayout> layouts) {
        shieldLayouts.clear();
        if (layouts != null) shieldLayouts.addAll(layouts);
    }

    private static final class SlotData {
        private TrimPattern pattern;
        private TrimMaterial material;
    }
}

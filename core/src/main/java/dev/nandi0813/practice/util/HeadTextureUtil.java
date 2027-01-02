package dev.nandi0813.practice.util;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class HeadTextureUtil {

    private HeadTextureUtil() {}

    /** The base64 textures value for a skin URL or base64 value, or null when blank. */
    public static @Nullable String toBase64(@Nullable String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty()) return null;
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + trimmed + "\"}}}";
            return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        }
        return trimmed;
    }

    /** Sets the skin of a player head item. Other items and blank values are left unchanged. */
    public static void apply(@Nullable ItemStack item, @Nullable String value) {
        if (item == null || item.getType() != Material.PLAYER_HEAD) return;
        String base64 = toBase64(value);
        if (base64 == null) return;
        // Same texture -> same profile id, so identical config items stay similar.
        UUID id = UUID.nameUUIDFromBytes(base64.getBytes(StandardCharsets.UTF_8));
        PlayerProfile profile = Bukkit.createProfile(id, "ZPPHead");
        profile.setProperty(new ProfileProperty("textures", base64));
        item.setData(DataComponentTypes.PROFILE, ResolvableProfile.resolvableProfile(profile));
    }
}

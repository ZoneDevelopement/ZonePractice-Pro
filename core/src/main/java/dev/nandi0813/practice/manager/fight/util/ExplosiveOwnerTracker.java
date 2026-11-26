package dev.nandi0813.practice.manager.fight.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class ExplosiveOwnerTracker {

    private ExplosiveOwnerTracker() {}

    private static final long OWNER_TTL_MS = 5_000L;

    /**
     * TNT minecart UUID -> owner
     */
    private static final Map<UUID, ExplosiveData> MINECART_OWNERS = new ConcurrentHashMap<>();

    /**
     * Respawn anchor coordinates -> owner
     * World intentionally ignored (old logic).
     */
    private static final Map<BlockPosition, ExplosiveData> ANCHOR_OWNERS = new ConcurrentHashMap<>();

    private record ExplosiveData(UUID owner, long createdAt) {}

    private record BlockPosition(int x, int y, int z) {}

    public static void recordMinecartOwner(Minecart minecart, Player owner) {
        MINECART_OWNERS.put(minecart.getUniqueId(), new ExplosiveData(owner.getUniqueId(), System.currentTimeMillis()));
    }

    /**
     * Saves the placing player as the owner of a crystal's base block, and of a respawn anchor's block.
     */
    public static void recordInteract(Block clickedBlock, @Nullable ItemStack item, Player player) {
        boolean isCrystalPlacement = item != null && item.getType() == Material.END_CRYSTAL;
        boolean isAnchor = clickedBlock.getType() == Material.RESPAWN_ANCHOR;

        if (isCrystalPlacement || isAnchor) {
            BlockUtil.setMetadata(clickedBlock, "FFA_COMBAT_OWNER", player);
        }

        // The anchor block is destroyed on explosion, so its owner is also kept
        // in memory (by block coords) to attribute the blast to whoever set it off.
        if (isAnchor) {
            recordAnchorOwner(clickedBlock.getLocation(), player);
        }
    }

    public static void recordAnchorOwner(Location location, Player owner) {
        ANCHOR_OWNERS.put(
                new BlockPosition(location.getBlockX(), location.getBlockY(), location.getBlockZ()),
                new ExplosiveData(owner.getUniqueId(), System.currentTimeMillis()));
    }

    public static @Nullable Player getMinecartOwner(Minecart minecart) {
        UUID id = minecart.getUniqueId();

        ExplosiveData data = MINECART_OWNERS.get(id);

        if (data == null) {
            return null;
        }

        if (expired(data)) {
            MINECART_OWNERS.remove(id);
            return null;
        }

        return Bukkit.getPlayer(data.owner());
    }

    public static @Nullable Player getAnchorOwner(@Nullable Location location) {
        if (location == null) {
            return null;
        }

        BlockPosition position = new BlockPosition(location.getBlockX(), location.getBlockY(), location.getBlockZ());

        ExplosiveData data = ANCHOR_OWNERS.get(position);

        if (data == null) {
            return null;
        }

        if (expired(data)) {
            ANCHOR_OWNERS.remove(position);
            return null;
        }

        return Bukkit.getPlayer(data.owner());
    }

    private static boolean expired(ExplosiveData data) {
        return System.currentTimeMillis() - data.createdAt() > OWNER_TTL_MS;
    }
}

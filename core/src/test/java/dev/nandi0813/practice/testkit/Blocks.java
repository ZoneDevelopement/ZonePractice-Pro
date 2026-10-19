package dev.nandi0813.practice.testkit;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

public final class Blocks {

    private Blocks() {}

    public static BlockPlaceEvent place(PlayerMock player, Material material, Location location) {
        Block block = location.getBlock();
        BlockState replaced = block.getState();
        block.setType(material);
        BlockPlaceEvent event = new BlockPlaceEvent(
                block,
                replaced,
                block.getRelative(BlockFace.DOWN),
                new ItemStack(material),
                player,
                true,
                EquipmentSlot.HAND);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled() || !event.canBuild()) replaced.update(true, false);
        return event;
    }

    public static BlockBreakEvent breakBlock(PlayerMock player, Block block) {
        BlockBreakEvent event = new BlockBreakEvent(block, player);
        Bukkit.getPluginManager().callEvent(event);
        if (!event.isCancelled()) block.setType(Material.AIR);
        return event;
    }
}

package dev.nandi0813.practice.manager.fight.util;

import static dev.nandi0813.practice.util.PermanentConfig.PLACED_IN_FIGHT;

import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.BasicArena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.enums.ItemPickupMode;
import java.util.function.BooleanSupplier;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;

public final class ListenerUtil {
    private ListenerUtil() {}

    /**
     * If the block was placed during the fight, cancels the event when the
     * metadata owner is null (stale/ orphaned data) and returns true.
     * Returns false if the block is not a fight-placed block (caller should
     * continue with normal block-break validation).
     */
    public static boolean handlePlacedInFightBlock(Block block, BlockBreakEvent e) {
        if (!BlockUtil.hasMetadata(block, PLACED_IN_FIGHT)) return false;
        Object mv = BlockUtil.getMetadata(block, PLACED_IN_FIGHT, Object.class);
        if (checkMetaData(mv)) {
            e.setCancelled(true);
        }
        return true;
    }

    public static boolean cancelEvent(Match match, Player player) {
        Statistic statistic = match.getCurrentStat(player);
        if (statistic != null && statistic.isSet()) return true;

        return !match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE);
    }

    public static int getCalculatedBuildLimit(BasicArena arena) {
        int buildLimit;

        if (arena.isBuildMax()) buildLimit = arena.getBuildMaxValue();
        else {
            if (arena instanceof FFAArena) {
                buildLimit = arena.getFfaPositions().getFirst().getBlockY() + arena.getBuildMaxValue();
            } else {
                buildLimit = arena.getPosition1().getBlockY() + arena.getBuildMaxValue();
            }
        }

        return buildLimit;
    }

    public static boolean checkMetaData(Object metadataValue) {
        return metadataValue == null;
    }

    public static boolean isPickupAllowed(Ladder ladder, Item item) {
        return isPickupAllowed(
                ladder.getItemPickupMode(), item.getItemStack().getType(), () -> item.getThrower() != null);
    }

    /** Applies the ladder's Item Pickup mode. WHITELIST uses the MATCH-SETTINGS.ITEM-PICKUP-WHITELIST materials. */
    public static boolean isPickupAllowed(ItemPickupMode mode, Material type, BooleanSupplier playerDropped) {
        return switch (mode) {
            case ENABLED -> true;
            case DISABLED -> false;
            case PLAYER_DROPS -> playerDropped.getAsBoolean();
            case WHITELIST ->
                ConfigManager.getConfig()
                        .getStringList("MATCH-SETTINGS.ITEM-PICKUP-WHITELIST")
                        .contains(type.name());
        };
    }

    /** Natural arena block (not player-placed) whose material is in ARENA.PROTECTED-BLOCKS. */
    public static boolean isProtectedArenaBlock(Block block) {
        return !BlockUtil.hasMetadata(block, PLACED_IN_FIGHT)
                && ConfigManager.getConfig()
                        .getStringList("ARENA.PROTECTED-BLOCKS")
                        .contains(block.getType().name());
    }
}

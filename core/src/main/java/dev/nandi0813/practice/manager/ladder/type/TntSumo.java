package dev.nandi0813.practice.manager.ladder.type;

import static dev.nandi0813.practice.util.PermanentConfig.FIGHT_ENTITY;
import static dev.nandi0813.practice.util.PermanentConfig.PLACED_IN_FIGHT;

import dev.nandi0813.practice.manager.arena.util.ArenaUtil;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.util.TeamUtil;
import dev.nandi0813.practice.manager.fight.util.BlockUtil;
import dev.nandi0813.practice.manager.fight.util.ChangedBlock;
import dev.nandi0813.practice.manager.fight.util.DeathCause;
import dev.nandi0813.practice.manager.fight.util.PlayerUtil;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.LadderHandle;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.TempBuild;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.TempBuildReturnDelay;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.actionbar.ActionBarPriority;
import java.util.*;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

public class TntSumo extends NormalLadder implements LadderHandle, TempBuild, TempBuildReturnDelay {

    private static final int TNT_LIMIT = 10;
    private static final String TNT_ATTACK_REWARD_ACTIONBAR_ID = "tnt_sumo_tnt_attack_reward";
    private static final String TNT_EARN_ACTIONBAR_MESSAGE =
            LanguageManager.getString("MATCH.ACTIONBAR.TNT-SUMO-TNT-EARN");

    private static final Map<UUID, ItemStack> TNT_SUMO_PLAYER_TNT_CACHE = new HashMap<>();

    private static final String TNT_SUMO_TNT = "ZONEPRACTICE_PRO_TNT_SUMO_TNT";
    private static final String TNT_SUMO_TNT_OWNER = "ZONEPRACTICE_PRO_TNT_SUMO_TNT_OWNER";
    private static final String TNT_SUMO_BLOCK_OWNER = "ZONEPRACTICE_PRO_TNT_SUMO_BLOCK_OWNER";
    private static final String TNT_SUMO_BLOCK_MATERIAL = "ZONEPRACTICE_PRO_TNT_SUMO_BLOCK_MATERIAL";
    private static final String TNT_SUMO_BLOCK_ITEM = "ZONEPRACTICE_PRO_TNT_SUMO_BLOCK_ITEM";

    private static final String TNT_SUMO_CONFIG_PATH = "MATCH-SETTINGS.TNT-SUMO.";
    // Vanilla-based defaults; not measured against any reference server.
    private static final int TNT_SUMO_FUSE_TICKS = (int) getDoubleOrDefault(TNT_SUMO_CONFIG_PATH + "FUSE-TICKS", 0);
    private static final boolean TNT_SUMO_DEBUG =
            ConfigManager.getConfig().getBoolean(TNT_SUMO_CONFIG_PATH + "DEBUG", false);
    private static final double TNT_SUMO_EXPLOSION_RADIUS =
            getDoubleOrDefault(TNT_SUMO_CONFIG_PATH + "EXPLOSION.RADIUS", 8.0);
    private static final double TNT_SUMO_KNOCKBACK_MULTIPLIER =
            getDoubleOrDefault(TNT_SUMO_CONFIG_PATH + "EXPLOSION.KNOCKBACK-MULTIPLIER", 1.0);
    private static final double TNT_SUMO_SELF_MULTIPLIER =
            getDoubleOrDefault(TNT_SUMO_CONFIG_PATH + "EXPLOSION.SELF-MULTIPLIER", 0.1);
    private static final double TNT_SUMO_ENEMY_MULTIPLIER =
            getDoubleOrDefault(TNT_SUMO_CONFIG_PATH + "EXPLOSION.ENEMY-MULTIPLIER", 1.0);
    private static final double TNT_SUMO_TEAMMATE_MULTIPLIER =
            getDoubleOrDefault(TNT_SUMO_CONFIG_PATH + "EXPLOSION.TEAMMATE-MULTIPLIER", 1.0);
    private static final boolean TNT_SUMO_USE_EXPOSURE =
            ConfigManager.getConfig().getBoolean(TNT_SUMO_CONFIG_PATH + "EXPLOSION.USE-EXPOSURE", true);
    // Vanilla explodes TNT 1/16 block above its position.
    private static final double TNT_EXPLOSION_Y_OFFSET = 0.0625;
    private static final String TNT_SUMO_TNT_ROUND = "ZONEPRACTICE_PRO_TNT_SUMO_TNT_ROUND";

    @Getter
    @Setter
    private int tempBuildReturnDelaySeconds;

    public TntSumo(String name, LadderType type) {
        super(name, type);
        this.startMove = false;
        this.hunger = false;
    }

    @Override
    public boolean handleEvents(Event e, Match match) {
        if (e instanceof BlockPlaceEvent blockPlaceEvent) {
            onBlockPlace(blockPlaceEvent, match);
            return true;
        }
        if (e instanceof BlockBreakEvent blockBreakEvent) {
            onBlockBreak(blockBreakEvent, match);
            return true;
        }
        if (e instanceof PlayerBucketEmptyEvent playerBucketEmptyEvent) {
            onBucketEmpty(playerBucketEmptyEvent, match);
            return true;
        }
        if (e instanceof EntityDamageEvent entityDamageEvent) {
            onPlayerDamage(entityDamageEvent, match);
            return true;
        }
        if (e instanceof EntityExplodeEvent entityExplodeEvent) {
            onEntityExplode(entityExplodeEvent, match);
            return true;
        }
        if (e instanceof org.bukkit.event.block.BlockExplodeEvent blockExplodeEvent) {
            onBlockExplode(blockExplodeEvent, match);
            return true;
        }
        if (e instanceof PlayerMoveEvent playerMoveEvent) {
            onPlayerMove(playerMoveEvent, match);
            return true;
        }
        if (e instanceof org.bukkit.event.player.PlayerDropItemEvent playerDropItemEvent) {
            onItemDrop(playerDropItemEvent);
            return true;
        }
        return false;
    }

    private static void onBlockPlace(@NotNull BlockPlaceEvent e, @NotNull Match match) {
        Block block = e.getBlockPlaced();
        Player player = e.getPlayer();

        if (!match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) {
            return;
        }

        Material blockMaterial = block.getType();

        if (!blockMaterial.equals(Material.TNT)) {
            TempBuild.onBlockPlace(e, match, ((TntSumo) match.getLadder()).getTempBuildReturnDelaySeconds());
            return;
        }

        ItemStack returnItem = createPlacedReturnItem(e, blockMaterial);
        TNT_SUMO_PLAYER_TNT_CACHE.put(player.getUniqueId(), returnItem.clone());

        BlockUtil.setMetadata(block, PLACED_IN_FIGHT, match);
        BlockUtil.setMetadata(block, TNT_SUMO_BLOCK_OWNER, player.getUniqueId());
        BlockUtil.setMetadata(block, TNT_SUMO_BLOCK_MATERIAL, blockMaterial);
        BlockUtil.setMetadata(block, TNT_SUMO_BLOCK_ITEM, returnItem);
        match.addBlockChange(new ChangedBlock(e));

        Block underBlock = block.getLocation().subtract(0, 1, 0).getBlock();
        if (ArenaUtil.turnsToDirt(underBlock)) {
            match.getFightChange().addArenaBlockChange(new ChangedBlock(underBlock));
        }

        Location tntLocation = block.getLocation().clone();
        block.setType(Material.AIR, false);

        TNTPrimed tntPrimed = block.getWorld().spawn(tntLocation.clone().add(0.5, 0.0, 0.5), TNTPrimed.class);
        tntPrimed.setFuseTicks(Math.max(0, TNT_SUMO_FUSE_TICKS));
        tntPrimed.setIsIncendiary(false);
        tntPrimed.setSource(player);

        BlockUtil.setMetadata(tntPrimed, FIGHT_ENTITY, match);
        BlockUtil.setMetadata(tntPrimed, TNT_SUMO_TNT, match);
        BlockUtil.setMetadata(tntPrimed, TNT_SUMO_TNT_OWNER, player.getUniqueId());
        BlockUtil.setMetadata(tntPrimed, TNT_SUMO_TNT_ROUND, match.getCurrentRound());
    }

    private static void onBlockBreak(@NotNull BlockBreakEvent e, @NotNull Match match) {
        Block block = e.getBlock();

        if (!match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) {
            return;
        }

        TempBuild.onBlockBreak(e, match);
        if (e.isCancelled()) {
            return;
        }

        if (!BlockUtil.hasMetadata(block, TNT_SUMO_BLOCK_OWNER)) {
            return;
        }

        e.setDropItems(false);

        UUID ownerId = BlockUtil.getMetadata(block, TNT_SUMO_BLOCK_OWNER, UUID.class);
        if (ownerId == null) {
            return;
        }

        Player owner = Bukkit.getPlayer(ownerId);
        if (owner == null || !owner.isOnline() || MatchManager.getInstance().getLiveMatchByPlayer(owner) != match) {
            return;
        }

        Material material = BlockUtil.getMetadata(block, TNT_SUMO_BLOCK_MATERIAL, Material.class);
        if (material == null) {
            material = block.getType();
        }

        if (material.isAir() || (material.equals(Material.TNT) && countTnt(owner) >= TNT_LIMIT)) {
            return;
        }

        ItemStack returnItem = getStoredBlockItem(block, material);
        PlayerUtil.returnItemToCurrentSlotOrInventory(owner, returnItem);
        owner.updateInventory();
    }

    private static void onEntityExplode(@NotNull EntityExplodeEvent e, @NotNull Match match) {
        Entity entity = e.getEntity();
        if (!BlockUtil.hasMetadata(entity, TNT_SUMO_TNT)) {
            return;
        }

        Match metadataMatch = BlockUtil.getMetadata(entity, TNT_SUMO_TNT, Match.class);
        Round metadataRound = BlockUtil.getMetadata(entity, TNT_SUMO_TNT_ROUND, Round.class);
        if (metadataMatch != match
                || metadataRound != match.getCurrentRound()
                || !match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) {
            e.blockList().clear();
            return;
        }

        e.setYield(0F);
        List<Block> destroyedBlocks = destroyPlacedBlocksWithoutDrops(e.blockList());
        e.blockList().clear();
        returnDestroyedBlocksToOwners(destroyedBlocks, match);

        if (!(entity instanceof TNTPrimed tnt)) return;

        Location center = tnt.getLocation().add(0.0, TNT_EXPLOSION_Y_OFFSET, 0.0);
        UUID ownerId = BlockUtil.getMetadata(tnt, TNT_SUMO_TNT_OWNER, UUID.class);
        Player owner = ownerId != null ? Bukkit.getPlayer(ownerId) : null;

        for (Player player : match.getPlayers()) {
            if (!player.getWorld().equals(center.getWorld())) continue;
            if (match.getCurrentStat(player) == null
                    || match.getCurrentStat(player).isSet()) continue;
            applyExplosionKnockback(player, tnt, center, owner);
        }
    }

    private static void onBlockExplode(@NotNull org.bukkit.event.block.BlockExplodeEvent e, @NotNull Match match) {
        if (!match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) {
            e.blockList().clear();
            return;
        }

        e.setYield(0F);
        List<Block> destroyedBlocks = destroyPlacedBlocksWithoutDrops(e.blockList());
        e.blockList().clear();
        returnDestroyedBlocksToOwners(destroyedBlocks, match);
    }

    private static @NotNull List<Block> destroyPlacedBlocksWithoutDrops(@NotNull List<Block> explosionBlocks) {
        List<Block> destroyedBlocks = new ArrayList<>();
        for (Block block : explosionBlocks) {
            if (!BlockUtil.hasMetadata(block, PLACED_IN_FIGHT)) {
                continue;
            }
            destroyedBlocks.add(block);
            block.setType(Material.AIR, false);
        }
        return destroyedBlocks;
    }

    private static void returnDestroyedBlocksToOwners(@NotNull List<Block> destroyedBlocks, @NotNull Match match) {
        for (Block block : destroyedBlocks) {
            if (!BlockUtil.hasMetadata(block, TNT_SUMO_BLOCK_OWNER)) {
                continue;
            }

            UUID ownerId = BlockUtil.getMetadata(block, TNT_SUMO_BLOCK_OWNER, UUID.class);
            if (ownerId == null) {
                continue;
            }

            Player owner = Bukkit.getPlayer(ownerId);
            if (owner == null || !owner.isOnline() || MatchManager.getInstance().getLiveMatchByPlayer(owner) != match) {
                continue;
            }

            Material material = BlockUtil.getMetadata(block, TNT_SUMO_BLOCK_MATERIAL, Material.class);
            if (material == null) {
                material = block.getType();
            }

            if (material.isAir() || (material.equals(Material.TNT) && countTnt(owner) >= TNT_LIMIT)) {
                continue;
            }

            ItemStack returnItem = getStoredBlockItem(block, material);
            PlayerUtil.returnItemToCurrentSlotOrInventory(owner, returnItem);
            owner.updateInventory();
        }
    }

    private static @NotNull ItemStack createPlacedReturnItem(
            @NotNull BlockPlaceEvent e, @NotNull Material fallbackMaterial) {
        ItemStack placedItem = e.getItemInHand();
        if (placedItem.getType().isAir()) {
            return new ItemStack(fallbackMaterial, 1);
        }
        ItemStack clone = placedItem.clone();
        clone.setAmount(1);
        return clone;
    }

    private static @NotNull ItemStack getStoredBlockItem(@NotNull Block block, @NotNull Material fallbackMaterial) {
        ItemStack storedItem = BlockUtil.getMetadata(block, TNT_SUMO_BLOCK_ITEM, ItemStack.class);
        if (storedItem == null || storedItem.getType().isAir()) {
            return new ItemStack(fallbackMaterial, 1);
        }
        ItemStack clone = storedItem.clone();
        clone.setAmount(1);
        return clone;
    }

    private static void onPlayerDamage(@NotNull EntityDamageEvent e, @NotNull Match match) {
        if (!(e.getEntity() instanceof Player player)) {
            return;
        }

        if (!match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) {
            e.setCancelled(true);
            return;
        }

        if (e instanceof EntityDamageByEntityEvent entityDamageByEntityEvent
                && entityDamageByEntityEvent.getDamager() instanceof TNTPrimed tnt
                && BlockUtil.hasMetadata(tnt, TNT_SUMO_TNT)) {
            Match metadataMatch = BlockUtil.getMetadata(tnt, TNT_SUMO_TNT, Match.class);
            if (metadataMatch != match) {
                e.setCancelled(true);
                return;
            }

            e.setCancelled(true);
            e.setDamage(0);
            return;
        }

        if (e instanceof EntityDamageByEntityEvent entityDamageByEntityEvent
                && entityDamageByEntityEvent.getDamager() instanceof Player attacker
                && entityDamageByEntityEvent.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                && !attacker.getUniqueId().equals(player.getUniqueId())
                && match.getPlayers().contains(attacker)
                && !match.getCurrentStat(attacker).isSet()) {
            rewardTntForMeleeHit(attacker);
        }

        if (e.getCause().equals(EntityDamageEvent.DamageCause.VOID)) {
            match.killPlayer(player, null, DeathCause.SUMO.getMessage());
            return;
        }

        e.setDamage(0);
        dev.nandi0813.practice.util.playerutil.PlayerUtil.healToMaxHealth(player);
    }

    private static void onPlayerMove(@NotNull PlayerMoveEvent e, @NotNull Match match) {
        if (!match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) {
            return;
        }

        Player player = e.getPlayer();
        Location playerLocation = player.getLocation();
        Material blockAtPlayer = playerLocation.getBlock().getType();
        Material blockBelow =
                playerLocation.clone().subtract(0, 1, 0).getBlock().getType();

        if (blockAtPlayer.equals(Material.WATER)
                || blockBelow.equals(Material.WATER)
                || blockAtPlayer.equals(Material.LAVA)
                || blockBelow.equals(Material.LAVA)) {
            match.killPlayer(player, null, DeathCause.SUMO.getMessage());
        }
    }

    private static int countTnt(@NotNull Player player) {
        int amount = 0;
        for (ItemStack itemStack : player.getInventory().getStorageContents()) {
            if (itemStack != null && itemStack.getType().equals(Material.TNT)) {
                amount += itemStack.getAmount();
            }
        }
        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (offHand.getType().equals(Material.TNT)) {
            amount += offHand.getAmount();
        }
        return amount;
    }

    private static void onItemDrop(@NotNull org.bukkit.event.player.PlayerDropItemEvent e) {
        e.setCancelled(true);
    }

    private static void onBucketEmpty(@NotNull PlayerBucketEmptyEvent e, @NotNull Match match) {
        if (!match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) {
            return;
        }

        TempBuild.onBucketEmpty(e, match, ((TntSumo) match.getLadder()).getTempBuildReturnDelaySeconds());
    }

    private static void applyExplosionKnockback(
            @NotNull Player player, @NotNull TNTPrimed tnt, @NotNull Location center, Player owner) {
        if (TNT_SUMO_EXPLOSION_RADIUS <= 0.0) return;

        double distance = player.getLocation().distance(center);
        double distanceFactor = 1.0 - distance / TNT_SUMO_EXPLOSION_RADIUS;
        if (distanceFactor <= 0.0) return;

        Vector direction = player.getEyeLocation().toVector().subtract(center.toVector());
        if (direction.lengthSquared() < 1.0E-8) return;
        direction.normalize();

        double exposure = TNT_SUMO_USE_EXPOSURE ? getExposure(player, center) : 1.0;
        if (exposure <= 0.0) return;

        AttributeInstance resistanceAttribute = player.getAttribute(Attribute.EXPLOSION_KNOCKBACK_RESISTANCE);
        double resistance = resistanceAttribute != null ? Math.clamp(resistanceAttribute.getValue(), 0.0, 1.0) : 0.0;

        double magnitude = distanceFactor
                * exposure
                * TNT_SUMO_KNOCKBACK_MULTIPLIER
                * getOwnerMultiplier(player, owner)
                * (1.0 - resistance);

        Vector before = player.getVelocity();
        Vector after = before.clone().add(direction.multiply(magnitude));
        if (!Double.isFinite(after.getX()) || !Double.isFinite(after.getY()) || !Double.isFinite(after.getZ())) return;
        player.setVelocity(after);

        if (TNT_SUMO_DEBUG) {
            Common.sendConsoleMMMessage("<gray>[TNT Sumo] tnt=" + tnt.getEntityId()
                    + " owner=" + (owner != null ? owner.getName() : "none")
                    + " player=" + player.getName()
                    + " center=" + formatVector(center.toVector())
                    + " pos=" + formatVector(player.getLocation().toVector())
                    + " distance=" + String.format("%.2f", distance)
                    + " exposure=" + String.format("%.2f", exposure)
                    + " magnitude=" + String.format("%.3f", magnitude)
                    + " direction=" + formatVector(direction)
                    + " before=" + formatVector(before)
                    + " after=" + formatVector(after));
        }
    }

    private static double getOwnerMultiplier(@NotNull Player player, Player owner) {
        if (owner == null) return TNT_SUMO_ENEMY_MULTIPLIER;
        if (owner.equals(player)) return TNT_SUMO_SELF_MULTIPLIER;
        return TeamUtil.isInSameTeam(owner, player) ? TNT_SUMO_TEAMMATE_MULTIPLIER : TNT_SUMO_ENEMY_MULTIPLIER;
    }

    // Share of sample points on the player's hitbox with a clear line to the explosion, sampled like vanilla.
    private static double getExposure(@NotNull Player player, @NotNull Location center) {
        BoundingBox box = player.getBoundingBox();
        double stepX = 1.0 / (box.getWidthX() * 2.0 + 1.0);
        double stepY = 1.0 / (box.getHeight() * 2.0 + 1.0);
        double stepZ = 1.0 / (box.getWidthZ() * 2.0 + 1.0);
        double offsetX = (1.0 - Math.floor(1.0 / stepX) * stepX) / 2.0;
        double offsetZ = (1.0 - Math.floor(1.0 / stepZ) * stepZ) / 2.0;

        World world = center.getWorld();
        Vector target = center.toVector();
        int seen = 0;
        int total = 0;

        for (double x = 0.0; x <= 1.0; x += stepX) {
            for (double y = 0.0; y <= 1.0; y += stepY) {
                for (double z = 0.0; z <= 1.0; z += stepZ) {
                    Vector sample = new Vector(
                            box.getMinX() + x * box.getWidthX() + offsetX,
                            box.getMinY() + y * box.getHeight(),
                            box.getMinZ() + z * box.getWidthZ() + offsetZ);
                    Vector toCenter = target.clone().subtract(sample);
                    double length = toCenter.length();
                    total++;

                    if (length < 1.0E-6
                            || world.rayTraceBlocks(
                                            sample.toLocation(world),
                                            toCenter.normalize(),
                                            length,
                                            FluidCollisionMode.NEVER,
                                            true)
                                    == null) {
                        seen++;
                    }
                }
            }
        }

        return total == 0 ? 0.0 : (double) seen / total;
    }

    private static String formatVector(@NotNull Vector vector) {
        return String.format("(%.3f, %.3f, %.3f)", vector.getX(), vector.getY(), vector.getZ());
    }

    private static double getDoubleOrDefault(String path, double defaultValue) {
        if (ConfigManager.getConfig().isDouble(path)
                || ConfigManager.getConfig().isInt(path)) {
            return ConfigManager.getDouble(path);
        }
        return defaultValue;
    }

    private static void rewardTntForMeleeHit(@NotNull Player attacker) {
        if (countTnt(attacker) >= TNT_LIMIT) {
            return;
        }

        PlayerUtil.returnItemToCurrentSlotOrInventory(attacker, getTntItemStack(attacker));
        attacker.updateInventory();

        Profile profile = ProfileManager.getInstance().getProfile(attacker);
        if (profile != null) {
            profile.getActionBar()
                    .setMessage(
                            TNT_ATTACK_REWARD_ACTIONBAR_ID, TNT_EARN_ACTIONBAR_MESSAGE, 3, ActionBarPriority.NORMAL);
        }
    }

    private static @NotNull ItemStack getTntItemStack(@NotNull Player player) {
        for (ItemStack itemStack : player.getInventory().getStorageContents()) {
            if (itemStack != null && itemStack.getType().equals(Material.TNT)) {
                ItemStack clone = itemStack.clone();
                clone.setAmount(1);
                TNT_SUMO_PLAYER_TNT_CACHE.put(player.getUniqueId(), clone);
                return clone;
            }
        }

        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (offHand.getType().equals(Material.TNT)) {
            ItemStack clone = offHand.clone();
            clone.setAmount(1);
            TNT_SUMO_PLAYER_TNT_CACHE.put(player.getUniqueId(), clone);
            return clone;
        }

        ItemStack cached = TNT_SUMO_PLAYER_TNT_CACHE.get(player.getUniqueId());
        if (cached != null) {
            return cached.clone();
        }

        return new ItemStack(Material.TNT, 1);
    }

    public void cleanup(Player player) {
        UUID uuid = player.getUniqueId();
        TNT_SUMO_PLAYER_TNT_CACHE.remove(uuid);
    }
}

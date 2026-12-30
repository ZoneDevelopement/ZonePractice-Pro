package dev.nandi0813.practice.listener;

import static dev.nandi0813.practice.util.PermanentConfig.PLACED_IN_FIGHT;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.bot.BotManager;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.fight.util.BedUtil;
import dev.nandi0813.practice.manager.fight.util.BlockUtil;
import dev.nandi0813.practice.manager.fight.util.ChangedBlock;
import dev.nandi0813.practice.manager.fight.util.ExplosiveOwnerTracker;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import io.papermc.paper.event.player.PlayerFlowerPotManipulateEvent;
import java.util.Objects;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Bed;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class PlayerInteract implements Listener {

    private static final double SOUP_HEAL =
            Math.clamp(ConfigManager.getDouble("MATCH-SETTINGS.SOUP.HEAL", 6.5), 0.0, 20.0);

    @EventHandler
    public void onFlowerPotManipulate(PlayerFlowerPotManipulateEvent e) {
        // Only block taking flowers out of pots; placing flowers remains unchanged.
        if (e.isPlacing()) {
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(e.getPlayer());
        if (profile == null) {
            return;
        }

        switch (profile.getStatus()) {
            case MATCH:
            case FFA:
            case EVENT:
                e.setCancelled(true);
                break;
            default:
                break;
        }
    }

    @EventHandler
    public void onSoup(PlayerInteractEvent e) {
        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);

        if (profile == null) {
            return;
        }

        Action action = e.getAction();
        if (!action.equals(Action.RIGHT_CLICK_BLOCK) && !action.equals(Action.RIGHT_CLICK_AIR)) {
            return;
        }

        ItemStack item = e.getItem();
        if (item == null || !item.getType().equals(Material.MUSHROOM_STEW)) {
            return;
        }

        switch (profile.getStatus()) {
            case MATCH:
            case FFA:
            case EVENT:
                if (player.getFoodLevel() < 20) {
                    e.setCancelled(true);
                    return;
                }

                double health = player.getHealth();
                double maxHealth = Objects.requireNonNull(player.getAttribute(Attribute.MAX_HEALTH))
                        .getValue();
                if (health >= maxHealth) return;

                double newHealth = Math.min(health + SOUP_HEAL, maxHealth);
                consumeUsedSoup(player, e.getHand());
                player.setHealth(newHealth);
                player.updateInventory();
                break;
        }
    }

    private void consumeUsedSoup(Player player, EquipmentSlot hand) {
        if (hand == EquipmentSlot.OFF_HAND) {
            player.getInventory().setItemInOffHand(null);
        } else {
            player.getInventory().setItemInMainHand(null);
        }
    }

    @EventHandler
    public void onPlayerSleep(PlayerInteractEvent e) {
        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;
        if (!e.getAction().equals(Action.RIGHT_CLICK_BLOCK)) return;
        if (player.isSneaking()) return;

        Block block = e.getClickedBlock();
        if (block == null || !block.getType().name().endsWith("_BED")) return;

        if (profile.getStatus() == ProfileStatus.MATCH
                || profile.getStatus() == ProfileStatus.FFA
                || profile.getStatus() == ProfileStatus.EVENT) {
            if (tryExplodeBed(player, block)) {
                if (block.getWorld().getEnvironment() == World.Environment.NORMAL) {
                    e.setCancelled(true);
                }
                return;
            }
            e.setCancelled(true);
        }
    }

    private boolean tryExplodeBed(Player player, Block block) {
        Ladder ladder = null;
        Spectatable spectatable = null;

        BotManager botManager = ZonePractice.getInstance().getBotManager();
        BotMatch botMatch = botManager == null ? null : botManager.getCombatMatch(player);
        if (botMatch != null) {
            if (botMatch.getState() != BotMatch.State.LIVE) return false;
            ladder = botMatch.getLadder();
            spectatable = botMatch;
        } else {
            Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
            if (match != null) {
                if (match.getCurrentRound() == null || match.getCurrentRound().getRoundStatus() != RoundStatus.LIVE)
                    return false;
                if (BedUtil.isTeamBed(match, block)) return false;
                ladder = match.getLadder();
                spectatable = match;
            } else {
                FFA ffa = FFAManager.getInstance().getFFAByPlayer(player);
                if (ffa != null) {
                    if (ffa.isResetting()
                            || ffa.isPlayerWaitingForKitSelection(player)
                            || ffa.getArena().isInSafeSpot(block)) return false;
                    ladder = ffa.getPlayers().get(player);
                    spectatable = ffa;
                }
            }
        }

        boolean bedExplode = spectatable instanceof Match match
                ? match.isBedExplodeEnabled()
                : (ladder != null && ladder.isBedExplode());
        if (ladder == null || !bedExplode) return false;

        if (block.getWorld().getEnvironment() != World.Environment.NORMAL) {
            ExplosiveOwnerTracker.recordAnchorOwner(block.getLocation(), player);
            return true;
        }

        Block otherHalf = getOtherBedHalf(block);
        if (spectatable.isBuild() && spectatable.getFightChange() != null) {
            trackBedRemoval(spectatable, block);
            if (otherHalf != null) trackBedRemoval(spectatable, otherHalf);
        }

        block.setType(Material.AIR, false);
        if (otherHalf != null && otherHalf.getType().name().endsWith("_BED")) {
            otherHalf.setType(Material.AIR, false);
        }

        Location explosionCenter = block.getLocation().add(0.5, 0.5, 0.5);
        ExplosiveOwnerTracker.recordAnchorOwner(explosionCenter, player);
        block.getWorld().createExplosion(explosionCenter, 5.0F, true, spectatable.isBuild(), player);
        return true;
    }

    private static void trackBedRemoval(Spectatable spectatable, Block bedBlock) {
        if (!BlockUtil.hasMetadata(bedBlock, PLACED_IN_FIGHT)) {
            spectatable.getFightChange().addArenaBlockChange(new ChangedBlock(bedBlock));
        } else {
            BlockUtil.clearMetadata(bedBlock, PLACED_IN_FIGHT);
        }
    }

    private static Block getOtherBedHalf(Block block) {
        if (block == null || !(block.getBlockData() instanceof Bed bedData)) return null;
        return bedData.getPart() == Bed.Part.HEAD
                ? block.getRelative(bedData.getFacing().getOppositeFace())
                : block.getRelative(bedData.getFacing());
    }

    @EventHandler
    public void onPlayerSleep(PlayerBedEnterEvent e) {
        Profile profile = ProfileManager.getInstance().getProfile(e.getPlayer());
        if (profile != null
                && (profile.getStatus() == ProfileStatus.MATCH
                        || profile.getStatus() == ProfileStatus.FFA
                        || profile.getStatus() == ProfileStatus.EVENT)) {
            e.setCancelled(true);
        }
    }
}

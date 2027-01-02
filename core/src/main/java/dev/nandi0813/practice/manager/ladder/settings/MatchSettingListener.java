package dev.nandi0813.practice.manager.ladder.settings;

import dev.nandi0813.api.Event.Match.MatchEndEvent;
import dev.nandi0813.api.Event.Match.MatchStartEvent;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.bot.BotManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.util.ModernItemCooldownHandler;
import dev.nandi0813.practice.manager.fight.util.PlayerUtil;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.server.ServerManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;

/** Applies the ladder and duel settings that react to events: regen, hunger, golden apples, start move and so on. */
public class MatchSettingListener implements Listener {

    @EventHandler
    public void onMatchStart(MatchStartEvent e) {
        Match match = (Match) e.getMatch();
        if (match.getType() == MatchType.BOT) return;

        if (hasHitDelay(match)) {
            runSafely(() -> {
                double cooldownMultiplier = match.getEffectiveHitDelay();
                for (Player player : match.getPlayers()) PlayerUtil.setAttackSpeed(player, cooldownMultiplier);
            });
        }
        runSafely(() -> match.getPlayers().forEach(match::addPlayerToBelowName));
    }

    @EventHandler
    public void onMatchEnd(MatchEndEvent e) {
        Match match = (Match) e.getMatch();
        if (match.getType() == MatchType.BOT) return;

        if (hasHitDelay(match)) runSafely(() -> match.getPlayers().forEach(PlayerUtil::resetAttackSpeed));
        // Match.removePlayer() does this too; here it also covers players who don't leave normally.
        runSafely(() -> match.getPlayers().forEach(match::removePlayerFromBelowName));
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onRegen(EntityRegainHealthEvent e) {
        if (e.getRegainReason() != EntityRegainHealthEvent.RegainReason.SATIATED) return;

        Match match = getMatch(e.getEntity());
        if (match != null && !match.isRegenEnabled()) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onHunger(FoodLevelChangeEvent e) {
        Match match = getMatch(e.getEntity());
        if (match != null && !match.isHungerEnabled()) e.setFoodLevel(20);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onGoldenAppleConsume(PlayerItemConsumeEvent e) {
        ItemStack item = e.getItem();
        if (item.getType() != Material.GOLDEN_APPLE) return;

        Match match = getMatch(e.getPlayer());
        if (match == null || !hasSetting(match, SettingType.GOLDEN_APPLE_COOLDOWN)) return;

        double cooldown = match.getLadder().getGoldenAppleCooldown();
        // Golden heads have their own cooldown.
        if (cooldown < 1 || ServerManager.getInstance().getGoldenHead().isGoldenHead(item)) return;

        ModernItemCooldownHandler.handleGoldenApple(e.getPlayer(), cooldown, e);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onStartMove(PlayerMoveEvent e) {
        Match match = getMatch(e.getPlayer());
        if (match == null
                || !hasSetting(match, SettingType.START_MOVING)
                || match.getLadder().isStartMove()
                || match.getCurrentRound() == null
                || match.getCurrentRound().getRoundStatus() != RoundStatus.START) return;

        // Looking around stays allowed.
        Location from = e.getFrom();
        Location to = e.getTo();
        if (from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ()) e.setCancelled(true);
    }

    /** The match the entity fights in, or null. A bot match counts whatever the profile status is. */
    private static Match getMatch(Entity entity) {
        if (!(entity instanceof Player player)) return null;

        BotManager botManager = ZonePractice.getInstance().getBotManager();
        Match botMatch = botManager == null ? null : botManager.getCombatMatch(player);
        if (botMatch != null) return botMatch;

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null || !profile.getStatus().equals(ProfileStatus.MATCH)) return null;
        return MatchManager.getInstance().getLiveMatchByPlayer(player);
    }

    private static boolean hasSetting(Match match, SettingType setting) {
        return match.getLadder().getType().getSettingTypes().contains(setting);
    }

    private static boolean hasHitDelay(Match match) {
        return hasSetting(match, SettingType.HIT_DELAY)
                || match.getDuelSettings().getHitDelay() != null;
    }

    // One failing setting must not stop the others.
    private static void runSafely(Runnable setting) {
        try {
            setting.run();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}

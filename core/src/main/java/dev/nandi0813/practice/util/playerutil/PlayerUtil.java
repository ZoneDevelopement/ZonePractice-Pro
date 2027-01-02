package dev.nandi0813.practice.util.playerutil;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.bot.BotIdentity;
import dev.nandi0813.practice.manager.duel.DuelSettings;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileWorldTime;
import dev.nandi0813.practice.util.ChatFormatUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;

public final class PlayerUtil {

    private static final double DEFAULT_FIGHT_MAX_HEALTH = 20.0D;
    private static final long RESET_DELAY_TICKS = 2L;

    private PlayerUtil() {}

    public static void clearPlayer(
            Player player, boolean deleteInventory, boolean allowFlight, boolean entityCollision) {
        player.setFallDistance(0);
        resetMaxHealth(player);
        healToMaxHealth(player);

        player.setExp(0);
        player.setLevel(0);
        player.setFoodLevel(23);

        clearStuckArrows(player);

        player.setGameMode(GameMode.SURVIVAL);
        player.setMaximumNoDamageTicks(DuelSettings.DEFAULT_DAMAGE_TICKS);
        player.setAllowFlight(allowFlight);
        player.setFlying(allowFlight);
        setEntityCollision(player, entityCollision);

        if (ZonePractice.getInstance().isEnabled()) {
            runLater(() -> player.setFireTicks(0));
        } else {
            player.setFireTicks(0);
        }

        if (deleteInventory) {
            dev.nandi0813.practice.manager.fight.util.PlayerUtil.clearInventory(player);
        }

        clearPotionEffects(player);
    }

    public static void setFightPlayer(Player player) {
        setFightPlayer(player, (Ladder) null);
    }

    public static void setFightPlayer(Player player, Ladder ladder) {
        int hearts = ladder == null ? 10 : ladder.getHearts();
        applyFightState(player, hearts, 0.0F, GameMode.SURVIVAL, DuelSettings.DEFAULT_DAMAGE_TICKS);
    }

    public static void setFightPlayer(Player player, Match match) {
        if (match == null) {
            setFightPlayer(player);
            return;
        }
        applyFightState(
                player,
                match.getEffectiveHearts(),
                match.getEffectiveStartingSaturation(),
                match.getEffectiveGameMode(),
                match.getEffectiveDamageTicks());
    }

    private static void applyFightState(
            Player player, int hearts, float saturation, GameMode gameMode, int damageTicks) {
        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
            applyFightHealth(player, hearts);
            runLater(() -> applyFightHealth(player, hearts));
            runLater(() -> player.setFireTicks(0));

            player.setFoodLevel(25);
            player.setSaturation(Math.clamp(saturation, 0.0F, 20.0F));
            player.setFallDistance(0);
            player.setWalkSpeed(0.2F);
            player.setMaximumNoDamageTicks(
                    Math.clamp(damageTicks, DuelSettings.MIN_DAMAGE_TICKS, DuelSettings.MAX_DAMAGE_TICKS));

            clearPotionEffects(player);

            player.setGameMode(gameMode == null ? GameMode.SURVIVAL : gameMode);
            player.setFlying(false);
            player.setAllowFlight(false);
            setEntityCollision(player, true);
        });
    }

    public static void setFightPlayerImmediately(Player player, Ladder ladder) {
        BotIdentity.requireMainThread();
        clearPotionEffects(player);
        applyFightHealth(player, ladder);
        player.setFireTicks(0);
        player.setFallDistance(0);
        player.setAbsorptionAmount(0);
        player.setExhaustion(0);
        player.setVelocity(new Vector());
        player.setFoodLevel(20);
        player.setSaturation(0.0F);
        player.setWalkSpeed(0.2F);
        player.setGameMode(GameMode.SURVIVAL);
        player.setFlying(false);
        player.setAllowFlight(false);
        setEntityCollision(player, true);
    }

    public static void healToMaxHealth(Player player) {
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        double value = maxHealth != null ? maxHealth.getValue() : DEFAULT_FIGHT_MAX_HEALTH;

        player.setHealth(Math.max(1.0D, value));
    }

    public static void resetMaxHealth(Player player) {
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(DEFAULT_FIGHT_MAX_HEALTH);
        }
    }

    public static void setPlayerWorldTime(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) {
            player.resetPlayerTime();
            return;
        }

        if (profile.getWorldTime() == ProfileWorldTime.SERVER) player.resetPlayerTime();
        else player.setPlayerTime(profile.getWorldTime().getTime(), false);
    }

    public static List<String> getPlayerNames(List<Player> players) {
        return players.stream().map(Player::getName).toList();
    }

    public static void sendStaffMessage(Player sender, String message) {
        String format = sender != null
                ? ChatFormatUtil.buildStaffChatMessage(sender)
                : LanguageManager.getString("GENERAL-CHAT.STAFF-CHAT")
                        .replace("%%player%%", LanguageManager.getString("CONSOLE-NAME"));

        for (Player online : ChatFormatUtil.getStaffRecipients()) {
            ChatFormatUtil.sendMessage(online, format, message);
        }
    }

    public static List<Player> getOnlineStaff() {
        List<Player> staff = new ArrayList<>();

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.hasPermission("zpp.staff")) {
                staff.add(online);
            }
        }

        return staff;
    }

    public static Map<Player, Integer> sortByValue(Map<Player, Integer> map) {
        Map<Player, Integer> sorted = new LinkedHashMap<>();

        map.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .forEachOrdered(entry -> sorted.put(entry.getKey(), entry.getValue()));

        return sorted;
    }

    private static void applyFightHealth(Player player, Ladder ladder) {
        applyFightHealth(player, ladder == null ? 10 : ladder.getHearts());
    }

    private static void applyFightHealth(Player player, int hearts) {
        applyFightMaxHealth(player, hearts);
        healToMaxHealth(player);
    }

    private static void applyFightMaxHealth(Player player, int hearts) {
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }

        double targetHealth = Math.clamp(hearts * 2.0D, 2.0D, 40.0D);

        maxHealth.setBaseValue(targetHealth);
    }

    private static void clearPotionEffects(Player player) {
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
    }

    private static void setEntityCollision(Player player, boolean enabled) {
        dev.nandi0813.practice.manager.fight.util.PlayerUtil.setCollidesWithEntities(player, enabled);
    }

    private static void runLater(Runnable task) {
        Bukkit.getScheduler().runTaskLater(ZonePractice.getInstance(), task, RESET_DELAY_TICKS);
    }

    private static void clearStuckArrows(Player player) {
        player.setArrowsInBody(0);
    }
}

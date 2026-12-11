package dev.nandi0813.practice.util;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.actionbar.ActionBarPriority;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import io.papermc.paper.datacomponent.item.UseCooldown;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

public class GoldenHead implements Listener {

    private static final Key COOLDOWN_GROUP = Key.key("zonepractice", "golden_head");

    private final NamespacedKey goldenHeadKey = new NamespacedKey(ZonePractice.getInstance(), "golden_head_item");
    private ItemStack goldenHeadItem;
    private final List<PotionEffect> effects = new ArrayList<>();
    private int consumeCooldownSeconds;

    private final Map<UUID, Long> lastConsumeAt = new HashMap<>();
    private final Map<UUID, BukkitTask> cooldownActionBarTasks = new HashMap<>();

    public GoldenHead() {
        Bukkit.getPluginManager().registerEvents(this, ZonePractice.getInstance());
        reload();
    }

    public void reload() {
        this.consumeCooldownSeconds = Math.max(0, ConfigManager.getInt("MATCH-SETTINGS.GOLDEN-HEAD.COOLDOWN"));

        ItemStack item =
                ConfigManager.getGuiItem("MATCH-SETTINGS.GOLDEN-HEAD.ITEM").get();
        if (item == null) {
            this.goldenHeadItem = new ItemStack(org.bukkit.Material.GOLDEN_APPLE);
        } else {
            this.goldenHeadItem = item;
        }

        markAsGoldenHead(this.goldenHeadItem);
        this.goldenHeadItem = applyCustomTexture(this.goldenHeadItem);
        applyEatComponents(this.goldenHeadItem);
        this.goldenHeadItem.setAmount(1);

        this.effects.clear();
        loadEffects();
    }

    public ItemStack getItem() {
        return this.goldenHeadItem.clone();
    }

    private void loadEffects() {
        for (String effect : ConfigManager.getList("MATCH-SETTINGS.GOLDEN-HEAD.EFFECTS")) {
            String[] split = effect.split("::");
            if (split.length != 3) continue;

            PotionEffectType type = Registry.EFFECT.get(NamespacedKey.minecraft(split[0].toLowerCase()));
            if (type == null) {
                type = Registry.EFFECT.get(
                        NamespacedKey.minecraft(split[0].replace(' ', '_').toLowerCase()));
            }
            if (type == null) continue;

            if (StringUtil.isNotInteger(split[1])) continue;
            int duration = Integer.parseInt(split[1]);

            if (StringUtil.isNotInteger(split[2])) continue;
            int amplifier = Integer.parseInt(split[2]);
            if (amplifier < 1) continue;

            PotionEffect potionEffect = new PotionEffect(type, duration * 20, (amplifier - 1));
            effects.add(potionEffect);
        }
    }

    private void markAsGoldenHead(ItemStack itemStack) {
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            return;
        }

        itemMeta.getPersistentDataContainer().set(goldenHeadKey, PersistentDataType.BYTE, (byte) 1);
        itemStack.setItemMeta(itemMeta);
    }

    public boolean isGoldenHead(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return false;
        }

        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta != null && itemMeta.getPersistentDataContainer().has(goldenHeadKey, PersistentDataType.BYTE)) {
            return true;
        }

        return this.goldenHeadItem != null && itemStack.isSimilar(this.goldenHeadItem);
    }

    private ItemStack applyCustomTexture(ItemStack item) {
        String textureConfigValue = ConfigManager.getConfig()
                .getString("MATCH-SETTINGS.GOLDEN-HEAD.TEXTURE", "")
                .trim();
        if (textureConfigValue.isEmpty()) {
            return item;
        }

        if (item.getType().isBlock()) {
            item = item.withType(Material.GOLDEN_APPLE);
        }

        PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID(), "GoldenHead");

        if (textureConfigValue.startsWith("http://") || textureConfigValue.startsWith("https://")) {
            String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + textureConfigValue + "\"}}}";
            textureConfigValue = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        }

        profile.setProperty(new ProfileProperty("textures", textureConfigValue));

        item.setData(DataComponentTypes.ITEM_MODEL, Key.key("minecraft", "player_head"));
        item.setData(DataComponentTypes.PROFILE, ResolvableProfile.resolvableProfile(profile));
        return item;
    }

    private void applyEatComponents(ItemStack itemStack) {
        itemStack.setData(
                DataComponentTypes.CONSUMABLE,
                Consumable.consumable()
                        .consumeSeconds(1.6f)
                        .animation(ItemUseAnimation.EAT)
                        .hasConsumeParticles(!itemStack.hasData(DataComponentTypes.PROFILE))
                        .build());
        itemStack.unsetData(DataComponentTypes.FOOD);

        if (this.consumeCooldownSeconds >= 1) {
            itemStack.setData(
                    DataComponentTypes.USE_COOLDOWN,
                    UseCooldown.useCooldown(this.consumeCooldownSeconds)
                            .cooldownGroup(COOLDOWN_GROUP)
                            .build());
        } else {
            itemStack.unsetData(DataComponentTypes.USE_COOLDOWN);
        }
    }

    private boolean needsEatComponents(ItemStack itemStack) {
        return !itemStack.hasData(DataComponentTypes.CONSUMABLE) || itemStack.hasData(DataComponentTypes.FOOD);
    }

    private boolean isOutdated(ItemStack itemStack) {
        return itemStack.getType() != this.goldenHeadItem.getType() || needsEatComponents(itemStack);
    }

    private long getRemainingCooldownSeconds(UUID playerId) {
        if (this.consumeCooldownSeconds < 1) {
            return 0;
        }

        Long lastUse = this.lastConsumeAt.get(playerId);
        if (lastUse == null) {
            return 0;
        }

        long elapsedSeconds = (System.currentTimeMillis() - lastUse) / 1000L;
        long remaining = this.consumeCooldownSeconds - elapsedSeconds;
        return Math.max(0, remaining);
    }

    private void startCooldownActionBar(Profile profile) {
        if (this.consumeCooldownSeconds < 1) {
            return;
        }

        UUID playerId = profile.getUuid();

        BukkitTask existingTask = this.cooldownActionBarTasks.remove(playerId);
        if (existingTask != null) {
            existingTask.cancel();
        }

        BukkitTask task = Bukkit.getScheduler()
                .runTaskTimer(
                        ZonePractice.getInstance(),
                        () -> {
                            Player onlinePlayer = profile.getPlayer().getPlayer();

                            if (onlinePlayer == null
                                    || !onlinePlayer.isOnline()
                                    || (!profile.getStatus().equals(ProfileStatus.MATCH)
                                            && !profile.getStatus().equals(ProfileStatus.EVENT)
                                            && !profile.getStatus().equals(ProfileStatus.FFA))) {
                                profile.getActionBar().removeMessage("golden_head");
                                BukkitTask removed = this.cooldownActionBarTasks.remove(playerId);
                                if (removed != null) {
                                    removed.cancel();
                                }
                                return;
                            }

                            long remaining = getRemainingCooldownSeconds(playerId);

                            if (remaining <= 0) {
                                profile.getActionBar().removeMessage("golden_head");
                                BukkitTask removed = this.cooldownActionBarTasks.remove(playerId);
                                if (removed != null) {
                                    removed.cancel();
                                }
                                return;
                            }

                            profile.getActionBar()
                                    .setMessage(
                                            "golden_head",
                                            ConfigManager.getString(
                                                            "MATCH-SETTINGS.GOLDEN-HEAD.ACTION-BAR-COOLDOWN-MSG")
                                                    .replace("%remaining%", String.valueOf(remaining)),
                                            2,
                                            ActionBarPriority.HIGHEST);
                        },
                        0L,
                        20L);

        this.cooldownActionBarTasks.put(playerId, task);
    }

    @EventHandler
    public void onGoldenHeadInteract(PlayerInteractEvent e) {
        Action action = e.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = e.getItem();
        if (item == null || !isGoldenHead(item)) return;

        EquipmentSlot hand = e.getHand();
        Player player = e.getPlayer();

        if (isOutdated(item)) {
            // Golden heads saved before the current item format (e.g. in kits): replace the stack, the next click eats
            // it.
            e.setCancelled(true);
            e.setUseItemInHand(Event.Result.DENY);
            if (hand != null) {
                ItemStack upgraded = getItem();
                upgraded.setAmount(item.getAmount());
                player.getInventory().setItem(hand, upgraded);
            }
            return;
        }

        if (getRemainingCooldownSeconds(player.getUniqueId()) > 0) {
            Profile profile = ProfileManager.getInstance().getProfile(player);
            if (profile != null) startCooldownActionBar(profile);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onGoldenHeadPlace(BlockPlaceEvent e) {
        if (!isGoldenHead(e.getItemInHand())) return;
        e.setCancelled(true);
        e.setBuild(false);
    }

    @EventHandler(ignoreCancelled = true)
    public void onGoldenHeadConsume(PlayerItemConsumeEvent e) {
        ItemStack item = e.getItem();
        if (!isGoldenHead(item)) return;

        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        if (getRemainingCooldownSeconds(player.getUniqueId()) > 0) {
            e.setCancelled(true);
            startCooldownActionBar(profile);
            return;
        }

        player.getWorld()
                .playSound(
                        player.getLocation(),
                        Sound.ENTITY_PLAYER_BURP,
                        0.5f,
                        ThreadLocalRandom.current().nextFloat() * 0.1f + 0.9f);

        this.lastConsumeAt.put(player.getUniqueId(), System.currentTimeMillis());
        startCooldownActionBar(profile);

        for (PotionEffect effect : effects) {
            boolean activate = true;
            for (PotionEffect active : player.getActivePotionEffects()) {
                if (!effect.getType().equals(active.getType())) continue;

                if (effect.getAmplifier() < active.getAmplifier()) {
                    activate = false;
                    break;
                }
                if (effect.getDuration() < active.getDuration()) {
                    activate = false;
                    break;
                }
            }

            if (activate) player.addPotionEffect(effect);
        }
    }
}

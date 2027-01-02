package dev.nandi0813.practice.util;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.profile.Profile;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

public final class Common {

    private Common() {}

    public static void send(CommandSender sender, Component component) {
        if (sender == null) return;
        sender.sendMessage(component);
    }

    public static void sendMMMessage(Player player, String line) {
        sendMMMessage(player, line, UnaryOperator.identity());
    }

    /** Like {@link #sendMMMessage(Player, String)}, then applies {@code resolver} to the parsed component. */
    public static void sendMMMessage(Player player, String line, UnaryOperator<Component> resolver) {
        if (line == null || line.isEmpty()) {
            return;
        }

        if (SoftDependUtil.isPAPI_ENABLED) {
            line = PlaceholderAPI.setPlaceholders(player, line);
        }

        send(player, resolver.apply(ZonePractice.getMiniMessage().deserialize(StringUtil.legacyToMiniMessage(line))));
    }

    /** Players get PlaceholderAPI values and no empty lines; the console gets the line as it is. */
    public static void sendMMMessage(CommandSender sender, String line) {
        if (sender instanceof Player player) sendMMMessage(player, line);
        else sendConsoleMMMessage(line);
    }

    public static void sendLang(Player player, String key, String... replacements) {
        String line = LanguageManager.getString(key);
        if (line != null) sendMMMessage(player, replace(line, replacements));
    }

    public static void sendLang(CommandSender sender, String key, String... replacements) {
        if (sender instanceof Player player) sendLang(player, key, replacements);
        else sendConsoleMMMessage(replace(LanguageManager.getString(key), replacements));
    }

    private static String replace(String line, String... replacements) {
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            line = line.replace(replacements[i], replacements[i + 1]);
        }
        return line;
    }

    /** Returns true if the player has the permission, otherwise sends the language message and returns false. */
    public static boolean checkPermission(Player player, String permission, String noPermissionKey) {
        if (player.hasPermission(permission)) return true;

        sendLang(player, noPermissionKey);
        return false;
    }

    /** Only players need the permission. */
    public static boolean checkPermission(CommandSender sender, String permission, String noPermissionKey) {
        return !(sender instanceof Player player) || checkPermission(player, permission, noPermissionKey);
    }

    /** Tab completion for when the player types argument number {@code position} and has the permission. */
    public static List<String> tabComplete(
            Player player, String permission, String[] args, int position, Stream<String> names) {
        if (args.length != position || !player.hasPermission(permission)) return new ArrayList<>();
        return startingWith(args[position - 1], names);
    }

    public static List<String> startingWith(String typed, Stream<String> names) {
        return org.bukkit.util.StringUtil.copyPartialMatches(typed, names.toList(), new ArrayList<>());
    }

    public static void sendConsoleMMMessage(String string) {
        send(
                ZonePractice.getInstance().getServer().getConsoleSender(),
                ZonePractice.getMiniMessage().deserialize(StringUtil.legacyToMiniMessage(string)));
    }

    public static void playDeathEffect(
            Profile killerProfile, org.bukkit.Location location, java.util.List<Player> viewers) {
        try {
            if (killerProfile == null || killerProfile.getCosmeticsData() == null) return;
            var deathEffect = killerProfile.getCosmeticsData().getDeathEffect();
            if (deathEffect == null) return;
            deathEffect.play(location, viewers);
        } catch (Exception ignored) {
        }
    }

    public static void sendMessage(
            Collection<? extends Player> players,
            Collection<? extends Player> spectators,
            String message,
            boolean includeSpectators) {
        for (Player player : players) {
            sendMMMessage(player, message);
        }
        if (includeSpectators) {
            for (Player spectator : spectators) {
                sendMMMessage(spectator, message);
            }
        }
    }

    public static Component deserializeMiniMessage(String line) {
        if (line == null || line.isEmpty()) return Component.empty();
        return ZonePractice.getMiniMessage().deserialize(StringUtil.legacyToMiniMessage(line));
    }

    public static String serializeComponentToLegacyString(Component component) {
        return LegacyComponentSerializer.legacyAmpersand().serialize(component);
    }

    public static String mmToNormal(String line) {
        return StringUtil.CC(serializeComponentToLegacyString(deserializeMiniMessage(line)));
    }

    public static String serializeNormalToMMString(String normalString) {
        return StringUtil.legacyToMiniMessage(normalString);
    }

    public static String colorize(String message) {
        return serializeComponentToLegacyString(deserializeMiniMessage(message));
    }

    public static Component legacyToComponent(String message) {
        if (message == null) {
            return Component.empty();
        }
        return ZonePractice.getMiniMessage().deserialize(StringUtil.legacyToMiniMessage(message));
    }

    /** Item names and lore are italic by default in Minecraft; turn that off unless the text sets italic itself. */
    public static Component noItalic(Component component) {
        return component == null
                ? null
                : component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static List<Component> noItalic(List<Component> lines) {
        return lines == null ? null : lines.stream().map(Common::noItalic).toList();
    }

    public static String stripLegacyColor(String message) {
        if (message == null || message.isEmpty()) {
            return "";
        }
        Component component = ZonePractice.getMiniMessage().deserialize(StringUtil.legacyToMiniMessage(message));
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    public static List<String> mmToNormal(List<String> list) {
        List<String> newList = new ArrayList<>();
        for (String line : list) {
            newList.add(mmToNormal(line));
        }
        return newList;
    }

    public static String getItemDisplayName(ItemMeta itemMeta) {
        if (itemMeta == null || !itemMeta.hasDisplayName() || itemMeta.displayName() == null) {
            return "";
        }
        return serializeComponentToLegacyString(itemMeta.displayName());
    }

    public static String getItemDisplayNameMiniMessage(ItemMeta itemMeta) {
        if (itemMeta == null || !itemMeta.hasDisplayName() || itemMeta.displayName() == null) {
            return "";
        }
        return ZonePractice.getMiniMessage().serialize(itemMeta.displayName());
    }

    public static String getItemDisplayName(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return "";
        }
        return getItemDisplayName(itemStack.getItemMeta());
    }

    public static String getItemDisplayNameMiniMessage(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return "";
        }
        return getItemDisplayNameMiniMessage(itemStack.getItemMeta());
    }

    public static short getItemDamage(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return 0;
        }
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta instanceof Damageable damageable) {
            return (short) damageable.getDamage();
        }
        return 0;
    }

    private static final Map<String, String> LEGACY_ENCHANTMENT_ALIASES = Map.ofEntries(
            Map.entry("DAMAGE_ALL", "sharpness"),
            Map.entry("DAMAGE_UNDEAD", "smite"),
            Map.entry("DAMAGE_ARTHROPODS", "bane_of_arthropods"),
            Map.entry("ARROW_DAMAGE", "power"),
            Map.entry("ARROW_KNOCKBACK", "punch"),
            Map.entry("ARROW_FIRE", "flame"),
            Map.entry("ARROW_INFINITE", "infinity"),
            Map.entry("DIG_SPEED", "efficiency"),
            Map.entry("DURABILITY", "unbreaking"),
            Map.entry("LOOT_BONUS_BLOCKS", "fortune"),
            Map.entry("LOOT_BONUS_MOBS", "looting"),
            Map.entry("OXYGEN", "respiration"),
            Map.entry("PROTECTION_ENVIRONMENTAL", "protection"),
            Map.entry("PROTECTION_FIRE", "fire_protection"),
            Map.entry("PROTECTION_FALL", "feather_falling"),
            Map.entry("PROTECTION_EXPLOSIONS", "blast_protection"),
            Map.entry("PROTECTION_PROJECTILE", "projectile_protection"),
            Map.entry("WATER_WORKER", "aqua_affinity"),
            Map.entry("THORNS", "thorns"),
            Map.entry("KNOCKBACK", "knockback"),
            Map.entry("FIRE_ASPECT", "fire_aspect"),
            Map.entry("SILK_TOUCH", "silk_touch"));

    public static Iterable<Enchantment> getAllEnchantments() {
        return RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
    }

    public static Enchantment resolveEnchantment(String enchantmentName) {
        if (enchantmentName == null || enchantmentName.isBlank()) {
            return null;
        }

        String normalized = enchantmentName.trim().toLowerCase(Locale.ROOT).replace("minecraft:", "");
        Enchantment enchantment = Enchantment.getByKey(NamespacedKey.minecraft(normalized));
        if (enchantment != null) {
            return enchantment;
        }

        String mapped = LEGACY_ENCHANTMENT_ALIASES.get(enchantmentName.trim().toUpperCase(Locale.ROOT));
        if (mapped != null) {
            enchantment = Enchantment.getByKey(NamespacedKey.minecraft(mapped));
            if (enchantment != null) {
                return enchantment;
            }
        }

        for (Enchantment value : getAllEnchantments()) {
            String key = value.getKey().getKey();
            if (key.equalsIgnoreCase(enchantmentName) || key.equalsIgnoreCase(normalized)) {
                return value;
            }
        }
        return null;
    }
}

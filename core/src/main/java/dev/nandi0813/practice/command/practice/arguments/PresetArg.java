package dev.nandi0813.practice.command.practice.arguments;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorSlot;
import dev.nandi0813.practice.manager.profile.cosmetics.preset.CosmeticPresetManager;
import dev.nandi0813.practice.manager.profile.cosmetics.shield.ShieldLayout;
import dev.nandi0813.practice.util.Common;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.block.banner.Pattern;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.ShieldMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;

public final class PresetArg {

    private static final String PATH = "COMMAND.PRACTICE.ARGUMENTS.PRESET.";
    private static final ArmorSlot[] ARMOR_SLOTS = {
        ArmorSlot.HELMET, ArmorSlot.CHESTPLATE, ArmorSlot.LEGGINGS, ArmorSlot.BOOTS
    };

    private PresetArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.practice.preset", "COMMAND.PRACTICE.NO-PERMISSION")) return;

        if (args.length != 2 || !args[1].equalsIgnoreCase("add")) {
            for (String line : LanguageManager.getList(PATH + "COMMAND-HELP")) {
                Common.sendMMMessage(player, line.replace("%label%", label));
            }
            return;
        }

        ItemStack hand = player.getInventory().getItemInMainHand();
        ItemMeta meta = hand.getType().isAir() ? null : hand.getItemMeta();
        Component displayName = meta != null && meta.hasDisplayName() ? meta.displayName() : null;
        if (displayName == null) {
            Common.sendLang(player, PATH + "NO-NAME", "%label%", label);
            return;
        }

        String id = PlainTextComponentSerializer.plainText()
                .serialize(displayName)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9_]+", "_")
                .replaceAll("^_+|_+$", "");
        if (id.isEmpty()) {
            Common.sendLang(player, PATH + "INVALID-NAME");
            return;
        }
        String name = ZonePractice.getMiniMessage().serialize(displayName);

        if (hand.getType() == Material.SHIELD) {
            addShield(player, (ShieldMeta) meta, id, name);
        } else {
            addTrim(player, hand, id, name);
        }
    }

    private static void addShield(Player player, ShieldMeta meta, String id, String name) {
        DyeColor baseColor = meta.getBaseColor();
        List<Pattern> patterns = meta.getPatterns();
        if (baseColor == null && patterns.isEmpty()) {
            Common.sendLang(player, PATH + "SHIELD-NO-DESIGN");
            return;
        }
        if (patterns.size() > ShieldLayout.MAX_LAYERS) {
            Common.sendLang(
                    player,
                    PATH + "SHIELD-TOO-MANY-LAYERS",
                    "%max%",
                    String.valueOf(ShieldLayout.MAX_LAYERS),
                    "%layers%",
                    String.valueOf(patterns.size()));
            return;
        }
        if (CosmeticPresetManager.isShieldIdTaken(id)) {
            Common.sendLang(player, PATH + "SHIELD-EXISTS", "%id%", id);
            return;
        }

        ShieldLayout layout = new ShieldLayout(id, baseColor != null ? baseColor : DyeColor.WHITE);
        for (Pattern pattern : patterns) layout.addLayer(pattern.getColor(), pattern.getPattern());

        CosmeticPresetManager.saveShieldPreset(
                id,
                name,
                layout,
                () -> Common.sendLang(
                        player,
                        PATH + "SHIELD-SAVED",
                        "%id%",
                        id,
                        "%permission%",
                        "zpp.cosmetics.preset.shield." + id));
    }

    private static void addTrim(Player player, ItemStack hand, String id, String name) {
        Map<ArmorSlot, ArmorTrim> trims = new EnumMap<>(ArmorSlot.class);
        PlayerInventory inventory = player.getInventory();
        ItemStack[] worn = {
            inventory.getHelmet(), inventory.getChestplate(), inventory.getLeggings(), inventory.getBoots()
        };
        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            ArmorTrim trim = getTrim(worn[i]);
            if (trim != null) trims.put(ARMOR_SLOTS[i], trim);
        }

        if (trims.isEmpty()) {
            ArmorTrim heldTrim = getTrim(hand);
            if (heldTrim != null) {
                for (ArmorSlot slot : ARMOR_SLOTS) trims.put(slot, heldTrim);
            }
        }

        if (trims.isEmpty()) {
            Common.sendLang(player, PATH + "NO-TRIM");
            return;
        }
        if (CosmeticPresetManager.isTrimIdTaken(id)) {
            Common.sendLang(player, PATH + "TRIM-EXISTS", "%id%", id);
            return;
        }

        CosmeticPresetManager.saveTrimPreset(
                id,
                name,
                hand.getType(),
                trims,
                () -> Common.sendLang(
                        player, PATH + "TRIM-SAVED", "%id%", id, "%permission%", "zpp.cosmetics.preset.trim." + id));
    }

    private static ArmorTrim getTrim(ItemStack item) {
        if (item == null || item.getType().isAir()) return null;
        return item.getItemMeta() instanceof ArmorMeta armorMeta && armorMeta.hasTrim() ? armorMeta.getTrim() : null;
    }

    public static List<String> tabComplete(Player player, String[] args) {
        return Common.tabComplete(player, "zpp.practice.preset", args, 2, Stream.of("add"));
    }
}

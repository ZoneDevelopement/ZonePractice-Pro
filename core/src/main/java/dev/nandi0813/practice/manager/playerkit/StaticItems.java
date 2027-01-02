package dev.nandi0813.practice.manager.playerkit;

import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.ladder.util.LadderUtil;
import dev.nandi0813.practice.manager.playerkit.items.EditorIcon;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Pair;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

public enum StaticItems {
    ;

    private static final PlayerKitManager CONFIG = PlayerKitManager.getInstance();

    // Main GUI
    public static final String MAIN_GUI_TITLE = CONFIG.getString("GUI.MAIN.TITLE");
    public static final ItemStack MAIN_GUI_BACK = item("GUI.MAIN.ICONS.BACK-TO");
    public static final ItemStack MAIN_GUI_SETTINGS_ICON = item("GUI.MAIN.ICONS.CUSTOM-SETTINGS");
    public static final ItemStack MAIN_GUI_GUIDE_ICON = item("GUI.MAIN.ICONS.GUIDE");
    public static final ItemStack MAIN_GUI_RESET_KIT_ICON = item("GUI.MAIN.ICONS.RESET-KIT");
    public static final ItemStack MAIN_GUI_CHANGE_NAME = item("GUI.MAIN.ICONS.CHANGE-NAME");
    public static final ItemStack MAIN_GUI_SHARE_KIT = item("GUI.MAIN.ICONS.SHARE-KIT");
    public static final ItemStack MAIN_GUI_ENDER_CHEST_ICON = item("GUI.MAIN.ICONS.ENDER-CHEST");

    // Main GUI placeholders
    public static final ItemStack MAIN_GUI_HEAD_PLACEHOLDER_ICON = item("GUI.MAIN.ICONS.KIT-SLOT-PLACEHOLDERS.HEAD");
    public static final ItemStack MAIN_GUI_CHEST_PLACEHOLDER_ICON = item("GUI.MAIN.ICONS.KIT-SLOT-PLACEHOLDERS.CHEST");
    public static final ItemStack MAIN_GUI_LEGS_PLACEHOLDER_ICON = item("GUI.MAIN.ICONS.KIT-SLOT-PLACEHOLDERS.LEGS");
    public static final ItemStack MAIN_GUI_BOOTS_PLACEHOLDER_ICON = item("GUI.MAIN.ICONS.KIT-SLOT-PLACEHOLDERS.BOOTS");
    public static final ItemStack MAIN_GUI_OFF_HAND_PLACEHOLDER_ICON =
            item("GUI.MAIN.ICONS.KIT-SLOT-PLACEHOLDERS.OFFHAND");
    public static final ItemStack MAIN_GUI_HOTBAR_PLACEHOLDER_ICON =
            item("GUI.MAIN.ICONS.KIT-SLOT-PLACEHOLDERS.HOTBAR");
    public static final ItemStack MAIN_GUI_INVENTORY_PLACEHOLDER_ICON =
            item("GUI.MAIN.ICONS.KIT-SLOT-PLACEHOLDERS.OTHER-INVENTORY");

    // Category GUI
    public static final String CATEGORY_GUI_TITLE = CONFIG.getString("GUI.ITEMS.CATEGORY-GUI.TITLE");
    public static final int CATEGORY_GUI_SIZE = CONFIG.getInt("GUI.ITEMS.CATEGORY-GUI.SIZE");
    public static final EditorIcon CATEGORY_GUI_BACK_ICON =
            CONFIG.getEditorItem("GUI.ITEMS.CATEGORY-GUI.ICONS.BACK-TO");
    public static final EditorIcon CATEGORY_GUI_NONE_ICON = CONFIG.getEditorItem("GUI.ITEMS.CATEGORY-GUI.ICONS.NONE");
    public static final EditorIcon CATEGORY_GUI_ARMOR_ICON = CONFIG.getEditorItem("GUI.ITEMS.CATEGORY-GUI.ICONS.ARMOR");
    public static final EditorIcon CATEGORY_GUI_WEAPON_TOOLS_ICON =
            CONFIG.getEditorItem("GUI.ITEMS.CATEGORY-GUI.ICONS.WEAPONS-TOOLS");
    public static final EditorIcon CATEGORY_GUI_BOWS_ICON =
            CONFIG.getEditorItem("GUI.ITEMS.CATEGORY-GUI.ICONS.BOWS-ARROWS");
    public static final EditorIcon CATEGORY_GUI_POTIONS_ICON =
            CONFIG.getEditorItem("GUI.ITEMS.CATEGORY-GUI.ICONS.POTIONS");
    public static final EditorIcon CATEGORY_GUI_SHULKER_ICON =
            CONFIG.getEditorItem("GUI.ITEMS.CATEGORY-GUI.ICONS.SHULKER-BOXES");

    // Categories with page
    public static final EditorIcon CATEGORY_GUI_PAGE_BACK_ICON =
            CONFIG.getEditorItem("GUI.ITEMS.ITEMS-GUI.OFFICIAL-ICONS.BACK-TO");
    public static final EditorIcon CATEGORY_GUI_PAGE_NEXT_ICON =
            CONFIG.getEditorItem("GUI.ITEMS.ITEMS-GUI.OFFICIAL-ICONS.NEXT-PAGE");
    public static final EditorIcon CATEGORY_GUI_PAGE_PREVIOUS_ICON =
            CONFIG.getEditorItem("GUI.ITEMS.ITEMS-GUI.OFFICIAL-ICONS.PREVIOUS-PAGE");
    public static final int CATEGORY_GUI_PAGE_SIZE = CONFIG.getInt("GUI.ITEMS.ITEMS-GUI.SIZE");

    public static final String CATEGORY_ARMOR_TITLE = CONFIG.getString("GUI.ITEMS.ITEMS-GUI.CATEGORIES.ARMOR.TITLE");
    public static final List<String> CATEGORY_ARMOR_ITEMS =
            CONFIG.getList("GUI.ITEMS.ITEMS-GUI.CATEGORIES.ARMOR.ITEMS");
    public static final String CATEGORY_WEAPONS_TITLE =
            CONFIG.getString("GUI.ITEMS.ITEMS-GUI.CATEGORIES.WEAPONS-TOOLS.TITLE");
    public static final List<String> CATEGORY_WEAPONS_ITEMS =
            CONFIG.getList("GUI.ITEMS.ITEMS-GUI.CATEGORIES.WEAPONS-TOOLS.ITEMS");
    public static final String CATEGORY_BOWS_TITLE =
            CONFIG.getString("GUI.ITEMS.ITEMS-GUI.CATEGORIES.BOWS-ARROWS.TITLE");
    public static final List<String> CATEGORY_BOWS_ITEMS =
            CONFIG.getList("GUI.ITEMS.ITEMS-GUI.CATEGORIES.BOWS-ARROWS.ITEMS");
    public static final String CATEGORY_SHULKER_TITLE =
            CONFIG.getString("GUI.ITEMS.ITEMS-GUI.CATEGORIES.SHULKER-BOXES.TITLE");

    // Potions GUI
    public static final String POTIONS_GUI_TITLE = CONFIG.getString("GUI.ITEMS.ITEMS-GUI.CATEGORIES.POTION.TITLE");
    public static final ItemStack POTIONS_GUI_BACK_ICON =
            item("GUI.ITEMS.ITEMS-GUI.CATEGORIES.POTION.OFFICIAL-ICONS.BACK-TO");
    public static final ItemStack POTIONS_GUI_SWITCH_SPLASH_ICON =
            item("GUI.ITEMS.ITEMS-GUI.CATEGORIES.POTION.OFFICIAL-ICONS.SWITCH-TO-SPLASH");
    public static final ItemStack POTIONS_GUI_SWITCH_DRINKABLE_ICON =
            item("GUI.ITEMS.ITEMS-GUI.CATEGORIES.POTION.OFFICIAL-ICONS.SWITCH-TO-DRINKABLE");
    public static final List<ItemStack> POTIONS_GUI_SPLASH_POTIONS = potions("SPLASH-POTIONS");
    public static final List<ItemStack> POTIONS_GUI_DRINKABLE_POTIONS = potions("DRINKABLE-POTIONS");

    // Main Armor GUI
    public static final String MAIN_ARMOR_GUI_TITLE = CONFIG.getString("GUI.MAIN-ARMOR.TITLE");
    public static final int MAIN_ARMOR_GUI_SIZE = CONFIG.getInt("GUI.MAIN-ARMOR.SIZE");
    public static final EditorIcon MAIN_ARMOR_BACK_TO_ICON =
            CONFIG.getEditorItem("GUI.MAIN-ARMOR.ICONS.OFFICIAL.BACK-TO");
    public static final EditorIcon MAIN_ARMOR_NONE_ICON = CONFIG.getEditorItem("GUI.MAIN-ARMOR.ICONS.OFFICIAL.NONE");
    public static final List<EditorIcon> MAIN_ARMOR_HELMET_ICONS = armorIcons("HELMETS");
    public static final List<EditorIcon> MAIN_ARMOR_CHEST_ICONS = armorIcons("CHESTPLATES");
    public static final List<EditorIcon> MAIN_ARMOR_LEG_ICONS = armorIcons("LEGGINGS");
    public static final List<EditorIcon> MAIN_ARMOR_BOOT_ICONS = armorIcons("BOOTS");

    // Change amount
    public static final String CHANGE_AMOUNT_TITLE = CONFIG.getString("GUI.ITEMS.CHANGE-COUNT-GUI.TITLE");
    public static final ItemStack CHANGE_AMOUNT_BACK_ICON = item("GUI.ITEMS.CHANGE-COUNT-GUI.ICONS.BACK-TO");
    public static final ItemStack CHANGE_CUSTOM_AMOUNT_ICON = item("GUI.ITEMS.CHANGE-COUNT-GUI.ICONS.CUSTOM-COUNT");
    public static final String CHANGE_CUSTOM_AMOUNT_TITLE = CONFIG.getString("GUI.ITEMS.CUSTOM-COUNT-GUI.TITLE");

    // Enchant GUI
    public static final String ENCHANT_GUI_TITLE = CONFIG.getString("GUI.ITEMS.ENCHANT-GUI.TITLE");
    public static final ItemStack ENCHANT_GUI_BACK_ICON = item("GUI.ITEMS.ENCHANT-GUI.ICONS.BACK-TO");
    public static final ItemStack ENCHANT_GUI_UNBREAKABLE_ICON = item("GUI.ITEMS.ENCHANT-GUI.ICONS.MAKE-UNBREAKABLE");
    public static final ItemStack ENCHANT_GUI_BREAKABLE_ICON = item("GUI.ITEMS.ENCHANT-GUI.ICONS.MAKE-BREAKABLE");
    public static final ItemStack ENCHANT_GUI_CLEAR_ENCHANTS_ICON = item("GUI.ITEMS.ENCHANT-GUI.ICONS.CLEAR-ENCHANTS");
    public static final ItemStack ENCHANT_GUI_CHANGE_DURABILITY_ICON =
            item("GUI.ITEMS.ENCHANT-GUI.ICONS.CHANGE-DURABILITY");
    public static final GUIItem ENCHANT_GUI_ENCHANT_ICON =
            CONFIG.getGuiItem("GUI.ITEMS.ENCHANT-GUI.ICONS.ENCHANTMENT-ICON");
    public static final ItemStack ENCHANT_GUI_SET_LEVEL_PLACEHOLDER_ICON =
            item("GUI.ITEMS.ENCHANT-GUI.ICONS.SET-ENCHANTMENT-LEVEL-PLACEHOLDER");
    public static final Map<Integer, GUIItem> ENCHANTMENT_LEVEL_MAP = new HashMap<>();
    public static final Map<String, List<Enchantment>> DISABLED_ENCHANTMENTS = new HashMap<>();

    static {
        for (int i = 1; i <= 5; i++) {
            ENCHANTMENT_LEVEL_MAP.put(
                    i,
                    CONFIG.getGuiItem("GUI.ITEMS.ENCHANT-GUI.ICONS.SET-ENCHANTMENT-LEVEL")
                            .replace("%level%", String.valueOf(i)));
        }

        for (String path : CONFIG.getConfigSectionKeys("DISABLED-ENCHANTS")) {
            List<Enchantment> enchantments = new ArrayList<>();
            for (String enchantment : CONFIG.getList("DISABLED-ENCHANTS." + path)) {
                try {
                    Enchantment parsed = Common.resolveEnchantment(enchantment);
                    if (parsed != null) {
                        enchantments.add(parsed);
                    }
                } catch (Exception e) {
                    Common.sendConsoleMMMessage("<red>Invalid enchantment name: " + enchantment);
                }
            }
            DISABLED_ENCHANTMENTS.put(path, enchantments);
        }
    }

    public static final String CUSTOM_DURABILITY_GUI_TITLE = CONFIG.getString("GUI.ITEMS.CUSTOM-DURABILITY-GUI.TITLE");

    // Custom settings GUI
    public static final ItemStack BACK_TO_ITEM = item("GUI.CUSTOM-SETTINGS.ICONS.NAV.GO-BACK");
    public static final Pair<ItemStack, ItemStack> REGEN_ITEM =
            toggle("GUI.CUSTOM-SETTINGS.ICONS.NORMAL-SETTINGS.REGENERATION");
    public static final Pair<ItemStack, ItemStack> HUNGER_ITEM =
            toggle("GUI.CUSTOM-SETTINGS.ICONS.NORMAL-SETTINGS.HUNGER");
    public static final Pair<ItemStack, ItemStack> BUILD_ITEM =
            toggle("GUI.CUSTOM-SETTINGS.ICONS.NORMAL-SETTINGS.BUILD");
    public static final GUIItem ROUNDS_ITEM = CONFIG.getGuiItem("GUI.CUSTOM-SETTINGS.ICONS.NORMAL-SETTINGS.ROUNDS");
    public static final GUIItem KNOCKBACK_ITEM =
            CONFIG.getGuiItem("GUI.CUSTOM-SETTINGS.ICONS.NORMAL-SETTINGS.KNOCKBACK");
    public static final GUIItem HITDELAY_ITEM = CONFIG.getGuiItem("GUI.CUSTOM-SETTINGS.ICONS.NORMAL-SETTINGS.HITDELAY");
    public static final GUIItem ENDERPEARL_ITEM =
            CONFIG.getGuiItem("GUI.CUSTOM-SETTINGS.ICONS.NORMAL-SETTINGS.ENDERPEARL-COOLDOWN");
    public static final GUIItem GAPPLE_ITEM =
            CONFIG.getGuiItem("GUI.CUSTOM-SETTINGS.ICONS.NORMAL-SETTINGS.GOLDENAPPLE-COOLDOWN");
    public static final GUIItem WIND_CHARGE_ITEM =
            CONFIG.getGuiItem("GUI.CUSTOM-SETTINGS.ICONS.NORMAL-SETTINGS.WIND-CHARGE-COOLDOWN");
    public static final Pair<ItemStack, ItemStack> HEALTH_BELOW_NAME_ITEM =
            toggle("GUI.CUSTOM-SETTINGS.ICONS.NORMAL-SETTINGS.HEALTH-BELOW-NAME");

    private static ItemStack item(String path) {
        return CONFIG.getGuiItem(path).get();
    }

    private static Pair<ItemStack, ItemStack> toggle(String path) {
        return new Pair<>(item(path + ".ENABLED"), item(path + ".DISABLED"));
    }

    private static List<ItemStack> potions(String key) {
        List<ItemStack> potions = new ArrayList<>();
        for (String potion : CONFIG.getList("GUI.ITEMS.ITEMS-GUI.CATEGORIES.POTION." + key + ".ITEMS")) {
            ItemStack item = LadderUtil.getPotionItem(potion);
            if (item != null) potions.add(item);
        }
        return potions;
    }

    private static List<EditorIcon> armorIcons(String key) {
        String path = "GUI.MAIN-ARMOR.ICONS." + key;
        List<EditorIcon> icons = new ArrayList<>();
        for (String icon : CONFIG.getConfigSectionKeys(path)) icons.add(CONFIG.getEditorItem(path + "." + icon));
        return icons;
    }
}

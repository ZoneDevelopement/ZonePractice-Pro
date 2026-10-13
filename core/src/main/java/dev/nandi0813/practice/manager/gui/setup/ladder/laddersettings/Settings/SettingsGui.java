package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.Items.*;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.type.Boxing;
import dev.nandi0813.practice.manager.ladder.type.SkyWars;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SettingsGui extends GUI {

    @Getter
    private final NormalLadder ladder;

    @Getter
    private final LadderType ladderType;

    @Getter
    private final @Nullable SettingCategory category;

    private final GuiSlot guiSlot;

    private final List<SettingItem> settingItems = new ArrayList<>();

    private final List<SettingType> visibleSettings;
    private final List<SettingCategory> visibleCategories;
    private final Map<Integer, SettingCategory> categorySlots = new HashMap<>();

    public SettingsGui(@NotNull NormalLadder ladder) {
        this(ladder, null);
    }

    public SettingsGui(@NotNull NormalLadder ladder, @Nullable SettingCategory category) {
        super(category == null ? GUIType.Ladder_Settings : category.getGuiType());

        this.ladder = ladder;
        this.ladderType = ladder.getType();
        this.category = category;
        this.visibleSettings = getVisibleSettings(ladderType, category);
        this.visibleCategories = new ArrayList<>();
        if (category == null) {
            for (SettingCategory settingCategory : SettingCategory.values())
                if (settingCategory.isShown(ladderType)) visibleCategories.add(settingCategory);
        }

        int entries = visibleSettings.size() + visibleCategories.size();
        if (entries <= 7) guiSlot = GuiSlot.SIZE_1;
        else if (entries <= 14) guiSlot = GuiSlot.SIZE_2;
        else if (entries <= 21) guiSlot = GuiSlot.SIZE_3;
        else guiSlot = GuiSlot.SIZE_4;

        String title = category == null
                ? GUIFile.getString("GUIS.SETUP.LADDER.SETTINGS.TITLE")
                : GUIFile.getString("GUIS.SETUP.LADDER.SETTINGS.CATEGORY-TITLES." + category.getConfigKey());
        gui.put(1, InventoryUtil.createInventory(title.replace("%ladder%", ladder.getName()), (guiSlot.getRows() + 1)));

        build();
    }

    private static List<SettingType> getVisibleSettings(LadderType ladderType, @Nullable SettingCategory category) {
        if (category != null) return category.getPresentSettings(ladderType);

        List<SettingType> settings = new ArrayList<>();
        for (SettingType settingType : ladderType.getSettingTypes()) {
            if (settings.contains(settingType)) continue;
            SettingCategory settingCategory = SettingCategory.of(settingType);
            if (settingCategory == null || !settingCategory.isShown(ladderType)) settings.add(settingType);
        }
        return settings;
    }

    @Override
    public void build() {
        Inventory inventory = gui.get(1);
        inventory.clear();
        settingItems.clear();
        categorySlots.clear();

        String backKey = category == null ? "GO-BACK" : "BACK-TO-SETTINGS";
        inventory.setItem(
                guiSlot.getBackSlot(),
                GUIFile.getGuiItem("GUIS.SETUP.LADDER.SETTINGS.ICONS." + backKey).get());

        addItems();
        settingItems.removeIf(settingItem -> !visibleSettings.contains(settingItem.getSettingType()));

        int currentItemSlot = 0;
        for (SettingCategory settingCategory : visibleCategories) {
            if (currentItemSlot >= guiSlot.getSlots().size()) break;
            int slot = guiSlot.getSlots().get(currentItemSlot);
            currentItemSlot++;
            categorySlots.put(slot, settingCategory);
            inventory.setItem(slot, getCategoryIcon(settingCategory).get());
        }

        // Set the setting items
        for (SettingItem settingItem : settingItems) {
            if (currentItemSlot >= guiSlot.getSlots().size()) {
                Common.sendConsoleMMMessage(
                        "<red>[Ladder Settings GUI] Too many settings for layout: " + ladder.getName());
                break;
            }
            int slot = guiSlot.getSlots().get(currentItemSlot);
            currentItemSlot++;
            settingItem.setSlot(slot);
            settingItem.build(false);
        }

        // Filler items
        for (int i = 0; i < inventory.getSize(); i++)
            if (inventory.getItem(i) == null) inventory.setItem(i, GUIManager.getFILLER_ITEM());

        update();
    }

    @Override
    public void update() {
        updatePlayers();
    }

    @Override
    public void handleClickEvent(@NotNull InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        Inventory inventory = e.getView().getTopInventory();

        int slot = e.getRawSlot();
        ItemStack item = e.getCurrentItem();

        e.setCancelled(true);

        if (slot == guiSlot.getBackSlot()) {
            LadderSetupManager.getInstance()
                    .getLadderSetupGUIs()
                    .get(ladder)
                    .get(category == null ? GUIType.Ladder_Main : GUIType.Ladder_Settings)
                    .open(player);
            return;
        }

        if (inventory.getSize() <= slot) return;
        if (item == null) return;
        if (item.equals(GUIManager.getFILLER_ITEM())) return;

        SettingCategory clickedCategory = categorySlots.get(slot);
        if (clickedCategory != null) {
            GUI categoryGui = LadderSetupManager.getInstance()
                    .getLadderSetupGUIs()
                    .get(ladder)
                    .get(clickedCategory.getGuiType());
            if (categoryGui != null) categoryGui.open(player);
            return;
        }

        SettingItem settingItem = searchBySlot(slot);
        if (settingItem != null && settingItem.isViewableWhileEnabled()) {
            settingItem.clickEvent(e);
            return;
        }

        if (ladder.isEnabled()) {
            Common.sendMMMessage(player, LanguageManager.getString("COMMAND.SETUP.LADDER.CANT-EDIT-ENABLED"));
            return;
        }

        if (settingItem != null) settingItem.clickEvent(e);
    }

    private GUIItem getCategoryIcon(SettingCategory settingCategory) {
        GUIItem guiItem = GUIFile.getGuiItem(
                "GUIS.SETUP.LADDER.SETTINGS.ICONS.CATEGORY." + settingCategory.getConfigKey());
        String entry = GUIFile.getString("GUIS.SETUP.LADDER.SETTINGS.CATEGORY-ENTRY");

        List<String> lore = new ArrayList<>();
        for (String line : guiItem.getLore()) {
            if (!line.contains("%settings%")) {
                lore.add(line);
                continue;
            }
            for (SettingType settingType : settingCategory.getPresentSettings(ladderType)) {
                String name = GUIFile.getString("GUIS.SETUP.LADDER.SETTINGS.SETTING-NAMES." + settingType.name());
                lore.add(entry.replace("%setting%", name != null ? name : settingType.name()));
            }
        }

        guiItem.setLore(lore);
        return guiItem;
    }

    @Contract(pure = true)
    private @Nullable SettingItem searchBySlot(int slot) {
        for (SettingItem settingItem : settingItems) if (settingItem.getSlot() == slot) return settingItem;
        return null;
    }

    @Getter
    public enum GuiSlot {
        SIZE_1(2, new ArrayList<>(Arrays.asList(10, 11, 12, 13, 14, 15, 16))),
        SIZE_2(3, new ArrayList<>(Arrays.asList(10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25))),
        SIZE_3(
                4,
                new ArrayList<>(Arrays.asList(
                        10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34))),
        SIZE_4(
                5,
                new ArrayList<>(Arrays.asList(
                        10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39,
                        40, 41, 42, 43)));

        private final int rows;
        private final int backSlot;
        private final List<Integer> slots;

        GuiSlot(int rows, List<Integer> slots) {
            this.rows = rows;
            this.backSlot = rows * 9;
            this.slots = slots;
        }
    }

    private void addItems() {
        final List<SettingType> settingTypes = ladderType.getSettingTypes();

        if (settingTypes.contains(SettingType.REGENERATION)) settingItems.add(new RegenerationItem(this, ladder));

        if (settingTypes.contains(SettingType.HUNGER)) settingItems.add(new HungerItem(this, ladder));

        if (settingTypes.contains(SettingType.EDITABLE)) settingItems.add(new EditableItem(this, ladder));

        if (settingTypes.contains(SettingType.ENDER_PEARL_COOLDOWN)) settingItems.add(new EnderpearlItem(this, ladder));

        if (settingTypes.contains(SettingType.GOLDEN_APPLE_COOLDOWN))
            settingItems.add(new GoldenAppleItem(this, ladder));

        if (settingTypes.contains(SettingType.HIT_DELAY)) settingItems.add(new HitdelayItem(this, ladder));

        if (settingTypes.contains(SettingType.KNOCKBACK)) settingItems.add(new KnockbackItem(this, ladder));

        if (settingTypes.contains(SettingType.START_COUNTDOWN)) settingItems.add(new StartCountdownItem(this, ladder));

        if (settingTypes.contains(SettingType.START_MOVING)) settingItems.add(new StartMovingItem(this, ladder));

        if (settingTypes.contains(SettingType.MULTI_ROUND_START_COUNTDOWN))
            settingItems.add(new MultiRoundStartCountdownItem(this, ladder));

        if (settingTypes.contains(SettingType.DROP_INVENTORY)) settingItems.add(new DropInventoryItem(this, ladder));

        if (settingTypes.contains(SettingType.WEIGHT_CLASS)) settingItems.add(new RankedItem(this, ladder));

        if (settingTypes.contains(SettingType.ROUNDS)) settingItems.add(new RoundsItem(this, ladder));

        if (settingTypes.contains(SettingType.HEARTS)) settingItems.add(new HeartsItem(this, ladder));

        if (settingTypes.contains(SettingType.RESPAWN_TIME)) settingItems.add(new TempRespawnTimeItem(this, ladder));

        if (settingTypes.contains(SettingType.BOXING_HITS)) settingItems.add(new BoxingHitsItem(this, (Boxing) ladder));

        if (settingTypes.contains(SettingType.FIREBALL_COOLDOWN))
            settingItems.add(new FireballCooldownItem(this, ladder));

        if (settingTypes.contains(SettingType.FIREBALL_BLOCK_DESTROY))
            settingItems.add(new FireballBlockDestroyItem(this, ladder));

        if (settingTypes.contains(SettingType.SKYWARS_LOOT))
            settingItems.add(new SkywarsLootItem(this, (SkyWars) ladder));

        if (settingTypes.contains(SettingType.MAX_DURATION)) settingItems.add(new MaxDurationItem(this, ladder));

        if (settingTypes.contains(SettingType.TNT_FUSE_TIME)) settingItems.add(new TntFuseTimeItem(this, ladder));

        if (settingTypes.contains(SettingType.TNT_AUTO_IGNITE)) settingItems.add(new TntAutoIgniteItem(this, ladder));

        if (settingTypes.contains(SettingType.PULL_PLAYERS_WITH_ROD))
            settingItems.add(new PullPlayersWithRodItem(this, ladder));

        if (settingTypes.contains(SettingType.CREEPER_EXPLOSION_DELAY))
            settingItems.add(
                    new CreeperExplosionDelayItem(this, (dev.nandi0813.practice.manager.ladder.type.Creeper) ladder));

        if (settingTypes.contains(SettingType.HEALTH_BELOW_NAME))
            settingItems.add(new HealthBelowNameItem(this, ladder));

        if (settingTypes.contains(SettingType.RESET_BUILD_AFTER_ROUND))
            settingItems.add(new ResetBuildAfterRoundItem(this, ladder));

        if (settingTypes.contains(SettingType.BREAK_ALL_BLOCKS)) settingItems.add(new BreakAllBlocksItem(this, ladder));

        if (settingTypes.contains(SettingType.SPLEEF_SNOWBALL_MODE))
            settingItems.add(
                    new SpleefSnowballModeItem(this, (dev.nandi0813.practice.manager.ladder.type.Spleef) ladder));

        if (settingTypes.contains(SettingType.BLOCK_RETURN_DELAY))
            settingItems.add(new BlockReturnDelayItem(this, ladder));

        if (settingTypes.contains(SettingType.TEMP_BUILD_RETURN_DELAY))
            settingItems.add(new TempBuildReturnDelayItem(this, ladder));

        if (settingTypes.contains(SettingType.ROUND_END_DELAY)) settingItems.add(new RoundEndDelayItem(this, ladder));

        if (settingTypes.contains(SettingType.ROUND_STATUS_TITLES))
            settingItems.add(new RoundStatusTitlesItem(this, ladder));

        if (settingTypes.contains(SettingType.COUNTDOWN_TITLES))
            settingItems.add(new CountdownTitlesItem(this, ladder));

        if (settingTypes.contains(SettingType.WIND_CHARGE_COOLDOWN))
            settingItems.add(new WindChargeCooldownItem(this, ladder));

        if (settingTypes.contains(SettingType.SHRINKING_BORDER))
            settingItems.add(new ShrinkingBorderItem(this, ladder));

        if (settingTypes.contains(SettingType.FIREWORK_ROCKET_COOLDOWN))
            settingItems.add(new FireworkRocketCooldownItem(this, ladder));
    }
}

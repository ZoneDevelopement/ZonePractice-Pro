package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.Items.*;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.RespawnableLadder;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.TempBuildReturnDelay;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.type.BattleRush;
import dev.nandi0813.practice.manager.ladder.type.Boxing;
import dev.nandi0813.practice.manager.ladder.type.Creeper;
import dev.nandi0813.practice.manager.ladder.type.FireballFight;
import dev.nandi0813.practice.manager.ladder.type.Pillars;
import dev.nandi0813.practice.manager.ladder.type.Randomizer;
import dev.nandi0813.practice.manager.ladder.type.SkyWars;
import dev.nandi0813.practice.manager.ladder.type.Spleef;
import dev.nandi0813.practice.manager.queue.QueueModes;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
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
                GUIFile.getGuiItem("GUIS.SETUP.LADDER.SETTINGS.ICONS." + backKey)
                        .get());

        addItems();
        settingItems.removeIf(settingItem -> !visibleSettings.contains(settingItem.getSettingType()));
        if (!QueueModes.rankedEnabled() || !QueueModes.unrankedEnabled())
            settingItems.removeIf(settingItem -> settingItem.getSettingType() == SettingType.WEIGHT_CLASS);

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
        InventoryUtil.fillEmptySlots(inventory, GUIManager.getFILLER_ITEM());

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
            LadderSetupManager.open(ladder, category == null ? GUIType.Ladder_Main : GUIType.Ladder_Settings, player);
            return;
        }

        if (inventory.getSize() <= slot) return;
        if (item == null) return;
        if (item.equals(GUIManager.getFILLER_ITEM())) return;

        SettingCategory clickedCategory = categorySlots.get(slot);
        if (clickedCategory != null) {
            GUI categoryGui = LadderSetupManager.getGUI(ladder, clickedCategory.getGuiType());
            if (categoryGui != null) categoryGui.open(player);
            return;
        }

        SettingItem settingItem = searchBySlot(slot);
        if (settingItem != null && settingItem.isViewableWhileEnabled()) {
            settingItem.clickEvent(e);
            return;
        }

        if (ladder.isEnabled()) {
            Common.sendLang(player, "COMMAND.SETUP.LADDER.CANT-EDIT-ENABLED");
            return;
        }

        if (settingItem != null) settingItem.clickEvent(e);
    }

    private GUIItem getCategoryIcon(SettingCategory settingCategory) {
        GUIItem guiItem =
                GUIFile.getGuiItem("GUIS.SETUP.LADDER.SETTINGS.ICONS.CATEGORY." + settingCategory.getConfigKey());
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

    private ToggleSettingItem toggle(
            SettingType settingType, String iconKey, BooleanSupplier getter, Consumer<Boolean> setter) {
        return new ToggleSettingItem(this, ladder, settingType, iconKey, getter, setter);
    }

    private NumericSettingItem intSetting(
            SettingType settingType,
            String iconKey,
            String placeholder,
            IntSupplier getter,
            IntConsumer setter,
            int min,
            int max,
            int step) {
        return NumericSettingItem.ofInt(
                this, ladder, settingType, iconKey, placeholder, getter, setter, min, max, step);
    }

    private NumericSettingItem doubleSetting(
            SettingType settingType,
            String iconKey,
            String placeholder,
            DoubleSupplier getter,
            DoubleConsumer setter,
            double min,
            double max,
            double step) {
        return NumericSettingItem.ofDouble(
                this, ladder, settingType, iconKey, placeholder, getter, setter, min, max, step);
    }

    private void addItems() {
        final List<SettingType> settingTypes = ladderType.getSettingTypes();

        if (settingTypes.contains(SettingType.REGENERATION))
            settingItems.add(toggle(SettingType.REGENERATION, "REGENERATION", ladder::isRegen, ladder::setRegen)
                    .glowing());

        if (settingTypes.contains(SettingType.HUNGER))
            settingItems.add(toggle(SettingType.HUNGER, "HUNGER", ladder::isHunger, ladder::setHunger)
                    .glowing());

        if (settingTypes.contains(SettingType.EDITABLE))
            settingItems.add(toggle(SettingType.EDITABLE, "EDITABLE", ladder::isEditable, ladder::setEditable)
                    .glowing()
                    .onChange(() -> LadderSetupManager.update(ladder, GUIType.Ladder_Inventory)));

        if (settingTypes.contains(SettingType.DUEL_SETTINGS))
            settingItems.add(
                    toggle(SettingType.DUEL_SETTINGS, "DUEL-SETTINGS", ladder::isDuelSettings, ladder::setDuelSettings)
                            .glowing());

        if (settingTypes.contains(SettingType.ENDER_PEARL_COOLDOWN))
            settingItems.add(doubleSetting(
                    SettingType.ENDER_PEARL_COOLDOWN,
                    "ENDERPEARL-COOLDOWN",
                    "%epCooldown%",
                    ladder::getEnderPearlCooldown,
                    ladder::setEnderPearlCooldown,
                    0,
                    60,
                    0.5));

        if (settingTypes.contains(SettingType.GOLDEN_APPLE_COOLDOWN))
            settingItems.add(doubleSetting(
                    SettingType.GOLDEN_APPLE_COOLDOWN,
                    "GOLDENAPPLE-COOLDOWN",
                    "%golden_apple_cooldown%",
                    ladder::getGoldenAppleCooldown,
                    ladder::setGoldenAppleCooldown,
                    0,
                    30,
                    0.5));

        if (settingTypes.contains(SettingType.HIT_DELAY))
            settingItems.add(doubleSetting(
                            SettingType.HIT_DELAY,
                            "ATTACKCOOLDOWN",
                            "%attackcooldown%",
                            ladder::getAttackCooldownModifier,
                            ladder::setAttackCooldownModifier,
                            0,
                            3.0,
                            0.1)
                    .withFormatter(value -> String.format("%.1f", value)));

        if (settingTypes.contains(SettingType.KNOCKBACK)) settingItems.add(new KnockbackItem(this, ladder));

        if (settingTypes.contains(SettingType.START_COUNTDOWN))
            settingItems.add(intSetting(
                    SettingType.START_COUNTDOWN,
                    "START-COUNTDOWN",
                    "%startCountdown%",
                    ladder::getStartCountdown,
                    ladder::setStartCountdown,
                    2,
                    5,
                    1));

        if (settingTypes.contains(SettingType.START_MOVING))
            settingItems.add(toggle(SettingType.START_MOVING, "START-MOVING", ladder::isStartMove, ladder::setStartMove)
                    .glowing());

        if (settingTypes.contains(SettingType.MULTI_ROUND_START_COUNTDOWN))
            settingItems.add(toggle(
                    SettingType.MULTI_ROUND_START_COUNTDOWN,
                    "MULTI-ROUND-START-COUNTDOWN",
                    ladder::isMultiRoundStartCountdown,
                    ladder::setMultiRoundStartCountdown));

        if (settingTypes.contains(SettingType.DROP_INVENTORY))
            settingItems.add(toggle(
                            SettingType.DROP_INVENTORY,
                            "DROP-INVENTORY-PARTY-GAMES",
                            ladder::isDropInventory,
                            ladder::setDropInventory)
                    .glowing());

        if (settingTypes.contains(SettingType.WEIGHT_CLASS)) settingItems.add(new RankedItem(this, ladder));

        if (settingTypes.contains(SettingType.ROUNDS))
            settingItems.add(
                    intSetting(SettingType.ROUNDS, "ROUNDS", "%rounds%", ladder::getRounds, ladder::setRounds, 1, 10, 1)
                            .rebuildingMenu());

        if (settingTypes.contains(SettingType.HEARTS))
            settingItems.add(
                    intSetting(SettingType.HEARTS, "HEARTS", "%hearts%", ladder::getHearts, ladder::setHearts, 1, 20, 1)
                            .rebuildingMenu());

        if (settingTypes.contains(SettingType.RESPAWN_TIME))
            settingItems.add(intSetting(
                    SettingType.RESPAWN_TIME,
                    "RESPAWN",
                    "%respawnTime%",
                    ((RespawnableLadder) ladder)::getRespawnTime,
                    ((RespawnableLadder) ladder)::setRespawnTime,
                    0,
                    10,
                    1));

        if (settingTypes.contains(SettingType.BOXING_HITS))
            settingItems.add(intSetting(
                    SettingType.BOXING_HITS,
                    "BOXING",
                    "%boxingWinHits%",
                    ((Boxing) ladder)::getBoxingWinHit,
                    ((Boxing) ladder)::setBoxingWinHit,
                    40,
                    600,
                    20));

        if (settingTypes.contains(SettingType.FIREBALL_COOLDOWN))
            settingItems.add(doubleSetting(
                    SettingType.FIREBALL_COOLDOWN,
                    "FIREBALL-COOLDOWN",
                    "%cooldown%",
                    ((FireballFight) ladder)::getFireballCooldown,
                    ((FireballFight) ladder)::setFireballCooldown,
                    0.5,
                    15,
                    0.5));

        if (settingTypes.contains(SettingType.FIREBALL_BLOCK_DESTROY))
            settingItems.add(toggle(
                            SettingType.FIREBALL_BLOCK_DESTROY,
                            "FIREBALL-BLOCK-DESTROY",
                            ((FireballFight) ladder)::isFireballBlockDestroy,
                            ((FireballFight) ladder)::setFireballBlockDestroy)
                    .glowing());

        if (settingTypes.contains(SettingType.SKYWARS_LOOT))
            settingItems.add(new SkywarsLootItem(this, (SkyWars) ladder));

        if (settingTypes.contains(SettingType.SKYWARS_FILL_CHESTS))
            settingItems.add(toggle(
                    SettingType.SKYWARS_FILL_CHESTS, "SKYWARS-FILL-CHESTS", ((SkyWars) ladder)::isFillChests, ((SkyWars)
                            ladder)::setFillChests));

        if (settingTypes.contains(SettingType.PILLARS_ITEM_INTERVAL))
            settingItems.add(intSetting(
                    SettingType.PILLARS_ITEM_INTERVAL,
                    "PILLARS-ITEM-INTERVAL",
                    "%pillarsItemInterval%",
                    ((Pillars) ladder)::getItemInterval,
                    ((Pillars) ladder)::setItemInterval,
                    1,
                    60,
                    1));

        if (settingTypes.contains(SettingType.PILLARS_ITEMS_PER_DROP))
            settingItems.add(intSetting(
                    SettingType.PILLARS_ITEMS_PER_DROP,
                    "PILLARS-ITEMS-PER-DROP",
                    "%pillarsItemsPerDrop%",
                    ((Pillars) ladder)::getItemsPerDrop,
                    ((Pillars) ladder)::setItemsPerDrop,
                    1,
                    10,
                    1));

        if (settingTypes.contains(SettingType.PILLARS_EVERYTHING_MODE))
            settingItems.add(toggle(
                            SettingType.PILLARS_EVERYTHING_MODE,
                            "PILLARS-EVERYTHING-MODE",
                            ((Pillars) ladder)::isEverythingMode,
                            ((Pillars) ladder)::setEverythingMode)
                    .glowing());

        if (settingTypes.contains(SettingType.PILLARS_ITEMS))
            settingItems.add(new PillarsItemsItem(this, (Pillars) ladder));

        if (settingTypes.contains(SettingType.RANDOMIZER_SHARED_KIT))
            settingItems.add(toggle(
                            SettingType.RANDOMIZER_SHARED_KIT,
                            "RANDOMIZER-SHARED-KIT",
                            ((Randomizer) ladder)::isSharedKit,
                            ((Randomizer) ladder)::setSharedKit)
                    .glowing());

        if (settingTypes.contains(SettingType.RANDOMIZER_POOL))
            settingItems.add(new RandomizerPoolItem(this, (Randomizer) ladder));

        if (settingTypes.contains(SettingType.PILLARS_FALL_DAMAGE))
            settingItems.add(toggle(
                            SettingType.PILLARS_FALL_DAMAGE,
                            "PILLARS-FALL-DAMAGE",
                            ((Pillars) ladder)::isFallDamage,
                            ((Pillars) ladder)::setFallDamage)
                    .glowing());

        if (settingTypes.contains(SettingType.PILLARS_CRAFTING))
            settingItems.add(
                    toggle(SettingType.PILLARS_CRAFTING, "PILLARS-CRAFTING", ((Pillars) ladder)::isCrafting, ((Pillars)
                                    ladder)::setCrafting)
                            .glowing());

        if (settingTypes.contains(SettingType.MAX_DURATION))
            settingItems.add(intSetting(
                            SettingType.MAX_DURATION,
                            "MATCH-DURATION",
                            "%maxDuration%",
                            ladder::getMaxDuration,
                            value -> ladder.setMaxDuration(
                                    value > 0 && value < 60 ? (ladder.getMaxDuration() == 0 ? 60 : 0) : value),
                            0,
                            6000,
                            30)
                    .withFormatter(value -> value <= 0 ? "Unlimited" : (int) Math.round(value) + " sec")
                    .rebuildingMenu());

        if (settingTypes.contains(SettingType.TNT_FUSE_TIME))
            settingItems.add(intSetting(
                    SettingType.TNT_FUSE_TIME,
                    "TNT-FUSE-TIME",
                    "%tntFuseTime%",
                    ladder::getTntFuseTime,
                    ladder::setTntFuseTime,
                    1,
                    10,
                    1));

        if (settingTypes.contains(SettingType.TNT_AUTO_IGNITE))
            settingItems.add(toggle(
                            SettingType.TNT_AUTO_IGNITE,
                            "TNT-AUTO-IGNITE",
                            ladder::isTntAutoIgnite,
                            ladder::setTntAutoIgnite)
                    .glowing());

        if (settingTypes.contains(SettingType.PULL_PLAYERS_WITH_ROD))
            settingItems.add(toggle(
                            SettingType.PULL_PLAYERS_WITH_ROD,
                            "PULL-PLAYERS-WITH-ROD",
                            ladder::isPullPlayersWithRod,
                            ladder::setPullPlayersWithRod)
                    .glowing());

        if (settingTypes.contains(SettingType.LEGACY_PEARL_VELOCITY))
            settingItems.add(toggle(
                            SettingType.LEGACY_PEARL_VELOCITY,
                            "LEGACY-PEARL-VELOCITY",
                            ladder::isLegacyPearlVelocity,
                            ladder::setLegacyPearlVelocity)
                    .glowing());

        if (settingTypes.contains(SettingType.LEGACY_BLAST_PROTECTION))
            settingItems.add(toggle(
                            SettingType.LEGACY_BLAST_PROTECTION,
                            "LEGACY-BLAST-PROTECTION",
                            ladder::isLegacyBlastProtection,
                            ladder::setLegacyBlastProtection)
                    .glowing());

        if (settingTypes.contains(SettingType.BED_EXPLODE))
            settingItems.add(toggle(SettingType.BED_EXPLODE, "BED-EXPLODE", ladder::isBedExplode, ladder::setBedExplode)
                    .glowing());

        if (settingTypes.contains(SettingType.WIND_CHARGE_RESET))
            settingItems.add(toggle(
                            SettingType.WIND_CHARGE_RESET,
                            "WIND-CHARGE-RESET",
                            ladder::isWindChargeReset,
                            ladder::setWindChargeReset)
                    .glowing());

        if (settingTypes.contains(SettingType.ITEM_PICKUP)) settingItems.add(new ItemPickupModeItem(this, ladder));

        if (settingTypes.contains(SettingType.CREEPER_EXPLOSION_DELAY))
            settingItems.add(doubleSetting(
                    SettingType.CREEPER_EXPLOSION_DELAY,
                    "CREEPER-EXPLOSION-DELAY",
                    "%creeperExplosionDelay%",
                    ((Creeper) ladder)::getCreeperExplosionDelay,
                    ((Creeper) ladder)::setCreeperExplosionDelay,
                    0.5,
                    10.0,
                    0.5));

        if (settingTypes.contains(SettingType.HEALTH_BELOW_NAME))
            settingItems.add(toggle(
                            SettingType.HEALTH_BELOW_NAME,
                            "HEALTH-BELOW-NAME",
                            ladder::isHealthBelowName,
                            ladder::setHealthBelowName)
                    .onChange(() -> LadderSetupManager.update(ladder, GUIType.Ladder_Inventory)));

        if (settingTypes.contains(SettingType.RESET_BUILD_AFTER_ROUND))
            settingItems.add(toggle(
                            SettingType.RESET_BUILD_AFTER_ROUND,
                            "RESET-BUILD-AFTER-ROUND",
                            ladder::isResetBuildAfterRound,
                            ladder::setResetBuildAfterRound)
                    .glowing());

        if (settingTypes.contains(SettingType.BREAK_ALL_BLOCKS))
            settingItems.add(toggle(
                            SettingType.BREAK_ALL_BLOCKS,
                            "BREAK-ALL-BLOCKS",
                            ladder::isBreakAllBlocks,
                            ladder::setBreakAllBlocks)
                    .glowing());

        if (settingTypes.contains(SettingType.SPLEEF_SNOWBALL_MODE))
            settingItems.add(toggle(
                            SettingType.SPLEEF_SNOWBALL_MODE,
                            "SPLEEF-SNOWBALL-MODE",
                            ((Spleef) ladder)::isSnowballMode,
                            ((Spleef) ladder)::setSnowballMode)
                    .glowing());

        if (settingTypes.contains(SettingType.BATTLE_RUSH_RESET_ON_VOID_DEATH))
            settingItems.add(toggle(
                            SettingType.BATTLE_RUSH_RESET_ON_VOID_DEATH,
                            "BATTLE-RUSH-RESET-ON-VOID-DEATH",
                            ((BattleRush) ladder)::isResetPlayersOnVoidDeath,
                            ((BattleRush) ladder)::setResetPlayersOnVoidDeath)
                    .glowing());

        if (settingTypes.contains(SettingType.BLOCK_RETURN_DELAY))
            settingItems.add(new BlockReturnDelayItem(this, ladder));

        if (settingTypes.contains(SettingType.TEMP_BUILD_RETURN_DELAY))
            settingItems.add(intSetting(
                            SettingType.TEMP_BUILD_RETURN_DELAY,
                            "TEMP-BUILD-RETURN-DELAY",
                            "%tempBuildReturnDelay%",
                            ((TempBuildReturnDelay) ladder)::getTempBuildReturnDelaySeconds,
                            ((TempBuildReturnDelay) ladder)::setTempBuildReturnDelaySeconds,
                            -1,
                            30,
                            1)
                    .withFormatter(value -> value < 0 ? "Disabled" : String.valueOf((int) Math.round(value))));

        if (settingTypes.contains(SettingType.ROUND_END_DELAY))
            settingItems.add(intSetting(
                    SettingType.ROUND_END_DELAY,
                    "ROUND-END-DELAY",
                    "%roundEndDelay%",
                    ladder::getRoundEndDelay,
                    ladder::setRoundEndDelay,
                    0,
                    30,
                    1));

        if (settingTypes.contains(SettingType.ROUND_STATUS_TITLES))
            settingItems.add(toggle(
                    SettingType.ROUND_STATUS_TITLES,
                    "ROUND-STATUS-TITLES",
                    ladder::isRoundStatusTitles,
                    ladder::setRoundStatusTitles));

        if (settingTypes.contains(SettingType.COUNTDOWN_TITLES))
            settingItems.add(toggle(
                    SettingType.COUNTDOWN_TITLES,
                    "COUNTDOWN-TITLES",
                    ladder::isCountdownTitles,
                    ladder::setCountdownTitles));

        if (settingTypes.contains(SettingType.WIND_CHARGE_COOLDOWN))
            settingItems.add(doubleSetting(
                    SettingType.WIND_CHARGE_COOLDOWN,
                    "WIND-CHARGE-COOLDOWN",
                    "%windChargeCooldown%",
                    ladder::getWindChargeCooldown,
                    ladder::setWindChargeCooldown,
                    0,
                    30,
                    0.5));

        if (settingTypes.contains(SettingType.SHRINKING_BORDER))
            settingItems.add(new ShrinkingBorderItem(this, ladder));

        if (settingTypes.contains(SettingType.FIREWORK_ROCKET_COOLDOWN))
            settingItems.add(doubleSetting(
                    SettingType.FIREWORK_ROCKET_COOLDOWN,
                    "FIREWORK-ROCKET-COOLDOWN",
                    "%fireworkCooldown%",
                    ladder::getFireworkRocketCooldown,
                    ladder::setFireworkRocketCooldown,
                    0,
                    30,
                    0.5));
    }
}

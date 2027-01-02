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

    /** Rows that hold settings, seven each; the frame adds a row above and below. */
    private final int settingRows;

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
        settingRows = Math.clamp((entries + 6) / 7, 1, 4);

        String title = category == null
                ? GUIFile.getString("GUIS.SETUP.LADDER.SETTINGS.TITLE")
                : GUIFile.getString("GUIS.SETUP.LADDER.SETTINGS.CATEGORY-TITLES." + category.getConfigKey());
        gui.put(1, InventoryUtil.createInventory(title.replace("%ladder%", ladder.getName()), settingRows + 2));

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
                getBackSlot(),
                GUIFile.getGuiItem("GUIS.SETUP.LADDER.SETTINGS.ICONS." + backKey)
                        .get());

        for (SettingType settingType : SettingType.values()) {
            if (!visibleSettings.contains(settingType)) continue;
            if (settingType == SettingType.WEIGHT_CLASS
                    && (!QueueModes.rankedEnabled() || !QueueModes.unrankedEnabled())) continue;

            SettingItem settingItem = createItem(settingType);
            if (settingItem != null) settingItems.add(settingItem);
        }

        int currentItemSlot = 0;
        for (SettingCategory settingCategory : visibleCategories) {
            if (currentItemSlot >= settingRows * 7) break;
            int slot = getSlot(currentItemSlot);
            currentItemSlot++;
            categorySlots.put(slot, settingCategory);
            inventory.setItem(slot, getCategoryIcon(settingCategory).get());
        }

        // Set the setting items
        for (SettingItem settingItem : settingItems) {
            if (currentItemSlot >= settingRows * 7) {
                Common.sendConsoleMMMessage(
                        "<red>[Ladder Settings GUI] Too many settings for layout: " + ladder.getName());
                break;
            }
            int slot = getSlot(currentItemSlot);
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

        if (slot == getBackSlot()) {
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

    private int getBackSlot() {
        return (settingRows + 1) * 9;
    }

    /** Inventory slot of the nth setting, leaving the border columns free. */
    private static int getSlot(int index) {
        return 10 + index / 7 * 9 + index % 7;
    }

    /** Toggle whose icon key is the setting name. */
    private ToggleSettingItem toggle(SettingType type, BooleanSupplier getter, Consumer<Boolean> setter) {
        return toggle(type, type.name().replace('_', '-'), getter, setter);
    }

    private ToggleSettingItem toggle(
            SettingType type, String iconKey, BooleanSupplier getter, Consumer<Boolean> setter) {
        return new ToggleSettingItem(this, ladder, type, iconKey, getter, setter);
    }

    private NumericSettingItem intSetting(
            SettingType type, String iconKey, String placeholder, IntSupplier getter, IntConsumer setter) {
        return NumericSettingItem.ofInt(this, ladder, type, iconKey, placeholder, getter, setter);
    }

    private NumericSettingItem doubleSetting(
            SettingType type, String iconKey, String placeholder, DoubleSupplier getter, DoubleConsumer setter) {
        return NumericSettingItem.ofDouble(this, ladder, type, iconKey, placeholder, getter, setter);
    }

    private @Nullable SettingItem createItem(SettingType type) {
        return switch (type) {
            case REGENERATION -> toggle(type, ladder::isRegen, ladder::setRegen).glowing();
            case HUNGER -> toggle(type, ladder::isHunger, ladder::setHunger).glowing();
            case EDITABLE ->
                toggle(type, ladder::isEditable, ladder::setEditable)
                        .glowing()
                        .onChange(() -> LadderSetupManager.update(ladder, GUIType.Ladder_Inventory));
            case DUEL_SETTINGS ->
                toggle(type, ladder::isDuelSettings, ladder::setDuelSettings).glowing();
            case ENDER_PEARL_COOLDOWN ->
                doubleSetting(
                                type,
                                "ENDERPEARL-COOLDOWN",
                                "%epCooldown%",
                                ladder::getEnderPearlCooldown,
                                ladder::setEnderPearlCooldown)
                        .range(0, 60, 0.5);
            case GOLDEN_APPLE_COOLDOWN ->
                doubleSetting(
                                type,
                                "GOLDENAPPLE-COOLDOWN",
                                "%golden_apple_cooldown%",
                                ladder::getGoldenAppleCooldown,
                                ladder::setGoldenAppleCooldown)
                        .range(0, 30, 0.5);
            case HIT_DELAY ->
                doubleSetting(
                                type,
                                "ATTACKCOOLDOWN",
                                "%attackcooldown%",
                                ladder::getAttackCooldownModifier,
                                ladder::setAttackCooldownModifier)
                        .range(0, 3.0, 0.1)
                        .withFormatter(value -> String.format("%.1f", value));
            case KNOCKBACK -> new KnockbackItem(this, ladder);
            case START_COUNTDOWN ->
                intSetting(
                                type,
                                "START-COUNTDOWN",
                                "%startCountdown%",
                                ladder::getStartCountdown,
                                ladder::setStartCountdown)
                        .range(2, 5, 1);
            case START_MOVING ->
                toggle(type, ladder::isStartMove, ladder::setStartMove).glowing();
            case MULTI_ROUND_START_COUNTDOWN ->
                toggle(type, ladder::isMultiRoundStartCountdown, ladder::setMultiRoundStartCountdown);
            case DROP_INVENTORY ->
                toggle(type, "DROP-INVENTORY-PARTY-GAMES", ladder::isDropInventory, ladder::setDropInventory)
                        .glowing();
            case WEIGHT_CLASS -> new RankedItem(this, ladder);
            case ROUNDS ->
                intSetting(type, "ROUNDS", "%rounds%", ladder::getRounds, ladder::setRounds)
                        .range(1, 10, 1)
                        .rebuildingMenu();
            case HEARTS ->
                intSetting(type, "HEARTS", "%hearts%", ladder::getHearts, ladder::setHearts)
                        .range(1, 20, 1)
                        .rebuildingMenu();
            case RESPAWN_TIME ->
                intSetting(
                                type,
                                "RESPAWN",
                                "%respawnTime%",
                                ((RespawnableLadder) ladder)::getRespawnTime,
                                ((RespawnableLadder) ladder)::setRespawnTime)
                        .range(0, 10, 1);
            case BOXING_HITS ->
                intSetting(
                                type,
                                "BOXING",
                                "%boxingWinHits%",
                                ((Boxing) ladder)::getBoxingWinHit,
                                ((Boxing) ladder)::setBoxingWinHit)
                        .range(40, 600, 20);
            case FIREBALL_COOLDOWN ->
                doubleSetting(
                                type,
                                "FIREBALL-COOLDOWN",
                                "%cooldown%",
                                ((FireballFight) ladder)::getFireballCooldown,
                                ((FireballFight) ladder)::setFireballCooldown)
                        .range(0.5, 15, 0.5);
            case FIREBALL_BLOCK_DESTROY ->
                toggle(
                                type,
                                ((FireballFight) ladder)::isFireballBlockDestroy,
                                ((FireballFight) ladder)::setFireballBlockDestroy)
                        .glowing();
            case SKYWARS_LOOT -> new LinkSettingItem(this, ladder, type, "SKYWARS", GUIType.Ladder_SkyWarsLoot);
            case SKYWARS_FILL_CHESTS ->
                toggle(type, ((SkyWars) ladder)::isFillChests, ((SkyWars) ladder)::setFillChests);
            case PILLARS_ITEM_INTERVAL ->
                intSetting(
                                type,
                                "PILLARS-ITEM-INTERVAL",
                                "%pillarsItemInterval%",
                                ((Pillars) ladder)::getItemInterval,
                                ((Pillars) ladder)::setItemInterval)
                        .range(1, 60, 1);
            case PILLARS_ITEMS_PER_DROP ->
                intSetting(
                                type,
                                "PILLARS-ITEMS-PER-DROP",
                                "%pillarsItemsPerDrop%",
                                ((Pillars) ladder)::getItemsPerDrop,
                                ((Pillars) ladder)::setItemsPerDrop)
                        .range(1, 10, 1);
            case PILLARS_EVERYTHING_MODE ->
                toggle(type, ((Pillars) ladder)::isEverythingMode, ((Pillars) ladder)::setEverythingMode)
                        .glowing();
            case PILLARS_ITEMS -> new LinkSettingItem(this, ladder, type, "PILLARS-ITEMS", GUIType.Ladder_PillarsItems);
            case RANDOMIZER_SHARED_KIT ->
                toggle(type, ((Randomizer) ladder)::isSharedKit, ((Randomizer) ladder)::setSharedKit)
                        .glowing();
            case RANDOMIZER_POOL ->
                new LinkSettingItem(this, ladder, type, "RANDOMIZER-POOL", GUIType.Ladder_RandomizerPool) {
                    @Override
                    public void clickEvent(InventoryClickEvent e) {
                        LadderSetupManager.update(ladder, GUIType.Ladder_RandomizerPool);
                        super.clickEvent(e);
                    }
                };
            case PILLARS_FALL_DAMAGE ->
                toggle(type, ((Pillars) ladder)::isFallDamage, ((Pillars) ladder)::setFallDamage)
                        .glowing();
            case CRAFTING ->
                toggle(type, ladder::isCrafting, ladder::setCrafting).glowing();
            case MAX_DURATION ->
                intSetting(
                                type,
                                "MATCH-DURATION",
                                "%maxDuration%",
                                ladder::getMaxDuration,
                                value -> ladder.setMaxDuration(
                                        value > 0 && value < 60 ? (ladder.getMaxDuration() == 0 ? 60 : 0) : value))
                        .range(0, 6000, 30)
                        .withFormatter(value -> value <= 0 ? "Unlimited" : (int) Math.round(value) + " sec")
                        .rebuildingMenu();
            case TNT_FUSE_TIME ->
                intSetting(type, "TNT-FUSE-TIME", "%tntFuseTime%", ladder::getTntFuseTime, ladder::setTntFuseTime)
                        .range(1, 10, 1);
            case TNT_AUTO_IGNITE ->
                toggle(type, ladder::isTntAutoIgnite, ladder::setTntAutoIgnite).glowing();
            case PULL_PLAYERS_WITH_ROD ->
                toggle(type, ladder::isPullPlayersWithRod, ladder::setPullPlayersWithRod)
                        .glowing();
            case LEGACY_PEARL_VELOCITY ->
                toggle(type, ladder::isLegacyPearlVelocity, ladder::setLegacyPearlVelocity)
                        .glowing();
            case LEGACY_BLAST_PROTECTION ->
                toggle(type, ladder::isLegacyBlastProtection, ladder::setLegacyBlastProtection)
                        .glowing();
            case BED_EXPLODE ->
                toggle(type, ladder::isBedExplode, ladder::setBedExplode).glowing();
            case WIND_CHARGE_RESET ->
                toggle(type, ladder::isWindChargeReset, ladder::setWindChargeReset)
                        .glowing();
            case ITEM_PICKUP -> new ItemPickupModeItem(this, ladder);
            case CREEPER_EXPLOSION_DELAY ->
                doubleSetting(
                                type,
                                "CREEPER-EXPLOSION-DELAY",
                                "%creeperExplosionDelay%",
                                ((Creeper) ladder)::getCreeperExplosionDelay,
                                ((Creeper) ladder)::setCreeperExplosionDelay)
                        .range(0.5, 10.0, 0.5);
            case HEALTH_BELOW_NAME ->
                toggle(type, ladder::isHealthBelowName, ladder::setHealthBelowName)
                        .onChange(() -> LadderSetupManager.update(ladder, GUIType.Ladder_Inventory));
            case RESET_BUILD_AFTER_ROUND ->
                toggle(type, ladder::isResetBuildAfterRound, ladder::setResetBuildAfterRound)
                        .glowing();
            case BREAK_ALL_BLOCKS ->
                toggle(type, ladder::isBreakAllBlocks, ladder::setBreakAllBlocks)
                        .glowing();
            case SPLEEF_SNOWBALL_MODE ->
                toggle(type, ((Spleef) ladder)::isSnowballMode, ((Spleef) ladder)::setSnowballMode)
                        .glowing();
            case BATTLE_RUSH_RESET_ON_VOID_DEATH ->
                toggle(
                                type,
                                ((BattleRush) ladder)::isResetPlayersOnVoidDeath,
                                ((BattleRush) ladder)::setResetPlayersOnVoidDeath)
                        .glowing();
            case BLOCK_RETURN_DELAY -> new BlockReturnDelayItem(this, ladder);
            case TEMP_BUILD_RETURN_DELAY ->
                intSetting(
                                type,
                                "TEMP-BUILD-RETURN-DELAY",
                                "%tempBuildReturnDelay%",
                                ((TempBuildReturnDelay) ladder)::getTempBuildReturnDelaySeconds,
                                ((TempBuildReturnDelay) ladder)::setTempBuildReturnDelaySeconds)
                        .range(-1, 30, 1)
                        .withFormatter(value -> value < 0 ? "Disabled" : String.valueOf((int) Math.round(value)));
            case ROUND_END_DELAY ->
                intSetting(
                                type,
                                "ROUND-END-DELAY",
                                "%roundEndDelay%",
                                ladder::getRoundEndDelay,
                                ladder::setRoundEndDelay)
                        .range(0, 30, 1);
            case ROUND_STATUS_TITLES -> toggle(type, ladder::isRoundStatusTitles, ladder::setRoundStatusTitles);
            case COUNTDOWN_TITLES -> toggle(type, ladder::isCountdownTitles, ladder::setCountdownTitles);
            case WIND_CHARGE_COOLDOWN ->
                doubleSetting(
                                type,
                                "WIND-CHARGE-COOLDOWN",
                                "%windChargeCooldown%",
                                ladder::getWindChargeCooldown,
                                ladder::setWindChargeCooldown)
                        .range(0, 30, 0.5);
            case SHRINKING_BORDER -> new ShrinkingBorderItem(this, ladder);
            case FIREWORK_ROCKET_COOLDOWN ->
                doubleSetting(
                                type,
                                "FIREWORK-ROCKET-COOLDOWN",
                                "%fireworkCooldown%",
                                ladder::getFireworkRocketCooldown,
                                ladder::setFireworkRocketCooldown)
                        .range(0, 30, 0.5);
            case BUILD -> null;
        };
    }
}

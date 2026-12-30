package dev.nandi0813.practice.manager.gui.guis.selectors;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.environment.ArenaTime;
import dev.nandi0813.practice.manager.arena.environment.ArenaWeather;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.duel.DuelSettingType;
import dev.nandi0813.practice.manager.duel.DuelSettings;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.playercustom.CustomLadder;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public class DuelSettingsGui extends GUI {

    private static final int ROWS = 6;
    private static final int SIZE = ROWS * 9;
    private static final int BACK_SLOT = 45;
    private static final int RESET_SLOT = 49;

    private static final int[] CONTENT_SLOTS = {
        10, 11, 12, 13, 14, 15, 16,
        19, 20, 21, 22, 23, 24, 25,
        28, 29, 30, 31, 32, 33, 34,
        37, 38, 39, 40, 41, 42, 43
    };

    private static final int[] DAMAGE_INCREASE_STEPS = {0, 5, 10, 15, 20, 25, 30, 33};

    private record CustomItem(
            ItemStack item, String permission, boolean console, String command, boolean closeOnClick) {}

    private final MatchType matchType;
    private final Ladder ladder;

    @Nullable
    private final Arena arena;

    private final DuelSettings duelSettings;
    private final GUI backTo;

    private final Map<Integer, DuelSettingType> settingSlots = new HashMap<>();
    private final Map<Integer, CustomItem> customItems = new HashMap<>();

    public DuelSettingsGui(
            MatchType matchType, Ladder ladder, @Nullable Arena arena, DuelSettings duelSettings, GUI backTo) {
        super(GUIType.Duel_Settings);
        this.matchType = matchType;
        this.ladder = ladder;
        this.arena = arena;
        this.duelSettings = duelSettings;
        this.backTo = backTo;

        this.gui.put(1, InventoryUtil.createInventory(GUIFile.getString("GUIS.DUEL-SETTINGS.TITLE"), ROWS));
        loadCustomItems();
        build();
    }

    public static boolean isEnabledFor(@Nullable MatchType matchType) {
        return isEnabledFor(matchType, null);
    }

    public static boolean isEnabledFor(@Nullable MatchType matchType, @Nullable Ladder ladder) {
        if (matchType == null || matchType == MatchType.BOT) return false;
        if (ladder != null && !ladder.isDuelSettings()) return false;
        if (!ConfigManager.getBoolean("MATCH-SETTINGS.DUEL.SETTINGS.ENABLED", true)) return false;
        if (ladder instanceof CustomLadder
                && !ConfigManager.getBoolean("MATCH-SETTINGS.DUEL.SETTINGS.CUSTOM-KIT-ENABLED", true)) {
            return false;
        }
        if (matchType != MatchType.DUEL) {
            return ConfigManager.getBoolean("MATCH-SETTINGS.DUEL.SETTINGS.PARTY-ENABLED", true);
        }
        return true;
    }

    public static boolean canOpen(@Nullable Player player, @Nullable MatchType matchType) {
        return canOpen(player, matchType, null);
    }

    public static boolean canOpen(@Nullable Player player, @Nullable MatchType matchType, @Nullable Ladder ladder) {
        if (player == null || !isEnabledFor(matchType, ladder)) return false;
        return matchType == MatchType.DUEL
                ? player.hasPermission("zpp.duel.settings")
                : player.hasPermission("zpp.party.settings");
    }

    private void loadCustomItems() {
        customItems.clear();
        ConfigurationSection section = GUIFile.getConfig().getConfigurationSection("GUIS.DUEL-SETTINGS.CUSTOM-ITEMS");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            if (!section.getBoolean(key + ".ENABLED", true)) continue;

            int slot = section.getInt(key + ".SLOT", -1);
            String command = section.getString(key + ".COMMAND", "");
            if (slot < 0 || slot >= SIZE || command.isBlank()) {
                Common.sendConsoleMMMessage("<red>Invalid duel settings custom item: " + key);
                continue;
            }

            ItemStack item;
            try {
                item = GUIFile.getGuiItem("GUIS.DUEL-SETTINGS.CUSTOM-ITEMS." + key)
                        .get();
            } catch (IllegalArgumentException e) {
                Common.sendConsoleMMMessage("<red>Invalid material in duel settings custom item: " + key);
                continue;
            }

            customItems.put(
                    slot,
                    new CustomItem(
                            item,
                            section.getString(key + ".PERMISSION", ""),
                            "CONSOLE".equalsIgnoreCase(section.getString(key + ".EXECUTOR", "PLAYER")),
                            command.startsWith("/") ? command.substring(1) : command,
                            section.getBoolean(key + ".CLOSE-ON-CLICK", true)));
        }
    }

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        Inventory inventory = gui.get(1);
        ItemStack filler =
                GUIFile.getGuiItem("GUIS.DUEL-SETTINGS.ICONS.FILLER-ITEM").get();
        if (filler == null) filler = GUIManager.getFILLER_ITEM();

        for (int i = 0; i < SIZE; i++) {
            inventory.setItem(i, filler);
        }

        inventory.setItem(
                BACK_SLOT,
                GUIFile.getGuiItem("GUIS.DUEL-SETTINGS.ICONS.BACK-TO").get());

        int modifiedCount =
                duelSettings.getModifiedSettings(ladder, arena, matchType).size();
        inventory.setItem(
                RESET_SLOT,
                GUIFile.getGuiItem("GUIS.DUEL-SETTINGS.ICONS.RESET-DEFAULTS")
                        .replace("%modified%", String.valueOf(modifiedCount))
                        .get());

        settingSlots.clear();
        List<DuelSettingType> applicable = DuelSettingType.applicableSettings(ladder, matchType).stream()
                .filter(setting ->
                        setting != DuelSettingType.FINAL_BORDER_SIZE || duelSettings.resolveWorldBorderTime(ladder) > 0)
                .toList();
        int idx = 0;
        for (int slot : CONTENT_SLOTS) {
            if (idx >= applicable.size()) break;
            if (customItems.containsKey(slot)) continue;

            DuelSettingType setting = applicable.get(idx++);
            settingSlots.put(slot, setting);
            inventory.setItem(slot, buildSettingItem(setting));
        }

        customItems.forEach((slot, customItem) -> inventory.setItem(slot, customItem.item()));

        updatePlayers();
    }

    private ItemStack buildSettingItem(DuelSettingType type) {
        String path = "GUIS.DUEL-SETTINGS.ICONS.SETTINGS." + type.getConfigKey();
        GUIItem guiItem = GUIFile.getGuiItem(path);
        boolean modified = duelSettings.isModified(type, ladder, arena, matchType);
        String status = GUIFile.getString(
                modified ? "GUIS.DUEL-SETTINGS.STATUS.MODIFIED" : "GUIS.DUEL-SETTINGS.STATUS.DEFAULT");
        String value = duelSettings.formatValue(type, ladder, arena, matchType);

        guiItem.replace("%value%", value).replace("%status%", status);
        if (modified) guiItem.setGlowing(true);
        return guiItem.get();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);

        Player player = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();
        if (slot < 0 || slot >= SIZE) return;

        CustomItem customItem = customItems.get(slot);
        if (customItem != null) {
            runCustomItem(player, customItem);
            return;
        }

        if (slot == BACK_SLOT) {
            backTo.update();
            backTo.open(player);
            return;
        }

        if (slot == RESET_SLOT) {
            duelSettings.reset();
            update();
            return;
        }

        DuelSettingType setting = settingSlots.get(slot);
        if (setting == null) return;

        if (e.isShiftClick()) {
            duelSettings.reset(setting);
            update();
            return;
        }

        adjustSetting(setting, e.isRightClick());
        update();
    }

    private void adjustSetting(DuelSettingType type, boolean rightClick) {
        switch (type) {
            case MATCH_TIME -> {
                ArenaTime current = duelSettings.resolveMatchTime(arena);
                ArenaTime next = rightClick ? current.next() : current.previous();
                ArenaTime defaultTime = arena != null ? arena.getArenaTime() : ArenaTime.DEFAULT;
                duelSettings.setMatchTime(next == defaultTime ? null : next);
            }
            case WEATHER -> {
                ArenaWeather current = duelSettings.resolveWeather(arena);
                ArenaWeather next = rightClick ? current.next() : current.previous();
                ArenaWeather defaultWeather = arena != null ? arena.getArenaWeather() : ArenaWeather.DEFAULT;
                duelSettings.setWeather(next == defaultWeather ? null : next);
            }
            case LOCATOR_BAR -> duelSettings.setLocatorBar(!duelSettings.resolveLocatorBar(arena));
            case HEALTH_INDICATOR -> duelSettings.setHealthIndicator(!duelSettings.resolveHealthIndicator(ladder));
            case NATURAL_REGEN -> duelSettings.setNaturalRegen(!duelSettings.resolveNaturalRegen(ladder));
            case HUNGER_LOSS -> duelSettings.setHungerLoss(!duelSettings.resolveHungerLoss(ladder));
            case STARTING_SATURATION -> {
                int current = (int) duelSettings.resolveStartingSaturation();
                duelSettings.setStartingSaturation(current + (rightClick ? 2 : -2));
            }
            case HEARTS -> {
                int current = duelSettings.resolveHearts(ladder);
                duelSettings.setHearts(current + (rightClick ? 1 : -1));
            }
            case FALL_DAMAGE -> duelSettings.setFallDamage(!duelSettings.resolveFallDamage(ladder));
            case DAMAGE_INCREASE -> {
                int current = duelSettings.resolveDamageIncrease();
                duelSettings.setDamageIncrease(stepDamageIncrease(current, rightClick));
            }
            case HIT_DELAY -> {
                double current = duelSettings.resolveHitDelay(ladder);
                duelSettings.setHitDelay(current + (rightClick ? 0.1 : -0.1));
            }
            case DAMAGE_TICKS -> {
                int current = duelSettings.resolveDamageTicks();
                duelSettings.setDamageTicks(current + (rightClick ? 1 : -1));
            }
            case WIND_CHARGE_RESET -> duelSettings.setWindChargeReset(!duelSettings.resolveWindChargeReset(ladder));
            case REMOVE_EMPTY_BOTTLES -> duelSettings.setRemoveEmptyBottles(!duelSettings.resolveRemoveEmptyBottles());
            case SIPHON -> duelSettings.setSiphon(!duelSettings.resolveSiphon(ladder, matchType));
            case GAMEMODE -> {
                GameMode current = duelSettings.resolveGameMode(ladder);
                duelSettings.setGameMode(current == GameMode.SURVIVAL ? GameMode.ADVENTURE : GameMode.SURVIVAL);
            }
            case CRAFTING -> duelSettings.setCrafting(!duelSettings.resolveCrafting(ladder));
            case ITEM_DROPS -> duelSettings.setItemDrops(!duelSettings.resolveItemDrops());
            case DEATH_DROPS -> duelSettings.setDeathDrops(!duelSettings.resolveDeathDrops(ladder));
            case EXPLOSIVE_BEDS -> duelSettings.setExplosiveBeds(!duelSettings.resolveExplosiveBeds(ladder));
            case TNT_AUTO_IGNITE -> duelSettings.setTntAutoIgnite(!duelSettings.resolveTntAutoIgnite(ladder));
            case RESET_BUILD_AFTER_ROUND ->
                duelSettings.setResetBuildAfterRound(!duelSettings.resolveResetBuildAfterRound(ladder));
            case PROTECT_ARENA_BLOCKS ->
                duelSettings.setProtectArenaBlocks(!duelSettings.resolveProtectArenaBlocks(ladder));
            case EXPLOSION_BREAK_BLOCKS ->
                duelSettings.setExplosionBreakBlocks(!duelSettings.resolveExplosionBreakBlocks(ladder));
            case BLOCK_DROP_ITEMS -> duelSettings.setBlockDropItems(!duelSettings.resolveBlockDropItems(ladder));
            case START_COUNTDOWN -> {
                int current = duelSettings.resolveStartCountdown(ladder);
                duelSettings.setStartCountdown(current + (rightClick ? 1 : -1));
            }
            case GLOW_TIME -> {
                int current = duelSettings.resolveGlowTime();
                duelSettings.setGlowTime(current + (rightClick ? 15 : -15));
            }
            case WORLD_BORDER_TIME -> {
                int current = duelSettings.getWorldBorderTime() != null
                        ? duelSettings.getWorldBorderTime()
                        : DuelSettings.defaultWorldBorderTime(ladder);
                duelSettings.setWorldBorderTime(current + (rightClick ? 15 : -15));
            }
            case FINAL_BORDER_SIZE -> {
                int current = duelSettings.getFinalBorderSize() != null
                        ? duelSettings.getFinalBorderSize()
                        : DuelSettings.defaultFinalBorderSize(ladder);
                duelSettings.setFinalBorderSize(current + (rightClick ? 5 : -5));
            }
        }
    }

    private static int stepDamageIncrease(int current, boolean up) {
        if (up) {
            for (int step : DAMAGE_INCREASE_STEPS) {
                if (step > current) return step;
            }
            return DAMAGE_INCREASE_STEPS[DAMAGE_INCREASE_STEPS.length - 1];
        } else {
            for (int i = DAMAGE_INCREASE_STEPS.length - 1; i >= 0; i--) {
                if (DAMAGE_INCREASE_STEPS[i] < current) return DAMAGE_INCREASE_STEPS[i];
            }
            return DAMAGE_INCREASE_STEPS[0];
        }
    }

    private void runCustomItem(Player player, CustomItem customItem) {
        if (!customItem.permission().isEmpty() && !player.hasPermission(customItem.permission())) {
            Common.sendLang(player, matchType == MatchType.DUEL ? "COMMAND.DUEL.NO-PERMISSION" : "PARTY.NO-PERMISSION");
            return;
        }

        if (customItem.closeOnClick()) player.closeInventory();

        String cmd = customItem.command().replace("%player%", player.getName());
        if (customItem.console()) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        else player.performCommand(cmd);
    }

    public static String getSettingDisplayName(DuelSettingType type) {
        String raw = GUIFile.getString("GUIS.DUEL-SETTINGS.ICONS.SETTINGS." + type.getConfigKey() + ".NAME");
        if (raw == null || raw.isBlank()) {
            return type.getConfigKey();
        }
        return Common.stripLegacyColor(Common.mmToNormal(raw)).trim();
    }

    public Map<Integer, DuelSettingType> getSettingSlots() {
        return Map.copyOf(settingSlots);
    }
}

package dev.nandi0813.practice.manager.gui.guis.queue;

import dev.nandi0813.api.Interface.QueueMenuButton;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.api.QueueMenuRegistryImpl;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.bot.BotManager;
import dev.nandi0813.practice.manager.fight.match.enums.WeightClass;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.guis.queue.CustomKit.ChooseQueueTypeGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.leaderboard.LeaderboardManager;
import dev.nandi0813.practice.manager.queue.CustomKitQueueManager;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.manager.queue.QueueModes;
import dev.nandi0813.practice.util.ItemCreateUtil;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

public class WeightClassQueueGui extends QueueSelectorGui {

    private static final int DEFAULT_SWITCH_SLOT = 49;
    private static final int DEFAULT_BOT_PRACTICE_SLOT = 47;

    // Set in decoratePage, which runs from the QueueSelectorGui constructor: no initializers here.
    private boolean builtWithBotPractice;
    private int builtLeaderboardCount;
    private int builtAddonVersion;
    private Map<Integer, Map<Integer, QueueMenuButton>> addonButtons; // page -> slot -> button

    public WeightClassQueueGui(boolean ranked) {
        super(ranked ? GUIType.Queue_Ranked : GUIType.Queue_Unranked);
    }

    // Read from the GUI type: QueueSelectorGui calls the hooks below from its constructor,
    // before any field of this class is assigned.
    private boolean isRankedMode() {
        return type == GUIType.Queue_Ranked;
    }

    private String mode() {
        return isRankedMode() ? "RANKED" : "UNRANKED";
    }

    @Override
    protected long getUpdateCooldownMinutes() {
        return ConfigManager.getInt("QUEUE." + mode() + ".GUI-UPDATE-MINUTE");
    }

    @Override
    protected String getQueueConfigPath() {
        return "QUEUE." + mode();
    }

    @Override
    protected String getGuiConfigPath() {
        return "GUIS." + mode() + "-GUI";
    }

    @Override
    protected WeightClass getWeightClass() {
        return isRankedMode() ? WeightClass.RANKED : WeightClass.UNRANKED;
    }

    @Override
    protected boolean isRanked() {
        return isRankedMode();
    }

    @Override
    protected boolean isValidLadder(NormalLadder ladder) {
        return isRankedMode() ? QueueModes.canRanked(ladder) : QueueModes.canUnranked(ladder);
    }

    @Override
    protected void onLadderClick(Player player, NormalLadder ladder) {
        boolean keepOpen = QueueManager.getInstance().isMultiQueueAllowed(player);
        if (isRankedMode()) {
            QueueManager.getInstance().createRankedQueue(player, ladder, keepOpen);
        } else {
            QueueManager.getInstance().createUnrankedQueue(player, ladder, keepOpen);
        }
    }

    @Override
    protected boolean isReservedSlot(int slot, int inventorySize) {
        return isBuiltInSlot(slot, inventorySize) || isAddonSlot(slot);
    }

    private boolean isBuiltInSlot(int slot, int inventorySize) {
        return super.isReservedSlot(slot, inventorySize)
                || slot == inventorySize - 1
                || (isQueueGuiSwitchEnabled() && slot == getSwitchModeSlot())
                || (isBotPracticeConfigEnabled() && slot == getBotPracticeSlot());
    }

    @Override
    public void open(Player player, int page) {
        // Built at startup before leaderboards, the bot provider and addons were ready; rebuild once they change.
        if (isBotPracticeAvailable() != builtWithBotPractice
                || LeaderboardManager.getInstance().getLeaderboards().size() != builtLeaderboardCount
                || QueueMenuRegistryImpl.getInstance().getVersion() != builtAddonVersion) update(true);
        super.open(player, page);
    }

    @Override
    protected void decoratePage(int pageId, Inventory inventory) {
        builtWithBotPractice = isBotPracticeAvailable();
        builtLeaderboardCount =
                LeaderboardManager.getInstance().getLeaderboards().size();
        int slot = inventory.getSize() - 1;
        placeSwitchItem(inventory);
        placeBotPracticeItem(inventory);
        placeAddonButtons(pageId, inventory);

        if (!isCustomKitEntryEnabled()) {
            ItemStack filler = GUIFile.getGuiItem("GUIS." + mode() + "-GUI.ICONS.FILLER-ITEM")
                    .get();
            if (filler != null) {
                inventory.setItem(slot, filler);
            }
            return;
        }

        ItemStack customQueueItem = GUIFile.getGuiItem("GUIS." + mode() + "-GUI.ICONS.CUSTOM-KIT-QUEUE")
                .get();
        if (customQueueItem == null) {
            customQueueItem = ItemCreateUtil.createItem("<gold>Custom Kit Queue", Material.BOOK);
        }

        inventory.setItem(slot, customQueueItem);
    }

    @Override
    protected boolean handleCustomTopInventoryClick(
            Player player, int rawSlot, InventoryView inventoryView, ItemStack item) {
        QueueMenuButton addonButton = addonButtons
                .getOrDefault(getInGuiPlayers().get(player), Map.of())
                .get(rawSlot);
        if (addonButton != null) {
            QueueMenuRegistryImpl.getInstance().click(addonButton, player, isRankedMode());
            return true;
        }

        int switchSlot = getSwitchModeSlot();
        if (isQueueGuiSwitchEnabled()
                && switchSlot >= 0
                && switchSlot < inventoryView.getTopInventory().getSize()
                && rawSlot == switchSlot) {
            GUIType switchType = isRankedMode() ? GUIType.Queue_Unranked : GUIType.Queue_Ranked;
            GUI switchGui = GUIManager.getInstance().searchGUI(switchType);
            if (switchGui != null) {
                int currentPage = this.getInGuiPlayers().getOrDefault(player, 1);
                switchGui.open(player, currentPage);
            }
            return true;
        }

        if (isBotPracticeConfigEnabled() && rawSlot == getBotPracticeSlot()) {
            String command = getBotPracticeCommand();
            if (isBotPracticeAvailable() && !command.isBlank()) {
                player.closeInventory();
                Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> player.performCommand(command));
            }
            return true;
        }

        int customQueueSlot = inventoryView.getTopInventory().getSize() - 1;
        if (rawSlot != customQueueSlot) {
            return false;
        }

        if (!isCustomKitEntryEnabled()) {
            return true;
        }

        GUIType queueType = isRankedMode() ? GUIType.Queue_Ranked : GUIType.Queue_Unranked;
        GUI gui = GUIManager.getInstance().searchGUI(GUIType.Queue_CustomKitChooseType);
        if (gui instanceof ChooseQueueTypeGui chooseQueueTypeGui) {
            chooseQueueTypeGui.openFor(player, queueType);
        } else if (gui != null) {
            gui.open(player);
        }
        return true;
    }

    private boolean isCustomKitEntryEnabled() {
        if (isRankedMode() && !ConfigManager.getBoolean("QUEUE.RANKED.CUSTOM-KIT.ENTRY-ENABLED")) {
            return false;
        }

        return CustomKitQueueManager.getInstance().isCustomKitQueueEnabled();
    }

    private void placeSwitchItem(Inventory inventory) {
        if (!isQueueGuiSwitchEnabled()) {
            return;
        }

        int switchSlot = getSwitchModeSlot();
        if (switchSlot < 0 || switchSlot >= inventory.getSize()) {
            return;
        }

        ItemStack switchItem = GUIFile.getGuiItem(
                        "GUIS." + mode() + "-GUI.ICONS.SWITCH-TO-" + (isRankedMode() ? "UNRANKED" : "RANKED"))
                .get();
        if (switchItem == null) {
            switchItem = isRankedMode()
                    ? ItemCreateUtil.createItem("<green>Switch to Unranked", Material.WOODEN_SWORD)
                    : ItemCreateUtil.createItem("<red>Switch to Ranked", Material.IRON_SWORD);
        }

        inventory.setItem(switchSlot, switchItem);
    }

    private int getSwitchModeSlot() {
        return ConfigManager.getInt("QUEUE." + mode() + ".SELECTOR-GUI.SWITCH-MODE-SLOT", DEFAULT_SWITCH_SLOT);
    }

    // Config-only check: the slot stays reserved while the flag is on, even when bots are unavailable.
    private boolean isBotPracticeConfigEnabled() {
        return ConfigManager.getBoolean("QUEUE." + mode() + ".SELECTOR-GUI.BOT-PRACTICE-ENABLED", true);
    }

    private boolean isBotPracticeAvailable() {
        BotManager manager = ZonePractice.getInstance().getBotManager();
        return manager != null && manager.isAvailable();
    }

    private int getBotPracticeSlot() {
        return ConfigManager.getInt("QUEUE." + mode() + ".SELECTOR-GUI.BOT-PRACTICE-SLOT", DEFAULT_BOT_PRACTICE_SLOT);
    }

    private String getBotPracticeCommand() {
        String command = ConfigManager.getConfig()
                .getString("QUEUE." + mode() + ".SELECTOR-GUI.BOT-PRACTICE-COMMAND", "botpractice");
        return command.startsWith("/") ? command.substring(1) : command;
    }

    private void placeBotPracticeItem(Inventory inventory) {
        int slot = getBotPracticeSlot();
        // Flag off: the slot is not reserved, so leave it to the ladders and the empty-slot filler.
        if (!isBotPracticeConfigEnabled() || slot < 0 || slot >= inventory.getSize()) {
            return;
        }

        if (!isBotPracticeAvailable()) {
            ItemStack filler = GUIFile.getGuiItem("GUIS." + mode() + "-GUI.ICONS.FILLER-ITEM")
                    .get();
            if (filler != null) {
                inventory.setItem(slot, filler);
            }
            return;
        }

        ItemStack botPracticeItem =
                GUIFile.getGuiItem("GUIS." + mode() + "-GUI.ICONS.BOT-PRACTICE").get();
        if (botPracticeItem == null) {
            botPracticeItem = ItemCreateUtil.createItem("<aqua>Bot Practice", Material.ZOMBIE_HEAD);
        }

        inventory.setItem(slot, botPracticeItem);
    }

    private boolean isAddonSlot(int slot) {
        QueueMenuRegistryImpl registry = QueueMenuRegistryImpl.getInstance();
        return registry.getButtons().stream()
                .anyMatch(button -> button.getSlot() == slot && registry.getIcon(button, isRankedMode()) != null);
    }

    private void placeAddonButtons(int pageId, Inventory inventory) {
        QueueMenuRegistryImpl registry = QueueMenuRegistryImpl.getInstance();
        builtAddonVersion = registry.getVersion();
        Map<Integer, QueueMenuButton> placed = new HashMap<>();
        for (QueueMenuButton button : registry.getButtons()) {
            ItemStack icon = registry.getIcon(button, isRankedMode());
            if (icon == null) continue;

            int slot = button.getSlot();
            if (slot >= inventory.getSize()
                    || isBuiltInSlot(slot, inventory.getSize())
                    || placed.putIfAbsent(slot, button) != null) {
                registry.warnSlotTaken(button);
                continue;
            }
            inventory.setItem(slot, icon);
        }

        if (addonButtons == null) addonButtons = new HashMap<>();
        addonButtons.put(pageId, placed);
    }

    private boolean isQueueGuiSwitchEnabled() {
        if (!QueueModes.isEnabled(!isRankedMode())) {
            return false;
        }

        String path = "QUEUE.COMBINED.SWITCH-ENABLED";
        if (!ConfigManager.getConfig().isBoolean(path)) {
            return true;
        }

        return ConfigManager.getBoolean(path);
    }
}

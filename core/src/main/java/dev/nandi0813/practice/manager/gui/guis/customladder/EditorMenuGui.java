package dev.nandi0813.practice.manager.gui.guis.customladder;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class EditorMenuGui extends GUI {

    private static final String BASE = "GUIS.KIT-EDITOR.EDITOR-MENU";
    private static final int DEFAULT_ROWS = 3;
    private static final int DEFAULT_PREMADE_SLOT = 11;
    private static final int DEFAULT_PLAYER_SLOT = 15;

    private int premadeSlot = DEFAULT_PREMADE_SLOT;
    private int playerSlot = DEFAULT_PLAYER_SLOT;
    private boolean playerLadderEnabled = true;

    public EditorMenuGui() {
        super(GUIType.CustomLadder_EditorMenu);

        this.gui.put(1, InventoryUtil.createInventory(GUIFile.getString(BASE + ".TITLE"), configuredRows()));
        this.build();
    }

    @Override
    public void build() {
        this.update();
    }

    @Override
    public void update() {
        int rows = configuredRows();
        Inventory inventory = this.gui.get(1);
        if (inventory == null || inventory.getSize() != rows * 9) {
            inventory = InventoryUtil.createInventory(GUIFile.getString(BASE + ".TITLE"), rows);
            this.gui.put(1, inventory);
        }

        int size = inventory.getSize();
        ItemStack filler = GUIFile.getGuiItem(BASE + ".ICONS.FILLER-ITEM").get();
        for (int i = 0; i < size; i++) {
            inventory.setItem(i, filler);
        }

        this.premadeSlot = validSlot(
                GUIFile.getInt(BASE + ".ICONS.PREMADE-LADDER.SLOT", DEFAULT_PREMADE_SLOT), DEFAULT_PREMADE_SLOT, size);
        this.playerLadderEnabled = GUIFile.getBoolean(BASE + ".ICONS.PLAYER-LADDER.ENABLED", true);
        this.playerSlot = validSlot(
                GUIFile.getInt(BASE + ".ICONS.PLAYER-LADDER.SLOT", DEFAULT_PLAYER_SLOT), DEFAULT_PLAYER_SLOT, size);

        inventory.setItem(
                premadeSlot, GUIFile.getGuiItem(BASE + ".ICONS.PREMADE-LADDER").get());
        if (playerLadderEnabled && playerSlot != premadeSlot) {
            inventory.setItem(
                    playerSlot,
                    GUIFile.getGuiItem(BASE + ".ICONS.PLAYER-LADDER").get());
        }

        this.updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        int slot = e.getRawSlot();

        e.setCancelled(true);
        if (slot == premadeSlot) {
            GUIManager.getInstance().searchGUI(GUIType.CustomLadder_Selector).open(player);
        } else if (playerLadderEnabled && slot == playerSlot) {
            if (profile.getGroup() == null || profile.getGroup().getCustomKitLimit() == 0) {
                Common.sendLang(player, "CUSTOM-PLAYER-KIT.NO-CUSTOM-KIT");
                return;
            }

            profile.getPlayerCustomKitSelector().update();
            profile.getPlayerCustomKitSelector().open(player);
        }
    }

    private static int configuredRows() {
        int rows = GUIFile.getInt(BASE + ".ROWS", DEFAULT_ROWS);
        return rows < 1 || rows > 6 ? DEFAULT_ROWS : rows;
    }

    private static int validSlot(int configured, int fallback, int size) {
        if (configured >= 0 && configured < size) return configured;
        return Math.min(fallback, size - 1);
    }
}

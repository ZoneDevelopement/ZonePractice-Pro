package dev.nandi0813.practice.manager.fight.ffa.game;

import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.cooldown.CooldownObject;
import dev.nandi0813.practice.util.cooldown.PlayerCooldown;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class LadderSelector extends GUI {

    private static final GUIItem LADDER_ITEM = GUIFile.getGuiItem("GUIS.FFA.LADDER-SELECTOR.ICONS.LADDER");
    private static final ItemStack FILLER_ITEM =
            GUIFile.getGuiItem("GUIS.FFA.LADDER-SELECTOR.ICONS.FILLER").get();

    private final FFA ffa;
    private final FFAArena ffaArena;

    private final Map<Integer, NormalLadder> ladderSlots = new HashMap<>();

    public LadderSelector(FFA ffa) {
        super(GUIType.FFA_Ladder_Selector);
        this.ffa = ffa;
        this.ffaArena = ffa.getArena();

        this.gui.put(1, InventoryUtil.createInventory(GUIFile.getString("GUIS.FFA.LADDER-SELECTOR.TITLE"), 3));
    }

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        Inventory inventory = gui.get(1);
        inventory.clear();
        ladderSlots.clear();

        for (NormalLadder ladder : ffaArena.getAssignedLadders()) {
            GUIItem guiItem = LADDER_ITEM.cloneItem().replace("%ladder%", ladder.getDisplayName());

            if (ladder.getIcon() != null) {
                guiItem.setBaseItem(ladder.getIcon());
            }

            ItemStack ladderItem = guiItem.get();

            int slot = inventory.firstEmpty();
            inventory.setItem(slot, ladderItem);
            ladderSlots.put(slot, ladder);
        }

        InventoryUtil.fillEmptySlots(inventory, FILLER_ITEM);

        this.updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);

        Player player = (Player) e.getWhoClicked();
        int slot = e.getSlot();

        if (ladderSlots.isEmpty()) {
            player.closeInventory();
            return;
        }

        if (!ladderSlots.containsKey(slot)) return;

        NormalLadder ladder = ladderSlots.get(slot);
        if (ladder == null) {
            update();
            return;
        }

        if (!ladder.isEnabled() || !ffaArena.getAssignedLadders().contains(ladder)) {
            update();
            return;
        } else if (ladder.isFrozen()) {
            update();
            return;
        }

        if (!ffa.isOpen()) {
            Common.sendLang(player, "FFA.FFA-CLOSED", "%arena%", ffaArena.getDisplayName());
            player.closeInventory();
            return;
        }

        if (ffa.getPlayers().containsKey(player)) {
            if (ffa.isFfaKitBlocked() && ffa.isFfaInCombat(player)) {
                Common.sendLang(player, "FFA.COMMAND.KIT.IN-COMBAT");
                player.closeInventory();
                return;
            }

            Ladder oldLadder = ffa.getPlayers().get(player);
            if (oldLadder == ladder) {
                Common.sendLang(player, "FFA.COMMAND.KIT.ALREADY-IN-KIT", "%ladder%", ladder.getDisplayName());
                return;
            }

            if (PlayerCooldown.isActive(player, CooldownObject.FFA_KIT_SWITCH)) {
                sendKitSwitchCooldown(player);
                player.closeInventory();
                return;
            }

            ffa.changePlayerLadder(player, ladder);

            int switchCooldown = ConfigManager.getInt("FFA.KIT-SWITCH-COOLDOWN", 0);
            if (switchCooldown > 0) PlayerCooldown.addCooldown(player, CooldownObject.FFA_KIT_SWITCH, switchCooldown);
        } else {
            ffa.addPlayer(player, ladder);
        }

        player.closeInventory();
    }

    public static void sendKitSwitchCooldown(Player player) {
        long seconds = (long) Math.ceil(PlayerCooldown.getLeft(player, CooldownObject.FFA_KIT_SWITCH) / 1000.0);
        Common.sendLang(player, "FFA.COMMAND.KIT.COOLDOWN", "%seconds%", String.valueOf(seconds));
    }
}

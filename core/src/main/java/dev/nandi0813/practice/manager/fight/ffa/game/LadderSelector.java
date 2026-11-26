package dev.nandi0813.practice.manager.fight.ffa.game;

import dev.nandi0813.practice.ZonePractice;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class LadderSelector extends GUI {

    private static final GUIItem LADDER_ITEM = GUIFile.getGuiItem("GUIS.FFA.LADDER-SELECTOR.ICONS.LADDER");
    private static final ItemStack FILLER_ITEM =
            GUIFile.getGuiItem("GUIS.FFA.LADDER-SELECTOR.ICONS.FILLER").get();
    private static final Set<String> invalidSlotWarned = ConcurrentHashMap.newKeySet();

    private final FFA ffa;
    private final FFAArena ffaArena;

    private final Map<Integer, NormalLadder> ladderSlots = new HashMap<>();

    public LadderSelector(FFA ffa) {
        super(GUIType.FFA_Ladder_Selector);
        this.ffa = ffa;
        this.ffaArena = ffa.getArena();

        int rows = Math.min(6, Math.max(1, GUIFile.getInt("GUIS.FFA.LADDER-SELECTOR.ROWS")));
        this.gui.put(1, InventoryUtil.createInventory(GUIFile.getString("GUIS.FFA.LADDER-SELECTOR.TITLE"), rows));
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

        Map<String, Integer> pinnedSlots = readPinnedSlots(inventory.getSize());
        List<NormalLadder> unpinned = new ArrayList<>();
        for (NormalLadder ladder : ffaArena.getAssignedLadders()) {
            Integer slot = pinnedSlots.get(ladder.getName().toLowerCase(Locale.ROOT));
            if (slot == null || inventory.getItem(slot) != null) {
                unpinned.add(ladder);
                continue;
            }
            setLadderItem(inventory, slot, ladder);
        }

        for (NormalLadder ladder : unpinned) {
            int slot = inventory.firstEmpty();
            if (slot == -1) break;
            setLadderItem(inventory, slot, ladder);
        }

        InventoryUtil.fillEmptySlots(inventory, FILLER_ITEM);

        this.updatePlayers();
    }

    private void setLadderItem(Inventory inventory, int slot, NormalLadder ladder) {
        GUIItem guiItem = LADDER_ITEM.cloneItem().replace("%ladder%", ladder.getDisplayName());
        if (ladder.getIcon() != null) {
            guiItem.setBaseItem(ladder.getIcon());
        }
        inventory.setItem(slot, guiItem.get());
        ladderSlots.put(slot, ladder);
    }

    private static Map<String, Integer> readPinnedSlots(int size) {
        Map<String, Integer> pinned = new HashMap<>();
        ConfigurationSection section =
                GUIFile.getConfig().getConfigurationSection("GUIS.FFA.LADDER-SELECTOR.LADDER-SLOTS");
        if (section == null) return pinned;

        for (String name : section.getKeys(false)) {
            int slot = section.getInt(name, -1);
            if (!section.isInt(name) || slot < 0 || slot >= size) {
                if (invalidSlotWarned.add(name)) {
                    ZonePractice.getInstance()
                            .getLogger()
                            .warning("Invalid FFA ladder selector slot for ladder '" + name
                                    + "' in guis.yml; using the automatic layout.");
                }
                continue;
            }
            pinned.put(name.toLowerCase(Locale.ROOT), slot);
        }
        return pinned;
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

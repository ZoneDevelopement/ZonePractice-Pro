package dev.nandi0813.practice.manager.gui.setup.server;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.backend.MysqlManager;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.leaderboard.hologram.HologramManager;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

public class ServerSaveGui extends GUI {

    /** Placeholder names of the save buttons, from slot 3 on. */
    private static final List<String> DATA = List.of("Arena", "Ladder", "Event", "Player", "Hologram", "Mysql");

    private final GUI backTo;

    public ServerSaveGui(GUI backTo) {
        super(GUIType.Server_Save);
        this.gui.put(1, InventoryUtil.createInventory(GUIFile.getString("GUIS.SETUP.SERVER.FILE-SAVE.TITLE"), 1));
        this.backTo = backTo;
    }

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
            Inventory inventory = gui.get(1);

            for (int i : new int[] {1, 2}) inventory.setItem(i, GUIManager.getFILLER_ITEM());
            inventory.setItem(
                    0,
                    GUIFile.getGuiItem("GUIS.SETUP.SERVER.FILE-SAVE.ICONS.BACK-TO")
                            .get());

            for (int i = 0; i < DATA.size(); i++)
                inventory.setItem(
                        3 + i,
                        GUIFile.getGuiItem("GUIS.SETUP.SERVER.FILE-SAVE.ICONS.DATA-SAVE")
                                .replace("%data%", DATA.get(i))
                                .get());

            updatePlayers();
        });
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();

        e.setCancelled(true);

        if (e.getClickedInventory() == null) return;

        if (slot == 0) {
            backTo.update();
            backTo.open(player);
            return;
        }

        Runnable save = switch (slot) {
            case 3 -> () -> ArenaManager.getInstance().saveArenas();
            case 4 -> () -> LadderManager.getInstance().saveLadders();
            case 5 -> () -> EventManager.getInstance().saveEventData();
            case 6 -> () -> ProfileManager.getInstance().saveProfiles();
            case 7 -> () -> HologramManager.getInstance().saveHolograms();
            case 8 -> () -> ServerManager.getInstance().getMysqlSaveRunnable().save();
            default -> null;
        };
        if (save == null) return;

        if (slot == 8 && !MysqlManager.isConnected(false)) {
            Common.sendLang(player, "COMMAND.SETUP.SERVER.MYSQL-DISABLED");
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), save);
        Common.sendLang(player, "COMMAND.SETUP.SERVER.DATA-SAVED-MANUALLY");
    }
}

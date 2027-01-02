package dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.normal;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.ArenaCopy;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.PagedGui;
import dev.nandi0813.practice.manager.gui.confirmgui.ConfirmGuiType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaSetupUtil;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.Common;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class CopyGui extends PagedGui<Map.Entry<ItemStack, ArenaCopy>> {

    private static final String PATH = "GUIS.SETUP.ARENA.ARENA-COPY";
    private static final int MAX_PAGES = 4;

    private final Arena arena;

    public CopyGui(Arena arena) {
        super(GUIType.Arena_Copy, 3, 18);
        this.arena = arena;

        build();
    }

    @Override
    protected List<Map.Entry<ItemStack, ArenaCopy>> getEntries() {
        Map<ItemStack, ArenaCopy> icons = new HashMap<>();
        for (ArenaCopy copy : arena.getCopies()) icons.put(ArenaSetupUtil.getCopyArenaItem(arena, copy), copy);

        List<Map.Entry<ItemStack, ArenaCopy>> entries = new ArrayList<>(icons.entrySet());
        entries.sort(Comparator.comparing(entry -> entry.getKey().getAmount()));
        return entries;
    }

    @Override
    protected String getTitle(int page) {
        return GUIFile.getString(PATH + ".TITLE")
                .replace("%arenaName%", arena.getName())
                .replace("%arenaDisplayName%", arena.getDisplayName())
                .replace("%page%", String.valueOf(page));
    }

    @Override
    protected String getConfigPath() {
        return PATH;
    }

    @Override
    protected ItemStack getItem(Map.Entry<ItemStack, ArenaCopy> entry) {
        return entry.getKey();
    }

    @Override
    protected void decorate(Inventory inventory) {
        int copies = arena.getCopies().size();
        inventory.setItem(22, ArenaSetupUtil.getCopyGuiNavMainItem(arena, copies));
        if (copies > 0)
            inventory.setItem(21, GUIFile.getGuiItem(PATH + ".ICONS.DELETE").get());
        if (copies < 64)
            inventory.setItem(23, GUIFile.getGuiItem(PATH + ".ICONS.GENERATE").get());
    }

    @Override
    public void update() {
        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
            addPages(buildPages(MAX_PAGES), MAX_PAGES);
            updatePlayers();
        });
    }

    @Override
    protected void onFirstPageBack(Player player) {
        ArenaGUISetupManager.getGUI(arena, GUIType.Arena_Main).open(player, 1);
    }

    @Override
    protected void onOtherClick(Player player, int slot, ItemStack item) {
        if (!item.getType().equals(Material.ARROW)) return;

        if (slot == 21) {
            if (arena.isEnabled()) {
                Common.sendLang(player, "COMMAND.SETUP.ARENA.CANT-DELETE-COPIES");
                return;
            }

            openConfirmGUI(player, ConfirmGuiType.ARENA_COPY_DELETE, this, this);
        } else if (slot == 23) {
            if (!arena.isEnabled()) {
                Common.sendLang(player, "COMMAND.SETUP.ARENA.ARENA-DISABLED");
                return;
            }

            if (arena.isCopying()) {
                Common.sendLang(player, "COMMAND.SETUP.ARENA.ALREADY-GENERATING");
                return;
            }

            Profile profile = ProfileManager.getInstance().getProfile(player);
            Location location = ZonePractice.getArenaCopyUtilListener().createCopy(profile, arena);
            if (location == null || !ConfigManager.getBoolean("ARENA.TELEPORT-TO-COPY")) return;

            player.teleport(location);
            player.setAllowFlight(true);
            player.setFlying(true);
        }
    }

    @Override
    protected void onItemClick(Player player, Map.Entry<ItemStack, ArenaCopy> entry, int page, InventoryClickEvent e) {
        ArenaCopy copy = entry.getValue();
        if (e.isRightClick()) {
            // Basic matches don't mark the copy unavailable, so live matches are checked too.
            if (arena.isCopying()
                    || !copy.isAvailable()
                    || ArenaManager.getInstance().isBotLeased(copy)
                    || !MatchManager.getInstance().getLiveMatchesByArena(copy).isEmpty()) {
                Common.sendLang(player, "COMMAND.SETUP.ARENA.COPY-IN-USE");
                return;
            }

            if (!copy.isBasic()) {
                ArenaCopy basicCopy = arena.getCopies().stream()
                        .filter(ArenaCopy::isBasic)
                        .findFirst()
                        .orElse(null);
                if (basicCopy != null) {
                    Common.sendLang(
                            player,
                            "COMMAND.SETUP.ARENA.COPY-BASIC-TAKEN",
                            "%copyNumber%",
                            String.valueOf(basicCopy.getNumber()));
                    return;
                }
            }

            copy.setBasic(!copy.isBasic());
            arena.setData();
            update();
            Common.sendLang(
                    player,
                    "COMMAND.SETUP.ARENA.COPY-MODE-CHANGED",
                    "%copyNumber%",
                    String.valueOf(copy.getNumber()),
                    "%mode%",
                    GUIFile.getString("GUIS.SETUP.ARENA.ARENA-COPY.ICONS.COPY-ARENA.MODE-"
                            + (copy.isBasic() ? "BASIC" : "BUILD")));
            return;
        }

        player.closeInventory();
        copy.teleport(player);
    }

    @Override
    public void handleConfirm(Player player, ConfirmGuiType confirmGuiType) {
        if (confirmGuiType.equals(ConfirmGuiType.ARENA_COPY_DELETE)) {
            arena.deleteLastCopy(true);
        }
    }
}

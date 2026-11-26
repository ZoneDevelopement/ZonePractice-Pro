package dev.nandi0813.practice.manager.gui.setup.arena.arenasettings;

import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.PagedLadderGui;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.util.Common;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public abstract class LadderAssignGui extends PagedLadderGui {

    protected final DisplayArena arena;
    private final String configPath;

    protected LadderAssignGui(DisplayArena arena, String configPath) {
        super(GUIType.Arena_Ladders_Single);

        this.arena = arena;
        this.configPath = configPath;
    }

    protected abstract boolean canAssign(NormalLadder ladder);

    protected abstract GUIType getBackTarget();

    @Override
    protected String getTitle(int page) {
        return GUIFile.getString(configPath + ".TITLE")
                .replace("%arenaName%", arena.getName())
                .replace("%page%", String.valueOf(page));
    }

    @Override
    protected String getConfigPath() {
        return configPath;
    }

    @Override
    protected ItemStack getFirstPageLeftItem() {
        return GUIFile.getGuiItem(configPath + ".ICONS.BACK-TO").get();
    }

    @Override
    protected void onFirstPageBack(Player player) {
        ArenaGUISetupManager.open(arena, getBackTarget(), player);
    }

    @Override
    protected void onLadderClick(Player player, NormalLadder ladder, int page) {
        if (arena.getAssignedLadders().contains(ladder)) {
            if (!arena.isEnabled()) {
                arena.getAssignedLadders().remove(ladder);

                update();
                GUIManager.getInstance()
                        .searchGUI(GUIType.Arena_Summary)
                        .update();
            } else Common.sendLang(player, "COMMAND.SETUP.ARENA.CANT-REMOVE-LADDER");
        } else {
            if (canAssign(ladder)) {
                arena.getAssignedLadders().add(ladder);

                update();
                GUIManager.getInstance()
                        .searchGUI(GUIType.Arena_Summary)
                        .update();
            }
        }
    }
}

package dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.ffa;

import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.LadderAssignGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import java.util.Collection;
import org.bukkit.inventory.ItemStack;

public class LadderSingleGui extends LadderAssignGui {

    private static final GUIItem ASSIGNED_LADDER_ITEM =
            GUIFile.getGuiItem("GUIS.SETUP.FFA-ARENA.ARENA-LADDERS-SINGLE.ICONS.LADDER-ICONS.ASSIGNED");
    private static final GUIItem NOT_ASSIGNED_LADDER_ITEM =
            GUIFile.getGuiItem("GUIS.SETUP.FFA-ARENA.ARENA-LADDERS-SINGLE.ICONS.LADDER-ICONS.NOT-ASSIGNED");
    private static final GUIItem DISABLED_LADDER_ITEM =
            GUIFile.getGuiItem("GUIS.SETUP.FFA-ARENA.ARENA-LADDERS-SINGLE.ICONS.LADDER-ICONS.DISABLED");

    public LadderSingleGui(FFAArena ffaArena) {
        super(ffaArena, "GUIS.SETUP.FFA-ARENA.ARENA-LADDERS-SINGLE");

        this.build();
    }

    @Override
    protected Collection<NormalLadder> getListedLadders() {
        return arena.getAssignableLadders();
    }

    @Override
    protected ItemStack getItem(NormalLadder ladder) {
        if (!ladder.isEnabled())
            return replacePlaceholders(DISABLED_LADDER_ITEM, ladder).get();
        return arena.getAssignedLadders().contains(ladder)
                ? replacePlaceholders(ASSIGNED_LADDER_ITEM, ladder).get()
                : replacePlaceholders(NOT_ASSIGNED_LADDER_ITEM, ladder).get();
    }

    @Override
    protected boolean canAssign(NormalLadder ladder) {
        return ladder.isEnabled();
    }

    @Override
    protected GUIType getBackTarget() {
        return GUIType.Arena_Main;
    }

    private static GUIItem replacePlaceholders(GUIItem guiItem, NormalLadder ladder) {
        return guiItem.cloneItem()
                .replace("%ladderName%", ladder.getName())
                .replace("%ladderDisplayName%", ladder.getDisplayName())
                .replace("%ladderType%", ladder.getType().getName());
    }
}

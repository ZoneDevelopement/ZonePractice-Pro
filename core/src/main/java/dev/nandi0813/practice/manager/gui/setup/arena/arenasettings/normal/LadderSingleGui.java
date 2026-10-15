package dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.normal;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaSetupUtil;
import dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.LadderAssignGui;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import java.util.Collection;
import org.bukkit.inventory.ItemStack;

public class LadderSingleGui extends LadderAssignGui {

    private final Arena normalArena;

    public LadderSingleGui(Arena arena) {
        super(arena, "GUIS.SETUP.ARENA.ARENA-LADDERS-SINGLE");
        this.normalArena = arena;

        build();
    }

    @Override
    protected Collection<NormalLadder> getListedLadders() {
        return LadderManager.getInstance().getLadders();
    }

    @Override
    protected ItemStack getLadderItem(NormalLadder ladder) {
        if (!normalArena.getAssignableLadders().contains(ladder))
            return ArenaSetupUtil.getNonCompatibleLadderItem(ladder);
        if (!canAssign(ladder)) return ArenaSetupUtil.getDisabledLadderItem(ladder);
        return normalArena.getAssignedLadders().contains(ladder)
                ? ArenaSetupUtil.getAssignedLadderItem(ladder)
                : ArenaSetupUtil.getNotAssignedLadderItem(ladder);
    }

    @Override
    protected boolean canAssign(NormalLadder ladder) {
        return normalArena.getAssignedLadderTypes().contains(ladder.getType()) && ladder.isEnabled();
    }

    @Override
    protected GUIType getBackTarget() {
        return GUIType.Arena_Ladders_Type;
    }
}

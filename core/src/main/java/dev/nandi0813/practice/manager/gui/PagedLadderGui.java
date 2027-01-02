package dev.nandi0813.practice.manager.gui;

import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

public abstract class PagedLadderGui extends PagedGui<NormalLadder> {

    protected PagedLadderGui(GUIType type) {
        super(type, 6, 45);
    }

    protected abstract Collection<NormalLadder> getListedLadders();

    protected abstract void onLadderClick(Player player, NormalLadder ladder, int page, InventoryClickEvent e);

    @Override
    protected List<NormalLadder> getEntries() {
        List<NormalLadder> ladders = new ArrayList<>(getListedLadders());
        ladders.sort(Comparator.comparing(NormalLadder::getName, String::compareToIgnoreCase));
        return ladders;
    }

    @Override
    protected void onItemClick(Player player, NormalLadder entry, int page, InventoryClickEvent e) {
        // The ladder may have been deleted since the page was built.
        NormalLadder ladder = LadderManager.getInstance().getLadder(entry.getName());
        if (ladder == null) update();
        else onLadderClick(player, ladder, page, e);
    }
}

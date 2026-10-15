package dev.nandi0813.practice.manager.gui.guis.party;

import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.confirmgui.ConfirmGuiType;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

public class PartyLeaveConfirmGui extends GUI {

    public PartyLeaveConfirmGui() {
        super(GUIType.Party_LeaveConfirm);
    }

    @Override
    public void build() {}

    @Override
    public void update() {}

    @Override
    public void handleClickEvent(InventoryClickEvent e) {}

    public void openConfirm(Player player) {
        openConfirmGUI(player, ConfirmGuiType.PARTY_LEAVE, null, null);
    }

    @Override
    public void handleConfirm(Player player, ConfirmGuiType confirmGuiType) {
        if (confirmGuiType != ConfirmGuiType.PARTY_LEAVE) return;

        Party party = PartyManager.getInstance().getParty(player);
        if (party != null) party.removeMember(player, false);
    }
}

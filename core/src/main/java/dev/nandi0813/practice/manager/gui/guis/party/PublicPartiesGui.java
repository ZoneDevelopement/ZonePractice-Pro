package dev.nandi0813.practice.manager.gui.guis.party;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.PagedGui;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.ItemCreateUtil;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class PublicPartiesGui extends PagedGui<Party> {

    private static final String GUI_PATH = "GUIS.PARTY.PUBLIC-PARTIES";

    private static final ItemStack FILLER_ITEM =
            GUIFile.getGuiItem(GUI_PATH + ".ICONS.FILLER-ITEM").get();

    public PublicPartiesGui() {
        super(GUIType.Party_PublicParties, 6, 45);

        build();
    }

    @Override
    protected List<Party> getEntries() {
        return PartyManager.getInstance().getParties().stream()
                .filter(party -> party.isPublicParty() && party.getMembers().size() < party.getMaxPlayerLimit())
                .toList();
    }

    @Override
    protected String getTitle(int page) {
        return GUIFile.getString(GUI_PATH + ".TITLE").replace("%page%", String.valueOf(page));
    }

    @Override
    protected String getConfigPath() {
        return GUI_PATH;
    }

    @Override
    protected ItemStack getFillerItem() {
        return FILLER_ITEM;
    }

    @Override
    protected ItemStack getFirstPageLeftItem() {
        return FILLER_ITEM;
    }

    @Override
    protected Pages<Party> buildPages(int maxPages) {
        Pages<Party> pages = super.buildPages(maxPages);
        for (Inventory inventory : pages.gui().values()) InventoryUtil.fillEmptySlots(inventory, FILLER_ITEM);
        return pages;
    }

    @Override
    protected void onItemClick(Player player, Party party, int page, InventoryClickEvent e) {
        if (joinParty(player, party)) player.closeInventory();
    }

    private boolean joinParty(Player player, Party party) {
        Profile profile = ProfileManager.getInstance().getProfile(player);

        if (!Common.checkPermission(player, "zpp.party.joinpublic", "PARTY.NO-PERMISSION")) return false;

        if (!profile.getStatus().equals(ProfileStatus.LOBBY)) {
            Common.sendLang(player, "COMMAND.PARTY.ARGUMENTS.ACCEPT.CANT-JOIN-NOW");
            return false;
        }

        if (PartyManager.getInstance().getParty(player) != null) {
            Common.sendLang(player, "PARTY.ALREADY-PARTY");
            return false;
        }

        if (!party.isPublicParty()) {
            Common.sendLang(
                    player,
                    "COMMAND.PARTY.ARGUMENTS.ACCEPT.NO-INVITE",
                    "%leader%",
                    party.getLeader().getName());
            return false;
        }

        if (party.getMembers().size() >= party.getMaxPlayerLimit()) {
            Common.sendLang(
                    player,
                    "COMMAND.PARTY.ARGUMENTS.ACCEPT.PARTY-FULL",
                    "%leader%",
                    party.getLeader().getName());
            return false;
        }

        profile.setSpectatorMode(false);
        party.addMember(player);
        return true;
    }

    @Override
    protected ItemStack getItem(Party party) {
        ItemStack itemStack = ItemCreateUtil.getPlayerHead(party.getLeader());
        ItemMeta itemMeta = itemStack.getItemMeta();

        List<String> memberStrings = new ArrayList<>();
        int count = 0;
        for (Player player : party.getMembers()) {
            if (count < 6) {
                if (!party.getLeader().equals(player)) {
                    memberStrings.add(GUIFile.getString(GUI_PATH + ".ICONS.PARTY-ITEM.LORE.MEMBER-FORMAT")
                            .replace("%player%", player.getName()));
                    count++;
                }
            } else break;
        }

        List<String> lore = new ArrayList<>();
        for (String line : GUIFile.getStringList(GUI_PATH + ".ICONS.PARTY-ITEM.LORE.LORE")) {
            if (line.contains("%members%")) lore.addAll(memberStrings);
            else
                lore.add(
                        line.replace("%size%", String.valueOf(party.getMembers().size()))
                                .replace("%maxsize%", String.valueOf(party.getMaxPlayerLimit())));
        }

        itemMeta.displayName(Common.noItalic(Common.legacyToComponent(GUIFile.getString(
                        GUI_PATH + ".ICONS.PARTY-ITEM.NAME")
                .replace("%leader%", party.getLeader().getName())
                .replace("%partySize%", String.valueOf(party.getMembers().size()))
                .replace("%maxPartySize%", String.valueOf(party.getMaxPlayerLimit())))));
        itemMeta.lore(
                Common.noItalic(lore.stream().map(Common::legacyToComponent).toList()));

        ItemCreateUtil.hideItemFlags(itemMeta);
        itemStack.setItemMeta(itemMeta);

        return itemStack;
    }
}

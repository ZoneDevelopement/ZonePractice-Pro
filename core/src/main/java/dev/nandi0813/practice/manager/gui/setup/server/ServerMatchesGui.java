package dev.nandi0813.practice.manager.gui.setup.server;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.WeightClass;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.PagedGui;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.cooldown.CooldownObject;
import dev.nandi0813.practice.util.cooldown.PlayerCooldown;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class ServerMatchesGui extends PagedGui<Map.Entry<ItemStack, Match>> {

    private static final String PATH = "GUIS.SETUP.SERVER.MATCHES";

    private final GUI backTo;

    public ServerMatchesGui(GUI backTo) {
        super(GUIType.Server_Matches, 6, 27);
        this.backTo = backTo;

        build();
    }

    @Override
    protected List<Map.Entry<ItemStack, Match>> getEntries() {
        Map<ItemStack, Match> matchIcons = new HashMap<>();
        for (Match match : MatchManager.getInstance().getLiveMatches()) matchIcons.put(getMatchItem(match), match);
        return new ArrayList<>(matchIcons.entrySet());
    }

    @Override
    protected String getTitle(int page) {
        return GUIFile.getString(PATH + ".TITLE").replace("%page%", String.valueOf(page));
    }

    @Override
    protected String getConfigPath() {
        return PATH;
    }

    @Override
    protected ItemStack getItem(Map.Entry<ItemStack, Match> entry) {
        return entry.getKey();
    }

    @Override
    protected ItemStack getPageItem(String side, int page) {
        return GUIFile.getGuiItem(PATH + ".ICONS.GO-PAGE-" + side)
                .replace("%page%", String.valueOf(page))
                .get();
    }

    @Override
    protected void decorate(Inventory inventory) {
        inventory.setItem(49, GUIFile.getGuiItem(PATH + ".ICONS.REFRESH").get());
    }

    @Override
    public void update() {
        Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
            Pages<Map.Entry<ItemStack, Match>> pages = buildPages(Integer.MAX_VALUE);
            addPages(pages, pages.gui().size() + 1);
        });
    }

    @Override
    protected void onFirstPageBack(Player player) {
        backTo.open(player);
    }

    @Override
    protected void onOtherClick(Player player, int slot, ItemStack item) {
        if (slot != 49) return;

        if (PlayerCooldown.isActive(player, CooldownObject.SERVER_SETUP_MATCH_REFRESH)) {
            Common.sendLang(player, "COMMAND.SETUP.SERVER.WAIT-BEFORE");
            return;
        }

        update();
        PlayerCooldown.addCooldown(player, CooldownObject.SERVER_SETUP_MATCH_REFRESH, 5);
    }

    @Override
    protected void onItemClick(Player player, Map.Entry<ItemStack, Match> entry, int page, InventoryClickEvent e) {
        Match match = entry.getValue();

        if (!MatchManager.getInstance().getLiveMatches().contains(match)) {
            Common.sendLang(player, "COMMAND.SETUP.SERVER.MATCH-ALREADY-ENDED");
            update();
        } else if (e.getClick().isLeftClick()) {
            match.addSpectator(player, null, true, false);
        } else if (e.getClick().isRightClick()) {
            match.sendMessage(
                    LanguageManager.getString("COMMAND.SETUP.SERVER.MATCH-ENDED")
                            .replace("%player%", player.getName()),
                    true);
            match.endMatch();

            Common.sendLang(player, "COMMAND.SETUP.SERVER.PLAYER-ENDED-MATCH", "%matchId%", match.getId());
            update();
        }
    }

    private ItemStack getMatchItem(Match match) {
        GUIItem guiItem = new GUIItem(
                GUIFile.getString("GUIS.SETUP.SERVER.MATCHES.ICONS.MATCH-ICON.NAME"),
                match.getLadder().getIcon().getType(),
                Common.getItemDamage(match.getLadder().getIcon()),
                GUIFile.getStringList("GUIS.SETUP.SERVER.MATCHES.ICONS.MATCH-ICON.LORE"));
        guiItem.replace("%matchType%", match.getType().getName(false))
                .replace("%matchId%", match.getId())
                .replace(
                        "%weightClass%",
                        (match instanceof Duel && ((Duel) match).isRanked())
                                ? WeightClass.RANKED.getName()
                                : WeightClass.UNRANKED.getName())
                .replace("%matchType%", match.getType().getName(false))
                .replace("%ladder%", match.getLadder().getDisplayName())
                .replace("%arena%", match.getArena().getDisplayName())
                .replace("%duration%", match.getCurrentRound().getFormattedTime())
                .replace("%roundDuration%", match.getCurrentRound().getFormattedTime())
                .replace("%matchDuration%", match.getFormattedTime())
                .replace("%spectators%", String.valueOf(match.getSpectators().size()));

        return guiItem.get();
    }
}

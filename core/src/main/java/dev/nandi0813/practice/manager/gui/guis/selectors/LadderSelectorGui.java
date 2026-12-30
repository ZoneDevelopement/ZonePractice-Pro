package dev.nandi0813.practice.manager.gui.guis.selectors;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.bot.BotManager;
import dev.nandi0813.practice.manager.duel.DuelManager;
import dev.nandi0813.practice.manager.duel.DuelRequest;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.enums.WeightClass;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.match.type.partyffa.PartyFFA;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partysplit.PartySplit;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.guis.party.PartySplitGui;
import dev.nandi0813.practice.manager.gui.guis.queue.QueueSelectorGui;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.abstraction.playercustom.CustomLadder;
import dev.nandi0813.practice.manager.ladder.util.LadderUtil;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.party.matchrequest.PartyRequest;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public class LadderSelectorGui extends QueueSelectorGui {

    // Assigned after super() builds; the hooks below run from the QueueSelectorGui constructor.
    private Profile profile;
    private MatchType matchType;

    public LadderSelectorGui(Profile profile, MatchType matchType) {
        super(GUIType.Ladder_Selector);
        this.profile = profile;
        this.matchType = matchType;
        update(true);
    }

    @Override
    protected long getUpdateCooldownMinutes() {
        return 0;
    }

    @Override
    protected String getQueueConfigPath() {
        return "QUEUE.UNRANKED";
    }

    @Override
    protected String getGuiConfigPath() {
        return "GUIS.SELECTORS.LADDER-SELECTOR";
    }

    @Override
    protected WeightClass getWeightClass() {
        return WeightClass.UNRANKED;
    }

    @Override
    protected boolean isRanked() {
        return false;
    }

    @Override
    protected boolean showDisabledLadders() {
        return false;
    }

    @Override
    protected boolean showLiveQueueData() {
        return false;
    }

    @Override
    protected boolean shouldAppendUncategorizedLadders() {
        return true;
    }

    @Override
    protected boolean matchesRequiredType(NormalLadder ladder) {
        return matchType != null && ladder.getMatchTypes().contains(matchType);
    }

    @Override
    protected boolean isValidLadder(NormalLadder ladder) {
        if (matchType == null || !ladder.isEnabled()) return false;
        return matchType == MatchType.BOT || ladder.isUnranked();
    }

    @Override
    protected String resolveTitle(String rawTitle, String categoryDisplayName) {
        String matchTypeName = matchType == null ? "" : matchType.getName(false);
        return super.resolveTitle(rawTitle, categoryDisplayName).replace("%matchType%", matchTypeName);
    }

    @Override
    protected void customizeLadderIcon(NormalLadder ladder, GUIItem icon) {
        if (matchType != MatchType.BOT) return;
        BotManager botManager = ZonePractice.getInstance().getBotManager();
        BotManager.Denial denial = botManager == null ? null : botManager.ladderDenial(ladder);
        if (denial == null) return;
        List<String> lore = icon.getLore() == null ? new ArrayList<>() : new ArrayList<>(icon.getLore());
        lore.add(botManager.failureMessage(denial.errorKey(), ladder, null));
        icon.setLore(lore);
    }

    @Override
    protected boolean isReservedSlot(int slot, int inventorySize) {
        return super.isReservedSlot(slot, inventorySize) || (matchType != MatchType.BOT && slot == inventorySize - 1);
    }

    @Override
    protected void decoratePage(int pageId, Inventory inventory) {
        if (matchType == null || matchType == MatchType.BOT) return;
        int slot = inventory.getSize() - 1;
        CustomLadder selectedCustomLadder = profile == null ? null : profile.getSelectedCustomLadder();
        if (selectedCustomLadder == null && !isPartyCustomKitSelector()) {
            ItemStack filler = GUIFile.getGuiItem("GUIS.SELECTORS.LADDER-SELECTOR.ICONS.FILLER-ITEM")
                    .get();
            if (filler != null) inventory.setItem(slot, filler);
            return;
        }

        GUIItem template = GUIFile.getGuiItem("GUIS.SELECTORS.LADDER-SELECTOR.ICONS.BASE-CUSTOM-PLAYER-KIT-ICON");
        GUIItem item = template.cloneItem();
        if (selectedCustomLadder != null && selectedCustomLadder.getIcon() != null) {
            if (item.getName() == null) item.setName(template.getName());
            item.setBaseItem(selectedCustomLadder.getIcon());
        }
        inventory.setItem(slot, item.get());
    }

    @Override
    protected boolean handleCustomTopInventoryClick(Player player, int rawSlot, InventoryView view, ItemStack item) {
        if (matchType == MatchType.BOT || rawSlot != view.getTopInventory().getSize() - 1) return false;

        CustomLadder custom = profile == null ? null : profile.getSelectedCustomLadder();
        if (custom == null) {
            if (isPartyCustomKitSelector()) {
                Common.sendLang(player, "LADDER.SELECTOR.PARTY.NO-CUSTOM-KIT-SELECTED");
            }
            return true;
        }

        handleSelection(player, custom, isPartyCustomKitSelector());
        return true;
    }

    @Override
    protected void onLadderClick(Player player, NormalLadder ladder) {
        handleSelection(player, ladder, false);
    }

    private void handleSelection(Player player, Ladder ladder, boolean customKitButtonClick) {
        if (matchType == MatchType.BOT) {
            handleBotClick(player, ladder);
            return;
        }

        if (ladder instanceof NormalLadder normalLadder) {
            if (!normalLadder.isEnabled() || !normalLadder.getMatchTypes().contains(matchType)) {
                Common.sendLang(player, "LADDER.SELECTOR.LADDER-NOT-AVAILABLE");
                update(true);
                return;
            } else if (normalLadder.isFrozen()) {
                Common.sendLang(player, "LADDER.SELECTOR.LADDER-FROZEN");
                return;
            }
        } else if (ladder instanceof CustomLadder) {
            if (!ladder.isEnabled()) {
                Common.sendLang(player, "LADDER.SELECTOR.CUSTOM-LADDER-NOT-READY");
                return;
            } else if (!ladder.getMatchTypes().contains(matchType)) {
                Common.sendLang(player, "LADDER.SELECTOR.CUSTOM-LADDER-CANT-PLAY-MATCHTYPE");
                return;
            }
        }

        Party party = PartyManager.getInstance().getParty(player);
        if (party == null) {
            if (player.hasPermission("zpp.duel.selectarena")) {
                new ArenaSelectorGui(ladder, matchType, this).open(player);
            } else if (player.hasPermission("zpp.duel.selectrounds")
                    || DuelSettingsGui.canOpen(player, matchType, ladder)) {
                new DuelRoundSelectorGui(matchType, ladder, null, this, null).open(player);
            } else {
                Player target =
                        DuelManager.getInstance().getPendingRequestTarget().get(player);
                DuelRequest request = new DuelRequest(player, target, ladder, null, ladder.getRounds());

                if (target != null && target.isOnline())
                    DuelManager.getInstance().sendRequest(request);
                else {
                    Common.sendLang(player, "LADDER.SELECTOR.DUEL.TARGET-LEFT");
                    player.closeInventory();
                }
            }
            return;
        }

        if (!this.matchType.equals(MatchType.PARTY_VS_PARTY)) {
            if (party.getMembers().size() < 2) {
                player.closeInventory();
                Common.sendLang(player, "LADDER.SELECTOR.PARTY.NOT-ENOUGH-PLAYERS");
                return;
            }

            if (customKitButtonClick && ladder instanceof CustomLadder) {
                startPartyMatch(player, party, ladder, ladder.getRounds());
                return;
            }

            if (player.hasPermission("zpp.party.selectarena")) {
                new ArenaSelectorGui(ladder, matchType, this).open(player);
            } else if (player.hasPermission("zpp.party.selectrounds")
                    || DuelSettingsGui.canOpen(player, matchType, ladder)) {
                new DuelRoundSelectorGui(matchType, ladder, null, this, party).open(player);
            } else {
                startPartyMatch(player, party, ladder, ladder.getRounds());
            }
        } else {
            Party target = PartyManager.getInstance()
                    .getRequestManager()
                    .getPendingRequestTarget()
                    .get(party);

            if (!PartyManager.getInstance().getParties().contains(target)) {
                Common.sendLang(player, "LADDER.SELECTOR.PARTY.TARGET-PARTY-DISBANDED");
                GUIManager.getInstance().searchGUI(GUIType.Party_OtherParties).open(player);
                return;
            }

            if (player.hasPermission("zpp.party.selectarena")) {
                new ArenaSelectorGui(ladder, matchType, this).open(player);
            } else if (player.hasPermission("zpp.party.selectrounds")
                    || DuelSettingsGui.canOpen(player, matchType, ladder)) {
                new DuelRoundSelectorGui(matchType, ladder, null, this, party).open(player);
            } else {
                player.closeInventory();

                Arena arena = LadderUtil.getAvailableArena(ladder);
                if (arena == null) {
                    Common.sendLang(player, "LADDER.SELECTOR.PARTY.NO-AVAILABLE-ARENA");
                    return;
                }

                PartyRequest partyRequest = new PartyRequest(party, target, ladder, arena, ladder.getRounds());
                partyRequest.sendRequest();
            }
        }
    }

    @Nullable
    private Match getMatch(Party party, Ladder ladder, Arena arena, int rounds) {
        Match match = null;

        if (party.getMembers().size() == 2) match = new Duel(ladder, arena, party.getMembers(), false, rounds);
        else {
            if (matchType.equals(MatchType.PARTY_FFA)) match = new PartyFFA(ladder, arena, party, rounds);
            else if (matchType.equals(MatchType.PARTY_SPLIT)) match = new PartySplit(ladder, arena, party, rounds);
        }
        return match;
    }

    private void handleBotClick(Player player, Ladder ladder) {
        BotManager botManager = ZonePractice.getInstance().getBotManager();
        if (botManager == null || !(ladder instanceof NormalLadder normalLadder)) {
            player.closeInventory();
            Common.sendMMMessage(player, LanguageManager.getString("BOT-PRACTICE.UNAVAILABLE"));
            return;
        }
        if (botManager.getPendingOptions(player.getUniqueId()) == null) {
            player.closeInventory();
            Common.sendMMMessage(player, LanguageManager.getString("BOT-PRACTICE.SETUP-EXPIRED"));
            return;
        }
        BotManager.Denial denial = botManager.ladderDenial(normalLadder);
        if (denial != null) {
            Common.sendMMMessage(player, botManager.failureMessage(denial.errorKey(), normalLadder, null));
            update(true);
            return;
        }
        if (player.hasPermission("zpp.duel.selectarena")) {
            new ArenaSelectorGui(ladder, matchType, this).open(player);
        } else if (player.hasPermission("zpp.duel.selectrounds")) {
            new DuelRoundSelectorGui(matchType, ladder, null, this, null).open(player);
        } else {
            player.closeInventory();
            botManager.startSelected(player, normalLadder, null, BotManager.clampWins(ladder.getRounds()));
        }
    }

    private boolean isPartyCustomKitSelector() {
        return matchType == MatchType.PARTY_FFA || matchType == MatchType.PARTY_SPLIT;
    }

    private void startPartyMatch(Player player, Party party, Ladder ladder, int rounds) {
        if (!party.canStartMatch()) {
            Common.sendLang(player, "PARTY.CANT-START-MATCH");
            return;
        }

        Arena arena = LadderUtil.getAvailableArena(ladder);
        if (arena == null) {
            Common.sendLang(player, "LADDER.SELECTOR.PARTY.NO-AVAILABLE-ARENA");
            return;
        }

        if (matchType.equals(MatchType.PARTY_SPLIT) && party.getMembers().size() > 2) {
            new PartySplitGui(party, ladder, arena, rounds, this).open(player);
            return;
        }

        player.closeInventory();

        Match match = getMatch(party, ladder, arena, rounds);
        if (match == null) {
            Common.sendLang(player, "LADDER.SELECTOR.PARTY.ERROR");
            return;
        }

        party.setMatch(match);
        match.startMatch();
    }
}

package dev.nandi0813.practice.manager.gui.guis.selectors;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.duel.DuelSettings;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.match.type.partyffa.PartyFFA;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partysplit.PartySplit;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.guis.party.PartySplitGui;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.util.LadderUtil;
import dev.nandi0813.practice.manager.party.Party;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public abstract class MatchStarterGui extends GUI {

    protected final MatchType matchType;
    protected final Ladder ladder;
    protected final GUI backTo;

    public MatchStarterGui(GUIType type, MatchType matchType, Ladder ladder, GUI backTo) {
        super(type);

        this.matchType = matchType;
        this.ladder = ladder;
        this.backTo = backTo;
    }

    protected boolean openPartySplitGui(Player player, Party party, Arena arena, int rounds) {
        return openPartySplitGui(player, party, arena, rounds, DuelSettings.empty());
    }

    protected boolean openPartySplitGui(
            Player player, Party party, Arena arena, int rounds, @Nullable DuelSettings duelSettings) {
        if (matchType.equals(MatchType.PARTY_SPLIT) && party.getMembers().size() > 2) {
            new PartySplitGui(party, ladder, arena, rounds, duelSettings, this).open(player);
            return true;
        }
        return false;
    }

    @Nullable
    protected Match getMatch(Party party, Arena arena, int rounds) {
        return getMatch(party, arena, rounds, DuelSettings.empty());
    }

    @Nullable
    protected Match getMatch(Party party, Arena arena, int rounds, @Nullable DuelSettings duelSettings) {
        Match match = null;
        List<Player> matchPlayers = new ArrayList<>(party.getMembers());

        Arena selectedArena = arena;
        if (selectedArena == null) {
            selectedArena = LadderUtil.getAvailableArena(ladder);
        }
        if (selectedArena == null || selectedArena.getAvailableArena(ladder) == null) {
            return null;
        }

        if (party.getMembers().size() == 2) {
            match = new Duel(ladder, selectedArena, matchPlayers, false, rounds);
        } else {
            if (matchType.equals(MatchType.PARTY_FFA)) {
                match = new PartyFFA(ladder, selectedArena, party, rounds);
            } else if (matchType.equals(MatchType.PARTY_SPLIT)) {
                match = new PartySplit(ladder, selectedArena, party, rounds);
            }
        }
        if (match != null && duelSettings != null) {
            match.setDuelSettings(duelSettings);
        }
        return match;
    }
}

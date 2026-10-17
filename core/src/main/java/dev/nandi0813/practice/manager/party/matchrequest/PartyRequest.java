package dev.nandi0813.practice.manager.party.matchrequest;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partyvsparty.PartyVsParty;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.util.LadderUtil;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class PartyRequest {

    RequestManager requestManager = PartyManager.getInstance().getRequestManager();

    private final PartyRequest partyRequest;

    @Getter
    @Setter
    private Party sender;

    @Getter
    @Setter
    private Party target;

    @Getter
    @Setter
    private Ladder ladder;

    @Getter
    @Setter
    private Arena arena;

    @Getter
    @Setter
    private int rounds;

    public PartyRequest(Party sender, Party target, Ladder ladder, Arena arena, int rounds) {
        this.partyRequest = this;

        this.sender = sender;
        this.target = target;
        this.ladder = ladder;
        this.arena = arena;
        this.rounds = rounds;
    }

    public void sendRequest() {
        List<PartyRequest> partyRequests;

        if (requestManager.getRequests().containsKey(target))
            partyRequests = new ArrayList<>(requestManager.getRequests().get(target));
        else partyRequests = new ArrayList<>();

        partyRequests.removeIf(oldRequest -> oldRequest.getSender().equals(sender));

        partyRequests.add(this);
        requestManager.getRequests().put(target, partyRequests);

        sender.getLeader().closeInventory();
        sendRequestMessage();

        new BukkitRunnable() {
            @Override
            public void run() {
                List<PartyRequest> targetRequests = requestManager.getRequests().get(target);
                if (targetRequests != null) {
                    targetRequests.remove(partyRequest);
                    if (targetRequests.isEmpty()) requestManager.getRequests().remove(target);
                }
            }
        }.runTaskLater(ZonePractice.getInstance(), 20L * ConfigManager.getInt("PARTY.REQUEST-EXPIRY"));
    }

    public void sendRequestMessage() {
        String arenaName;
        if (arena != null) arenaName = arena.getDisplayName();
        else arenaName = LanguageManager.getString("PARTY.MATCH-REQUEST-MESSAGE.RANDOM-ARENA-NAME");

        for (String line : LanguageManager.getList("PARTY.MATCH-REQUEST-MESSAGE.SENDER")) {
            Common.sendMMMessage(
                    sender.getLeader(),
                    line.replace("%ladder%", ladder.getDisplayName())
                            .replace("%arena%", arenaName)
                            .replace("%rounds%", String.valueOf(rounds))
                            .replace("%target_leader%", target.getLeader().getName())
                            .replace(
                                    "%target_members%",
                                    PlayerUtil.getPlayerNames(target.getMembers())
                                            .toString()
                                            .replace("[", "")
                                            .replace("]", "")));
        }

        for (String line : LanguageManager.getList("PARTY.MATCH-REQUEST-MESSAGE.TARGET")) {
            Common.sendMMMessage(
                    target.getLeader(),
                    line.replace("%ladder%", ladder.getDisplayName())
                            .replace("%arena%", arenaName)
                            .replace("%rounds%", String.valueOf(rounds))
                            .replace("%sender_leader%", sender.getLeader().getName())
                            .replace(
                                    "%sender_members%",
                                    PlayerUtil.getPlayerNames(sender.getMembers())
                                            .toString()
                                            .replace("[", "")
                                            .replace("]", "")));
        }
    }

    public void acceptRequest() {
        if (!sender.canStartMatch() || !target.canStartMatch()) {
            Common.sendLang(target.getLeader(), "PARTY.CANT-START-MATCH");
            return;
        }

        List<PartyRequest> targetRequests = requestManager.getRequests().get(target);
        if (targetRequests != null) {
            targetRequests.remove(this);
            if (targetRequests.isEmpty()) requestManager.getRequests().remove(target);
        }

        Arena arena;
        if (this.getArena() != null) {
            if (this.getArena().getAvailableArena() != null) {
                arena = this.getArena();
            } else {
                Common.sendLang(sender.getLeader(), "PARTY.ARENA-BUSY");
                arena = LadderUtil.getAvailableArena(ladder);
            }
        } else arena = LadderUtil.getAvailableArena(ladder);

        if (arena != null && arena.getAvailableArena() != null) {
            List<Player> matchPlayers = new ArrayList<>();
            matchPlayers.addAll(sender.getMembers());
            matchPlayers.addAll(target.getMembers());

            Match match;
            if (matchPlayers.size() == 2) {
                match = new Duel(ladder, arena, matchPlayers, false, rounds);
            } else {
                match = new PartyVsParty(ladder, arena, sender, target, matchPlayers, rounds);
            }

            sender.setMatch(match);
            target.setMatch(match);
            match.startMatch();
        } else {
            sender.sendMessage(LanguageManager.getString("PARTY.NO-AVAILABLE-ARENA"));
            target.sendMessage(LanguageManager.getString("PARTY.NO-AVAILABLE-ARENA"));
        }
    }
}

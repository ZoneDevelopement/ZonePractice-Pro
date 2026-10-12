package dev.nandi0813.practice.manager.fight.match.util;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.ArenaCopy;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.duel.DuelManager;
import dev.nandi0813.practice.manager.duel.DuelRequest;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.inventory.Inventory;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.inventory.inventories.LobbyInventory;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class RematchRequest {

    @Getter
    private final List<Player> players = new ArrayList<>();

    @Getter
    private final Ladder ladder;

    private final int rounds;
    private final Arena arena;

    private boolean isRequested = false;
    private boolean invalidated = false;
    private DuelRequest sentRequest;

    public RematchRequest(Match match) {
        this.players.addAll(match.getPlayers());
        this.ladder = match.getLadder();
        this.rounds = match.getWinsNeeded();

        boolean playerSelectedArena = match.isPlayerSelectedArena();
        if (playerSelectedArena) {
            NormalArena matchArena = match.getArena();
            if (matchArena instanceof Arena selectedArena) this.arena = selectedArena;
            else if (matchArena instanceof ArenaCopy copy) this.arena = copy.getMainArena();
            else this.arena = null;
        } else this.arena = null;

        setInventories();
        startRunnable();
    }

    public void sendRematchRequest(Player sender) {
        if (invalidated || !players.contains(sender) || !sender.isOnline()) {
            return;
        }

        Player target = getOtherPlayer(sender);
        if (target == null || !target.isOnline()) {
            String targetName = target != null ? target.getName() : "Unknown";
            Common.sendMMMessage(
                    sender,
                    LanguageManager.getString("MATCH.REMATCH-REQUEST.TARGET-OFFLINE")
                            .replace("%target%", targetName));
            MatchManager.getInstance().invalidateRematch(this);
            return;
        }

        Profile targetProfile = ProfileManager.getInstance().getProfile(target);
        if (targetProfile == null) {
            MatchManager.getInstance().invalidateRematch(this);
            return;
        }

        if (isRequested) {
            Profile senderProfile = ProfileManager.getInstance().getProfile(sender);
            List<DuelRequest> requests = DuelManager.getInstance().getRequests().get(sender);
            if (sentRequest != null
                    && sentRequest.getTarget().equals(sender)
                    && sentRequest.getSender().equals(target)
                    && requests != null
                    && requests.contains(sentRequest)
                    && canRematch(senderProfile)
                    && canRematch(targetProfile)) {
                sentRequest.acceptRequest();
                MatchManager.getInstance().invalidateRematch(this);
                return;
            }

            Common.sendMMMessage(sender, LanguageManager.getString("MATCH.REMATCH-REQUEST.ALREADY-SENT"));
            return;
        }

        if (canRematch(targetProfile)) {
            if (!targetProfile.isDuelRequest()) {
                Common.sendMMMessage(
                        sender,
                        LanguageManager.getString("MATCH.REMATCH-REQUEST.TARGET-DONT-ACCEPT")
                                .replace("%target%", target.getName()));
                return;
            }

            DuelRequest request = new DuelRequest(
                    sender,
                    target,
                    ladder,
                    arena,
                    rounds,
                    () -> MatchManager.getInstance().invalidateRematch(this));
            sentRequest = request;
            DuelManager.getInstance().sendRequest(request);

            isRequested = true;
        } else
            Common.sendMMMessage(
                    sender,
                    LanguageManager.getString("MATCH.REMATCH-REQUEST.CANT-SEND-ANYMORE")
                            .replace("%target%", target.getName()));
    }

    public Player getOtherPlayer(Player player) {
        for (Player player1 : players) if (player1 != player) return player1;
        return null;
    }

    public void setInventories() {
        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> {
                            if (invalidated) {
                                return;
                            }

                            for (Player player : this.players) {
                                if (!player.isOnline()) continue;

                                Inventory inventory =
                                        InventoryManager.getInstance().getPlayerInventory(player);
                                if (inventory instanceof LobbyInventory lobbyInventory) {
                                    lobbyInventory.addRematchItem(player);
                                }
                            }
                        },
                        5L);
    }

    public void startRunnable() {
        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> MatchManager.getInstance().invalidateRematch(this),
                        ConfigManager.getInt("MATCH-SETTINGS.REMATCH.EXPIRE-TIME") * 20L);
    }

    private static boolean canRematch(Profile profile) {
        return profile != null
                && !profile.isParty()
                && (profile.getStatus() == ProfileStatus.LOBBY
                        || profile.getStatus() == ProfileStatus.EDITOR
                        || profile.getStatus() == ProfileStatus.SPECTATE);
    }

    public synchronized void invalidate() {
        if (invalidated) {
            return;
        }

        invalidated = true;

        for (Player player : players) {
            if (!player.isOnline()) {
                continue;
            }

            Profile profile = ProfileManager.getInstance().getProfile(player);
            if (profile == null) {
                continue;
            }

            Inventory inventory = InventoryManager.getInstance().getPlayerInventory(player);
            if (inventory instanceof LobbyInventory lobbyInventory
                    && (profile.getStatus().equals(ProfileStatus.LOBBY)
                            || profile.getStatus().equals(ProfileStatus.SPECTATE))) {
                lobbyInventory.removeRematchItem(player);
            }
        }
    }
}

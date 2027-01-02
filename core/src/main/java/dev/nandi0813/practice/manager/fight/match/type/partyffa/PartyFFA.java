package dev.nandi0813.practice.manager.fight.match.type.partyffa;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.util.MatchPlayerUtil;
import dev.nandi0813.practice.manager.fight.match.util.TempKillPlayer;
import dev.nandi0813.practice.manager.fight.util.SpawnRotation;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.inventory.inventoryitem.spectatoritems.spectatormodeitems.Match.EliminatedTargetsItem;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.DeathResult;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.server.sound.SoundManager;
import dev.nandi0813.practice.manager.server.sound.SoundType;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.*;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.entity.Player;

@Getter
public class PartyFFA extends Match {

    private Player matchWinner;

    // Spreads players evenly across the arena's Party FFA spawn points.
    private final SpawnRotation spawnRotation = new SpawnRotation();

    public PartyFFA(Ladder ladder, Arena arena, Party party, int winsNeeded) {
        super(ladder, arena, new ArrayList<>(party.getMembers()), winsNeeded);
        this.type = MatchType.PARTY_FFA;
    }

    @Override
    public void startNextRound() {
        PartyFfaRound round = new PartyFfaRound(this, this.rounds.size() + 1);
        this.rounds.put(round.getRoundNumber(), round);
        spawnRotation.reset(); // Each round's starting spawns are spread evenly

        if (round.getRoundNumber() == 1) {
            for (String line : LanguageManager.getList("MATCH.PARTY-FFA.MATCH-START")) {
                this.sendMessage(
                        line.replace("%matchTypeName%", MatchType.PARTY_FFA.getName(true))
                                .replace("%ladder%", ladder.getDisplayName())
                                .replace("%arena%", arena.getDisplayName())
                                .replace("%rounds%", String.valueOf(this.winsNeeded))
                                .replace(
                                        "%players%",
                                        PlayerUtil.getPlayerNames(players)
                                                .toString()
                                                .replace("[", "")
                                                .replace("]", "")),
                        false);
            }
        }

        round.startRound();
    }

    @Override
    public PartyFfaRound getCurrentRound() {
        return (PartyFfaRound) this.rounds.get(this.rounds.size());
    }

    @Override
    public int getWonRounds(Player player) {
        int wonRounds = 0;
        for (Round round : this.rounds.values()) {
            if (((PartyFfaRound) round).getRoundWinner() == player) wonRounds++;
        }
        return wonRounds;
    }

    @Override
    public void teleportPlayer(Player player) {
        Location spawn = nextSpawn();
        if (spawn == null) return;
        if (ladder.isBuild()) spawn = freeSpawn(spawn);
        player.teleport(spawn);
    }

    private Location nextSpawn() {
        List<Location> spawns = arena.getFfaPositions();
        if (spawns.isEmpty()) {
            spawns = new ArrayList<>();
            if (arena.getPosition1() != null) spawns.add(arena.getPosition1());
            if (arena.getPosition2() != null) spawns.add(arena.getPosition2());
        }
        return spawnRotation.nextSpread(spawns);
    }

    @Override
    protected void killPlayer(Player player, String deathMessage) {
        PartyFfaRound round = this.getCurrentRound();

        // Use the Match helper method to handle ladder-specific death behavior
        DeathResult result = handleLadderDeath(player);

        switch (result) {
            case TEMPORARY_DEATH:
                // Ladder supports respawning - create temp kill
                asRespawnableLadder().ifPresent(respawnableLadder -> {
                    new TempKillPlayer(round, player, respawnableLadder.getRespawnTime());
                    SoundManager.getInstance()
                            .getSound(SoundType.MATCH_PLAYER_TEMP_DEATH)
                            .play(this.getPeople());
                });
                dev.nandi0813.practice.manager.fight.util.PlayerUtil.clearInventory(player);
                PlayerUtil.healToMaxHealth(player);
                return;

            case ELIMINATED:
                if (isScoringLadder()) {
                    // Scoring ladder (like Boxing) - death doesn't end round
                    return;
                }

                // Standard or respawnable-eliminated death behavior
                this.getCurrentStat(player).end(true);
                SoundManager.getInstance()
                        .getSound(SoundType.MATCH_PLAYER_DEATH)
                        .play(this.getPeople());

                PlayerUtil.setFightPlayer(player, this);

                if (this.isDropInventoryEnabled())
                    addEntityChange(dev.nandi0813.practice.manager.fight.util.PlayerUtil.dropPlayerInventory(player));
                else dev.nandi0813.practice.manager.fight.util.PlayerUtil.clearInventory(player);
                EliminatedTargetsItem.give(player);

                // Send a death notification message
                String playerDieMsg = LanguageManager.getString("MATCH.PARTY-FFA.PLAYER-DIE");
                if (playerDieMsg != null) {
                    this.sendMessage(
                            playerDieMsg
                                    .replace("%player%", player.getName())
                                    .replace(
                                            "%alivePlayers%",
                                            String.valueOf(
                                                    this.getAlivePlayers().size())),
                            true);
                }

                Player winnerPlayer = this.getWinnerPlayer();
                if (winnerPlayer != null) {
                    round.setRoundWinner(winnerPlayer);
                    round.endRound();
                } else {
                    MatchPlayerUtil.hidePlayerPartyGames(player, this.players);
                }
                break;

            case NO_ACTION:
                // Ladder handled everything
                break;
        }
    }

    @Override
    public void removePlayer(Player player, boolean quit) {
        if (!players.contains(player)) return;

        players.remove(player);
        MatchManager.getInstance().getPlayerMatches().remove(player, this);

        // Only process quit logic if the match hasn't ended yet
        // When match status is END or OVER, players are being removed as part of cleanup
        if (quit && !this.status.equals(MatchStatus.END) && !this.status.equals(MatchStatus.OVER)) {
            this.getCurrentStat(player).end(true);

            this.sendMessage(
                    LanguageManager.getString("MATCH.PARTY-FFA.PLAYER-LEFT").replace("%player%", player.getName()),
                    true);

            Player winnerPlayer = this.getWinnerPlayer();
            if (winnerPlayer != null) {
                PartyFfaRound round = this.getCurrentRound();
                round.setRoundWinner(winnerPlayer);
                round.endRound();
            } else if (this.players.isEmpty() || getAlivePlayers().isEmpty()) {
                this.setStatus(MatchStatus.END);
                PartyFfaRound round = this.getCurrentRound();
                round.endRound();
            }
        }

        this.removePlayerFromBelowName(player);

        if (ZonePractice.getInstance().isEnabled() && player.isOnline()) {
            // Set the player inventory to lobby inventory
            InventoryManager.getInstance().setLobbyInventory(player, true);
        }
    }

    @Override
    public boolean isEndMatch() {
        if (this.getStatus().equals(MatchStatus.END)) return true;

        if (this.players.size() <= 1) {
            if (status.equals(MatchStatus.START) || this.players.isEmpty()) this.matchWinner = null;
            else this.matchWinner = this.players.stream().findAny().get();

            return true;
        }

        for (Player player : this.getPlayers()) {
            if (this.getWonRounds(player) == this.winsNeeded) {
                this.matchWinner = player;
                return true;
            }
        }

        return false;
    }

    public Player getWinnerPlayer() {
        Player winnerPlayer = null;
        for (Player player : this.players) {
            Statistic statistic = this.getCurrentStat(player);
            if (!statistic.isSet()) {
                if (winnerPlayer == null) winnerPlayer = statistic.getPlayer();
                else return null;
            }
        }
        return winnerPlayer;
    }

    public List<Player> getAlivePlayers() {
        List<Player> alivePlayers = new ArrayList<>();

        for (Player player : this.players) {
            Statistic statistic = this.getCurrentStat(player);
            if (statistic == null || !statistic.isSet()) alivePlayers.add(player);
        }

        return alivePlayers;
    }

    public Player getTopPlayer(int rank) {
        Map<Player, Integer> wonRounds = new HashMap<>();
        for (Player player : this.players) wonRounds.put(player, this.getWonRounds(player));

        if (wonRounds.size() < rank) return null;

        return new ArrayList<>(PlayerUtil.sortByValue(wonRounds).keySet()).get(rank - 1);
    }
}

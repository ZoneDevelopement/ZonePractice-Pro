package dev.nandi0813.practice.manager.fight.match;

import static dev.nandi0813.practice.manager.fight.util.PlayerUtil.isPlayerStuck;

import dev.nandi0813.api.Enum.FightType;
import dev.nandi0813.api.Event.FightDeathEvent;
import dev.nandi0813.api.Event.Match.MatchEndEvent;
import dev.nandi0813.api.Event.Match.MatchStartEvent;
import dev.nandi0813.api.Event.Spectate.End.MatchSpectateEndEvent;
import dev.nandi0813.api.Event.Spectate.Start.MatchSpectateStartEvent;
import dev.nandi0813.api.Interface.RoundInventory;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.api.RoundInventoryImpl;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.ArenaCopy;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.arena.environment.ArenaEnvironment;
import dev.nandi0813.practice.manager.arena.gate.GateController;
import dev.nandi0813.practice.manager.arena.util.ArenaChunkTickets;
import dev.nandi0813.practice.manager.arena.util.ChunkLease;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.duel.DuelSettings;
import dev.nandi0813.practice.manager.fight.border.BorderHost;
import dev.nandi0813.practice.manager.fight.border.BorderSettings;
import dev.nandi0813.practice.manager.fight.match.enums.*;
import dev.nandi0813.practice.manager.fight.match.interfaces.Team;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.match.util.MatchFightPlayer;
import dev.nandi0813.practice.manager.fight.match.util.MatchPreparation;
import dev.nandi0813.practice.manager.fight.match.util.MatchUtil;
import dev.nandi0813.practice.manager.fight.match.util.TeamUtil;
import dev.nandi0813.practice.manager.fight.util.ChangedBlock;
import dev.nandi0813.practice.manager.fight.util.DeathCause;
import dev.nandi0813.practice.manager.fight.util.RollbackTitle;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.guis.MatchStatsGui;
import dev.nandi0813.practice.manager.inventory.Inventory;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.DeathResult;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.RespawnableLadder;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.ScoringLadder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.nametag.NametagManager;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import dev.nandi0813.practice.util.LastAttackerTracker;
import dev.nandi0813.practice.util.PermanentConfig;
import dev.nandi0813.practice.util.StringUtil;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import dev.nandi0813.practice.util.fightmapchange.FightChangeOptimized;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.*;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.BoundingBox;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Getter
public abstract class Match extends BukkitRunnable
        implements Spectatable, dev.nandi0813.api.Interface.Match, BorderHost {

    // Match ID
    protected final String id;
    protected MatchType type;

    // Basic match variables
    protected final NormalArena arena;
    protected final Ladder ladder;
    protected final Cuboid sideBuildLimit;

    @Setter
    private boolean playerSelectedArena = false;

    @Setter
    private boolean statsEnabled = true;

    @Setter
    private boolean replayEnabled = true;

    protected DuelSettings duelSettings = DuelSettings.empty();

    // Duration
    protected int duration = 0;

    // Round
    protected final int winsNeeded;
    protected final Map<Integer, Round> rounds = new java.util.concurrent.ConcurrentHashMap<>();

    // Player variables
    protected final Map<Player, MatchFightPlayer> matchPlayers = new HashMap<>();
    private final Set<UUID> originalFighters = new HashSet<>();
    protected final List<Player> players; // List of the in game players
    protected final Map<UUID, MatchStatsGui> matchStatsGuis = new HashMap<>();

    // Spectator variables
    @Setter
    private boolean allowSpectators = true;

    protected final List<Player> spectators = new ArrayList<>(); // List of the spectators

    // Fight change
    private final FightChangeOptimized fightChange;

    private final GateController gateController;

    // Spawn and spectator chunks, held from the start until the arena is free again.
    private ChunkLease arenaLease;
    private boolean humanStartHeld;

    // A failed rollback keeps the arena out of rotation; the match then only finishes.
    private boolean arenaQuarantined;

    @Getter
    private boolean ending;

    /** Tracks the last player that dealt damage to another player, for void-kill attribution. */
    private final LastAttackerTracker lastAttackerTracker = new LastAttackerTracker();
    /** Tracks whether a player's last registered death in this match was void-related. */
    private final Map<UUID, Boolean> lastDeathWasVoid = new HashMap<>();

    /** True while the arena is being rolled back between rounds — players are frozen. */
    @Getter
    private boolean rollingBack = false;

    @Setter
    protected MatchStatus status;

    protected Match(final Ladder ladder, final Arena arena, final List<Player> players, final int winsNeeded) {
        this(ladder, resolveArena(ladder, arena), players, winsNeeded, null);
    }

    private static NormalArena resolveArena(Ladder ladder, Arena arena) {
        NormalArena resolvedArena = arena != null ? arena.getAvailableArena(ladder) : null;
        if (resolvedArena == null) {
            String ladderName = ladder != null ? ladder.getName() : "unknown";
            String arenaName = arena != null ? arena.getName() : "null";
            throw new IllegalStateException(
                    "Cannot create match without available arena (ladder=" + ladderName + ", arena=" + arenaName + ")");
        }
        return resolvedArena;
    }

    protected Match(
            final Ladder ladder,
            final NormalArena arena,
            final List<Player> players,
            final int winsNeeded,
            final MatchType type) {
        this.id = MatchUtil.getMatchID();
        if (arena == null || arena.getCuboid() == null)
            throw new IllegalStateException("Cannot create match without arena cuboid");
        this.arena = arena;
        this.ladder = ladder;
        this.winsNeeded = winsNeeded;
        this.type = type;
        this.players = new ArrayList<>(players);
        this.fightChange = new FightChangeOptimized(this);
        for (Player player : players) {
            this.matchPlayers.put(player, new MatchFightPlayer(player, this));
            this.originalFighters.add(player.getUniqueId());
            if (type != MatchType.BOT) this.addPlayerToBelowName(player);
        }
        this.gateController = new GateController(this);

        Arena mainArena = arena instanceof Arena arenaInstance
                ? arenaInstance
                : arena instanceof ArenaCopy arenaCopy ? arenaCopy.getMainArena() : null;
        if (mainArena != null && mainArena.getSideBuildLimit() > 0)
            this.sideBuildLimit =
                    MatchUtil.getSideBuildLimitCube(this.arena.getCuboid().clone(), mainArena.getSideBuildLimit());
        else this.sideBuildLimit = null;
    }

    public void startMatch() {
        var botManager = ZonePractice.getInstance().getBotManager();
        boolean botOwnsParticipant = botManager != null
                && players.stream().anyMatch(player -> botManager.getMatch(player.getUniqueId()) != null);
        if (botOwnsParticipant || !ArenaManager.getInstance().beginHumanStart(arena)) {
            failStart("COMMAND.DUEL.NO-AVAILABLE-ARENA");
            return;
        }
        humanStartHeld = true;
        prepareArena();
        MatchPreparation.prepare(this);
    }

    /** Reserves the arena and starts loading its spawn chunks. startMatch() calls it; callers may call it earlier. */
    public void prepareArena() {
        if (arenaLease != null) return;
        if (ladder.isBuild()) arena.setAvailable(false);
        List<Location> destinations = new ArrayList<>(arena.getStandingLocations());
        destinations.add(arena.getSpectatorLocation());
        arenaLease = ChunkLease.around(destinations, 1, ArenaChunkTickets.Priority.START);
    }

    /** Drops the reservation and chunks of a match that will not start. */
    public void cancelPreparation() {
        if (arenaLease == null) return;
        if (ladder.isBuild()) arena.setAvailable(true);
        releaseArenaLease();
    }

    public boolean isArenaReady() {
        return arenaLease == null || arenaLease.isLoaded();
    }

    /** Runs the start once the arena chunks are loaded. Called by MatchPreparation on the main thread. */
    public void beginStart() {
        boolean started = false;
        try {
            if (!participantsReady()) {
                failStart("MATCH.START-CANCELLED");
                return;
            }

            MatchStartEvent matchStartEvent = new MatchStartEvent(this);
            Bukkit.getPluginManager().callEvent(matchStartEvent);
            if (matchStartEvent.isCancelled()) {
                failStart(null);
                return;
            }

            for (Player player : this.players) {
                Profile profile = ProfileManager.getInstance().getProfile(player);

                profile.setStatus(ProfileStatus.MATCH);

                if (!profile.isAllowSpectate() && this.allowSpectators) {
                    this.allowSpectators = false;
                }

                PlayerUtil.setFightPlayer(player, this);
                ArenaEnvironment.apply(
                        player,
                        this.arena,
                        duelSettings.getMatchTime(),
                        duelSettings.getWeather(),
                        duelSettings.getLocatorBar());

                for (Player online : Bukkit.getOnlinePlayers()) {
                    if (!this.players.contains(online)) {
                        PlayerHider.getInstance().hidePlayer(player, online, false);
                        PlayerHider.getInstance().hidePlayer(online, player);
                    }
                }

                this.entityVanish(player);
            }

            this.status = MatchStatus.START;
            this.startNextRound();
            this.runTaskTimerAsynchronously(ZonePractice.getInstance(), 0, 20L);
            started = true;
        } catch (RuntimeException failure) {
            ZonePractice.getInstance()
                    .getLogger()
                    .log(java.util.logging.Level.SEVERE, "Match " + getId() + " failed to start", failure);
            failStart("MATCH.START-CANCELLED");
        } finally {
            releaseHumanStart();
        }
        if (started) afterStart();
    }

    /** Hook for subclasses, run after a successful start. */
    protected void afterStart() {}

    public void failArenaLoad() {
        failStart("MATCH.ARENA-LOAD-TIMEOUT");
    }

    private boolean participantsReady() {
        for (Player player : players) {
            if (!player.isOnline()) return false;
            Profile profile = ProfileManager.getInstance().getProfile(player);
            if (profile == null) return false;
            switch (profile.getStatus()) {
                case OFFLINE, MATCH, FFA, EVENT -> {
                    return false;
                }
                default -> {}
            }
        }
        return true;
    }

    private void failStart(@Nullable String messageKey) {
        status = MatchStatus.OVER;
        MatchPreparation.cancel(this);
        cancelPreparation();
        releaseHumanStart();
        var botManager = ZonePractice.getInstance().getBotManager();
        String message = messageKey == null ? null : LanguageManager.getString(messageKey);
        for (Player player : players) {
            if (message != null && player.isOnline()) Common.sendMMMessage(player, message);
            Profile profile = ProfileManager.getInstance().getProfile(player);
            if (player.isOnline()
                    && profile != null
                    && (profile.getStatus() == ProfileStatus.QUEUE || profile.getStatus() == ProfileStatus.MATCH)) {
                // Still in QUEUE (or MATCH if the start threw) — back to the lobby.
                InventoryManager.getInstance().setLobbyInventory(player, true);
                profile.setStatus(ProfileStatus.LOBBY);
            }
            if (botManager == null || botManager.getMatch(player.getUniqueId()) == null)
                removePlayerFromBelowName(player);
        }
        for (Party party : PartyManager.getInstance().getParties()) {
            if (party.getMatch() == this) party.setMatch(null);
        }
        // MatchStartEvent listeners may already have registered this match (see MatchLifecycleListener).
        MatchManager.getInstance().getLiveMatches().remove(this);
        MatchManager.getInstance().getMatches().remove(getId(), this);
        for (Player player : players)
            MatchManager.getInstance().getPlayerMatches().remove(player, this);
        SpectatorManager.getInstance().getSpectatorMenuGui().update();
    }

    private void releaseHumanStart() {
        if (!humanStartHeld) return;
        humanStartHeld = false;
        ArenaManager.getInstance().endHumanStart(arena);
    }

    private void releaseArenaLease() {
        if (arenaLease == null) return;
        arenaLease.release();
        arenaLease = null;
    }

    public void sendMessage(String message, boolean spectator) {
        Common.sendMessage(players, spectators, message, spectator);
    }

    public void entityVanish(Player player) {
        if (!ladder.isBuild()) {
            if (players.contains(player)) {
                for (Entity entity : arena.getCuboid().getEntities()) {
                    if (!(entity instanceof Player)) {
                        ZonePractice.getEntityHider().hideEntity(player, entity);
                    }
                }
            } else if (spectators.contains(player)) {
                for (Entity entity : arena.getCuboid().getEntities()) {
                    if (!(entity instanceof Player)) {
                        if (fightChange.containsEntity(entity))
                            ZonePractice.getEntityHider().showEntity(player, entity);
                        else ZonePractice.getEntityHider().hideEntity(player, entity);
                    }
                }
            }
        }
    }

    public abstract void startNextRound();

    public abstract Round getCurrentRound();

    public abstract int getWonRounds(Player player);

    public abstract void teleportPlayer(Player player);

    /**
     * Records that {@code attacker} last hit {@code victim}.
     * Called from damage listeners so void deaths can be attributed correctly.
     */
    public void recordAttack(Player victim, Player attacker) {
        lastAttackerTracker.recordAttack(victim, attacker);
    }

    /**
     * Returns the last player who hit {@code victim} within the expiry window,
     * or {@code null} if there is none.
     */
    public @Nullable Player getLastAttacker(Player victim) {
        return lastAttackerTracker.getLastAttacker(victim, players);
    }

    public boolean wasLastDeathVoid(Player player) {
        return lastDeathWasVoid.getOrDefault(player.getUniqueId(), false);
    }

    public void clearRoundDeathCauses() {
        lastDeathWasVoid.clear();
    }

    private static boolean isVoidDeathMessage(String deathMessage) {
        if (deathMessage == null) {
            return false;
        }

        if (deathMessage.equals(DeathCause.VOID.getMessage())) {
            return true;
        }

        String voidByPlayerPattern = DeathCause.VOID_BY_PLAYER.getMessage();
        if (voidByPlayerPattern == null) {
            return false;
        }

        int placeholderIndex = voidByPlayerPattern.indexOf("%killer%");
        if (placeholderIndex < 0) {
            return deathMessage.equals(voidByPlayerPattern);
        }

        String prefix = voidByPlayerPattern.substring(0, placeholderIndex);
        String suffix = voidByPlayerPattern.substring(placeholderIndex + "%killer%".length());
        return deathMessage.startsWith(prefix) && deathMessage.endsWith(suffix);
    }

    public void killPlayer(Player player, Player killer, String deathMessage) {
        if (this.getCurrentStat(player).isSet()) return;

        boolean voidDeath = isVoidDeathMessage(deathMessage);

        // If no explicit killer and the death message is the plain void message,
        // check whether a recent attacker should be credited instead.
        if (killer == null) {
            Player lastAttacker = getLastAttacker(player);
            if (lastAttacker != null
                    && !lastAttacker.equals(player)
                    && deathMessage != null
                    && deathMessage.equals(dev.nandi0813.practice.manager.fight.util.DeathCause.VOID.getMessage())) {
                killer = lastAttacker;
                voidDeath = true;
                deathMessage = dev.nandi0813.practice.manager.fight.util.DeathCause.VOID_BY_PLAYER
                        .getMessage()
                        .replace("%killer%", killer.getName());
            }
        }

        lastDeathWasVoid.put(player.getUniqueId(), voidDeath);

        deathMessage = TeamUtil.replaceTeamNames(
                (deathMessage != null ? deathMessage : ""),
                player,
                this instanceof Team team ? team.getTeam(player) : TeamEnum.FFA);
        matchPlayers.get(player).die(deathMessage, this.getCurrentStat(player));

        if (ladder instanceof NormalLadder && isStatsEnabled()) {
            if (killer != null) {
                Profile killerProfile = matchPlayers.get(killer).getProfile();
                killerProfile.getStats().getLadderStat((NormalLadder) ladder).increaseKills();
            }
            Profile deadProfile = matchPlayers.get(player).getProfile();
            deadProfile.getStats().getLadderStat((NormalLadder) ladder).increaseDeaths();
        }

        playDeathEffect(killer, player);

        if (this.isSiphonEnabled()
                && killer != null
                && !killer.equals(player)
                && killer.isOnline()
                && !killer.isDead()
                && this.players.contains(killer)) {
            PlayerUtil.healToMaxHealth(killer);
            killer.setFoodLevel(20);
            killer.setSaturation(20.0F);
        }

        Player apiKiller = killer != null && !killer.equals(player) ? killer : null;
        Bukkit.getPluginManager()
                .callEvent(
                        new FightDeathEvent(player, apiKiller, FightType.MATCH, this, ladder.getName(), deathMessage));

        killPlayer(player, deathMessage);
        NametagManager.getInstance().preserveTabListName(player);
    }

    private void playDeathEffect(Player killer, Player victim) {
        if (killer == null || victim == null) return;

        Profile killerProfile = matchPlayers.containsKey(killer)
                ? matchPlayers.get(killer).getProfile()
                : ProfileManager.getInstance().getProfile(killer);

        Common.playDeathEffect(killerProfile, victim.getLocation(), getPeople());
    }

    protected abstract void killPlayer(Player player, String deathMessage);

    public abstract void removePlayer(Player player, boolean quit);

    public abstract Object getMatchWinner();

    public abstract boolean isEndMatch();

    public void endMatch() {
        ending = true;
        if (ZonePractice.getInstance().isEnabled()) {
            Round round = this.getCurrentRound();
            if (!round.getRoundStatus().equals(RoundStatus.END)) {
                this.getCurrentRound().endRound();
            }
        }

        Round lastRound = this.getCurrentRound();
        if (lastRound != null) lastRound.stopBorder();

        Bukkit.getPluginManager().callEvent(new MatchEndEvent(this));

        for (Player player : new ArrayList<>(players)) removePlayer(player, false);

        for (Player spectator : new ArrayList<>(spectators)) removeSpectator(spectator);

        this.gateController.stop();

        // Reset the arena and only make it reusable after rollback completes.
        // Also defer live-match removal to the rollback callback so block event listeners
        // can still resolve this match via cuboid lookup during the multi-tick rollback,
        // preventing untracked block changes from leaking into the next match.
        resetMap(() -> {
            MatchManager.getInstance().getLiveMatches().remove(this);
            // A lookup during the rollback can map a player to this match again.
            MatchManager.getInstance().getPlayerMatches().values().removeIf(match -> match == this);
            if (!arenaQuarantined) this.arena.setAvailable(true);
            releaseArenaLease();
        });

        this.cancel();

        initMatchStatsGuis();

        // Availability is flipped in the reset callback above.
    }

    /** Builds the /matchinv inventories after every round; safe to call more than once. */
    public void initMatchStatsGuis() {
        if (!ZonePractice.getInstance().isEnabled()) return;

        Round firstRound = rounds.get(1);
        if (firstRound == null) return;

        for (UUID uuid : firstRound.getStatistics().keySet()) {
            matchStatsGuis
                    .computeIfAbsent(uuid, id -> new MatchStatsGui(this, id))
                    .update();
        }
    }

    /** Sends the clickable /matchinv line for a finished round; skipped when the language text is empty. */
    public void sendRoundInventories(int roundNumber) {
        String message = LanguageManager.getString("MATCH.ROUND-INVENTORIES.MESSAGE");
        if (message == null || message.isBlank()) return;
        String format = LanguageManager.getString("MATCH.ROUND-INVENTORIES.PLAYER-FORMAT");
        String separator = LanguageManager.getString("MATCH.ROUND-INVENTORIES.SEPARATOR");
        List<String> entries = new ArrayList<>();
        for (Map.Entry<UUID, MatchStatsGui> entry : matchStatsGuis.entrySet()) {
            if (!entry.getValue().getGui().containsKey(roundNumber)) continue;
            String name = Bukkit.getOfflinePlayer(entry.getKey()).getName();
            if (name == null) continue;
            entries.add(format.replace("%matchId%", id)
                    .replace("%uuid%", entry.getKey().toString())
                    .replace("%round%", String.valueOf(roundNumber))
                    .replace("%player%", name));
        }
        if (entries.isEmpty()) return;
        sendMessage(
                message.replace("%round%", String.valueOf(roundNumber))
                        .replace("%players%", String.join(separator, entries)),
                true);
    }

    /*
     * Statistics methods
     */
    public Statistic getCurrentStat(Player player) {
        Round currentRound = this.getCurrentRound();
        if (currentRound == null) return null;
        return currentRound
                .getStatistics()
                .getOrDefault(ProfileManager.getInstance().getUuids().get(player), null);
    }

    /**
     * Players placing blocks on a spawn must not trap the next spawn, so it is raised (up to 10 blocks) until free.
     */
    public static Location freeSpawn(Location spawn) {
        Location loc = spawn.clone();
        for (int i = 0; i <= 10; i++) {
            if (loc.getBlock().isPassable()
                    && loc.clone().add(0, 1, 0).getBlock().isPassable()) return loc;
            loc.add(0, 1, 0);
        }
        return spawn;
    }

    /*
     * Ladder behavior helper methods
     * These methods provide convenient access to ladder-specific behaviors
     * through the new interface system.
     */

    /**
     * Checks if the current ladder supports player respawning.
     *
     * @return true if the ladder implements RespawnableLadder
     */
    public boolean isRespawnableLadder() {
        return ladder instanceof RespawnableLadder;
    }

    /**
     * Checks if the current ladder has custom scoring mechanics.
     *
     * @return true if the ladder implements ScoringLadder
     */
    public boolean isScoringLadder() {
        return ladder instanceof ScoringLadder;
    }

    /**
     * Gets the ladder as a RespawnableLadder if applicable.
     *
     * @return Optional containing the RespawnableLadder, or empty if not applicable
     */
    public Optional<RespawnableLadder> asRespawnableLadder() {
        return ladder instanceof RespawnableLadder r ? Optional.of(r) : Optional.empty();
    }

    /**
     * Handles player death using the ladder's respawn mechanics.
     * Returns the death result which indicates how the death should be processed.
     *
     * @param player The player who died
     * @return DeathResult indicating the outcome, or ELIMINATED if ladder doesn't support respawning
     */
    public DeathResult handleLadderDeath(Player player) {
        if (ladder instanceof RespawnableLadder respawnableLadder) {
            return respawnableLadder.handlePlayerDeath(player, this, getCurrentRound());
        }
        return DeathResult.ELIMINATED;
    }

    /*
     * Spectator methods
     */
    private final Random random = new Random();

    public void addSpectator(Player player, Player target, boolean teleport, boolean message) {
        if (this.spectators.contains(player)) {
            Common.sendLang(player, "SPECTATE.MATCH.ALREADY-SPECTATING");
            return;
        }

        if (this.originalFighters.contains(player.getUniqueId())) {
            Common.sendLang(player, "SPECTATE.MATCH.OWN-MATCH");
            return;
        }

        if (this.status.equals(MatchStatus.OVER) || this.players.isEmpty()) {
            Common.sendLang(player, "SPECTATE.MATCH.MATCH-ENDED");
            return;
        }

        if (!isAllowSpectators() && !player.hasPermission("zpp.bypass.spectate")) {
            Common.sendLang(player, "SPECTATE.MATCH.CANT-SPECTATE");
            return;
        }

        // If the target is given and the target is not in the match, return
        if (target != null && !this.players.contains(target)) return;

        // Call the match spectate start event
        MatchSpectateStartEvent event = new MatchSpectateStartEvent(player, this);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return;

        // If the spectator was spectating a match, remove.
        Spectatable spectatable = SpectatorManager.getInstance().getSpectators().get(player);
        if (spectatable != null) {
            spectatable.removeSpectator(player);
        }

        this.spectators.add(player);
        SpectatorManager.getInstance().getSpectators().put(player, this);
        this.addPlayerToBelowName(player);

        if (message) {
            sendMessage(
                    LanguageManager.getString("SPECTATE.MATCH.SPECTATE-START").replace("%player%", player.getName()),
                    true);
        }

        entityVanish(player);

        if (target != null) {
            player.teleport(target);
        } else {
            player.teleport(players.get(random.nextInt(players.size())));
        }
        ArenaEnvironment.apply(
                player,
                this.arena,
                duelSettings.getMatchTime(),
                duelSettings.getWeather(),
                duelSettings.getLocatorBar());

        Profile profile = ProfileManager.getInstance().getProfile(player);
        profile.setStatus(ProfileStatus.SPECTATE);

        if (profile.isStaffMode()) {
            InventoryManager.getInstance().setStaffModeInventory(player);
            player.setFlySpeed((float) InventoryManager.STAFF_SPECTATOR_SPEED / 10);
        } else {
            InventoryManager.getInstance().setInventory(player, Inventory.InventoryType.SPECTATE_MATCH);
        }
        if (player.getGameMode() == GameMode.SPECTATOR) Common.sendLang(player, "SPECTATE.MATCH.SPECTATOR-MODE-HINT");

        SpectatorManager.getInstance().getSpectatorMenuGui().update();
    }

    public void removeSpectator(Player player) {
        if (!spectators.contains(player)) return;

        this.spectators.remove(player);
        SpectatorManager.getInstance().getSpectators().remove(player);
        this.removePlayerFromBelowName(player);

        if (!status.equals(MatchStatus.END) && !status.equals(MatchStatus.OVER)) {
            Bukkit.getPluginManager().callEvent(new MatchSpectateEndEvent(player, this));

            SpectatorManager.getInstance().getSpectatorMenuGui().update();
        }

        if (ZonePractice.getInstance().isEnabled() && player.isOnline()) {
            InventoryManager.getInstance().setLobbyInventory(player, true);
        }
    }

    @Override
    public List<Player> getActivePlayerList() {
        return this.players;
    }

    @Override
    public String getMatchId() {
        return id;
    }

    @Override
    public String getLadderName() {
        return ladder.getName();
    }

    @Override
    public String getLadderDisplayName() {
        return ladder.getDisplayName();
    }

    @Override
    public String getArenaName() {
        return arena.getName();
    }

    @Override
    public String getOriginalArenaName() {
        return arena instanceof ArenaCopy copy ? copy.getMainArena().getName() : arena.getName();
    }

    @Override
    public World getArenaWorld() {
        return arena.getCuboid().getWorld();
    }

    @Override
    public BoundingBox getArenaBounds() {
        return arena.getCuboid().toBoundingBox();
    }

    @Override
    public boolean isBuildArena() {
        return ArenaManager.isExclusive(arena);
    }

    @Override
    public List<Player> getBotBodies() {
        return List.of();
    }

    @Override
    public List<Player> getWinners() {
        if (type == MatchType.BOT) return List.of();

        Object winner = getMatchWinner();
        if (winner instanceof Player player) return List.of(player);
        if (winner instanceof TeamEnum winnerTeam && this instanceof Team team)
            return players.stream()
                    .filter(player -> team.getTeam(player) == winnerTeam)
                    .toList();
        return List.of();
    }

    @Override
    public boolean isQueueMatch() {
        return this instanceof Duel duel && duel.isQueuedMatch();
    }

    @Override
    public boolean isRanked() {
        return false; // Duel overrides via its Lombok getter
    }

    @Override
    public dev.nandi0813.api.Enum.MatchType getMatchType() {
        if (type == null) return dev.nandi0813.api.Enum.MatchType.UNKNOWN;

        return switch (type) {
            case DUEL -> dev.nandi0813.api.Enum.MatchType.DUEL;
            case PARTY_FFA -> dev.nandi0813.api.Enum.MatchType.PARTY_FFA;
            case PARTY_SPLIT -> dev.nandi0813.api.Enum.MatchType.PARTY_SPLIT;
            case PARTY_VS_PARTY -> dev.nandi0813.api.Enum.MatchType.PARTY_VS_PARTY;
            case BOT -> dev.nandi0813.api.Enum.MatchType.BOT;
        };
    }

    @Override
    public int getDurationSeconds() {
        return duration;
    }

    @Override
    public int getCurrentRoundNumber() {
        Round round = getCurrentRound();
        return round != null ? round.getRoundNumber() : 0;
    }

    @Override
    public List<RoundInventory> getRoundInventories() {
        List<RoundInventory> inventories = new ArrayList<>();
        for (Round round : new TreeMap<>(rounds).values()) {
            for (Statistic statistic : round.getStatistics().values()) {
                RoundInventory inventory = RoundInventoryImpl.of(round.getRoundNumber(), statistic);
                if (inventory != null) inventories.add(inventory);
            }
        }
        return Collections.unmodifiableList(inventories);
    }

    @Override
    public List<RoundInventory> getRoundInventories(UUID player) {
        List<RoundInventory> inventories = new ArrayList<>();
        for (Round round : new TreeMap<>(rounds).values()) {
            Statistic statistic = round.getStatistics().get(player);
            if (statistic == null) continue;
            RoundInventory inventory = RoundInventoryImpl.of(round.getRoundNumber(), statistic);
            if (inventory != null) inventories.add(inventory);
        }
        return Collections.unmodifiableList(inventories);
    }

    @Override
    public RoundInventory getRoundInventory(UUID player, int round) {
        Round matchRound = rounds.get(round);
        if (matchRound == null) return null;
        Statistic statistic = matchRound.getStatistics().get(player);
        return statistic == null ? null : RoundInventoryImpl.of(round, statistic);
    }

    @Override
    public boolean isBuild() {
        return ladder.isBuild();
    }

    @Override
    public boolean isResetting() {
        return rollingBack && isBuild();
    }

    @Override
    public void addBlockChange(ChangedBlock changedBlock) {
        fightChange.addBlockChange(changedBlock);
    }

    @Override
    public void addEntityChange(Entity entity) {
        fightChange.addEntityChange(entity);

        if (!ladder.isBuild()) {
            for (Player player : MatchManager.getInstance().getHidePlayers(this)) {
                ZonePractice.getEntityHider().hideEntity(player, entity);
            }
        }
    }

    public void addEntityChange(@NotNull List<Entity> entities) {
        for (Entity entity : entities) addEntityChange(entity);
    }

    /**
     * Rolls back the arena and, once every block is restored, fires {@code afterRollback}
     * on the main thread (e.g. to start the next round).
     * <p>
     * While rolling back:
     * <ul>
     *   <li>Every player is teleported to their spawn position and frozen there.</li>
     *   <li>A "rolling back arena" message is sent to all participants.</li>
     * </ul>
     *
     * @param afterRollback called when rollback is complete, or {@code null} to do nothing
     */
    public void resetMap(@Nullable Runnable afterRollback) {
        // A quarantined arena is not rolled back again; the match only finishes.
        if (arenaQuarantined) {
            rollingBack = false;
            if (afterRollback != null) afterRollback.run();
            return;
        }

        // Make sure that the players can safely spawn back to the starting position.
        for (Location location : this.arena.getStandingLocations()) {
            MatchUtil.safePlayerTeleportBlock(location.getBlock().getRelative(BlockFace.DOWN));
        }

        // Teleport every player to their spawn position and freeze them there
        // so they cannot walk around in the arena while it is being regenerated.
        rollingBack = true;
        for (Player player : this.players) {
            teleportPlayer(player);
        }

        if (this.isBuild()) {
            // Inform everyone that they must wait for the arena to regenerate.
            sendMessage(LanguageManager.getString("MATCH.ARENA-ROLLING-BACK"), true);

            for (Player spectator : new ArrayList<>(this.spectators)) {
                spectator.teleport(arena.getSpectatorLocation());
            }
            RollbackTitle.start(fightChange, this::getPeople);
        }

        Runnable onRollbackComplete = () -> {
            if (this.isBuild()) {
                this.teleportStuckSpectatorsAfterRollback();
            }

            rollingBack = false;
            this.gateController.restore();
            if (afterRollback != null) {
                afterRollback.run();
            }
        };

        Runnable onRollbackFailed = () -> {
            rollingBack = false;
            arenaQuarantined = true;
            Common.sendConsoleMMMessage("<red>Arena " + arena.getName()
                    + " could not be rolled back and stays unavailable until the server restarts.");
            // Play must not go on in an arena that was not restored.
            if (ending) {
                if (afterRollback != null) afterRollback.run();
            } else {
                sendMessage(LanguageManager.getString("MATCH.ARENA-RESET-FAILED"), true);
                endMatch();
            }
        };

        if (ZonePractice.getInstance().isEnabled()) {
            Bukkit.getScheduler()
                    .runTaskLater(
                            ZonePractice.getInstance(),
                            () -> fightChange.rollback(
                                    PermanentConfig.MATCH_ROLLBACK_MAX_CHECKS,
                                    PermanentConfig.MATCH_ROLLBACK_MAX_CHANGES,
                                    onRollbackComplete,
                                    onRollbackFailed),
                            2L);
        } else {
            fightChange.rollback(
                    PermanentConfig.MATCH_ROLLBACK_MAX_CHECKS,
                    PermanentConfig.MATCH_ROLLBACK_MAX_CHANGES,
                    onRollbackComplete,
                    onRollbackFailed);
        }
    }

    private void teleportStuckSpectatorsAfterRollback() {
        if (this.spectators.isEmpty()) {
            return;
        }

        for (Player spectator : new ArrayList<>(this.spectators)) {
            if (spectator == null || !spectator.isOnline()) {
                continue;
            }

            if (!isPlayerStuck(spectator)) {
                continue;
            }

            if (!this.players.isEmpty()) {
                spectator.teleport(this.players.get(random.nextInt(this.players.size())));
                continue;
            }

            List<Location> standingLocations = this.arena.getStandingLocations();
            if (!standingLocations.isEmpty()) {
                spectator.teleport(standingLocations.get(random.nextInt(standingLocations.size())));
            } else {
                spectator.teleport(this.arena.getSpectatorLocation());
            }
        }
    }

    public List<Player> getPeople() {
        List<Player> people = new ArrayList<>();
        people.addAll(players);
        people.addAll(spectators);
        return people;
    }

    public void setDuelSettings(@Nullable DuelSettings settings) {
        boolean prevBelowName = isHealthBelowNameEnabled();
        this.duelSettings = settings == null ? DuelSettings.empty() : settings.copy();
        boolean newBelowName = isHealthBelowNameEnabled();

        if (type != MatchType.BOT && prevBelowName != newBelowName) {
            for (Player player : players) {
                if (newBelowName) {
                    MatchManager.getInstance().getBelowNameManager().initForUser(player);
                } else {
                    MatchManager.getInstance().getBelowNameManager().cleanUpForUser(player);
                }
            }
        }
    }

    public boolean isHealthBelowNameEnabled() {
        return duelSettings.resolveHealthIndicator(ladder);
    }

    public boolean isRegenEnabled() {
        return duelSettings.resolveNaturalRegen(ladder);
    }

    public boolean isHungerEnabled() {
        return duelSettings.resolveHungerLoss(ladder);
    }

    public float getEffectiveStartingSaturation() {
        return duelSettings.resolveStartingSaturation();
    }

    public int getEffectiveHearts() {
        return duelSettings.resolveHearts(ladder);
    }

    public boolean isFallDamageEnabled() {
        return duelSettings.resolveFallDamage(ladder);
    }

    public int getEffectiveDamageIncrease() {
        return duelSettings.resolveDamageIncrease();
    }

    public double getEffectiveHitDelay() {
        return duelSettings.resolveHitDelay(ladder);
    }

    public int getEffectiveDamageTicks() {
        return duelSettings.resolveDamageTicks();
    }

    public boolean isWindChargeResetEnabled() {
        return duelSettings.resolveWindChargeReset(ladder);
    }

    public boolean isRemoveEmptyBottlesEnabled() {
        return duelSettings.resolveRemoveEmptyBottles();
    }

    public boolean isSiphonEnabled() {
        return duelSettings.resolveSiphon(ladder, type);
    }

    public GameMode getEffectiveGameMode() {
        return duelSettings.resolveGameMode(ladder);
    }

    public boolean isCraftingEnabled() {
        return duelSettings.resolveCrafting(ladder);
    }

    public boolean isItemDropsEnabled() {
        return duelSettings.resolveItemDrops();
    }

    public boolean isDropInventoryEnabled() {
        return duelSettings.resolveDeathDrops(ladder);
    }

    public boolean isBedExplodeEnabled() {
        return duelSettings.resolveExplosiveBeds(ladder);
    }

    public boolean isTntAutoIgniteEnabled() {
        return duelSettings.resolveTntAutoIgnite(ladder);
    }

    public boolean isResetBuildAfterRoundEnabled() {
        return duelSettings.resolveResetBuildAfterRound(ladder);
    }

    @Override
    public boolean isBreakAllBlocks() {
        return duelSettings.resolveBreakAllBlocks(ladder);
    }

    public boolean isExplosionBreakBlocksEnabled() {
        return duelSettings.resolveExplosionBreakBlocks(ladder);
    }

    public boolean isBlockDropItemsEnabled() {
        return duelSettings.resolveBlockDropItems(ladder);
    }

    public int getEffectiveStartCountdown() {
        return duelSettings.resolveStartCountdown(ladder);
    }

    public int getEffectiveGlowTime() {
        return duelSettings.resolveGlowTime();
    }

    public @Nullable BorderSettings getEffectiveBorderSettings() {
        return duelSettings.resolveBorderSettings(ladder);
    }

    public void addPlayerToBelowName(Player player) {
        if (!this.isHealthBelowNameEnabled()) {
            return;
        }

        MatchManager.getInstance().getBelowNameManager().initForUser(player);
    }

    public void removePlayerFromBelowName(Player player) {
        if (!this.isHealthBelowNameEnabled()) {
            return;
        }

        MatchManager.getInstance().getBelowNameManager().cleanUpForUser(player);
    }

    @Override
    public void run() {
        Round currentRound = this.getCurrentRound();
        if (currentRound != null && currentRound.getRoundStatus().equals(RoundStatus.LIVE)) {
            this.duration++;

            if (ladder instanceof NormalLadder && ladder.getMaxDuration() > 0) {
                if (ladder.getMaxDuration() - 30 == this.duration) {
                    this.sendMessage(LanguageManager.getString("MATCH.MATCH-OVER-IN-30"), true);
                } else if (ladder.getMaxDuration() == this.duration) {
                    Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
                        this.setStatus(MatchStatus.END);
                        this.endMatch();
                    });
                }
            }
        }
    }

    public String getFormattedTime() {
        return StringUtil.formatMillisecondsToMinutes(duration * 1000L);
    }

    @Override
    public GUIItem getSpectatorMenuItem() {
        return GUIFile.getGuiItem("GUIS.SPECTATOR-MENU.ICONS.MATCH-ICON")
                .setMaterial(ladder.getIcon().getType())
                .setDamage(Common.getItemDamage(ladder.getIcon()))
                .replace("%match_id%", id)
                .replace(
                        "%weight_class%",
                        ((this instanceof Duel && ((Duel) this).isRanked())
                                ? WeightClass.RANKED.getName()
                                : WeightClass.UNRANKED.getName()))
                .replace("%match_type%", type.getName(false))
                .replace("%ladder%", ladder.getDisplayName())
                .replace("%arena%", arena.getDisplayName())
                .replace("%round%", String.valueOf(getCurrentRound().getRoundNumber()))
                .replace("%duration%", getCurrentRound().getFormattedTime())
                .replace("%roundDuration%", getCurrentRound().getFormattedTime())
                .replace("%matchDuration%", this.getFormattedTime())
                .replace("%spectators%", String.valueOf(spectators.size()));
    }

    @Override
    public boolean canDisplay() {
        return status == MatchStatus.LIVE && ladder instanceof NormalLadder;
    }

    @Override
    public @Nullable Cuboid getBorderArea() {
        return getCuboid();
    }

    @Override
    public Location getSpectatorLocation() {
        return arena.getSpectatorLocation();
    }

    /** Players still fighting in the current round: not eliminated and not waiting to respawn. */
    public List<Player> getLivingPlayers() {
        List<Player> targets = new ArrayList<>();
        Round round = getCurrentRound();
        if (round == null) return targets;

        for (Player player : players) {
            Statistic statistic = getCurrentStat(player);
            if (statistic != null && statistic.isSet()) continue;
            if (round.getTempKill(player) != null) continue;
            targets.add(player);
        }
        return targets;
    }

    /** Fighters an eliminated player or spectator can teleport to. */
    public List<Player> getSpectatorTargets() {
        return getLivingPlayers();
    }

    @Override
    public Collection<Player> getBorderTargets() {
        return getLivingPlayers();
    }

    @Override
    public Collection<Player> getBorderViewers() {
        return getBorderTargets();
    }

    @Override
    public Cuboid getCuboid() {
        return arena != null ? arena.getCuboid() : null;
    }
}

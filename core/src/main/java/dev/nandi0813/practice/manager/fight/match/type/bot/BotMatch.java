package dev.nandi0813.practice.manager.fight.match.type.bot;

import static dev.nandi0813.practice.util.PermanentConfig.FIGHT_ENTITY;

import dev.nandi0813.api.Event.Match.BotMatchEndEvent;
import dev.nandi0813.api.Event.Match.MatchRoundStartEvent;
import dev.nandi0813.api.Event.Match.MatchStartEvent;
import dev.nandi0813.api.Event.Spectate.End.MatchSpectateEndEvent;
import dev.nandi0813.api.Event.Spectate.Start.MatchSpectateStartEvent;
import dev.nandi0813.api.Interface.BotFightView;
import dev.nandi0813.api.Interface.BotOpponent;
import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.api.Interface.BotProvider;
import dev.nandi0813.api.Interface.BotSetup;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.listener.StatisticListener;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.ArenaCopy;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.bot.BotIdentity;
import dev.nandi0813.practice.manager.bot.BotManager;
import dev.nandi0813.practice.manager.bot.BotPracticeResult;
import dev.nandi0813.practice.manager.fight.border.ShrinkingBorder;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.util.DeleteRunnable;
import dev.nandi0813.practice.manager.fight.match.util.KitUtil;
import dev.nandi0813.practice.manager.fight.match.util.MatchPlayerUtil;
import dev.nandi0813.practice.manager.fight.util.BlockUtil;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.gui.guis.MatchStatsGui;
import dev.nandi0813.practice.manager.inventory.Inventory;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.inventory.inventoryitem.spectatoritems.spectatormodeitems.Match.EliminatedTargetsItem;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.nametag.NametagManager;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.server.sound.SoundEffect;
import dev.nandi0813.practice.manager.server.sound.SoundManager;
import dev.nandi0813.practice.manager.server.sound.SoundType;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;

@Getter
public final class BotMatch extends Match {

    // Upper bound for the lease's async arena load before the match gives up.
    private static final int ARENA_LOAD_TIMEOUT_TICKS = 200;

    public enum State {
        RESERVED,
        SPAWNING,
        COUNTDOWN,
        LIVE,
        ROUND_END,
        RESETTING,
        FINISHING,
        CLOSED
    }

    private enum RoundOutcome {
        HUMAN_WIN,
        BOT_WIN,
        DRAW
    }

    static final class BotSlot {
        final int team; // 0 or 1
        final int index; // 1-based, unique in the match, team 0 slots first
        final UUID statsId; // stable across rounds; statistics and stats GUIs use it
        BotIdentity.Token token; // per round, null between rounds
        BotOpponent actor; // per round, null between rounds and after death
        FightView view; // created in the BotMatch constructor

        BotSlot(int team, int index, UUID statsId) {
            this.team = team;
            this.index = index;
            this.statsId = statsId;
        }
    }

    private final BotManager manager;
    private final Player human;
    private final UUID humanId;
    private final List<Player> humans;
    private final int teamSize;
    private final List<BotSlot> slots;
    private final Set<UUID> pendingDeaths = new HashSet<>();
    private final Set<UUID> deadThisRound = new HashSet<>();
    private final UUID sessionId;
    private final BotProvider provider;
    private final BotOptions options;
    private final int startTimeoutTicks;
    private final int maxDurationSeconds;
    private final NormalLadder normalLadder;
    private State state = State.RESERVED;
    private long generation = 1;
    private BotRound currentRound;
    private int humanWins;
    private int botWins;
    private int ownedTicks;
    private int reservedTick;
    private boolean arenaLoaded;
    private int countdownTicks;
    private int countdownSent = Integer.MIN_VALUE;
    private int roundLiveTicks;
    private int roundEndTicks;
    private long pendingDeathGeneration = -1L;
    private int drawRounds;
    private int totalLiveTicks;
    private int humanHits;
    private int botHits;
    private double humanDamage;
    private double botDamage;
    private boolean startedLive;
    private BotPracticeResult.Reason terminalReason;
    private boolean spawnInProgress;
    private boolean cleanupInProgress;
    private boolean profileChangedToMatch;
    private boolean belowNameInitialized;
    private final Set<UUID> quittingHumans = new HashSet<>();
    private BukkitTask ticker;
    private boolean statisticsExpiryScheduled;

    public BotMatch(
            BotManager manager,
            Player human,
            NormalLadder ladder,
            NormalArena arena,
            UUID sessionId,
            int winsNeeded,
            BotProvider provider,
            BotOptions options,
            int startTimeoutTicks,
            int maxDurationSeconds) {
        this(
                manager,
                List.of(human),
                ladder,
                arena,
                sessionId,
                winsNeeded,
                1,
                provider,
                options,
                startTimeoutTicks,
                maxDurationSeconds);
    }

    public BotMatch(
            BotManager manager,
            List<Player> humans,
            NormalLadder ladder,
            NormalArena arena,
            UUID sessionId,
            int winsNeeded,
            int teamSize,
            BotProvider provider,
            BotOptions options,
            int startTimeoutTicks,
            int maxDurationSeconds) {
        super(ladder, arena, List.copyOf(humans), winsNeeded, MatchType.BOT);
        if (humans.isEmpty() || teamSize < 1 || teamSize > BotSetup.MAX_TEAM_SIZE || humans.size() > teamSize)
            throw new IllegalArgumentException("Invalid bot team setup");
        this.manager = manager;
        this.humans = List.copyOf(humans);
        this.human = this.humans.getFirst();
        this.humanId = human.getUniqueId();
        this.teamSize = teamSize;
        this.normalLadder = ladder;
        this.sessionId = sessionId;
        this.provider = provider;
        this.options = options;
        this.startTimeoutTicks = startTimeoutTicks;
        this.maxDurationSeconds = maxDurationSeconds;
        List<BotSlot> built = new ArrayList<>();
        int index = 1;
        for (int i = 0; i < teamSize - humans.size(); i++) built.add(new BotSlot(0, index++, UUID.randomUUID()));
        for (int i = 0; i < teamSize; i++) built.add(new BotSlot(1, index++, i == 0 ? sessionId : UUID.randomUUID()));
        for (BotSlot slot : built) slot.view = new FightView(slot);
        this.slots = List.copyOf(built);
    }

    @Override
    public void startMatch() {
        BotIdentity.requireMainThread();
        if (state != State.RESERVED || !manager.owns(this)) {
            close(false);
            return;
        }
        startNextRound();
        this.status = MatchStatus.START;
        MatchStartEvent event = new MatchStartEvent(this);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled() || !manager.owns(this) || state != State.RESERVED) {
            close(false);
            return;
        }
        MatchManager matches = MatchManager.getInstance();
        matches.getMatches().put(id, this);
        for (Player player : players) matches.getPlayerMatches().put(player, this);
        if (!matches.getLiveMatches().contains(this)) matches.getLiveMatches().add(this);
        for (Player player : humans) {
            if (ProfileManager.getInstance().getProfile(player) == null) {
                close(false);
                return;
            }
        }
        profileChangedToMatch = true;
        belowNameInitialized = true;
        for (Player player : humans) {
            ProfileManager.getInstance().getProfile(player).setStatus(ProfileStatus.MATCH);
            if (!isOwned()) {
                close(false);
                return;
            }
            addPlayerToBelowName(player);
            if (!isOwned()) {
                close(false);
                return;
            }
            applyTeamNametag(player, 0);
            if (!isOwned()) {
                close(false);
                return;
            }
            PlayerUtil.setFightPlayerImmediately(player, ladder);
            if (!isOwned()) {
                close(false);
                return;
            }
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (!humans.contains(online)) {
                    PlayerHider.getInstance().hidePlayer(player, online, false);
                    PlayerHider.getInstance().hidePlayer(online, player);
                }
            }
            entityVanish(player);
        }
        state = State.SPAWNING;
        reservedTick = ownedTicks;
        ticker = Bukkit.getScheduler().runTaskTimer(ZonePractice.getInstance(), this::run, 1L, 1L);
    }

    @Override
    public void startNextRound() {
        if (!isOwnedOrStarting()) return;
        currentRound = new BotRound(this, rounds.size() + 1);
        rounds.put(currentRound.getRoundNumber(), currentRound);
    }

    public void prepareRound(BotRound round) {
        BotIdentity.requireMainThread();
        if (round != currentRound || !isOwned() || state == State.FINISHING || state == State.CLOSED) return;
        if (!BotManager.isLegalSpawn(arena, arena.getPosition1())
                || !BotManager.isLegalSpawn(arena, arena.getPosition2())) {
            setupFailed("Arena spawn became illegal");
            return;
        }
        deadThisRound.clear();
        clearPendingDeaths();
        spawnInProgress = true;
        BotOpponent spawned = null;
        BotSlot spawning = null;
        try {
            for (Player player : humans) {
                player.setAllowFlight(false);
                player.setFlying(false);
                dev.nandi0813.practice.manager.fight.util.PlayerUtil.setCollidesWithEntities(player, true);
                for (Player other : humans) {
                    if (other != player) PlayerHider.getInstance().showPlayer(other, player);
                }
                Location humanSpawn = arena.getPosition1().clone();
                if (!player.teleport(humanSpawn) || !isOwned()) {
                    if (isOwned()) setupFailed("Human teleport was cancelled");
                    return;
                }
                PlayerUtil.setFightPlayerImmediately(player, ladder);
                if (!isOwned()) return;
                matchPlayers.get(player).setKitChooserOrKit(null);
                if (!isOwned()) return;
                player.addPotionEffects(ladder.getKitData().getEffects());
                if (!isOwned()) return;
                player.getInventory().setHeldItemSlot(0);
                if (!isOwned()) return;
            }
            for (BotSlot slot : slots) {
                spawning = slot;
                spawned = null;
                BotIdentity.Token newToken;
                try {
                    newToken = BotIdentity.reserve(sessionId, UUID.randomUUID(), generation);
                } catch (RuntimeException failure) {
                    setupFailed("Could not reserve bot identity", failure);
                    return;
                }
                slot.token = newToken;
                Location spawn = (slot.team == 0 ? arena.getPosition1() : arena.getPosition2()).clone();
                spawned = provider.spawn(newToken.playerId(), spawn, options);
                if (spawned == null
                        || spawned.getPlayer() == null
                        || !newToken.playerId().equals(spawned.getPlayer().getUniqueId())
                        || Bukkit.getEntity(newToken.playerId()) != spawned.getPlayer()) {
                    if (spawned != null) spawned.remove();
                    spawned = null;
                    setupFailed("Bot provider returned an invalid body");
                    return;
                }
                manager.bodySpawned(newToken.playerId(), this);
                slot.actor = spawned;
                isolateBodies();
                if (state == State.FINISHING || !isOwned()) return;
                Player body = slot.actor.getPlayer();
                PlayerUtil.setFightPlayerImmediately(body, ladder);
                if (!isOwned()) return;
                KitUtil.loadDefaultLadderKit(body, null, ladder);
                if (!isOwned()) return;
                body.addPotionEffects(ladder.getKitData().getEffects());
                if (!isOwned()) return;
                body.getInventory().setHeldItemSlot(0);
                if (!isOwned()) return;
                addPlayerToBelowName(body);
                if (!isOwned()) return;
                applyTeamNametag(body, slot.team);
                if (!isOwned()) return;
                slot.actor.pause();
                if (!isOwned()) return;
                for (Player player : humans) {
                    slot.actor.show(player);
                    if (!isOwned()) return;
                }
                for (Player spectator : new ArrayList<>(spectators)) {
                    if (!spectator.isOnline()
                            || spectator.getWorld() != body.getWorld()
                            || SpectatorManager.getInstance().getSpectators().get(spectator) != this) {
                        removeSpectator(spectator);
                        continue;
                    }
                    slot.actor.show(spectator);
                    if (!isOwned()) return;
                    if (!spectators.contains(spectator)
                            || SpectatorManager.getInstance().getSpectators().get(spectator) != this) continue;
                }
            }
            getGateController().prepare();
            boolean firstRound = round.getRoundNumber() == 1;
            countdownTicks =
                    Math.max(0, ladder.isMultiRoundStartCountdown() || firstRound ? ladder.getStartCountdown() : 0)
                            * 20;
            countdownSent = Integer.MIN_VALUE;
            state = State.COUNTDOWN;
            // Addons rely on this event (replay recording).
            Bukkit.getPluginManager().callEvent(new MatchRoundStartEvent(this, round.getRoundNumber()));
            if (!isOwned()) return;
            if (countdownTicks == 0) enterLive();
        } catch (RuntimeException | Error failure) {
            if (spawned == null
                    && spawning != null
                    && spawning.token != null
                    && Bukkit.getEntity(spawning.token.playerId()) == null) releaseToken(spawning);
            setupFailed("Bot round setup failed", failure);
        } finally {
            spawnInProgress = false;
            if (state == State.FINISHING) {
                if (spawned != null && spawning != null && spawning.actor == null) spawning.actor = spawned;
                retryClose();
            }
        }
    }

    /**
     * Bodies stay collidable, so arrows can hit them; each body only skips collision with
     * the humans and bodies of other bot matches.
     */
    private void isolateBodies() {
        List<UUID> own = fighterIds();
        for (BotMatch other : manager.distinctMatches()) {
            if (other == this) continue;
            List<UUID> theirs = other.fighterIds();
            for (BotOpponent actor : getActors())
                if (actor.getPlayer() != null)
                    actor.getPlayer().getCollidableExemptions().addAll(theirs);
            for (BotOpponent actor : other.getActors())
                if (actor.getPlayer() != null)
                    actor.getPlayer().getCollidableExemptions().addAll(own);
        }
    }

    private List<UUID> fighterIds() {
        List<UUID> ids = new ArrayList<>();
        for (Player human : humans) ids.add(human.getUniqueId());
        for (BotOpponent actor : getActors())
            if (actor.getPlayer() != null) ids.add(actor.getPlayer().getUniqueId());
        return ids;
    }

    /** Exclusive arenas (build copies) belong to this match alone, so loose drops can be swept. */
    private void clearFloorItems() {
        if (!ArenaManager.isExclusive(arena)) return;
        Cuboid cuboid = arena.getCuboid();
        for (Entity entity : cuboid.getEntities())
            if (entity instanceof Item && cuboid.contains(entity.getLocation())) entity.remove();
    }

    /** Knockback and explosions move bodies without a move event, so the static border pulls them back. */
    private void clampBodiesToBorder() {
        ShrinkingBorder border = currentRound == null ? null : currentRound.getBorder();
        if (border == null) return;
        for (BotSlot slot : slots) {
            Player body = slot.actor == null ? null : slot.actor.getPlayer();
            if (body == null || deadThisRound.contains(body.getUniqueId())) continue;
            Location clamped = border.clampInside(body.getLocation());
            if (clamped == null) continue;
            body.teleport(clamped);
            body.setVelocity(body.getVelocity().setX(0).setZ(0));
        }
    }

    /** Colors nametags like Party Split teams, so teammates and enemies read apart in team bot matches. */
    private void applyTeamNametag(Player player, int team) {
        if (teamSize == 1) return;
        TeamEnum teamEnum = team == 0 ? TeamEnum.TEAM1 : TeamEnum.TEAM2;
        NametagManager.getInstance()
                .setNametag(
                        player,
                        teamEnum.getPrefix(),
                        teamEnum.getNameColor(),
                        teamEnum.getSuffix(),
                        teamEnum == TeamEnum.TEAM1 ? 20 : 21);
    }

    private void enterLive() {
        if (!isOwned() || currentRound == null) return;
        getGateController().open();
        if (getGateController().isOpening()) return;
        state = State.LIVE;
        startedLive = true;
        status = MatchStatus.LIVE;
        currentRound.setRoundStatus(RoundStatus.LIVE);
        currentRound.startBorder();
        roundLiveTicks = 0;
        SpectatorManager.getInstance().getSpectatorMenuGui().update();
        sendLanguage("LIVE", Map.of());
        SoundEffect startSound = SoundManager.getInstance().getSound(SoundType.MATCH_STARTED);
        if (startSound != null) startSound.play(getPeople());
    }

    @Override
    public void run() {
        BotIdentity.requireMainThread();
        try {
            runOwnedTick();
        } catch (RuntimeException | LinkageError failure) {
            ZonePractice.getInstance().getLogger().log(Level.SEVERE, "Bot match tick failed.", failure);
            try {
                if (isOwned()) sendLanguage("FAILED", Map.of());
            } catch (RuntimeException | LinkageError messageFailure) {
                failure.addSuppressed(messageFailure);
            } finally {
                close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
            }
        }
    }

    private void runOwnedTick() {
        if (state == State.FINISHING) {
            retryClose();
            return;
        }
        if (state == State.CLOSED || state == State.RESERVED) return;
        if (!validOwnedState()) {
            close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
            return;
        }
        ownedTicks++;
        if (ownedTicks > maxDurationSeconds * 20) {
            try {
                sendLanguage("TIMEOUT", Map.of());
            } finally {
                close(false, BotPracticeResult.Reason.TIMEOUT);
            }
            return;
        }
        switch (state) {
            case SPAWNING -> {
                // Players stay in the lobby until the lease has loaded the whole arena.
                if (!arenaLoaded) {
                    if (!ArenaManager.leaseChunksLoaded(arena)) {
                        if (ownedTicks - reservedTick > ARENA_LOAD_TIMEOUT_TICKS) {
                            try {
                                sendLanguage("TIMEOUT", Map.of());
                            } finally {
                                close(false, BotPracticeResult.Reason.TIMEOUT);
                            }
                        }
                        return;
                    }
                    arenaLoaded = true;
                    reservedTick = ownedTicks;
                }
                if (ownedTicks - reservedTick > startTimeoutTicks) {
                    try {
                        sendLanguage("TIMEOUT", Map.of());
                    } finally {
                        close(false, BotPracticeResult.Reason.TIMEOUT);
                    }
                    return;
                }
                currentRound.startRound();
            }
            case COUNTDOWN -> {
                if (slots.stream().anyMatch(slot -> slot.actor == null)) {
                    close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
                    return;
                }
                for (BotSlot slot : slots) slot.actor.tick(slot.view);
                if (countdownTicks > 0) {
                    countdownTicks--;
                    int seconds = (countdownTicks + 19) / 20;
                    if (seconds > 0 && seconds != countdownSent) {
                        countdownSent = seconds;
                        sendLanguage("COUNTDOWN", Map.of("%seconds%", String.valueOf(seconds)));
                        SoundEffect countdownSound =
                                SoundManager.getInstance().getSound(SoundType.MATCH_START_COUNTDOWN);
                        if (countdownSound != null) countdownSound.play(getPeople());
                        getGateController().refresh();
                    }
                }
                if (countdownTicks == 0) enterLive();
            }
            case LIVE -> {
                if (pendingDeathGeneration == generation && !pendingDeaths.isEmpty()) pauseActors();
                else {
                    for (BotSlot slot : slots) {
                        if (slot.actor != null) slot.actor.tick(slot.view);
                    }
                }
                clampBodiesToBorder();
                roundLiveTicks++;
                totalLiveTicks++;
                if (roundLiveTicks % 20 == 0) {
                    duration++;
                    currentRound.run();
                }
            }
            case ROUND_END -> {
                for (BotSlot slot : slots) {
                    if (slot.actor != null) slot.actor.idle();
                }
                if (--roundEndTicks <= 0) {
                    if (humanWins >= winsNeeded || botWins >= winsNeeded) {
                        close(
                                false,
                                humanWins >= winsNeeded
                                        ? BotPracticeResult.Reason.HUMAN_WIN
                                        : BotPracticeResult.Reason.BOT_WIN);
                    } else {
                        state = State.RESETTING;
                        resetForNextRound();
                    }
                }
            }
            case RESETTING -> resetForNextRound();
            default -> {}
        }
    }

    private boolean validOwnedState() {
        if (!isOwned()) return false;
        for (Player player : humans) {
            if (!player.isOnline()) return false;
            Profile profile = ProfileManager.getInstance().getProfiles().get(player.getUniqueId());
            if (profile == null || profile.getStatus() != ProfileStatus.MATCH) return false;
        }
        if (Bukkit.getWorld(arena.getCuboid().getWorld().getUID()) == null
                || normalLadder.isFrozen()
                || !normalLadder.isEnabled()) return false;
        Arena main = mainArena();
        if (main == null || !main.isEnabled() || main.isFrozen()) return false;
        if (state != State.LIVE
                && state != State.ROUND_END
                && (!BotManager.isLegalSpawn(arena, arena.getPosition1())
                        || !BotManager.isLegalSpawn(arena, arena.getPosition2()))) return false;
        for (BotSlot slot : slots) {
            if (slot.actor != null
                    && (slot.token == null
                            || !slot.actor.getPlayer().isValid()
                            || !BotIdentity.owns(slot.token)
                            || Bukkit.getEntity(slot.token.playerId()) != slot.actor.getPlayer())) return false;
        }
        return state == State.SPAWNING
                || state == State.LIVE
                || state == State.ROUND_END
                || slots.stream().allMatch(slot -> slot.actor != null);
    }

    private Arena mainArena() {
        return arena instanceof Arena value ? value : arena instanceof ArenaCopy copy ? copy.getMainArena() : null;
    }

    private void resetForNextRound() {
        if (!isOwned() || cleanupInProgress) return;
        cleanupInProgress = true;
        boolean failed = false;
        try {
            generation++;
            clearPendingDeaths();
            removeAllSlotBodies();
            deadThisRound.clear();
            getFightChange().rollbackOwnedChangesNow();
            clearFloorItems();
            if (!isOwned()) return;
            if (currentRound != null) currentRound.stopBorder();
            currentRound = new BotRound(this, rounds.size() + 1);
            rounds.put(currentRound.getRoundNumber(), currentRound);
            state = State.SPAWNING;
            reservedTick = ownedTicks;
        } catch (RuntimeException | Error failure) {
            ZonePractice.getInstance()
                    .getLogger()
                    .log(Level.SEVERE, "Bot round reset failed; retaining arena lease.", failure);
            failed = true;
        } finally {
            cleanupInProgress = false;
            if (state == State.FINISHING) retryClose();
        }
        if (failed) close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
    }

    public boolean finishRound(boolean humanWon) {
        return finishRound(humanWon ? RoundOutcome.HUMAN_WIN : RoundOutcome.BOT_WIN);
    }

    private boolean finishRound(RoundOutcome outcome) {
        BotIdentity.requireMainThread();
        if (state != State.LIVE || !isOwned()) return false;
        state = State.ROUND_END;
        clearPendingDeaths();
        currentRound.setRoundStatus(RoundStatus.END);
        boolean team0Lost = outcome != RoundOutcome.HUMAN_WIN;
        boolean team1Lost = outcome != RoundOutcome.BOT_WIN;
        Set<UUID> dead = new HashSet<>();
        for (Player player : humans) {
            UUID profileId = ProfileManager.getInstance().getUuids().get(player);
            if (profileId != null && (team0Lost || deadThisRound.contains(player.getUniqueId()))) dead.add(profileId);
        }
        for (BotSlot slot : slots) {
            if ((slot.team == 0 ? team0Lost : team1Lost)
                    || slot.actor == null
                    || deadThisRound.contains(slot.actor.getPlayer().getUniqueId())) dead.add(slot.statsId);
        }
        currentRound.closeStatistics(dead);
        switch (outcome) {
            case HUMAN_WIN -> humanWins++;
            case BOT_WIN -> botWins++;
            case DRAW -> drawRounds++;
        }
        status = MatchStatus.END;
        initMatchStatsGuis();
        pauseActors();
        sendLanguage(outcome == RoundOutcome.DRAW ? "ROUND-DRAW" : "ROUND-END", scoreTokens());
        if (teamSize == 1 && humans.size() == 1) {
            BotSlot slot = slots.getFirst();
            UUID humanUuid = ProfileManager.getInstance().getUuids().get(human);
            MatchStatsGui humanGui = matchStatsGuis.get(humanUuid);
            MatchStatsGui botGui = matchStatsGuis.get(slot.statsId);
            if (humanGui != null
                    && botGui != null
                    && humanGui.getGui().containsKey(currentRound.getRoundNumber())
                    && botGui.getGui().containsKey(currentRound.getRoundNumber())) {
                sendLanguage(
                        "ROUND-INVENTORIES",
                        Map.of(
                                "%matchId%", id.toString(),
                                "%human_uuid%", humanUuid.toString(),
                                "%bot_uuid%", slot.statsId.toString(),
                                "%round%", String.valueOf(currentRound.getRoundNumber()),
                                "%human%", human.getName(),
                                "%bot%", getBotName(slot)));
            }
        }
        roundEndTicks = Math.clamp(ladder.getRoundEndDelay(), 0, 30) * 20;
        return true;
    }

    private void clearPendingDeaths() {
        pendingDeaths.clear();
        pendingDeathGeneration = -1L;
    }

    private void pauseActors() {
        for (BotSlot slot : slots) {
            if (slot.actor != null) slot.actor.pause();
        }
    }

    @Override
    public void initMatchStatsGuis() {
        if (!ZonePractice.getInstance().isEnabled()
                || currentRound == null
                || currentRound.getRoundStatus() != RoundStatus.END) return;
        for (Player player : humans) {
            UUID uuid = ProfileManager.getInstance().getUuids().get(player);
            if (uuid == null) continue;
            if (!hasStatistic(currentRound.getStatistics().get(uuid))) continue;
            matchStatsGuis.computeIfAbsent(uuid, key -> new MatchStatsGui(this, key, player.getName()));
            matchStatsGuis.get(uuid).update();
        }
        for (BotSlot slot : slots) {
            if (!hasStatistic(currentRound.getStatistics().get(slot.statsId))) continue;
            matchStatsGuis.computeIfAbsent(slot.statsId, key -> new MatchStatsGui(this, key, getBotName(slot)));
            matchStatsGuis.get(slot.statsId).update();
        }
    }

    private static boolean hasStatistic(Statistic statistic) {
        return statistic != null && statistic.isSet() && statistic.getEndInventory() != null;
    }

    public void recordAcceptedDamage(UUID attackerId, double amount) {
        BotIdentity.requireMainThread();
        if (state != State.LIVE || !isOwned() || attackerId == null || !Double.isFinite(amount) || amount <= 0.0)
            return;
        int team = teamOf(attackerId);
        if (team == 0) {
            humanHits++;
            humanDamage += Math.min(Double.MAX_VALUE - humanDamage, amount);
        } else if (team == 1 && ownsLiveBody(attackerId)) {
            botHits++;
            botDamage += Math.min(Double.MAX_VALUE - botDamage, amount);
        }
    }

    public void trackProjectile(Projectile projectile) {
        BotIdentity.requireMainThread();
        if (projectile instanceof AbstractArrow && !BlockUtil.hasMetadata(projectile, FIGHT_ENTITY))
            BlockUtil.setMetadata(projectile, FIGHT_ENTITY, this);
        if (!getFightChange().containsEntity(projectile)) addEntityChange(projectile);
    }

    public boolean markRoundDeath(UUID participantId) {
        BotIdentity.requireMainThread();
        if (state != State.LIVE || !isOwned() || participantId == null) return false;
        if (deadThisRound.contains(participantId)) return false;
        boolean valid = isHuman(participantId) || (teamOf(participantId) >= 0 && ownsLiveBody(participantId));
        if (!valid) return false;
        if (pendingDeathGeneration != generation) {
            pendingDeaths.clear();
            pendingDeathGeneration = generation;
        }
        pendingDeaths.add(participantId);
        return true;
    }

    public void resolveRoundDeaths() {
        BotIdentity.requireMainThread();
        if (state != State.LIVE || !isOwned()) return;
        for (BotSlot slot : slots) {
            if (slot.actor == null) continue;
            if (slot.token == null
                    || !BotIdentity.owns(slot.token)
                    || !slot.token.playerId().equals(slot.actor.getPlayer().getUniqueId())
                    || !slot.actor.getPlayer().isValid()
                    || Bukkit.getEntity(slot.token.playerId()) != slot.actor.getPlayer()) {
                close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
                return;
            }
        }

        var cuboid = arena.getCuboid();
        int deadZone = (arena.isDeadZone() ? arena.getDeadZoneValue() : cuboid.getLowerY());
        for (Player player : humans) {
            if (deadThisRound.contains(player.getUniqueId())) continue;
            if (!markBoundaryDeath(player, player.getUniqueId(), cuboid, deadZone)) {
                close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
                return;
            }
        }
        for (BotSlot slot : slots) {
            if (slot.actor == null
                    || deadThisRound.contains(slot.actor.getPlayer().getUniqueId())) continue;
            if (!markBoundaryDeath(slot.actor.getPlayer(), slot.token.playerId(), cuboid, deadZone)) {
                close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
                return;
            }
        }
        if (pendingDeathGeneration != generation || pendingDeaths.isEmpty()) return;
        List<UUID> ordered = new ArrayList<>();
        for (Player player : humans) {
            if (pendingDeaths.contains(player.getUniqueId())) ordered.add(player.getUniqueId());
        }
        for (BotSlot slot : slots) {
            if (slot.token != null && pendingDeaths.contains(slot.token.playerId())) ordered.add(slot.token.playerId());
        }
        clearPendingDeaths();
        deadThisRound.addAll(ordered);
        for (UUID id : ordered) eliminate(id);
        if (state != State.LIVE) return;
        boolean team0Out = livingFighters(0, null).isEmpty();
        boolean team1Out = livingFighters(1, null).isEmpty();
        if (team0Out && team1Out) finishRound(RoundOutcome.DRAW);
        else if (team0Out) finishRound(RoundOutcome.BOT_WIN);
        else if (team1Out) finishRound(RoundOutcome.HUMAN_WIN);
    }

    private void eliminate(UUID id) {
        deadThisRound.add(id);
        Player player = humans.stream()
                .filter(candidate -> candidate.getUniqueId().equals(id))
                .findFirst()
                .orElse(null);
        if (player != null) {
            Statistic statistic = currentRound
                    .getStatistics()
                    .get(ProfileManager.getInstance().getUuids().get(player));
            if (statistic != null) statistic.end(player, true);
            PlayerUtil.healToMaxHealth(player);
            // The round ends right away when the team is out, so the dead player keeps the kit.
            if (livingFighters(0, null).isEmpty()) return;
            dev.nandi0813.practice.manager.fight.util.PlayerUtil.clearInventory(player);
            EliminatedTargetsItem.give(player);
            MatchPlayerUtil.hidePlayerPartyGames(player, players);
            Common.sendMMMessage(player, LanguageManager.getString("BOT-PRACTICE.ELIMINATED"));
            return;
        }
        for (BotSlot slot : slots) {
            if (slot.actor == null || !slot.actor.getPlayer().getUniqueId().equals(id)) continue;
            Statistic statistic = currentRound.getStatistics().get(slot.statsId);
            if (statistic != null) statistic.end(slot.actor.getPlayer(), true);
            playBotDeath(slot);
            slot.actor.pause();
            removeSlotBody(slot);
            return;
        }
    }

    private void playBotDeath(BotSlot slot) {
        Player body = slot.actor.getPlayer();
        Location location = body.getLocation();
        List<Player> viewers = getPeople();
        for (Player viewer : viewers) {
            viewer.spawnParticle(Particle.POOF, location.clone().add(0, 1, 0), 25, 0.3, 0.6, 0.3, 0.03);
            viewer.playSound(location, Sound.ENTITY_PLAYER_DEATH, 1f, 1f);
        }
        Player killer = body.getKiller();
        if (killer != null && humans.contains(killer)) {
            Common.playDeathEffect(ProfileManager.getInstance().getProfile(killer), location, viewers);
        }
    }

    private List<Player> livingFighters(int team, BotSlot exclude) {
        List<Player> result = new ArrayList<>();
        if (team == 0) {
            for (Player player : humans) {
                if (player.isOnline() && !deadThisRound.contains(player.getUniqueId())) result.add(player);
            }
        }
        for (BotSlot slot : slots) {
            if (slot.team != team || slot == exclude || slot.actor == null) continue;
            Player body = slot.actor.getPlayer();
            if (!deadThisRound.contains(body.getUniqueId())) result.add(body);
        }
        return List.copyOf(result);
    }

    private boolean markBoundaryDeath(
            Player participant, UUID participantId, dev.nandi0813.practice.util.Cuboid cuboid, int deadZone) {
        Location location = participant.getLocation();
        if (location == null || location.getWorld() == null) return false;
        try {
            location.checkFinite();
        } catch (IllegalArgumentException invalidLocation) {
            return false;
        }
        if (location.getWorld() != cuboid.getWorld() || !cuboid.contains(location) || location.getBlockY() <= deadZone)
            markRoundDeath(participantId);
        return true;
    }

    private Map<String, String> scoreTokens() {
        return Map.of("%humanWins%", String.valueOf(humanWins), "%botWins%", String.valueOf(botWins));
    }

    private void setupFailed(String message) {
        setupFailed(message, null);
    }

    private void setupFailed(String message, Throwable failure) {
        if (failure == null) ZonePractice.getInstance().getLogger().warning(message);
        else ZonePractice.getInstance().getLogger().log(Level.SEVERE, message, failure);
        try {
            if (humans.stream().anyMatch(Player::isOnline) && isOwned()) sendLanguage("FAILED", Map.of());
        } finally {
            close(false, BotPracticeResult.Reason.SETUP_FAILED);
        }
    }

    private void sendLanguage(String path, Map<String, String> replacements) {
        String message = LanguageManager.getString("BOT-PRACTICE." + path);
        for (var entry : replacements.entrySet()) message = message.replace(entry.getKey(), entry.getValue());
        for (Player player : humans) {
            if (player.isOnline() && !quittingHumans.contains(player.getUniqueId()))
                Common.sendMMMessage(player, message);
        }
    }

    private void sendResult(BotPracticeResult result) {
        if (humans.stream().noneMatch(player -> player.isOnline() && !quittingHumans.contains(player.getUniqueId())))
            return;
        String outcome = switch (result.reason()) {
            case HUMAN_WIN -> "WIN";
            case BOT_WIN -> "LOSS";
            default -> "ENDED";
        };
        int seconds = result.liveTicks() / 20;
        Map<String, String> tokens = Map.of(
                "%humanWins%", String.valueOf(result.humanWins()),
                "%botWins%", String.valueOf(result.botWins()),
                "%difficulty%", options.label(),
                "%ladder%", ladder.getDisplayName(),
                "%duration%", String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60),
                "%humanHits%", String.valueOf(result.humanHits()),
                "%botHits%", String.valueOf(result.botHits()),
                "%humanDamage%", String.format(Locale.ROOT, "%.1f", result.humanDamage()),
                "%botDamage%", String.format(Locale.ROOT, "%.1f", result.botDamage()));
        sendLanguage("RESULT." + outcome, tokens);
        for (String line : LanguageManager.getList("BOT-PRACTICE.RESULT.LINES")) {
            for (var entry : tokens.entrySet()) line = line.replace(entry.getKey(), entry.getValue());
            for (Player player : humans) {
                if (player.isOnline() && !quittingHumans.contains(player.getUniqueId()))
                    Common.sendMMMessage(player, line);
            }
        }
        String command = setupCommand();
        if (command != null) sendLanguage("RESULT.ACTIONS", Map.of("%setupCommand%", command));
    }

    private String setupCommand() {
        try {
            String command = provider.getSetupCommand();
            return command != null && command.matches("[a-z0-9_-]{1,32}") ? command : null;
        } catch (RuntimeException failure) {
            ZonePractice.getInstance().getLogger().log(Level.WARNING, "Could not read the bot setup command.", failure);
            return null;
        }
    }

    public String getOpponentName() {
        return LanguageManager.getString("BOT-PRACTICE.BOT-NAME");
    }

    public String getBotName(BotSlot slot) {
        return teamSize == 1 ? getOpponentName() : getOpponentName() + " #" + slot.index;
    }

    @Override
    protected void killPlayer(Player player, String deathMessage) {
        if (player != null && isHuman(player)) markRoundDeath(player.getUniqueId());
    }

    @Override
    public void killPlayer(Player player, Player killer, String deathMessage) {
        if (player != null && isHuman(player)) markRoundDeath(player.getUniqueId());
    }

    @Override
    public void removePlayer(Player player, boolean ignoredQuit) {
        if (player != null && isHuman(player)) close(false);
    }

    public void close(boolean isQuit) {
        close(isQuit, isQuit ? BotPracticeResult.Reason.FORFEIT : BotPracticeResult.Reason.ADMIN_ABORT);
    }

    public void close(boolean isQuit, BotPracticeResult.Reason reason) {
        BotIdentity.requireMainThread();
        if (isQuit) humans.forEach(player -> quittingHumans.add(player.getUniqueId()));
        if (state == State.CLOSED) return;
        if (currentRound != null) currentRound.stopBorder();
        if (state != State.FINISHING) {
            state = State.FINISHING;
            status = MatchStatus.OVER;
            terminalReason = terminalReason == null ? reason : terminalReason;
            generation++;
            getGateController().stop();
            clearPendingDeaths();
            if (startedLive) {
                Arena main = mainArena();
                String arenaName = main != null && main.getName() != null ? main.getName() : arena.getName();
                BotPracticeResult result = new BotPracticeResult(
                        UUID.randomUUID(),
                        humanId,
                        sessionId,
                        ladder.getName(),
                        arenaName,
                        terminalReason,
                        winsNeeded,
                        humanWins,
                        botWins,
                        drawRounds,
                        totalLiveTicks,
                        humanHits,
                        botHits,
                        humanDamage,
                        botDamage);
                manager.storeResult(
                        result,
                        new BotSetup(
                                ladder.getName(),
                                isPlayerSelectedArena() ? arenaName : null,
                                winsNeeded,
                                options,
                                teamSize));
                sendResult(result);
                fireMatchEndEvent();
            }
        }
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
        for (BotSlot slot : slots) {
            if (slot.actor == null) continue;
            try {
                slot.actor.pause();
            } catch (RuntimeException | Error failure) {
                ZonePractice.getInstance().getLogger().log(Level.WARNING, "Could not pause bot during close.", failure);
            }
        }
        if (spawnInProgress) return;
        retryClose();
    }

    public void closeForDisconnect(Player player) {
        BotIdentity.requireMainThread();
        if (player == null || !isHuman(player)) return;
        quittingHumans.add(player.getUniqueId());
        close(false, BotPracticeResult.Reason.FORFEIT);
    }

    private void fireMatchEndEvent() {
        BotMatchEndEvent.Outcome outcome = switch (terminalReason) {
            case HUMAN_WIN -> BotMatchEndEvent.Outcome.HUMAN_WIN;
            case BOT_WIN, FORFEIT -> BotMatchEndEvent.Outcome.BOT_WIN;
            case TIMEOUT ->
                humanWins > botWins
                        ? BotMatchEndEvent.Outcome.HUMAN_WIN
                        : botWins > humanWins ? BotMatchEndEvent.Outcome.BOT_WIN : BotMatchEndEvent.Outcome.DRAW;
            default -> BotMatchEndEvent.Outcome.ABORTED;
        };
        try {
            Bukkit.getPluginManager().callEvent(new BotMatchEndEvent(this, outcome, humanWins, botWins, drawRounds));
        } catch (RuntimeException | LinkageError failure) {
            ZonePractice.getInstance().getLogger().log(Level.WARNING, "Could not fire bot match end event.", failure);
        }
    }

    @Override
    public void endMatch() {
        close(false);
    }

    private void retryClose() {
        if (state != State.FINISHING || spawnInProgress || cleanupInProgress) return;
        cleanupInProgress = true;
        try {
            for (Player spectator : new ArrayList<>(spectators)) removeSpectator(spectator);
            for (BotSlot slot : slots) disposeSlot(slot);
            getFightChange().rollbackOwnedChangesNow();
            clearFloorItems();
            MatchManager matches = MatchManager.getInstance();
            boolean ownsEntry = matches.getPlayerMatches().get(human) == this;
            for (Player player : humans) {
                if (profileChangedToMatch && matches.getPlayerMatches().get(player) == this) {
                    Profile profile = ProfileManager.getInstance().getProfiles().get(player.getUniqueId());
                    if (profile != null && profile.getStatus() == ProfileStatus.MATCH) {
                        if (quittingHumans.contains(player.getUniqueId()) || !player.isOnline())
                            profile.setStatus(ProfileStatus.OFFLINE);
                        else profile.setStatus(ProfileStatus.LOBBY);
                    }
                }
                if (belowNameInitialized && matches.getPlayerMatches().get(player) == this)
                    removePlayerFromBelowName(player);
            }
            belowNameInitialized = false;
            ownsEntry = matches.getPlayerMatches().get(human) == this;
            if (ownsEntry && currentRound != null) currentRound.closeAllStatistics();
            if (ownsEntry && matches.getPlayerMatches().get(human) == this) clearStatistics();
            for (Player player : humans) {
                ownsEntry = matches.getPlayerMatches().get(player) == this;
                if (ownsEntry && deadThisRound.contains(player.getUniqueId()) && player.isOnline()) {
                    player.setAllowFlight(false);
                    player.setFlying(false);
                    dev.nandi0813.practice.manager.fight.util.PlayerUtil.setCollidesWithEntities(player, true);
                }
                if (ownsEntry
                        && !quittingHumans.contains(player.getUniqueId())
                        && player.isOnline()
                        && ZonePractice.getInstance().isEnabled()) {
                    InventoryManager.getInstance().setLobbyInventory(player, true, this);
                } else if (ownsEntry && !quittingHumans.contains(player.getUniqueId()) && player.isOnline()) {
                    Profile profile = ProfileManager.getInstance().getProfiles().get(player.getUniqueId());
                    if (profile != null) profile.setStatus(ProfileStatus.LOBBY);
                    if (matches.getPlayerMatches().get(player) == this)
                        PlayerUtil.clearPlayer(player, true, false, true);
                }
                if (matches.getPlayerMatches().get(player) == this) {
                    StatisticListener.getCURRENT_CPS().remove(player);
                    StatisticListener.getCPS().remove(player);
                    StatisticListener.getCURRENT_COMBO().remove(player);
                }
                if (matches.getPlayerMatches().get(player) == this)
                    matches.getPlayerMatches().remove(player, this);
            }
            boolean retainStatistics = ZonePractice.getInstance().isEnabled() && !matchStatsGuis.isEmpty();
            if (retainStatistics) {
                rounds.entrySet().removeIf(entry -> entry.getValue().getRoundStatus() != RoundStatus.END);
                if (!statisticsExpiryScheduled) {
                    statisticsExpiryScheduled = true;
                    DeleteRunnable.start(this);
                }
            } else {
                matches.getMatches().remove(id, this);
                matchStatsGuis.clear();
                rounds.clear();
            }
            matches.getLiveMatches().remove(this);
            SpectatorManager.getInstance().getSpectatorMenuGui().update();
            players.clear();
            matchPlayers.clear();
            ArenaManager.getInstance().releaseBotArena(arena, sessionId);
            manager.closed(this);
            state = State.CLOSED;
        } catch (RuntimeException | Error failure) {
            ZonePractice.getInstance()
                    .getLogger()
                    .log(Level.SEVERE, "Bot match cleanup failed; retaining ownership for retry.", failure);
            scheduleCloseRetry();
        } finally {
            cleanupInProgress = false;
        }
    }

    private void scheduleCloseRetry() {
        if (ticker != null) ticker.cancel();
        ZonePractice plugin = ZonePractice.getInstance();
        if (plugin != null && plugin.isEnabled() && !manager.isClosing())
            ticker = Bukkit.getScheduler().runTaskLater(plugin, this::retryClose, 20L);
    }

    private void clearStatistics() {
        for (Statistic statistic : new ArrayList<>(
                currentRound == null ? List.of() : currentRound.getStatistics().values())) {
            Player player = Bukkit.getPlayer(statistic.getUuid());
            if (player != null) {
                StatisticListener.getCURRENT_CPS().remove(player);
                StatisticListener.getCPS().remove(player);
                StatisticListener.getCURRENT_COMBO().remove(player);
            }
        }
        clearRoundDeathCauses();
    }

    private void removeAllSlotBodies() {
        for (BotSlot slot : slots) removeSlotBody(slot);
    }

    private void removeSlotBody(BotSlot slot) {
        if (slot.actor != null) {
            BotOpponent removing = slot.actor;
            UUID removingId = slot.token != null
                    ? slot.token.playerId()
                    : removing.getPlayer().getUniqueId();
            removePlayerFromBelowName(removing.getPlayer());
            NametagManager.getInstance().onPlayerQuit(removing.getPlayer());
            removing.remove();
            if (removing.getPlayer().isValid() || Bukkit.getEntity(removingId) != null)
                throw new IllegalStateException("Bot body remains after native removal");
            manager.bodyRemoved(removingId, this);
            slot.actor = null;
            releaseToken(slot);
        }
    }

    private void disposeSlot(BotSlot slot) {
        if (slot.actor != null) {
            BotOpponent disposing = slot.actor;
            UUID disposingId = slot.token != null
                    ? slot.token.playerId()
                    : disposing.getPlayer().getUniqueId();
            removePlayerFromBelowName(disposing.getPlayer());
            NametagManager.getInstance().onPlayerQuit(disposing.getPlayer());
            disposing.remove();
            if (disposing.getPlayer().isValid() || Bukkit.getEntity(disposingId) != null)
                throw new IllegalStateException("Bot body remains after native removal");
            manager.bodyRemoved(disposingId, this);
            releaseToken(slot);
            slot.actor = null;
        } else if (slot.token != null) {
            if (Bukkit.getEntity(slot.token.playerId()) != null)
                throw new IllegalStateException("Reserved bot identity still has a Bukkit entity");
            releaseToken(slot);
        }
    }

    private void releaseToken(BotSlot slot) {
        if (slot.token != null) {
            BotIdentity.release(slot.token);
            slot.token = null;
        }
    }

    private boolean isOwned() {
        return manager.owns(this)
                && state != State.FINISHING
                && state != State.CLOSED
                && (!profileChangedToMatch
                        || MatchManager.getInstance().getPlayerMatches().get(human) == this);
    }

    private boolean isOwnedOrStarting() {
        return isOwned();
    }

    public boolean ownsBody(UUID uuid) {
        return slotOfBody(uuid) != null;
    }

    public boolean ownsLiveBody(UUID uuid) {
        BotSlot slot = slotOfBody(uuid);
        return slot != null && BotIdentity.owns(slot.token);
    }

    public boolean isEliminated(UUID uuid) {
        return uuid != null && deadThisRound.contains(uuid);
    }

    private BotSlot slotOfBody(UUID uuid) {
        if (uuid == null) return null;
        for (BotSlot slot : slots) {
            if (slot.token != null && uuid.equals(slot.token.playerId())) return slot;
        }
        return null;
    }

    public boolean isHuman(Player player) {
        return player != null && isHuman(player.getUniqueId());
    }

    public boolean isHuman(UUID id) {
        return id != null
                && humans.stream().anyMatch(player -> player.getUniqueId().equals(id));
    }

    public int teamOf(UUID id) {
        if (isHuman(id)) return 0;
        BotSlot slot = slotOfBody(id);
        return slot == null ? -1 : slot.team;
    }

    public BotOpponent getActor(UUID bodyId) {
        BotSlot slot = slotOfBody(bodyId);
        return slot == null ? null : slot.actor;
    }

    public List<BotOpponent> getActors() {
        List<BotOpponent> result = new ArrayList<>();
        for (BotSlot slot : slots) {
            if (slot.actor != null) result.add(slot.actor);
        }
        return result;
    }

    @Override
    public boolean isStatsEnabled() {
        return false;
    }

    @Override
    public List<Player> getBotBodies() {
        List<Player> result = new ArrayList<>();
        for (BotSlot slot : slots) {
            if (slot.actor == null) continue;
            Player body = slot.actor.getPlayer();
            if (body != null && body.isValid()) result.add(body);
        }
        return List.copyOf(result);
    }

    /** Bots this match fields, including the ones not spawned yet. */
    public int getBotCount() {
        return slots.size();
    }

    List<BotSlot> getSlots() {
        return slots;
    }

    void setSlotActor(int slotListIndex, BotOpponent actor, BotIdentity.Token token) {
        BotSlot slot = slots.get(slotListIndex);
        slot.actor = actor;
        slot.token = token;
    }

    private List<BotOpponent> ownedActors() {
        List<BotOpponent> result = new ArrayList<>();
        for (BotSlot slot : slots) {
            if (slot.actor != null
                    && slot.token != null
                    && BotIdentity.owns(slot.token)
                    && slot.token.playerId().equals(slot.actor.getPlayer().getUniqueId())) result.add(slot.actor);
        }
        return result;
    }

    @Override
    public BotRound getCurrentRound() {
        return currentRound;
    }

    @Override
    public int getWonRounds(Player player) {
        return isHuman(player) ? humanWins : 0;
    }

    @Override
    public void teleportPlayer(Player player) {
        if (player == null || !isHuman(player))
            throw new IllegalArgumentException("Bot matches only teleport the human participant");
        if (!player.teleport(arena.getPosition1())) throw new IllegalStateException("Human teleport was cancelled");
    }

    @Override
    public Object getMatchWinner() {
        return humanWins >= winsNeeded ? human : null;
    }

    @Override
    public boolean isEndMatch() {
        return humanWins >= winsNeeded || botWins >= winsNeeded;
    }

    @Override
    public boolean canDisplay() {
        return state == State.LIVE && isOwned();
    }

    @Override
    public void addSpectator(Player player, Player target, boolean teleport, boolean message) {
        BotIdentity.requireMainThread();
        if (player == null) return;
        if (spectators.contains(player)) {
            Common.sendMMMessage(player, LanguageManager.getString("SPECTATE.MATCH.ALREADY-SPECTATING"));
            return;
        }
        if (!canJoinSpectator(player) || (target != null && !isHuman(target))) return;
        MatchSpectateStartEvent event = new MatchSpectateStartEvent(player, this);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled() || !canJoinSpectator(player) || (target != null && !isHuman(target))) return;

        SpectatorManager spectatorManager = SpectatorManager.getInstance();
        Spectatable previous = spectatorManager.getSpectators().get(player);
        if (previous != null) previous.removeSpectator(player);
        if (!canJoinSpectator(player) || (target != null && !isHuman(target))) return;

        spectators.add(player);
        spectatorManager.getSpectators().put(player, this);
        try {
            if (!spectatorRegistrationOwned(player)) return;
            addPlayerToBelowName(player);
            if (!spectatorRegistrationOwned(player)) return;
            Profile profile = ProfileManager.getInstance().getProfile(player);
            if (profile == null) {
                removeSpectator(player);
                return;
            }
            profile.setStatus(ProfileStatus.SPECTATE);
            if (!spectatorRegistrationOwned(player)) return;
            if (teleport) {
                Player destination = target == null ? human : target;
                if (!player.teleport(destination, PlayerTeleportEvent.TeleportCause.PLUGIN)) {
                    removeSpectator(player);
                    return;
                }
                if (!spectatorRegistrationOwned(player)) return;
            }
            if (profile.isStaffMode()) {
                InventoryManager.getInstance().setStaffModeInventory(player);
                if (!spectatorRegistrationOwned(player)) return;
                player.setFlySpeed((float) InventoryManager.STAFF_SPECTATOR_SPEED / 10);
            } else {
                InventoryManager.getInstance().setInventory(player, Inventory.InventoryType.SPECTATE_MATCH);
            }
            if (!spectatorRegistrationOwned(player)) return;
            profile.setStatus(ProfileStatus.SPECTATE);
            if (!spectatorRegistrationOwned(player)) return;
            for (Player fighter : humans) PlayerHider.getInstance().hidePlayer(fighter, player, false);
            PlayerHider.getInstance().showSpectatingMatch(player, this);
            if (!spectatorRegistrationOwned(player)) return;
            entityVanish(player);
            if (!spectatorRegistrationOwned(player)) return;
            List<BotOpponent> visibleActors = ownedActors();
            if (visibleActors.isEmpty() || !isOwned()) {
                if (isOwned() && spectatorManager.getSpectators().get(player) == this) removeSpectator(player);
                return;
            }
            for (BotOpponent visibleActor : visibleActors) visibleActor.show(player);
            if (!spectatorRegistrationOwned(player) || !isOwned()) return;
            if (message)
                sendMessage(
                        LanguageManager.getString("SPECTATE.MATCH.SPECTATE-START")
                                .replace("%player%", player.getName()),
                        true);
            if (spectatorRegistrationOwned(player))
                spectatorManager.getSpectatorMenuGui().update();
        } catch (RuntimeException | LinkageError failure) {
            ZonePractice.getInstance()
                    .getLogger()
                    .log(Level.WARNING, "Could not register bot-match spectator.", failure);
            if (isOwned() && spectatorManager.getSpectators().get(player) == this) removeSpectator(player);
        }
    }

    private boolean canJoinSpectator(Player player) {
        if (!isOwned()
                || player == null
                || !player.isOnline()
                || !(state == State.LIVE || state == State.COUNTDOWN || state == State.ROUND_END)
                || isHuman(player)
                || slots.stream().anyMatch(slot -> slot.actor != null && player == slot.actor.getPlayer())
                || BotIdentity.isManaged(player.getUniqueId())) return false;
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null
                || !(profile.getStatus() == ProfileStatus.LOBBY
                        || profile.getStatus() == ProfileStatus.SPECTATE
                        || profile.getStatus() == ProfileStatus.STAFF_MODE)
                || profile.getFollowTarget() != null
                || PartyManager.getInstance().getParty(player) != null
                || MatchManager.getInstance().getPlayerMatches().containsKey(player)) return false;
        return isAllowSpectators() || player.hasPermission("zpp.bypass.spectate");
    }

    private boolean spectatorRegistrationOwned(Player player) {
        return isOwned()
                && spectators.contains(player)
                && SpectatorManager.getInstance().getSpectators().get(player) == this;
    }

    @Override
    public void removeSpectator(Player player) {
        BotIdentity.requireMainThread();
        if (!spectators.contains(player)) return;
        SpectatorManager spectatorManager = SpectatorManager.getInstance();
        boolean ownedRegistration = spectatorManager.getSpectators().get(player) == this;
        for (BotOpponent currentActor : ownedActors()) currentActor.hide(player);
        removePlayerFromBelowName(player);
        spectators.remove(player);
        spectatorManager.getSpectators().remove(player, this);
        if (ownedRegistration) {
            try {
                Bukkit.getPluginManager().callEvent(new MatchSpectateEndEvent(player, this));
            } catch (RuntimeException | LinkageError failure) {
                ZonePractice.getInstance()
                        .getLogger()
                        .log(Level.WARNING, "Could not complete bot spectator end event.", failure);
            }
        }
        Profile profile = ProfileManager.getInstance().getProfile(player);
        boolean restore = profile != null
                && profile.getStatus() == ProfileStatus.SPECTATE
                && !spectatorManager.getSpectators().containsKey(player)
                && !MatchManager.getInstance().getPlayerMatches().containsKey(player);
        ZonePractice plugin = ZonePractice.getInstance();
        if (restore && player.isOnline() && plugin != null && plugin.isEnabled()) {
            try {
                InventoryManager.getInstance().setLobbyInventory(player, true);
            } catch (RuntimeException | LinkageError failure) {
                if (profile.getStatus() == ProfileStatus.SPECTATE
                        && !spectatorManager.getSpectators().containsKey(player)
                        && !MatchManager.getInstance().getPlayerMatches().containsKey(player))
                    profile.setStatus(ProfileStatus.LOBBY);
                ZonePractice.getInstance()
                        .getLogger()
                        .log(Level.WARNING, "Could not restore bot-match spectator.", failure);
            }
        } else if (restore) {
            profile.setStatus(player.isOnline() ? ProfileStatus.LOBBY : ProfileStatus.OFFLINE);
            if (player.isOnline() && (plugin == null || !plugin.isEnabled()))
                PlayerUtil.clearPlayer(player, true, false, true);
        }
        if (plugin != null && plugin.isEnabled())
            spectatorManager.getSpectatorMenuGui().update();
    }

    @Override
    public List<Player> getSpectatorTargets() {
        List<Player> targets = new ArrayList<>(livingFighters(0, null));
        targets.addAll(livingFighters(1, null));
        return targets;
    }

    @Override
    public java.util.List<Player> getActivePlayerList() {
        java.util.List<Player> active = new java.util.ArrayList<>(players);
        for (BotSlot slot : slots) {
            if (slot.actor != null && ownsLiveBody(slot.actor.getPlayer().getUniqueId()))
                active.add(slot.actor.getPlayer());
        }
        return active;
    }

    @Override
    public Statistic getCurrentStat(Player player) {
        if (player == null || currentRound == null) return null;
        BotSlot slot = slotOfBody(player.getUniqueId());
        if (slot != null) return currentRound.getStatistics().get(slot.statsId);
        return super.getCurrentStat(player);
    }

    @Override
    public dev.nandi0813.practice.util.Cuboid getCuboid() {
        return arena.getCuboid();
    }

    @Override
    public dev.nandi0813.practice.manager.gui.GUIItem getSpectatorMenuItem() {
        return super.getSpectatorMenuItem();
    }

    final class FightView implements BotFightView {
        private final BotSlot slot;

        FightView(BotSlot slot) {
            this.slot = slot;
        }

        @Override
        public int getTeam() {
            return slot.team;
        }

        @Override
        public List<Player> getEnemies() {
            return livingFighters(1 - slot.team, null);
        }

        @Override
        public List<Player> getAllies() {
            return livingFighters(slot.team, slot);
        }

        @Override
        public String getMatchId() {
            return BotMatch.this.getMatchId();
        }

        @Override
        public int getRoundNumber() {
            return currentRound == null ? 0 : currentRound.getRoundNumber();
        }

        @Override
        public int getRoundTicks() {
            return state == State.LIVE ? roundLiveTicks : 0;
        }

        @Override
        public boolean isLive() {
            return state == State.LIVE;
        }

        @Override
        public boolean canMove() {
            // Gates of non-build arenas are fake blocks the body does not collide with, so it waits for them to open.
            return state == State.LIVE
                    || (state == State.COUNTDOWN
                            && ladder.isStartMove()
                            && !getGateController().isClosed());
        }

        @Override
        public BoundingBox getArenaBounds() {
            Cuboid cuboid = arena.getCuboid();
            return new BoundingBox(
                    cuboid.getLowerX(),
                    cuboid.getLowerY(),
                    cuboid.getLowerZ(),
                    cuboid.getUpperX() + 1,
                    cuboid.getUpperY() + 1,
                    cuboid.getUpperZ() + 1);
        }

        @Override
        public int getDeadZoneY() {
            return arena.isDeadZone()
                    ? arena.getDeadZoneValue()
                    : arena.getCuboid().getLowerY();
        }

        @Override
        public String getLadderName() {
            return ladder.getName();
        }
    }
}

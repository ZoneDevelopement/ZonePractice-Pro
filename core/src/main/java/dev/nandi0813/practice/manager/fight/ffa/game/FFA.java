package dev.nandi0813.practice.manager.fight.ffa.game;

import static dev.nandi0813.practice.manager.fight.util.PlayerUtil.isPlayerStuck;

import dev.nandi0813.api.Enum.FightType;
import dev.nandi0813.api.Event.FFARemovePlayerEvent;
import dev.nandi0813.api.Event.FightDeathEvent;
import dev.nandi0813.api.Event.Spectate.End.FFASpectateEndEvent;
import dev.nandi0813.api.Event.Spectate.Start.FFASpectateStartEvent;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.arena.environment.ArenaEnvironment;
import dev.nandi0813.practice.manager.arena.util.ArenaChunkTickets;
import dev.nandi0813.practice.manager.arena.util.ChunkLease;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.border.BorderHost;
import dev.nandi0813.practice.manager.fight.border.ShrinkingBorder;
import dev.nandi0813.practice.manager.fight.ffa.FFAFightPlayer;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.util.KitUtil;
import dev.nandi0813.practice.manager.fight.util.RollbackTitle;
import dev.nandi0813.practice.manager.fight.util.SpawnRotation;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.inventory.Inventory;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.nametag.NametagManager;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.sidebar.SidebarManager;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.CombatLogUtil;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import dev.nandi0813.practice.util.LastAttackerTracker;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import dev.nandi0813.practice.util.fightmapchange.FightChangeOptimized;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.*;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.Nullable;

@Getter
public class FFA implements Spectatable, BorderHost, dev.nandi0813.api.Interface.FFA {

    private static final Random random = new Random();
    private static final int JOIN_TIMEOUT_TICKS = 200;
    private final SpawnRotation spawnRotation = new SpawnRotation();

    private final Map<Player, NormalLadder> players = new HashMap<>();
    private final Map<Player, FFAFightPlayer> fightPlayers = new HashMap<>();
    private final Map<Player, Statistic> statistics = new HashMap<>();

    private final List<Player> spectators = new ArrayList<>();
    private final FFAArena arena;
    private final LadderSelector ladderSelectorGui;

    private boolean build;
    private boolean mapBlowable;
    private BuildRollback buildRollback;
    private ShrinkingBorder border;

    private boolean open;
    private boolean resetting;

    // Spawn chunks held while the arena has players.
    private ChunkLease spawnLease;

    // Players waiting for the spawn chunks before they enter.
    private final Map<Player, PendingJoin> joining = new HashMap<>();

    private record PendingJoin(NormalLadder ladder, ProfileStatus status) {}

    // Last player to damage this player (used for void kill credit)
    private final LastAttackerTracker lastAttackerTracker = new LastAttackerTracker();

    public FFA(FFAArena arena) {
        this.arena = arena;
        this.build = arena.isBuild();
        this.mapBlowable = arena.isMapBlowable();
        this.ladderSelectorGui = new LadderSelector(this);
        this.open = false;
    }

    public void open() {
        if (this.open) {
            return;
        }

        if (!this.arena.isEnabled()) {
            return;
        }

        this.build = this.arena.isBuild();
        this.mapBlowable = this.arena.isMapBlowable();
        this.open = true;

        if (this.build) {
            this.buildRollback = new BuildRollback(
                    new FightChangeOptimized(this),
                    this::handleRollbackStart,
                    this::handleRollbackComplete,
                    this::handleRollbackFailed);
            this.buildRollback.begin();
        }

        this.border = ShrinkingBorder.create(this, null, this.arena.isStaticBorder());

        SpectatorManager.getInstance().getSpectatorMenuGui().update();
        this.ladderSelectorGui.update();
    }

    public void close(String message) {
        if (!this.open) {
            return;
        }

        if (this.build) {
            this.buildRollback.cancel();
            this.buildRollback = null;
        }

        if (!ZonePractice.getInstance().isEnabled()) return;

        if (message != null) {
            this.sendMessage(message, true);
        }

        this.open = false;

        if (this.border != null) {
            this.border.stop();
            this.border = null;
        }

        for (Player player : new ArrayList<>(players.keySet())) removePlayer(player);
        joining.clear();
        releaseSpawnLease();
        for (Player spectator : new ArrayList<>(spectators)) removeSpectator(spectator);

        SpectatorManager.getInstance().getSpectatorMenuGui().update();
    }

    public void addPlayer(Player player, NormalLadder ladder) {
        if (players.containsKey(player) || joining.containsKey(player)) return;

        if (spawnLease == null)
            spawnLease = ChunkLease.around(arena.getFfaPositions(), 1, ArenaChunkTickets.Priority.ACTIVE);
        if (spawnLease.isLoaded()) {
            admit(player, ladder);
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;
        PendingJoin pending = new PendingJoin(ladder, profile.getStatus());
        joining.put(player, pending);
        new BukkitRunnable() {
            private int waited;

            @Override
            public void run() {
                // Only this join's own task may finish or cancel it; a leave and rejoin creates a new PendingJoin.
                if (joining.get(player) != pending) {
                    cancel();
                    return;
                }
                if (!open || !player.isOnline() || !stillFree(player, pending)) {
                    joining.remove(player, pending);
                    releaseSpawnLeaseIfEmpty();
                    cancel();
                    return;
                }
                if (spawnLease != null && spawnLease.isLoaded()) {
                    joining.remove(player, pending);
                    cancel();
                    admit(player, pending.ladder());
                    return;
                }
                if (++waited > JOIN_TIMEOUT_TICKS) {
                    joining.remove(player, pending);
                    releaseSpawnLeaseIfEmpty();
                    Common.sendMMMessage(player, LanguageManager.getString("FFA.ARENA-LOAD-TIMEOUT"));
                    cancel();
                }
            }
        }.runTaskTimer(ZonePractice.getInstance(), 1L, 1L);
    }

    // A pending join only completes while the player is still doing what they did when they asked to join.
    private static boolean stillFree(Player player, PendingJoin pending) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        return profile != null && profile.getStatus() == pending.status();
    }

    public boolean isJoining(Player player) {
        return joining.containsKey(player);
    }

    /** Cancels a join that is still waiting for the spawn chunks. Returns false when the player was not waiting. */
    public boolean cancelJoin(Player player) {
        if (joining.remove(player) == null) return false;
        releaseSpawnLeaseIfEmpty();
        return true;
    }

    private void releaseSpawnLeaseIfEmpty() {
        if (players.isEmpty() && joining.isEmpty()) releaseSpawnLease();
    }

    private void admit(Player player, NormalLadder ladder) {
        players.put(player, ladder);

        // A player who joins an FFA while at a party must leave that party, so that
        // they are not pulled into the party's game when it starts (which would
        // otherwise kill them and leave them in an inconsistent flight state).
        Party party = PartyManager.getInstance().getParty(player);
        if (party != null) {
            party.removeMember(player, false);
        }

        // Use FFAFightPlayer to handle custom kit selection
        FFAFightPlayer ffaFightPlayer = new FFAFightPlayer(player, this, ladder);
        fightPlayers.put(player, ffaFightPlayer);
        statistics.put(
                player, new Statistic(ProfileManager.getInstance().getUuids().get(player)));

        // Hide the spectators
        for (Player spectator : this.spectators) {
            PlayerHider.getInstance().hidePlayer(player, spectator, false);
            PlayerHider.getInstance().showPlayer(spectator, player);
        }

        // Show other players
        for (Player ffaPlayer : this.players.keySet()) {
            if (!ffaPlayer.equals(player)) {
                PlayerHider.getInstance().showPlayer(ffaPlayer, player);
                PlayerHider.getInstance().showPlayer(player, ffaPlayer);
            }
        }

        // Hide players outside this FFA so tablist and visibility are scoped to this FFA.
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.equals(player) && !this.players.containsKey(online) && !this.spectators.contains(online)) {
                PlayerHider.getInstance().hidePlayer(player, online, false);
                PlayerHider.getInstance().hidePlayer(online, player);
            }
        }

        // Players stay hidden from each other while the arena resets.
        if (this.resetting) {
            for (Player ffaPlayer : this.players.keySet()) {
                if (ffaPlayer.equals(player)) continue;
                PlayerHider.getInstance().hidePlayer(ffaPlayer, player, false);
                PlayerHider.getInstance().hidePlayer(player, ffaPlayer, false);
            }
        }

        teleportPlayer(player);
        ArenaEnvironment.apply(player, this.arena);
        this.sendMessage(LanguageManager.getString("FFA.GAME.PLAYER-JOIN").replace("%player%", player.getName()), true);

        PlayerUtil.setFightPlayer(player, ladder);
        this.addPlayerToBelowName(player);

        // Show kit chooser or apply default kit
        ffaFightPlayer.showKitChooserOrApplyKit();

        dev.nandi0813.practice.manager.fight.util.PlayerUtil.setAttackSpeed(player, ladder.getAttackCooldownModifier());

        ProfileManager.getInstance().getProfile(player).setStatus(ProfileStatus.FFA);
        NametagManager.getInstance().updateNametag(player);
        if (this.border != null) this.border.syncViewers();
        SpectatorManager.getInstance().getSpectatorMenuGui().update();
    }

    public void changePlayerLadder(Player player, NormalLadder ladder) {
        if (!players.containsKey(player) || ladder == null) return;

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile != null) profile.getStats().resetKillStreak();

        players.put(player, ladder);
        PlayerUtil.setFightPlayer(player, ladder);
        KitUtil.loadDefaultLadderKit(player, TeamEnum.FFA, ladder);
        dev.nandi0813.practice.manager.fight.util.PlayerUtil.setAttackSpeed(player, ladder.getAttackCooldownModifier());

        FFAFightPlayer ffaFightPlayer = fightPlayers.get(player);
        if (ffaFightPlayer != null) {
            ffaFightPlayer.resetForNewLadder(ladder);
        }
    }

    /**
     * Called when a player selects a custom kit from their inventory.
     * Once a kit is selected, the player becomes a full combatant.
     *
     * @param player the player selecting a kit
     * @param slot the inventory slot of the selected kit
     */
    public void playerSelectKit(Player player, int slot) {
        FFAFightPlayer ffaFightPlayer = fightPlayers.get(player);
        if (ffaFightPlayer == null) return;

        ffaFightPlayer.selectKit(slot);
    }

    /**
     * Returns whether a player is waiting to select a kit.
     * Players waiting for kit selection cannot be hurt or interact with others.
     *
     * @param player the player to check
     * @return true if player is waiting for kit selection, false otherwise
     */
    public boolean isPlayerWaitingForKitSelection(Player player) {
        FFAFightPlayer ffaFightPlayer = fightPlayers.get(player);
        return ffaFightPlayer != null && ffaFightPlayer.isWaitingForKitSelection();
    }

    public void removePlayer(Player player) {
        removePlayer(player, true);
    }

    public void removePlayer(Player player, boolean teleport) {
        if (cancelJoin(player)) return;
        if (!players.containsKey(player)) return;

        Profile leavingProfile = ProfileManager.getInstance().getProfile(player);
        if (leavingProfile != null) leavingProfile.getStats().resetKillStreak();

        Bukkit.getPluginManager().callEvent(new FFARemovePlayerEvent(this, player));

        this.sendMessage(
                LanguageManager.getString("FFA.GAME.PLAYER-LEAVE").replace("%player%", player.getName()), true);

        // Remove in-flight ender pearls to prevent the player from being
        // teleported back to the arena world after they have left.
        for (Entity entity : player.getWorld().getEntities()) {
            if (entity instanceof EnderPearl pearl && player.equals(pearl.getShooter())) {
                pearl.remove();
            }
        }

        players.remove(player);
        releaseSpawnLeaseIfEmpty();
        for (Player ffaPlayer : this.players.keySet()) {
            PlayerHider.getInstance().hidePlayer(ffaPlayer, player, false);
        }
        if (this.border != null) this.border.syncViewers();
        fightPlayers.remove(player);
        statistics.remove(player);
        this.removePlayerFromBelowName(player);
        this.clearFfaCombat(player);
        dev.nandi0813.practice.manager.fight.util.PlayerUtil.resetAttackSpeed(player);

        InventoryManager.getInstance().setLobbyInventory(player, teleport);
        SpectatorManager.getInstance().getSpectatorMenuGui().update();
    }

    private void releaseSpawnLease() {
        if (spawnLease == null) return;
        spawnLease.release();
        spawnLease = null;
    }

    public void killPlayer(Player player, Player killer, String deathMessage) {
        if (!players.containsKey(player)) return;

        // If no explicit killer and the death message is the plain void message,
        // check whether a recent attacker should be credited instead.
        if (killer == null) {
            Player lastAttacker = getLastAttacker(player);
            if (lastAttacker != null
                    && !lastAttacker.equals(player)
                    && deathMessage != null
                    && deathMessage.equals(dev.nandi0813.practice.manager.fight.util.DeathCause.VOID.getMessage())) {
                killer = lastAttacker;
                deathMessage = dev.nandi0813.practice.manager.fight.util.DeathCause.VOID_BY_PLAYER
                        .getMessage()
                        .replace("%killer%", killer.getName());
            }
        }

        fightPlayers.get(player).die(deathMessage, statistics.get(player));
        Profile deadProfile = fightPlayers.get(player).getProfile();
        deadProfile.getStats().getLadderStat(players.get(player)).increaseDeaths();
        deadProfile.getStats().resetKillStreak();
        this.clearFfaCombat(player);

        if (killer != null && !killer.equals(player)) {
            Profile killerProfile = fightPlayers.get(killer).getProfile();
            killerProfile.getStats().getLadderStat(players.get(killer)).increaseKills();
            killerProfile.getStats().increaseKillStreak(players.get(killer));

            playDeathEffect(killer, player);

            // Read before the re-kit can change the held item.
            boolean maceKill = killer.getInventory().getItemInMainHand().getType() == Material.MACE;

            if (arena.isReKitAfterKill()) {
                applySelectedOrDefaultKit(killer);
            }

            if (arena.isHealthResetOnKill()) {
                applyHealthResetOnKill(killer);
                // This runs inside the hit: the smash sound, knockback and wind burst still need the fall distance,
                // and vanilla resets it after them.
                if (!maceKill) killer.setFallDistance(0.0F);
            }

            if (CombatLogUtil.getInstance().isClearOnKill()) {
                this.clearFfaCombat(killer);
            }
        }

        NormalLadder deathLadder = players.get(player);
        Player apiKiller = killer != null && !killer.equals(player) ? killer : null;
        Bukkit.getPluginManager()
                .callEvent(new FightDeathEvent(
                        player,
                        apiKiller,
                        FightType.FFA,
                        this,
                        deathLadder != null ? deathLadder.getName() : null,
                        deathMessage));

        if (arena.isLobbyAfterDeath()) {
            this.removePlayer(player);
        } else {
            PlayerUtil.setFightPlayer(player, players.get(player));
            applySelectedOrDefaultKit(player);
            dev.nandi0813.practice.manager.fight.util.PlayerUtil.setAttackSpeed(
                    player, players.get(player).getAttackCooldownModifier());

            Bukkit.getScheduler().runTaskLater(ZonePractice.getInstance(), () -> teleportPlayer(player), 1L);
        }
    }

    private void applySelectedOrDefaultKit(Player player) {
        FFAFightPlayer ffaFightPlayer = fightPlayers.get(player);
        if (ffaFightPlayer != null) {
            ffaFightPlayer.restoreKitOnDeath();
            return;
        }

        NormalLadder ladder = players.get(player);
        if (ladder != null) {
            KitUtil.loadDefaultLadderKit(player, TeamEnum.FFA, ladder);
        }
    }

    private void playDeathEffect(Player killer, Player victim) {
        if (killer == null || victim == null) return;

        Profile killerProfile = fightPlayers.containsKey(killer)
                ? fightPlayers.get(killer).getProfile()
                : ProfileManager.getInstance().getProfile(killer);

        List<Player> viewers = new ArrayList<>(players.keySet());
        viewers.addAll(spectators);
        Common.playDeathEffect(killerProfile, victim.getLocation(), viewers);
    }

    private void applyHealthResetOnKill(Player killer) {
        AttributeInstance maxHealth = killer.getAttribute(Attribute.MAX_HEALTH);
        double maxHealthValue = maxHealth != null ? maxHealth.getValue() : 20.0D;
        killer.setHealth(Math.max(1.0D, maxHealthValue));
        killer.setFoodLevel(20);
        killer.setSaturation(20.0F);
        killer.setFireTicks(0);
    }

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
        return lastAttackerTracker.getLastAttacker(victim, players.keySet());
    }

    public boolean isFfaKitBlocked() {
        return CombatLogUtil.getInstance().isEnabled() && ConfigManager.getBoolean("FFA.COMBAT-LOG.BLOCK-KIT");
    }

    public boolean isFfaLeaveBlocked() {
        return CombatLogUtil.getInstance().isEnabled() && ConfigManager.getBoolean("FFA.COMBAT-LOG.BLOCK-LEAVE");
    }

    public boolean isFfaKillOnQuit() {
        return CombatLogUtil.getInstance().isKillOnQuit();
    }

    public void tagFfaCombat(Player victim, Player attacker) {
        CombatLogUtil.getInstance().tag(victim, attacker);
    }

    public boolean isFfaInCombat(Player player) {
        return CombatLogUtil.getInstance().isInCombat(player);
    }

    public void clearFfaCombat(Player player) {
        CombatLogUtil.getInstance().clear(player);
    }

    public Player getFfaCombatLastAttacker(Player player) {
        return CombatLogUtil.getInstance().getLastAttacker(player);
    }

    /**
     * Handles a player disconnecting while in combat. If enabled, the disconnect
     * counts as a kill for the player's most recent attacker.
     */
    public void handleFfaCombatLogQuit(Player player) {
        if (!isFfaKillOnQuit()) return;
        if (!players.containsKey(player)) return;

        Player attacker = getFfaCombatLastAttacker(player);
        if (attacker == null || attacker.equals(player) || !players.containsKey(attacker)) return;

        Profile deadProfile = fightPlayers.get(player).getProfile();
        deadProfile.getStats().getLadderStat(players.get(player)).increaseDeaths();
        deadProfile.getStats().resetKillStreak();

        Profile killerProfile = fightPlayers.get(attacker).getProfile();
        killerProfile.getStats().getLadderStat(players.get(attacker)).increaseKills();
        killerProfile.getStats().increaseKillStreak(players.get(attacker));

        increaseFfaSessionKills(attacker);

        // Finalize the quitter's session stats.
        Statistic deadStatistic = statistics.get(player);
        if (deadStatistic != null) deadStatistic.end(true);

        playDeathEffect(attacker, player);

        if (arena.isReKitAfterKill()) {
            applySelectedOrDefaultKit(attacker);
        }

        if (arena.isHealthResetOnKill()) {
            applyHealthResetOnKill(attacker);
            attacker.setFallDistance(0.0F);
        }

        SidebarManager.getInstance().updatePlayerSidebar(attacker);

        // Clear the attacker's combat tag now that the fight is over.
        if (CombatLogUtil.getInstance().isClearOnKill()) {
            this.clearFfaCombat(attacker);
        }

        String deathMessage = LanguageManager.getString("FIGHT.DEATH-MESSAGES.COMBAT-LOG-QUIT")
                .replace("%player%", player.getName())
                .replace("%killer%", attacker.getName());
        this.sendMessage(deathMessage, true);

        NormalLadder quitLadder = players.get(player);
        Bukkit.getPluginManager()
                .callEvent(new FightDeathEvent(
                        player,
                        attacker,
                        FightType.FFA,
                        this,
                        quitLadder != null ? quitLadder.getName() : null,
                        deathMessage));
    }

    /**
     * Increments the FFA session kill counter for {@code killer}. This is the
     * counter shown on the FFA sidebar ({@code %kills%}).
     */
    public void increaseFfaSessionKills(Player killer) {
        Statistic statistic = statistics.computeIfAbsent(
                killer,
                p -> new Statistic(ProfileManager.getInstance().getUuids().get(p)));
        statistic.setKills(statistic.getKills() + 1);
    }

    public void teleportPlayer(Player player) {
        Location spawn = spawnRotation.next(arena.getFfaPositions());
        if (spawn != null) player.teleport(spawn);
    }

    public void sendMessage(String message, boolean spectator) {
        Common.sendMessage(players.keySet(), spectators, message, spectator);
    }

    private void handleRollbackStart() {
        if (!this.open || !this.build) return;

        FightChangeOptimized fightChange = getFightChange();
        if (fightChange == null || !fightChange.hasBlockChanges()) return;

        RollbackTitle.start(fightChange, this::getResetViewers);
        if (!ConfigManager.getBoolean("FFA.ROLLBACK.FREEZE-DURING-RESET")) return;

        this.resetting = true;
        List<Player> fighters = new ArrayList<>(this.players.keySet());
        for (Player player : fighters) {
            teleportPlayer(player);
            for (Player other : fighters) {
                if (!other.equals(player)) PlayerHider.getInstance().hidePlayer(player, other, false);
            }
        }
        for (Player spectator : new ArrayList<>(this.spectators)) {
            spectator.teleport(this.arena.getSpectatorLocation());
        }
    }

    private void handleRollbackFailed() {
        this.resetting = false;
        Common.sendConsoleMMMessage("<red>FFA arena " + arena.getName() + " could not be rolled back and was closed.");
        close(LanguageManager.getString("FFA.ARENA-RESET-FAILED"));
    }

    private Collection<Player> getResetViewers() {
        List<Player> viewers = new ArrayList<>(this.players.keySet());
        viewers.addAll(this.spectators);
        return viewers;
    }

    private void handleRollbackComplete() {
        if (this.resetting) {
            this.resetting = false;
            List<Player> fighters = new ArrayList<>(this.players.keySet());
            for (Player player : fighters) {
                for (Player other : fighters) {
                    if (!other.equals(player)) PlayerHider.getInstance().showPlayer(player, other);
                }
            }
        }

        if (!this.open || !this.build) {
            return;
        }

        if (ConfigManager.getBoolean("FFA.ROLLBACK.TELEPORT-TO-SPAWN")) {
            for (Player player : new ArrayList<>(this.players.keySet())) {
                if (player == null || !player.isOnline()) {
                    continue;
                }
                teleportPlayer(player);
            }
        }

        teleportStuckPlayersAfterRollback();
    }

    private void teleportStuckPlayersAfterRollback() {
        if (!this.open || !this.build) {
            return;
        }

        List<Player> activePlayers = new ArrayList<>(this.players.keySet());

        for (Player spectator : new ArrayList<>(this.spectators)) {
            if (spectator == null || !spectator.isOnline()) {
                continue;
            }

            if (!isPlayerStuck(spectator)) {
                continue;
            }

            if (!activePlayers.isEmpty()) {
                spectator.teleport(activePlayers.get(random.nextInt(activePlayers.size())));
            } else if (!this.arena.getFfaPositions().isEmpty()) {
                spectator.teleport(spawnRotation.next(this.arena.getFfaPositions()));
            } else {
                spectator.teleport(this.arena.getSpectatorLocation());
            }
        }

        for (Player player : activePlayers) {
            if (player == null || !player.isOnline()) {
                continue;
            }

            if (!isPlayerStuck(player)) {
                continue;
            }

            player.teleport(player.getWorld()
                    .getHighestBlockAt(player.getLocation())
                    .getLocation()
                    .add(0, 1, 0));
        }
    }

    @Override
    public FightChangeOptimized getFightChange() {
        if (this.getBuildRollback() == null) return null;
        return this.getBuildRollback().getFightChange();
    }

    @Override
    public void addSpectator(Player player, Player target, boolean teleport, boolean message) {
        if (this.spectators.contains(player)) {
            return;
        }

        FFASpectateStartEvent ffaSpectateStartEvent = new FFASpectateStartEvent(player, this);
        Bukkit.getPluginManager().callEvent(ffaSpectateStartEvent);
        if (ffaSpectateStartEvent.isCancelled()) {
            return;
        }

        // If the spectator was spectating another match/FFA, remove them first.
        Spectatable previousSpectatable =
                SpectatorManager.getInstance().getSpectators().get(player);
        if (previousSpectatable != null) {
            previousSpectatable.removeSpectator(player);
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);

        this.spectators.add(player);
        ArenaEnvironment.apply(player, this.arena);
        SpectatorManager.getInstance().getSpectators().put(player, this);
        profile.setStatus(ProfileStatus.SPECTATE);
        this.addPlayerToBelowName(player);

        // Hide spectator from players.
        for (Player eventPlayer : this.players.keySet()) {
            PlayerHider.getInstance().hidePlayer(eventPlayer, player);
            PlayerHider.getInstance().showPlayer(player, eventPlayer);
        }

        // Hide spectators from each other.
        for (Player eventSpectator : this.spectators) {
            if (!eventSpectator.equals(player)) {
                PlayerHider.getInstance().hidePlayer(eventSpectator, player);
                PlayerHider.getInstance().hidePlayer(player, eventSpectator);
            }
        }

        // Hide players outside this FFA from the spectator.
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.equals(player) && !this.players.containsKey(online) && !this.spectators.contains(online)) {
                PlayerHider.getInstance().hidePlayer(player, online, false);
                PlayerHider.getInstance().hidePlayer(online, player);
            }
        }

        if (this.border != null) this.border.syncViewers();

        if (target != null && this.players.containsKey(target)) {
            player.teleport(target);
        } else {
            if (players.isEmpty()) {
                this.teleportPlayer(player);
            } else {
                player.teleport(new ArrayList<>(players.keySet()).get(random.nextInt(players.size())));
            }
        }

        if (profile.isStaffMode()) {
            InventoryManager.getInstance().setStaffModeInventory(player);
            player.setFlySpeed((float) InventoryManager.STAFF_SPECTATOR_SPEED / 10);
        } else InventoryManager.getInstance().setInventory(player, Inventory.InventoryType.SPECTATE_FFA);

        if (message) {
            this.sendMessage(
                    LanguageManager.getString("FFA.GAME.SPECTATE-START").replace("%player%", player.getName()), true);
        }

        SpectatorManager.getInstance().getSpectatorMenuGui().update();
    }

    @Override
    public void removeSpectator(Player player) {
        if (!this.spectators.contains(player)) {
            return;
        }

        this.spectators.remove(player);
        SpectatorManager.getInstance().getSpectators().remove(player);
        this.removePlayerFromBelowName(player);
        if (this.border != null) this.border.syncViewers();

        if (ZonePractice.getInstance().isEnabled() && player.isOnline()) {
            InventoryManager.getInstance().setLobbyInventory(player, true);
        }

        SpectatorManager.getInstance().getSpectatorMenuGui().update();

        FFASpectateEndEvent ffaSpectateEndEvent = new FFASpectateEndEvent(player, this);
        Bukkit.getPluginManager().callEvent(ffaSpectateEndEvent);
    }

    private static final String BUILD_ON = GUIFile.getString("GUIS.SPECTATOR-MENU.ICONS.FFA-ICON.BUILD-STATUS.ENABLED");
    private static final String BUILD_OFF =
            GUIFile.getString("GUIS.SPECTATOR-MENU.ICONS.FFA-ICON.BUILD-STATUS.DISABLED");

    @Override
    public GUIItem getSpectatorMenuItem() {
        return GUIFile.getGuiItem("GUIS.SPECTATOR-MENU.ICONS.FFA-ICON")
                .setMaterial(arena.getIcon().getType())
                .setDamage(Common.getItemDamage(arena.getIcon()))
                .replace("%players%", String.valueOf(players.size()))
                .replace("%spectators%", String.valueOf(spectators.size()))
                .replace("%arena%", arena.getDisplayName())
                .replace("%build_status%", arena.isBuild() ? BUILD_ON : BUILD_OFF);
    }

    @Override
    public List<Player> getActivePlayerList() {
        return new ArrayList<>(players.keySet());
    }

    @Override
    public boolean canDisplay() {
        return this.open;
    }

    @Override
    public boolean isBuild() {
        return this.build;
    }

    @Override
    public boolean isMapBlowable() {
        return this.mapBlowable;
    }

    @Override
    public Cuboid getCuboid() {
        return arena.getCuboid();
    }

    @Override
    public Cuboid getBorderArea() {
        return arena.getCuboid();
    }

    @Override
    public Collection<Player> getBorderTargets() {
        return players.keySet();
    }

    @Override
    public Collection<Player> getBorderViewers() {
        List<Player> viewers = new ArrayList<>(players.size() + spectators.size());
        viewers.addAll(players.keySet());
        viewers.addAll(spectators);
        return viewers;
    }

    @Override
    public Location getSpectatorLocation() {
        return arena.getSpectatorLocation();
    }

    private void addPlayerToBelowName(Player player) {
        if (!this.arena.isHealthBelowName()) {
            return;
        }

        MatchManager.getInstance().getBelowNameManager().initForUser(player);
    }

    private void removePlayerFromBelowName(Player player) {
        if (!this.arena.isHealthBelowName()) {
            return;
        }

        MatchManager.getInstance().getBelowNameManager().cleanUpForUser(player);
    }
}

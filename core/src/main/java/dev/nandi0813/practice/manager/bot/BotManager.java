package dev.nandi0813.practice.manager.bot;

import static dev.nandi0813.practice.util.PermanentConfig.FIGHT_ENTITY;

import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import dev.nandi0813.api.Interface.BotOpponent;
import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.api.Interface.BotProvider;
import dev.nandi0813.api.Interface.BotSetup;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.api.BotRegistryImpl;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.border.ShrinkingBorder;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.fight.util.BlockUtil;
import dev.nandi0813.practice.manager.gui.guis.SpectatorTargetsGui;
import dev.nandi0813.practice.manager.gui.guis.selectors.LadderSelectorGui;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.inventory.inventories.LobbyInventory;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupArrowEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.scheduler.BukkitTask;

public final class BotManager implements Listener, AutoCloseable {

    public record StartResult(BotMatch match, String errorKey) {}

    public record Denial(String errorKey, String messageKey, String details) {
        public String message() {
            return LanguageManager.getString("BOT-PRACTICE.REASONS." + messageKey)
                    .replace("%items%", details);
        }
    }

    private final ZonePractice plugin;
    private final Set<UUID> pending = ConcurrentHashMap.newKeySet();
    private final Set<UUID> pendingLeaders = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Integer> pendingBots = new ConcurrentHashMap<>();
    private final Map<UUID, BotMatch> active = new ConcurrentHashMap<>();
    private final Map<UUID, BotPracticeResult> latestResults = new HashMap<>();
    private final Map<UUID, BukkitTask> resultExpiry = new HashMap<>();
    private final Map<UUID, BotSetup> latestSetups = new HashMap<>();
    private final Map<UUID, BotOptions> pendingSetups = new HashMap<>();
    private final Map<UUID, BukkitTask> pendingExpiry = new HashMap<>();
    private final Map<UUID, BotMatch> bodies = new HashMap<>();
    private volatile boolean closing;

    public BotManager(ZonePractice plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public BotMatch getMatch(UUID playerId) {
        return active.get(playerId);
    }

    public BotMatch getCombatMatch(Entity entity) {
        if (entity == null) return null;
        UUID entityId = entity.getUniqueId();
        BotMatch humanMatch = active.get(entityId);
        if (humanMatch != null) return humanMatch;
        BotMatch bodyMatch = bodies.get(entityId);
        return bodyMatch != null && bodyMatch.ownsLiveBody(entityId) ? bodyMatch : null;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPearlTeleport(PlayerTeleportEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) return;
        BotMatch match = getCombatMatch(event.getPlayer());
        if (match == null) return;

        Location destination = event.getTo();
        if (match.getState() != BotMatch.State.LIVE || destination == null) {
            event.setCancelled(true);
            return;
        }

        NormalArena arena = match.getArena();
        Cuboid cuboid = arena.getCuboid();
        World world = destination.getWorld();
        try {
            destination.checkFinite();
        } catch (IllegalArgumentException exception) {
            event.setCancelled(true);
            return;
        }
        if (world == null
                || !world.getName().equals(cuboid.getWorld().getName())
                || !cuboid.contains(destination)
                || !cuboid.contains(destination.clone().add(0, 1.8, 0))
                || destination.getBlockY() <= (arena.isDeadZone() ? arena.getDeadZoneValue() : cuboid.getLowerY())
                || !world.getWorldBorder().isInside(destination)
                || !world.isChunkLoaded(destination.getBlockX() >> 4, destination.getBlockZ() >> 4)) {
            event.setCancelled(true);
        }
    }

    public void bodySpawned(UUID entityId, BotMatch match) {
        BotIdentity.requireMainThread();
        bodies.put(entityId, match);
    }

    public void bodyRemoved(UUID entityId, BotMatch match) {
        BotIdentity.requireMainThread();
        if (entityId != null) bodies.remove(entityId, match);
    }

    public static Entity resolveDamager(Entity damager) {
        return damager instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter
                ? shooter
                : damager;
    }

    /** Explosions from non-living sources (end crystals, TNT) have no attacker: they count as environment damage. */
    private static boolean isEnvironmentExplosion(EntityDamageEvent event, Entity damager) {
        return event.getCause() == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION
                && !(damager instanceof LivingEntity)
                && !(damager instanceof Projectile);
    }

    public BotPracticeResult getLatestResult(UUID humanId) {
        BotIdentity.requireMainThread();
        return latestResults.get(humanId);
    }

    public BotPracticeResult getResult(UUID humanId, UUID token) {
        BotIdentity.requireMainThread();
        BotPracticeResult result = latestResults.get(humanId);
        return result != null && result.token().equals(token) ? result : null;
    }

    public void dismissResult(UUID humanId, UUID token) {
        BotIdentity.requireMainThread();
        if (getResult(humanId, token) != null) clearResult(humanId);
    }

    public void clearResult(UUID humanId) {
        BotIdentity.requireMainThread();
        BukkitTask task = resultExpiry.remove(humanId);
        if (task != null) task.cancel();
        latestResults.remove(humanId);
        if (latestSetups.remove(humanId) != null) removeRematchItem(humanId);
    }

    public void storeResult(BotPracticeResult result) {
        storeResult(result, null);
    }

    /** Stores the result and the setup to start again; both expire after 1200 ticks. */
    public void storeResult(BotPracticeResult result, BotSetup setup) {
        BotIdentity.requireMainThread();
        if (closing || !plugin.isEnabled()) return;
        UUID humanId = result.humanId();
        clearResult(humanId);
        latestResults.put(humanId, result);
        if (setup != null) latestSetups.put(humanId, setup);
        BukkitTask task = Bukkit.getScheduler()
                .runTaskLater(
                        plugin,
                        () -> {
                            if (latestResults.get(humanId) == result) {
                                latestResults.remove(humanId);
                                resultExpiry.remove(humanId);
                                if (latestSetups.remove(humanId) != null) removeRematchItem(humanId);
                            }
                        },
                        1200L);
        resultExpiry.put(humanId, task);
        if (setup != null && ConfigManager.getBoolean("MATCH-SETTINGS.REMATCH.ENABLED")) {
            Bukkit.getScheduler()
                    .runTaskLater(
                            plugin,
                            () -> {
                                if (latestSetups.get(humanId) == setup) giveRematchItem(humanId, setup);
                            },
                            5L);
        }
    }

    /** Wins needed for a bot match, kept within the supported 1-10. */
    public static int clampWins(int wins) {
        return Math.max(1, Math.min(10, wins));
    }

    public BotSetup getLastSetup(UUID humanId) {
        BotIdentity.requireMainThread();
        return latestSetups.get(humanId);
    }

    /** Opens the ladder selector for a bot match with {@code options}; the choice expires after 1200 ticks. */
    public void openSetup(Player player, BotOptions options) {
        BotIdentity.requireMainThread();
        if (!isAvailable()) {
            Common.sendMMMessage(player, LanguageManager.getString("BOT-PRACTICE.UNAVAILABLE"));
            return;
        }
        UUID uuid = player.getUniqueId();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null
                || profile.getStatus() != ProfileStatus.LOBBY
                || active.containsKey(uuid)
                || pending.contains(uuid)) {
            Common.sendMMMessage(player, LanguageManager.getString("BOT-PRACTICE.BUSY"));
            return;
        }
        String partyError = partyDenial(player);
        if (partyError != null) {
            Common.sendMMMessage(player, LanguageManager.getString("BOT-PRACTICE." + partyError));
            return;
        }
        clearPendingSetup(uuid);
        pendingSetups.put(uuid, options);
        pendingExpiry.put(
                uuid,
                Bukkit.getScheduler()
                        .runTaskLater(
                                plugin,
                                () -> {
                                    pendingSetups.remove(uuid);
                                    pendingExpiry.remove(uuid);
                                },
                                1200L));
        new LadderSelectorGui(profile, MatchType.BOT).open(player);
    }

    public BotOptions getPendingOptions(UUID playerId) {
        BotIdentity.requireMainThread();
        return pendingSetups.get(playerId);
    }

    public void clearPendingSetup(UUID playerId) {
        BotIdentity.requireMainThread();
        BukkitTask task = pendingExpiry.remove(playerId);
        if (task != null) task.cancel();
        pendingSetups.remove(playerId);
    }

    /** Starts the match chosen in the selectors with the pending options; tells the player why on failure. */
    public String startSelected(Player player, NormalLadder ladder, Arena chosenArena, int winsNeeded) {
        return startSelected(player, ladder, chosenArena, winsNeeded, 1);
    }

    /** Like {@link #startSelected(Player, NormalLadder, Arena, int)}; the party size is the minimum team size. */
    public String startSelected(Player player, NormalLadder ladder, Arena chosenArena, int winsNeeded, int teamSize) {
        BotIdentity.requireMainThread();
        BotOptions options = pendingSetups.get(player.getUniqueId());
        if (options == null) {
            Common.sendMMMessage(player, LanguageManager.getString("BOT-PRACTICE.SETUP-EXPIRED"));
            return "INVALID-SETUP";
        }
        String error = startSetup(
                player,
                ladder,
                chosenArena,
                winsNeeded,
                options,
                Math.max(teamSize, humansOf(player).size()));
        if (error == null) clearPendingSetup(player.getUniqueId());
        return error;
    }

    /** Starts a match from a setup, for example a rematch; tells the player why on failure. */
    public String startSetup(Player player, BotSetup setup) {
        BotIdentity.requireMainThread();
        NormalLadder ladder = LadderManager.getInstance().getLadder(setup.ladderName());
        Arena arena =
                setup.arenaName() == null ? null : ArenaManager.getInstance().getNormalArena(setup.arenaName());
        if (ladder == null || (setup.arenaName() != null && arena == null)) {
            Common.sendMMMessage(player, LanguageManager.getString("BOT-PRACTICE.INVALID-SETUP"));
            return "INVALID-SETUP";
        }
        return startSetup(
                player,
                ladder,
                arena,
                setup.winsNeeded(),
                setup.options(),
                Math.max(setup.teamSize(), humansOf(player).size()));
    }

    /** The online players that fight on the human team: the party with the leader first, or just the player. */
    private static List<Player> humansOf(Player player) {
        Party party = PartyManager.getInstance().getParty(player);
        if (party == null) return List.of(player);
        List<Player> result = new ArrayList<>();
        result.add(player);
        for (Player member : party.getMembers()) {
            if (member != player && member.isOnline()) result.add(member);
        }
        return List.copyOf(result);
    }

    /** Only the leader can start bot practice for a party; null when the player may start it. */
    public String partyDenial(Player leader) {
        Party party = PartyManager.getInstance().getParty(leader);
        return party != null && !leader.equals(party.getLeader()) ? "PARTY-LEADER-ONLY" : null;
    }

    /** Starts a match; a null arena picks one automatically. Tells the player why on failure. */
    public String startSetup(
            Player player, NormalLadder ladder, Arena chosenArena, int winsNeeded, BotOptions options) {
        return startSetup(
                player,
                ladder,
                chosenArena,
                winsNeeded,
                options,
                Math.max(1, humansOf(player).size()));
    }

    public String startSetup(
            Player player, NormalLadder ladder, Arena chosenArena, int winsNeeded, BotOptions options, int teamSize) {
        BotIdentity.requireMainThread();
        Arena arena = chosenArena != null ? chosenArena : pickArena(ladder);
        String error = partyDenial(player);
        if (error != null) {
            Common.sendMMMessage(player, failureMessage(error, ladder, chosenArena));
            return error;
        }
        if (arena != null)
            error = start(humansOf(player), ladder, arena, winsNeeded, teamSize, options, chosenArena != null)
                    .errorKey();
        else if (!isAvailable()) error = "UNAVAILABLE";
        else error = validateLadder(ladder) != null ? validateLadder(ladder) : "NO-ARENA";
        if (error != null) Common.sendMMMessage(player, failureMessage(error, ladder, chosenArena));
        return error;
    }

    /** Starts the player's last bot setup again, from the chat result or the lobby rematch item. */
    public String rematch(Player player) {
        BotIdentity.requireMainThread();
        BotSetup setup = latestSetups.get(player.getUniqueId());
        if (setup == null) {
            Common.sendMMMessage(player, LanguageManager.getString("BOT-PRACTICE.NO-REMATCH"));
            return "INVALID-SETUP";
        }
        return startSetup(player, setup);
    }

    private void giveRematchItem(UUID humanId, BotSetup setup) {
        Player player = Bukkit.getPlayer(humanId);
        Profile profile = player == null ? null : ProfileManager.getInstance().getProfile(player);
        if (profile == null
                || profile.getStatus() != ProfileStatus.LOBBY
                || MatchManager.getInstance().getRematchRequest(player) != null) return;
        if (InventoryManager.getInstance().getPlayerInventory(player) instanceof LobbyInventory lobbyInventory) {
            lobbyInventory.addRematchItem(
                    player,
                    LanguageManager.getString("BOT-PRACTICE.REMATCH-OPPONENT")
                            .replace("%bot%", LanguageManager.getString("BOT-PRACTICE.BOT-NAME"))
                            .replace("%difficulty%", setup.options().label()));
        }
    }

    private void removeRematchItem(UUID humanId) {
        Player player = Bukkit.getPlayer(humanId);
        Profile profile = player == null ? null : ProfileManager.getInstance().getProfile(player);
        if (profile == null
                || MatchManager.getInstance().getRematchRequest(player) != null
                || (profile.getStatus() != ProfileStatus.LOBBY && profile.getStatus() != ProfileStatus.SPECTATE))
            return;
        if (InventoryManager.getInstance().getPlayerInventory(player) instanceof LobbyInventory lobbyInventory)
            lobbyInventory.removeRematchItem(player);
    }

    public boolean isAvailable() {
        BotProvider provider = provider();
        if (provider == null || closing || !plugin.isEnabled() || !ZonePractice.isFullyLoaded()) return false;
        try {
            return provider.isAvailable();
        } catch (RuntimeException failure) {
            plugin.getLogger().log(Level.WARNING, "Bot provider availability check failed.", failure);
            return false;
        }
    }

    private static BotProvider provider() {
        return BotRegistryImpl.getInstance().getProvider();
    }

    public boolean isClosing() {
        return closing;
    }

    public StartResult start(Player human, NormalLadder ladder, Arena requestedArena, int winsNeeded) {
        BotIdentity.requireMainThread();
        BotProvider provider = provider();
        BotOptions options;
        try {
            options = provider == null ? null : provider.getDefaultOptions();
        } catch (RuntimeException failure) {
            plugin.getLogger().log(Level.WARNING, "Could not read bot provider default options.", failure);
            return new StartResult(null, "UNAVAILABLE");
        }
        return start(human, ladder, requestedArena, winsNeeded, options);
    }

    public StartResult start(
            Player human, NormalLadder ladder, Arena requestedArena, int winsNeeded, BotOptions options) {
        return start(human, ladder, requestedArena, winsNeeded, options, true);
    }

    public StartResult start(
            Player human,
            NormalLadder ladder,
            Arena requestedArena,
            int winsNeeded,
            BotOptions options,
            boolean arenaChosen) {
        return start(List.of(human), ladder, requestedArena, winsNeeded, 1, options, arenaChosen);
    }

    /** Starts a team match; {@code humans} lists the leader first and all of them fight on team 0. */
    public StartResult start(
            List<Player> humans,
            NormalLadder ladder,
            Arena requestedArena,
            int winsNeeded,
            int teamSize,
            BotOptions options,
            boolean arenaChosen) {
        BotIdentity.requireMainThread();
        if (humans == null || humans.isEmpty()) return new StartResult(null, "INVALID-SETUP");
        Player leader = humans.getFirst();
        for (Player human : humans) {
            String validation = validate(human, leader, ladder, requestedArena, winsNeeded);
            if (validation != null) return new StartResult(null, validation);
        }
        if (teamSize < 1 || teamSize > BotSetup.MAX_TEAM_SIZE || teamSize < humans.size())
            return new StartResult(null, "TEAM-TOO-SMALL");
        if (options == null) return new StartResult(null, "INVALID-SETUP");
        BotProvider provider = provider();
        int bots = teamSize * 2 - humans.size();
        if (bots > limit(provider.getMaxBotsPerMatch(), 1, 2 * BotSetup.MAX_TEAM_SIZE - 1))
            return new StartResult(null, "TOO-MANY-BOTS");
        UUID leaderId = leader.getUniqueId();
        List<UUID> ids = humans.stream().map(Player::getUniqueId).toList();
        for (UUID id : ids) {
            if (active.containsKey(id) || !pending.add(id)) {
                releasePending(ids, leaderId);
                return new StartResult(null, "BUSY");
            }
        }
        pendingLeaders.add(leaderId);
        pendingBots.put(leaderId, bots);
        if (matchCount() > limit(provider.getMaxActiveMatches(), 1, 64)
                || botCount() > limit(provider.getMaxTotalBots(), 1, 256)) {
            releasePending(ids, leaderId);
            return new StartResult(null, "CAPACITY");
        }
        NormalArena arena = requestedArena.getAvailableArena(ladder);
        loadSpawnChunks(arena);
        if (arena == null || !legalPair(arena)) {
            releasePending(ids, leaderId);
            return new StartResult(null, "NO-ARENA");
        }
        UUID sessionId = UUID.randomUUID();
        if (!ArenaManager.getInstance().tryAcquireBotArena(arena, sessionId)) {
            releasePending(ids, leaderId);
            return new StartResult(null, "NO-ARENA");
        }
        BotMatch match = null;
        try {
            match = new BotMatch(
                    this,
                    humans,
                    ladder,
                    arena,
                    sessionId,
                    winsNeeded,
                    teamSize,
                    provider,
                    options,
                    limit(provider.getStartTimeoutTicks(), 20, 1200),
                    limit(provider.getMaxMatchDurationSeconds(), 30, 3600));
            match.setPlayerSelectedArena(arenaChosen);
            for (UUID id : ids) {
                active.put(id, match);
                clearResult(id);
            }
            releasePending(ids, leaderId);
            match.startMatch();
            if (match.getState() == BotMatch.State.CLOSED
                    || match.getState() == BotMatch.State.FINISHING
                    || active.get(leaderId) != match) return new StartResult(null, "FAILED");
            return new StartResult(match, null);
        } catch (RuntimeException | Error failure) {
            if (match != null) {
                try {
                    match.endMatch();
                } catch (RuntimeException | Error cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
            } else {
                ArenaManager.getInstance().releaseBotArena(arena, sessionId);
            }
            plugin.getLogger().log(Level.SEVERE, "Failed to start bot practice.", failure);
            return new StartResult(null, "FAILED");
        } finally {
            releasePending(ids, leaderId);
        }
    }

    private void releasePending(List<UUID> ids, UUID leaderId) {
        pending.removeAll(ids);
        pendingLeaders.remove(leaderId);
        pendingBots.remove(leaderId);
    }

    /** Matches that are running or being started; a team match holds several players. */
    private int matchCount() {
        return new HashSet<>(active.values()).size() + pendingLeaders.size();
    }

    /** Bots of the running matches plus the bots reserved by matches being started. */
    private int botCount() {
        return distinctMatches().stream().mapToInt(BotMatch::getBotCount).sum()
                + pendingBots.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** Clamps a provider limit to the range the core supports. */
    private static int limit(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /** The largest team size the bots-per-match limit allows with {@code humans} human fighters. */
    public int maxTeamSize(int humans) {
        BotProvider provider = provider();
        int perMatch = provider == null
                ? 2 * BotSetup.MAX_TEAM_SIZE - 1
                : limit(provider.getMaxBotsPerMatch(), 1, 2 * BotSetup.MAX_TEAM_SIZE - 1);
        return Math.max(humans, Math.min(BotSetup.MAX_TEAM_SIZE, (perMatch + humans) / 2));
    }

    /** Live bot matches, each once. */
    public List<BotMatch> distinctMatches() {
        return new ArrayList<>(new LinkedHashSet<>(active.values()));
    }

    public Arena pickArena(NormalLadder ladder) {
        if (ladder == null) return null;
        List<Arena> arenas = new ArrayList<>(ladder.getArenas());
        Collections.shuffle(arenas);
        for (Arena arena : arenas) {
            if (!arena.isEnabled()
                    || arena.isFrozen()
                    || !arena.getAssignedLadders().contains(ladder)) continue;
            NormalArena available = arena.getAvailableArena(ladder);
            loadSpawnChunks(available);
            if (legalPair(available)) return arena;
        }
        return null;
    }

    private String validate(Player human, Player leader, NormalLadder ladder, Arena arena, int winsNeeded) {
        if (!isAvailable()) return "UNAVAILABLE";
        if (human == null || ladder == null || arena == null || !human.isOnline() || closing) return "INVALID-SETUP";
        UUID uuid = human.getUniqueId();
        if (BotIdentity.isManaged(uuid) || active.containsKey(uuid) || pending.contains(uuid)) return "BUSY";
        Profile cached = ProfileManager.getInstance().getProfiles().get(uuid);
        if (cached == null) return "INVALID-SETUP";
        Profile profile = ProfileManager.getInstance().getProfile(human);
        if (profile == null
                || profile.getStatus() != ProfileStatus.LOBBY
                || profile.isStaffMode()
                || profile.getFollowTarget() != null
                || PartyManager.getInstance().getParty(human)
                        != PartyManager.getInstance().getParty(leader)
                || SpectatorManager.getInstance().getSpectators().containsKey(human)
                || MatchManager.getInstance().getLiveMatchByPlayer(human) != null) return "BUSY";
        BotProvider provider = provider();
        if (matchCount() >= limit(provider.getMaxActiveMatches(), 1, 64)
                || botCount() >= limit(provider.getMaxTotalBots(), 1, 256)) return "CAPACITY";
        if (winsNeeded < 1 || winsNeeded > 10) return "INVALID-WINS";
        String ladderError = validateLadder(ladder);
        if (ladderError != null) return ladderError;
        NormalArena available = arena.getAvailableArena(ladder);
        loadSpawnChunks(available);
        Denial arenaDenial = arenaDenial(ladder, arena);
        if (arenaDenial != null) return arenaDenial.errorKey();
        return null;
    }

    /** Ladder checks for bot practice, without player or arena state; null when the ladder is eligible. */
    public String validateLadder(NormalLadder ladder) {
        Denial denial = ladderDenial(ladder);
        return denial == null ? null : denial.errorKey();
    }

    public Denial ladderDenial(NormalLadder ladder) {
        if (ladder == null) return new Denial("INVALID-LADDER", "LADDER-MISSING", "");
        if (ladder.getType() != LadderType.BASIC && ladder.getType() != LadderType.BUILD)
            return new Denial("INVALID-LADDER", "LADDER-TYPE", "");
        if (!ladder.isEnabled()) return new Denial("INVALID-LADDER", "LADDER-DISABLED", "");
        if (ladder.isFrozen()) return new Denial("INVALID-LADDER", "LADDER-FROZEN", "");
        if (ladder.getKitData() == null || !ladder.getKitData().isSet())
            return new Denial("INVALID-LADDER", "LADDER-NO-KIT", "");
        if (!ladder.getMatchTypes().contains(MatchType.BOT))
            return new Denial("LADDER-DISABLED-FOR-BOTS", "BOTS-DISABLED", "");
        if (ladder.getAttackCooldownModifier() != 1.0)
            return new Denial("UNSUPPORTED-LADDER-SETTINGS", "HIT-DELAY", "");
        if (ladder.getStartCountdown() < 0 || ladder.getStartCountdown() > 30)
            return new Denial("UNSUPPORTED-LADDER-SETTINGS", "START-COUNTDOWN", "");
        if (ladder.getRoundEndDelay() < 0 || ladder.getRoundEndDelay() > 30)
            return new Denial("UNSUPPORTED-LADDER-SETTINGS", "ROUND-END-DELAY", "");
        if (ladder.getBorderSettings().isEnabled()) return new Denial("BORDER-UNSUPPORTED", "BORDER", "");
        List<String> unsupported = unsupportedItems(ladder);
        return unsupported.isEmpty() ? null : new Denial("UNSUPPORTED-KIT", "KIT", String.join(", ", unsupported));
    }

    public Denial arenaDenial(NormalLadder ladder, Arena arena) {
        if (arena == null) return new Denial("INVALID-ARENA", "ARENA-MISSING", "");
        if (!arena.isEnabled()) return new Denial("INVALID-ARENA", "ARENA-DISABLED", "");
        if (arena.isFrozen()) return new Denial("INVALID-ARENA", "ARENA-FROZEN", "");
        if (ladder == null || !arena.getAssignedLadders().contains(ladder))
            return new Denial("INVALID-ARENA", "ARENA-UNASSIGNED", "");
        NormalArena available = arena.getAvailableArena(ladder);
        if (available == null) return new Denial("NO-ARENA", "ARENA-BUSY", "");
        if (available.getCuboid() == null) return new Denial("NO-ARENA", "ARENA-REGION", "");
        boolean spawnsLoaded = true;
        for (Location spawn : new Location[] {available.getPosition1(), available.getPosition2()}) {
            if (spawn == null || spawn.getWorld() == null) return new Denial("NO-ARENA", "ARENA-SPAWN-UNLOADED", "");
            if (!spawn.getWorld().isChunkLoaded(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4)) spawnsLoaded = false;
        }
        // Idle arenas keep no chunks loaded; the start path loads the spawns and checks them before the match.
        if (spawnsLoaded && !legalPair(available)) return new Denial("NO-ARENA", "ARENA-SPAWN-UNSAFE", "");
        return null;
    }

    public String failureMessage(String error, NormalLadder ladder, Arena arena) {
        if (Set.of(
                        "INVALID-LADDER",
                        "LADDER-DISABLED-FOR-BOTS",
                        "UNSUPPORTED-LADDER-SETTINGS",
                        "BORDER-UNSUPPORTED",
                        "UNSUPPORTED-KIT")
                .contains(error)) {
            Denial denial = ladderDenial(ladder);
            if (denial != null) return formatNames(denial.message(), ladder, arena);
        }
        if (("INVALID-ARENA".equals(error) || "NO-ARENA".equals(error)) && arena != null) {
            Denial denial = arenaDenial(ladder, arena);
            if (denial != null) return formatNames(denial.message(), ladder, arena);
        }
        if ("NO-ARENA".equals(error) && arena == null) {
            List<Arena> assigned = ArenaManager.getInstance().getNormalArenas().stream()
                    .filter(candidate ->
                            ladder != null && candidate.getAssignedLadders().contains(ladder))
                    .toList();
            if (assigned.isEmpty())
                return LanguageManager.getString("BOT-PRACTICE.REASONS.NO-ASSIGNED-ARENAS")
                        .replace("%ladder%", ladder == null ? "?" : ladder.getName());
            String reasons = assigned.stream()
                    .map(candidate -> {
                        Denial denial = arenaDenial(ladder, candidate);
                        return denial == null
                                ? null
                                : candidate.getName() + ": " + formatNames(denial.message(), ladder, candidate);
                    })
                    .filter(java.util.Objects::nonNull)
                    .collect(java.util.stream.Collectors.joining("; "));
            if (!reasons.isEmpty())
                return LanguageManager.getString("BOT-PRACTICE.REASONS.NO-AVAILABLE-ARENAS")
                        .replace("%reasons%", reasons);
        }
        return formatNames(LanguageManager.getString("BOT-PRACTICE." + error), ladder, arena);
    }

    private static String formatNames(String message, NormalLadder ladder, Arena arena) {
        return message.replace("%ladder%", ladder == null ? "?" : ladder.getName())
                .replace("%arena%", arena == null ? "?" : arena.getName());
    }

    private List<String> unsupportedItems(NormalLadder ladder) {
        var data = ladder.getKitData();
        if (data == null || !data.isSet()) return List.of();
        BotProvider provider = provider();
        if (provider == null) return List.of();
        Set<String> unsupported = new TreeSet<>();
        for (ItemStack[] items : new ItemStack[][] {data.getArmor(), data.getStorage(), data.getExtra()}) {
            if (items == null) continue;
            for (ItemStack item : items) {
                if (item == null || item.getType().isAir()) continue;
                if (!isSupported(provider, item)) unsupported.add(describe(item));
            }
        }
        return List.copyOf(unsupported);
    }

    private boolean isSupported(BotProvider provider, ItemStack item) {
        try {
            return provider.isSupportedItem(item.clone());
        } catch (RuntimeException failure) {
            plugin.getLogger().log(Level.WARNING, "Bot provider item check failed.", failure);
            return false;
        }
    }

    private static String describe(ItemStack item) {
        if ((item.getType() == Material.POTION || item.getType() == Material.SPLASH_POTION)
                && item.getItemMeta() instanceof PotionMeta meta) {
            return meta.getBasePotionType() == null
                    ? "custom potion"
                    : meta.getBasePotionType().name().toLowerCase(Locale.ROOT);
        }
        return item.getType().getKey().getKey().replace('_', ' ');
    }

    /** Loads unloaded spawn chunks; arena chunks are not kept loaded between matches. */
    private static void loadSpawnChunks(NormalArena arena) {
        if (arena == null) return;
        for (Location location : new Location[] {arena.getPosition1(), arena.getPosition2()}) {
            if (location == null
                    || location.getWorld() == null
                    || !Double.isFinite(location.getX())
                    || !Double.isFinite(location.getZ())) continue;
            int chunkX = location.getBlockX() >> 4;
            int chunkZ = location.getBlockZ() >> 4;
            if (!location.getWorld().isChunkLoaded(chunkX, chunkZ))
                location.getWorld().getChunkAt(chunkX, chunkZ);
        }
    }

    private static boolean legalPair(NormalArena arena) {
        return arena != null
                && arena.getCuboid() != null
                && isLegalSpawn(arena, arena.getPosition1())
                && isLegalSpawn(arena, arena.getPosition2());
    }

    public static boolean isLegalSpawn(NormalArena arena, Location location) {
        if (arena == null || arena.getCuboid() == null || location == null || location.getWorld() == null) return false;
        try {
            location.checkFinite();
        } catch (IllegalArgumentException invalid) {
            return false;
        }
        World world = Bukkit.getWorld(location.getWorld().getUID());
        if (world == null
                || world != location.getWorld()
                || location.getY() < world.getMinHeight()
                || location.getY() + 1.8 >= world.getMaxHeight()
                || !world.getWorldBorder().isInside(location)
                || !arena.getCuboid().contains(location)
                || !arena.getCuboid().contains(location.clone().add(0, 1.8, 0))) return false;
        if (!world.isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) return false;
        Block feet = location.getBlock();
        Block head = feet.getRelative(BlockFace.UP);
        Block support = feet.getRelative(BlockFace.DOWN);
        return support.getType().isSolid()
                && !support.isLiquid()
                && feet.isPassable()
                && !feet.isLiquid()
                && head.isPassable()
                && !head.isLiquid();
    }

    public void closed(BotMatch match) {
        if (match == null) return;
        for (Player human : match.getHumans()) active.remove(human.getUniqueId(), match);
    }

    public boolean owns(BotMatch match) {
        return match != null && active.get(match.getHumanId()) == match;
    }

    public void closeAll(BotPracticeResult.Reason reason) {
        BotIdentity.requireMainThread();
        for (BotMatch match : distinctMatches()) {
            try {
                match.close(false, reason);
            } catch (RuntimeException | Error failure) {
                plugin.getLogger().log(Level.SEVERE, "Could not close bot match.", failure);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID humanId = event.getPlayer().getUniqueId();
        BotMatch match = active.get(humanId);
        if (match != null) match.closeForDisconnect(event.getPlayer());
        clearResult(humanId);
        clearPendingSetup(humanId);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        UUID humanId = event.getPlayer().getUniqueId();
        BotMatch match = active.get(humanId);
        if (match != null) match.closeForDisconnect(event.getPlayer());
        clearResult(humanId);
        clearPendingSetup(humanId);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAcceptedDamage(EntityDamageByEntityEvent event) {
        Entity attacker = isEnvironmentExplosion(event, event.getDamager())
                ? event.getDamageSource().getCausingEntity()
                : resolveDamager(event.getDamager());
        if (attacker == null) return;
        BotMatch victimMatch = getCombatMatch(event.getEntity());
        BotMatch attackerMatch = getCombatMatch(attacker);
        double damage = event.getFinalDamage();
        if (victimMatch == null
                || victimMatch != attackerMatch
                || victimMatch.getState() != BotMatch.State.LIVE
                || attacker.getUniqueId().equals(event.getEntity().getUniqueId())
                || !Double.isFinite(damage)
                || damage <= 0.0) return;
        victimMatch.recordAcceptedDamage(attacker.getUniqueId(), damage);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onOwnedDeath(PlayerDeathEvent event) {
        BotMatch match = getCombatMatch(event.getEntity());
        if (match == null) return;
        if (match.getState() == BotMatch.State.LIVE)
            match.markRoundDeath(event.getEntity().getUniqueId());
        event.setReviveHealth(1);
        event.setKeepInventory(true);
        event.setKeepLevel(true);
        event.getDrops().clear();
        event.setDroppedExp(0);
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onServerTickEnd(ServerTickEndEvent event) {
        for (BotMatch match : distinctMatches()) {
            try {
                match.resolveRoundDeaths();
            } catch (RuntimeException | LinkageError failure) {
                plugin.getLogger().log(Level.SEVERE, "Could not resolve bot round deaths.", failure);
                try {
                    match.close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
                } catch (RuntimeException | LinkageError closeFailure) {
                    failure.addSuppressed(closeFailure);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onWorldUnload(WorldUnloadEvent event) {
        for (BotMatch match : distinctMatches()) {
            if (match.getArena().getCuboid().getWorld().equals(event.getWorld())) closeAffected(match, "world unload");
        }
        if (active.values().stream()
                .anyMatch(match -> match.getArena().getCuboid().getWorld().equals(event.getWorld())))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChunkUnload(ChunkUnloadEvent event) {
        // Arena chunks load on demand, so only a participant's own chunk unloading is fatal.
        for (BotMatch match : distinctMatches()) {
            if (hasParticipantIn(match, event)) closeAffected(match, "chunk unload");
        }
    }

    private static boolean hasParticipantIn(BotMatch match, ChunkUnloadEvent event) {
        for (Player human : match.getHumans()) {
            if (human.isOnline() && inChunk(human, event)) return true;
        }
        for (BotOpponent actor : match.getActors()) {
            if (actor.getPlayer() != null && inChunk(actor.getPlayer(), event)) return true;
        }
        return false;
    }

    private static boolean inChunk(Player player, ChunkUnloadEvent event) {
        Location location = player.getLocation();
        return location.getWorld() == event.getWorld()
                && location.getBlockX() >> 4 == event.getChunk().getX()
                && location.getBlockZ() >> 4 == event.getChunk().getZ();
    }

    private void closeAffected(BotMatch match, String cause) {
        try {
            match.close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
        } catch (RuntimeException | Error failure) {
            plugin.getLogger()
                    .log(
                            Level.SEVERE,
                            "Could not close bot match before " + cause + "; retaining arena lease.",
                            failure);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        BotMatch combat = getCombatMatch(event.getPlayer());
        if (combat != null && combat.getState() == BotMatch.State.LIVE && combat.getCurrentRound() != null) {
            ShrinkingBorder border = combat.getCurrentRound().getBorder();
            if (border != null
                    && !event.getPlayer().isInsideVehicle()
                    && border.blocksMove(event.getFrom(), event.getTo())) {
                event.setCancelled(true);
                return;
            }
        }
        BotMatch match = active.get(event.getPlayer().getUniqueId());
        // Same rules as normal matches: the start countdown follows the ladder's Start Moving setting and closed
        // gates, and the arena is frozen while it is prepared or rolled back. Round end is not frozen.
        if (match == null
                || event.getTo() == null
                || !(match.getState() == BotMatch.State.SPAWNING
                        || match.getState() == BotMatch.State.RESERVED
                        || match.getState() == BotMatch.State.RESETTING
                        || (match.getState() == BotMatch.State.COUNTDOWN
                                && (!match.getLadder().isStartMove()
                                        || match.getGateController().isBlocking(event.getTo()))))) return;
        if (event.getFrom().getX() != event.getTo().getX()
                || event.getFrom().getY() != event.getTo().getY()
                || event.getFrom().getZ() != event.getTo().getZ()) {
            Location to = event.getFrom().clone();
            to.setYaw(event.getTo().getYaw());
            to.setPitch(event.getTo().getPitch());
            event.setTo(to);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        BotMatch victimMatch = getCombatMatch(event.getEntity());
        Entity attacker = event instanceof EntityDamageByEntityEvent byEntity
                        && !isEnvironmentExplosion(event, byEntity.getDamager())
                ? resolveDamager(byEntity.getDamager())
                : null;
        BotMatch attackerMatch = attacker == null ? null : getCombatMatch(attacker);
        if (victimMatch == null && attackerMatch == null) return;
        // End crystals belong to no match, so live fighters inside the arena may break them.
        if (event.getEntity() instanceof EnderCrystal
                && attackerMatch != null
                && attackerMatch.getState() == BotMatch.State.LIVE
                && !attackerMatch.isEliminated(attacker.getUniqueId())
                && attackerMatch.getCuboid().contains(event.getEntity().getLocation())) return;

        if (victimMatch == null
                || victimMatch.getState() != BotMatch.State.LIVE
                || (attacker != null
                        && (attackerMatch != victimMatch
                                || attacker.getUniqueId()
                                        .equals(event.getEntity().getUniqueId())))) {
            event.setCancelled(true);
            return;
        }

        if (victimMatch.isEliminated(event.getEntity().getUniqueId())
                || (attacker != null && victimMatch.isEliminated(attacker.getUniqueId()))) {
            event.setCancelled(true);
            return;
        }

        if (attacker != null && !attacker.getUniqueId().equals(event.getEntity().getUniqueId())) {
            int attackerTeam = victimMatch.teamOf(attacker.getUniqueId());
            if (attackerTeam >= 0
                    && attackerTeam == victimMatch.teamOf(event.getEntity().getUniqueId())) {
                event.setCancelled(true);
                return;
            }
        }

        if (!event.isCancelled()
                && event instanceof EntityDamageByEntityEvent byEntity
                && attacker instanceof Player attackerPlayer
                && event.getEntity() instanceof Player targetPlayer) {
            dev.nandi0813.practice.manager.fight.match.listener.LadderTypeListener.applyCombatPolicy(
                    byEntity, victimMatch, attackerPlayer, targetPlayer);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onKnockback(EntityKnockbackEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        BotMatch match = getCombatMatch(player);
        if (SpectatorManager.getInstance().getSpectators().containsKey(player)
                || (match != null && match.isEliminated(player.getUniqueId()))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (blocksResources(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onExpPickup(PlayerPickupExperienceEvent event) {
        if (blocksResources(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (blocksResources(event.getPlayer())) event.setCancelled(true);
    }

    private boolean blocksResources(Entity entity) {
        BotMatch match = getCombatMatch(entity);
        return match != null && (match.getState() != BotMatch.State.LIVE || match.isEliminated(entity.getUniqueId()));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        BotMatch match = getCombatMatch(event.getPlayer());
        if (match == null) return;
        // Shulker boxes open like in a normal match; other arena containers stay closed (rollback does not restore
        // their contents).
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK
                && event.getClickedBlock() != null
                && event.getClickedBlock().getState() instanceof InventoryHolder
                && !Tag.SHULKER_BOXES.isTagged(event.getClickedBlock().getType())) {
            event.setUseInteractedBlock(Event.Result.DENY);
            return;
        }
        if (match.getState() == BotMatch.State.LIVE) return;
        ItemStack item = event.getItem();
        if (match.getState() == BotMatch.State.COUNTDOWN
                && item != null
                && (item.getType() == Material.POTION
                        || item.getType() == Material.SPLASH_POTION
                        || item.getType().isEdible())) return;
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent event) {
        Projectile projectile = event.getEntity();
        if (!(projectile.getShooter() instanceof Entity shooter)) return;
        BotMatch match = getCombatMatch(shooter);
        if (match == null) return;
        if (match.getState() != BotMatch.State.LIVE && !(projectile instanceof ThrownPotion)) {
            event.setCancelled(true);
            return;
        }
        match.trackProjectile(projectile);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPotionSplash(PotionSplashEvent event) {
        BotMatch throwerMatch =
                event.getPotion().getShooter() instanceof Entity shooter ? getCombatMatch(shooter) : null;
        for (LivingEntity entity : event.getAffectedEntities()) {
            BotMatch entityMatch = getCombatMatch(entity);
            if (throwerMatch != null ? entityMatch != throwerMatch : entityMatch != null)
                event.setIntensity(entity, 0.0);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onArrowPickup(PlayerPickupArrowEvent event) {
        BotMatch pickerMatch = getCombatMatch(event.getPlayer());
        Match arrowMatch = BlockUtil.getMetadata(event.getArrow(), FIGHT_ENTITY, Match.class);
        if ((pickerMatch != null || arrowMatch instanceof BotMatch) && arrowMatch != pickerMatch)
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        BotMatch match = getCombatMatch(player);
        if (match != null
                && event.getInventory().getType() != InventoryType.CRAFTING
                && event.getInventory().getType() != InventoryType.PLAYER
                && event.getInventory().getType() != InventoryType.SHULKER_BOX) {
            boolean matchStatisticsInventory = match.isHuman(player)
                    && match.getMatchStatsGuis().values().stream()
                            .flatMap(gui -> gui.getGui().values().stream())
                            .anyMatch(inventory -> inventory == event.getInventory());
            // Eliminated humans may open the Fighters menu.
            boolean fightersMenu = match.isHuman(player)
                    && !match.getLivingPlayers().contains(player)
                    && event.getInventory().getHolder() instanceof SpectatorTargetsGui;
            if (!fightersMenu && !matchStatisticsInventory) event.setCancelled(true);
        }
    }

    @Override
    public void close() {
        BotIdentity.requireMainThread();
        closing = true;
        for (BotMatch match : distinctMatches()) {
            try {
                match.close(false, BotPracticeResult.Reason.SHUTDOWN);
            } catch (RuntimeException | Error failure) {
                plugin.getLogger().log(Level.SEVERE, "Could not close bot match.", failure);
            }
        }
        for (BukkitTask task : resultExpiry.values()) task.cancel();
        resultExpiry.clear();
        latestResults.clear();
        latestSetups.clear();
        for (BukkitTask task : pendingExpiry.values()) task.cancel();
        pendingExpiry.clear();
        pendingSetups.clear();
        pending.clear();
        pendingLeaders.clear();
        pendingBots.clear();
        bodies.clear();
        HandlerList.unregisterAll(this);
    }
}

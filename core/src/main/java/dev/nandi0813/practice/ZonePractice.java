package dev.nandi0813.practice;

import com.github.retrooper.packetevents.PacketEvents;
import dev.faststats.ErrorTracker;
import dev.faststats.FastStatsContext;
import dev.faststats.bukkit.FastStatsBukkit;
import dev.nandi0813.api.Event.ZonePracticeReadyEvent;
import dev.nandi0813.practice.command.arena.ArenaCommand;
import dev.nandi0813.practice.command.event.EventCommand;
import dev.nandi0813.practice.command.ffa.FFACommand;
import dev.nandi0813.practice.command.ladder.LadderCommand;
import dev.nandi0813.practice.command.party.PartyCommand;
import dev.nandi0813.practice.command.practice.PracticeCommand;
import dev.nandi0813.practice.command.privatemessage.MessageCommand;
import dev.nandi0813.practice.command.privatemessage.ReplyCommand;
import dev.nandi0813.practice.command.singlecommands.*;
import dev.nandi0813.practice.command.staff.StaffCommand;
import dev.nandi0813.practice.listener.*;
import dev.nandi0813.practice.manager.api.ApiRegistryListener;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.listener.ArenaCopyUtilListener;
import dev.nandi0813.practice.manager.arena.listener.ArenaListener;
import dev.nandi0813.practice.manager.arena.setup.SpawnMarkerManager;
import dev.nandi0813.practice.manager.arena.util.ArenaChunkTickets;
import dev.nandi0813.practice.manager.arena.util.ArenaPrefetch;
import dev.nandi0813.practice.manager.arena.util.ArenaUtil;
import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.manager.backend.*;
import dev.nandi0813.practice.manager.bot.BotManager;
import dev.nandi0813.practice.manager.division.DivisionManager;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.ffa.FFAListener;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.listener.ArenaEntityPersistenceListener;
import dev.nandi0813.practice.manager.fight.listener.BuildListener;
import dev.nandi0813.practice.manager.fight.listener.CreeperListener;
import dev.nandi0813.practice.manager.fight.listener.EPCountdownListener;
import dev.nandi0813.practice.manager.fight.listener.FireworkRocketCooldownListener;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.util.EloMode;
import dev.nandi0813.practice.manager.fight.match.util.MatchPreparation;
import dev.nandi0813.practice.manager.fight.util.EntityHider;
import dev.nandi0813.practice.manager.fight.util.EntityHiderListener;
import dev.nandi0813.practice.manager.fight.util.MatchItemIsolationListener;
import dev.nandi0813.practice.manager.follow.FollowListener;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.leaderboard.LeaderboardManager;
import dev.nandi0813.practice.manager.leaderboard.hologram.HologramManager;
import dev.nandi0813.practice.manager.matchhistory.MatchHistoryManager;
import dev.nandi0813.practice.manager.nametag.NametagManager;
import dev.nandi0813.practice.manager.playerkit.PlayerKitManager;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.cosmetics.CosmeticsPermissionManager;
import dev.nandi0813.practice.manager.profile.cosmetics.preset.CosmeticPresetManager;
import dev.nandi0813.practice.manager.profile.rivalry.RivalryManager;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.manager.queue.QueueModes;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.manager.sidebar.SidebarManager;
import dev.nandi0813.practice.util.*;
import dev.nandi0813.practice.util.fightmapchange.RollbackScheduler;
import dev.nandi0813.practice.util.placeholderapi.PlayerExpansion;
import io.github.retrooper.packetevents.factory.spigot.SpigotPacketEventsBuilder;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;
import lombok.Getter;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public class ZonePractice extends JavaPlugin {

    static final String SUPPORTED_SERVER_VERSIONS = "1.21.11, 26.1, 26.2, 26.3, or 26.4";

    // Set by the pluginTest task: skips PacketEvents, metrics and the update check.
    public static final boolean TEST_MODE = Boolean.getBoolean("zpp.test");

    @Getter
    private final Map<StartUpTypes, Boolean> startUpProgress = new EnumMap<>(StartUpTypes.class);

    @Getter
    private static ZonePractice instance;

    @Getter
    private static MiniMessage miniMessage;

    @Getter
    private static EntityHider entityHider;

    @Getter
    private static ArenaCopyUtilListener arenaCopyUtilListener;

    @Getter
    private static volatile boolean fullyLoaded = false;

    // BStats
    private Metrics metrics;

    public static final ErrorTracker ERROR_TRACKER = ErrorTracker.contextAware();
    private FastStatsContext faststats_context;
    private boolean versionSupported;

    @Getter
    private BotManager botManager;

    @Override
    public void onLoad() {
        instance = this;
        if (TEST_MODE) return;

        PacketEvents.setAPI(SpigotPacketEventsBuilder.build(this));
        PacketEvents.getAPI().load();
    }

    @Override
    public void onEnable() {
        instance = this;

        miniMessage = HeadTagResolver.createMiniMessage();
        entityHider = new EntityHider(this, EntityHider.Policy.BLACKLIST);
        arenaCopyUtilListener = new ArenaCopyUtilListener();

        if (!TEST_MODE) {
            PacketEvents.getAPI().init();
            metrics = new Metrics(this, 16055);
            faststats_context = FastStatsBukkit.builder(this)
                    .token("98d57804a89964439b95ebbe50247bd4")
                    .errorTrackerService(ERROR_TRACKER)
                    .metrics(dev.faststats.Metrics.Factory::create)
                    .build();
            faststats_context.ready();
        }

        versionSupported = VersionChecker.getBukkitVersion() != null;
        if (!versionSupported) {
            Common.sendConsoleMMMessage("<red>Unsupported server version! Please use " + SUPPORTED_SERVER_VERSIONS);
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        new SaveResource().saveResources(this);

        ConfigManager.createFile();
        EloMode.validateConfig();
        QueueModes.validateConfig();
        BackendManager.createFile(this);
        LanguageManager.createFile(this);
        GUIFile.createFile(this);
        botManager = new BotManager(this);
        MysqlManager.openConnection();
        MatchHistoryManager.getInstance(); // eagerly initialise singleton
        RivalryManager.getInstance();
        DivisionManager.getInstance().getData();
        ArenaWorldUtil.createArenaWorld();
        CosmeticsPermissionManager.registerAllPermissions();
        CosmeticPresetManager.load();

        ZonePracticeApiImpl.setup();
        StartUpUtil.loadStartUpProgressMap();

        this.registerCommands(Bukkit.getServer());
        this.registerListeners(Bukkit.getPluginManager());

        ServerManager.getInstance().loadLobby();
        InventoryManager.getInstance().loadInventories();
        PlayerKitManager.getInstance().load();
        NametagManager.getInstance().initialize(); // Initialize after all plugins loaded to detect TAB conflicts

        LadderManager.getInstance().loadLadders(() -> {
            LadderManager.getInstance().getLadders().sort(Comparator.comparing(Ladder::getName));
            startUpProgress.replace(StartUpTypes.LADDER_LOADING, true);

            ArenaManager.getInstance().loadArenas(() -> {
                ArenaGUISetupManager.getInstance().loadGUIs();
                startUpProgress.replace(StartUpTypes.ARENA_LOADING, true);

                // Clean up any orphaned marker armor stands from previous server sessions
                java.util.Set<org.bukkit.World> markerWorlds = new java.util.HashSet<>();
                if (ArenaWorldUtil.getArenasWorld() != null) markerWorlds.add(ArenaWorldUtil.getArenasWorld());
                for (dev.nandi0813.practice.util.Cuboid cuboid :
                        ArenaManager.getInstance().getArenaCuboids().keySet()) {
                    org.bukkit.World world = cuboid.getWorld();
                    if (world != null && !ArenaWorldUtil.isCopyWorld(world)) markerWorlds.add(world);
                }
                for (org.bukkit.World world : markerWorlds)
                    SpawnMarkerManager.getInstance().cleanupOrphanedMarkers(world);
            });

            ProfileManager.getInstance().loadProfiles(() -> {
                ProfileManager.getInstance().loadAllProfileInformations();
                startUpProgress.replace(StartUpTypes.PROFILE_LOADING, true);

                LeaderboardManager.getInstance().createAllLB(() -> {
                    startUpProgress.replace(StartUpTypes.LEADERBOARD_LOADING, true);
                    LadderManager.getInstance().loadGUIs();

                    HologramManager.getInstance().loadHolograms();
                    dev.nandi0813.practice.manager.leaderboard.hologram.HologramProtectionListener.register();
                    startUpProgress.replace(StartUpTypes.HOLOGRAM_LOADING, true);

                    SidebarManager.getInstance().load();
                    startUpProgress.replace(StartUpTypes.SIDEBAR_LOADING, true);

                    this.loadPlaceholderAPI();

                    // Mark plugin as fully loaded
                    fullyLoaded = true;
                    Common.sendConsoleMMMessage("<green>ZonePractice Pro is ready.");
                    Bukkit.getPluginManager().callEvent(new ZonePracticeReadyEvent());

                    // Check for updates asynchronously and log to console
                    if (!TEST_MODE) UpdateChecker.checkAsync(ZonePractice.this);
                });
            });
        });

        EventManager.getInstance().loadEventData(() -> {
            EventManager.getInstance().loadGUIs();
            startUpProgress.replace(StartUpTypes.EVENT_LOADING, true);
        });

        MatchManager.getInstance();
        FFAManager.getInstance();
        EntityHiderListener.getInstance();
    }

    @Override
    public void onDisable() {
        if (botManager != null) {
            try {
                botManager.close();
            } catch (RuntimeException | LinkageError failure) {
                getLogger().log(java.util.logging.Level.SEVERE, "Could not close bot matches", failure);
            }
        }
        if (!TEST_MODE) PacketEvents.getAPI().terminate();

        // Enable stopped at the version check, so no manager was loaded.
        if (!versionSupported) {
            if (metrics != null) metrics.shutdown();
            if (faststats_context != null) faststats_context.shutdown();
            return;
        }

        // Shutdown nametag manager and unregister packet blocker
        NametagManager.getInstance().shutdown();

        // Clear all spawn markers to prevent them persisting after server restart
        SpawnMarkerManager.getInstance().clearAllMarkers();

        // Clear all event spawn markers
        dev.nandi0813.practice.manager.fight.event.setup.EventSpawnMarkerManager.getInstance()
                .clearAllMarkers();

        QueueManager.removeHeadIcons();
        if (MatchManager.getInstance().getLegacyCombatListener() != null)
            MatchManager.getInstance().getLegacyCombatListener().shutdown();
        MatchManager.getInstance().endMatches();
        FFAManager.getInstance().endFFAs();
        HologramManager.getInstance()
                .saveAndDespawnHolograms(); // Use saveAndDespawn for shutdown to clean up armor stands
        EventManager.getInstance().endEvents();
        MatchPreparation.clear();
        ArenaPrefetch.clear();
        RollbackScheduler.clear();
        ArenaChunkTickets.clear();
        for (World world : ArenaWorldUtil.pluginWorlds()) ArenaUtil.saveDifficulty(world);
        EventManager.getInstance().saveEventData();
        ArenaManager.getInstance().saveArenas();
        ProfileManager.getInstance().saveProfiles();
        MysqlManager.saveProfilesBlocking(
                ProfileManager.getInstance().getProfiles().values());
        LadderManager.getInstance().saveLadders();
        SidebarManager.getInstance().close();
        InventoryManager.getInstance().setData();
        if (metrics != null) metrics.shutdown();
        if (faststats_context != null) faststats_context.shutdown();
        MysqlManager.closeConnection();
        BackendManager.save();
    }

    /**
     * It registers all the commands that the plugin uses
     */
    private void registerCommands(Server server) {
        registerCommand(server, "accept", new AcceptCommand());
        registerCommand(server, "arena", new ArenaCommand());
        registerCommand(server, "duel", new DuelCommand());
        registerCommand(server, "event", new EventCommand());
        registerCommand(server, "ladder", new LadderCommand());
        registerCommand(server, "matchinv", new MatchStatsCommand());
        registerCommand(server, "matchhistory", new MatchHistoryCommand());
        registerCommand(server, "party", new PartyCommand());
        registerCommand(server, "practice", new PracticeCommand());
        registerCommand(server, "preview", new PreviewCommand());
        registerCommand(server, "divisions", new DivisionsCommand());
        registerCommand(server, "settings", new SettingsCommand());
        registerCommand(server, "setup", new SetupCommand());
        registerCommand(server, "spectate", new SpectateCommand());
        FollowCommand followCommand = new FollowCommand();
        registerCommand(server, "follow", followCommand);
        registerCommand(server, "unfollow", followCommand);
        registerCommand(server, "staff", new StaffCommand());
        registerCommand(server, "statistics", new StatisticsCommand());
        registerCommand(server, "unranked", new UnrankedCommand());
        registerCommand(server, "ranked", new RankedCommand());
        registerCommand(server, "queue", new QueueCommand());
        registerCommand(server, "editor", new EditorCommand());
        registerCommand(server, "copykit", new CopyKitCommand());
        registerCommand(server, "ffa", new FFACommand());
        registerCommand(server, "ignorequeue", new IgnoreQueueCommand());
        registerCommand(server, "cosmetics", new CosmeticsCommand());
        registerCommand(server, "customqueue", new CustomQueueCommand());
        registerCommand(server, "nick", new NickCommand());

        if (ConfigManager.getBoolean("CHAT.PRIVATE-CHAT-ENABLED")) {
            new MessageCommand();
            new ReplyCommand();
        }

        if (ConfigManager.getBoolean("MATCH-SETTINGS.LEAVE-COMMAND.ENABLED")) {
            new LeaveCommand();
        }
    }

    private void registerCommand(Server server, String name, CommandExecutor executor) {
        PluginCommand command = server.getPluginCommand(name);
        if (command == null) return;

        command.setExecutor(executor);
        if (executor instanceof TabCompleter tabCompleter) {
            command.setTabCompleter(tabCompleter);
        }
    }

    private void loadPlaceholderAPI() {
        if (SoftDependUtil.isPAPI_ENABLED) {
            new PlayerExpansion("zppro").register();
            new PlayerExpansion("zpp").register();
        }
    }

    /**
     * It registers all the events that are used in the plugin
     */
    private void registerListeners(PluginManager pm) {

        pm.registerEvents(new PlayerPreLogin(), this);
        pm.registerEvents(new PlayerJoin(), this);
        pm.registerEvents(new PlayerQuit(), this);
        pm.registerEvents(new LobbyRespawn(), this);
        pm.registerEvents(new PlayerInteract(), this);
        pm.registerEvents(new WeatherChange(), this);
        pm.registerEvents(new ItemConsume(), this);
        pm.registerEvents(new ProjectileLaunch(), this);
        pm.registerEvents(new PlayerCommandPreprocess(), this);
        pm.registerEvents(new EntityDamage(), this);
        pm.registerEvents(new ArenaListener(), this);
        pm.registerEvents(new StatisticListener(), this);
        pm.registerEvents(arenaCopyUtilListener, this);
        pm.registerEvents(new BuildListener(), this);
        pm.registerEvents(new ArenaEntityPersistenceListener(), this);
        pm.registerEvents(new MatchItemIsolationListener(), this);
        pm.registerEvents(new CreeperListener(), this);
        pm.registerEvents(new FFAListener(), this);
        pm.registerEvents(new EPCountdownListener(), this);
        pm.registerEvents(new FireworkRocketCooldownListener(), this);
        pm.registerEvents(new FollowListener(), this);
        pm.registerEvents(new PlayerChatListener(), this);
        pm.registerEvents(new ApiRegistryListener(), this);
    }
}

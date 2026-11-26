package dev.nandi0813.practice.manager.nametag;

import dev.nandi0813.api.Enum.NameLocation;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.api.NameDecorationRegistryImpl;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.bot.BotIdentity;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.util.PlayerUtil;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.inventory.InventoryUtil;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.sidebar.SidebarManager;
import dev.nandi0813.practice.util.PAPIUtil;
import dev.nandi0813.practice.util.PermanentConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.megavex.scoreboardlibrary.api.objective.ObjectiveDisplaySlot;
import net.megavex.scoreboardlibrary.api.objective.ObjectiveManager;
import net.megavex.scoreboardlibrary.api.objective.ObjectiveRenderType;
import net.megavex.scoreboardlibrary.api.objective.ScoreFormat;
import net.megavex.scoreboardlibrary.api.objective.ScoreboardObjective;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.*;

public class NametagManager {

    private static final String HEALTH_PATH = "MATCH-SETTINGS.HEALTH-BELOW-NAME";
    private static final String LOBBY_PATH = "PLAYER.LOBBY-NAMETAG";
    private static final String FFA_PATH = "FFA.NAMETAG";

    private boolean saturatedHeartIndicator;
    private boolean decimalAlwaysShow;
    private boolean lowHealthRatio;
    private double lowHealthThreshold;
    private double configScale;
    private String healthSymbol;
    private boolean textShadow;
    private int background;
    private String topLine;
    private String bottomLine;
    private String lobbyTopLine;
    private String lobbyBottomLine;
    private boolean lobbyTextShadow;
    private int lobbyBackground;
    private String ffaTopLine;
    private String ffaBottomLine;
    private boolean ffaTextShadow;
    private int ffaBackground;

    private static final String BELOW_NAME_OBJECTIVE = "ZPP_BELOW";

    private static final String HIDE_TEAM_NAME = "zpp_hidden_nametag";
    private static final double VIEW_DISTANCE_SQUARED = 96.0D * 96.0D;
    private static final long REFRESH_INTERVAL_TICKS = 20L;
    private static final long BELOW_NAME_REFRESH_INTERVAL_TICKS = 5L;

    private static NametagManager instance;

    public static NametagManager getInstance() {
        if (instance == null) instance = new NametagManager();
        return instance;
    }

    private NametagManager() {
        reloadConfig();
    }

    private final Map<UUID, ClientTextDisplay> displays = new ConcurrentHashMap<>();
    private final Map<UUID, NametagOverride> customNametags = new ConcurrentHashMap<>();
    private final Map<UUID, Player> botTargets = new ConcurrentHashMap<>();
    private final Map<UUID, Component> belowNameLines = new ConcurrentHashMap<>();
    private final java.util.Set<UUID> belowNameUsers = ConcurrentHashMap.newKeySet();

    private Team hideVanillaTeam;
    private NametagDisplayListener listener;
    private BukkitTask refreshTask;
    private BukkitTask belowNameRefreshTask;
    private ObjectiveManager belowNameObjectiveManager;
    private ScoreboardObjective belowNameObjective;

    public void reload() {
        reloadConfig();
        refreshAllNametags();
        updateBelowNameHealthLines();
    }

    private void reloadConfig() {
        saturatedHeartIndicator = ConfigManager.getBoolean(HEALTH_PATH + ".SATURATED-HEART-INDICATOR");
        decimalAlwaysShow = ConfigManager.getBoolean(HEALTH_PATH + ".DECIMAL-HEART-INDICATOR.ALWAYS-SHOW");
        lowHealthRatio = ConfigManager.getBoolean(HEALTH_PATH + ".DECIMAL-HEART-INDICATOR.LOW-HEALTH-DECIMAL-RATIO");
        lowHealthThreshold = ConfigManager.getDouble(HEALTH_PATH + ".LOW-HEALTH-THRESHOLD") * 2.0;
        configScale = ConfigManager.getDouble(HEALTH_PATH + ".SCALE");
        healthSymbol = ConfigManager.getString(HEALTH_PATH + ".SYMBOL");
        textShadow = ConfigManager.getBoolean(HEALTH_PATH + ".TEXT-SHADOW");
        background = ConfigManager.getInt(HEALTH_PATH + ".BACKGROUND");
        topLine = ConfigManager.getString(HEALTH_PATH + ".TOP-LINE");
        bottomLine = ConfigManager.getString(HEALTH_PATH + ".BOTTOM-LINE");
        lobbyTopLine = ConfigManager.getString(LOBBY_PATH + ".TOP-LINE");
        lobbyBottomLine = ConfigManager.getString(LOBBY_PATH + ".BOTTOM-LINE");
        lobbyTextShadow = ConfigManager.getBoolean(LOBBY_PATH + ".TEXT-SHADOW");
        lobbyBackground = ConfigManager.getInt(LOBBY_PATH + ".BACKGROUND");
        ffaTopLine = ConfigManager.getString(FFA_PATH + ".TOP-LINE");
        ffaBottomLine = ConfigManager.getString(FFA_PATH + ".BOTTOM-LINE");
        ffaTextShadow = ConfigManager.getBoolean(FFA_PATH + ".TEXT-SHADOW");
        ffaBackground = ConfigManager.getInt(FFA_PATH + ".BACKGROUND");
    }

    public void initialize() {
        if (!PermanentConfig.NAMETAG_MANAGEMENT_ENABLED) {
            startBelowNameRefreshTask();
            return;
        }

        TeamPacketBlocker.getInstance().register();

        for (Player online : Bukkit.getOnlinePlayers()) {
            hideVanillaNametag(online);
            displays.computeIfAbsent(online.getUniqueId(), ignored -> createDisplay(online));
        }

        if (listener == null) {
            listener = new NametagDisplayListener();
            Bukkit.getPluginManager().registerEvents(listener, ZonePractice.getInstance());
        }

        startRefreshTask();
        startBelowNameRefreshTask();

        for (Player online : Bukkit.getOnlinePlayers()) {
            updateNametag(online);
            refreshViewer(online);
        }
    }

    public void shutdown() {
        if (!PermanentConfig.NAMETAG_MANAGEMENT_ENABLED) {
            stopBelowNameRefreshTask();
            belowNameUsers.clear();
            belowNameLines.clear();
            if (belowNameObjectiveManager != null) {
                try {
                    belowNameObjectiveManager.close();
                } catch (IllegalStateException ignored) {
                }
                belowNameObjectiveManager = null;
                belowNameObjective = null;
            }
            return;
        }

        for (Player bot : List.copyOf(botTargets.values())) {
            onPlayerQuit(bot);
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            onPlayerQuit(player);
        }

        if (listener != null) {
            HandlerList.unregisterAll(listener);
            listener = null;
        }

        stopRefreshTask();
        stopBelowNameRefreshTask();

        displays.clear();
        customNametags.clear();
        botTargets.clear();
        belowNameLines.clear();
        belowNameUsers.clear();

        TeamPacketBlocker.getInstance().unregister();
    }

    public void reset(String player) {
        Player online = Bukkit.getPlayerExact(player);

        if (online == null) {
            for (Map.Entry<UUID, NametagOverride> entry : customNametags.entrySet()) {
                String name = Bukkit.getOfflinePlayer(entry.getKey()).getName();

                if (player.equalsIgnoreCase(name)) {
                    UUID uuid = entry.getKey();

                    customNametags.remove(uuid);
                    belowNameLines.remove(uuid);
                    belowNameUsers.remove(uuid);
                    break;
                }
            }
            return;
        }

        UUID uuid = online.getUniqueId();

        customNametags.remove(uuid);
        belowNameLines.remove(uuid);
        belowNameUsers.remove(uuid);

        updateNametag(online);
    }

    public void setNametag(
            Player player, Component prefix, NamedTextColor namedTextColor, Component suffix, int sortPriority) {
        if (!PermanentConfig.NAMETAG_MANAGEMENT_ENABLED) {
            return;
        }

        customNametags.put(player.getUniqueId(), new NametagOverride(prefix, namedTextColor, suffix));
        if (!player.isOnline() && isPresent(player)) botTargets.put(player.getUniqueId(), player);
        updateNametag(player);
        preserveTabListName(player);
    }

    // Bot bodies are not in the online player list, so they are tracked separately.
    private static boolean isPresent(Player player) {
        return player.isOnline() || (BotIdentity.isManaged(player.getUniqueId()) && player.isValid());
    }

    private List<Player> targets() {
        List<Player> targets = new ArrayList<>(Bukkit.getOnlinePlayers());
        targets.addAll(botTargets.values());
        return targets;
    }

    public void updateNametag(Player player) {
        if (!PermanentConfig.NAMETAG_MANAGEMENT_ENABLED || player == null || !isPresent(player)) {
            return;
        }

        hideVanillaNametag(player);

        ClientTextDisplay display = displays.computeIfAbsent(player.getUniqueId(), ignored -> createDisplay(player));
        applyNametagStyle(display, player);
        display.setText(buildNametagComponent(player));

        preserveTabListName(player);

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            refreshForViewer(viewer, player, true);
        }
    }

    public void sendTeams(Player player) {
        if (!PermanentConfig.NAMETAG_MANAGEMENT_ENABLED || player == null || !player.isOnline()) {
            return;
        }

        onPlayerJoin(player);
    }

    public void onPlayerJoin(Player player) {
        if (!PermanentConfig.NAMETAG_MANAGEMENT_ENABLED || player == null) {
            return;
        }

        hideVanillaNametag(player);
        displays.computeIfAbsent(player.getUniqueId(), ignored -> createDisplay(player));

        updateNametag(player);
        refreshViewer(player);
    }

    public void onPlayerQuit(Player player) {
        if (player == null) {
            return;
        }

        if (hideVanillaTeam != null) {
            hideVanillaTeam.removeEntry(player.getName());
        }

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Scoreboard scoreboard = viewer.getScoreboard();
            Team team = scoreboard.getTeam(HIDE_TEAM_NAME);
            if (team != null) {
                team.removeEntry(player.getName());
            }
        }

        customNametags.remove(player.getUniqueId());
        botTargets.remove(player.getUniqueId());
        belowNameLines.remove(player.getUniqueId());
        belowNameUsers.remove(player.getUniqueId());
        removeFromBelowNameObjective(player);

        ClientTextDisplay removed = displays.remove(player.getUniqueId());
        if (removed != null) {
            for (UUID viewerUuid : removed.getViewers()) {
                Player viewer = Bukkit.getPlayer(viewerUuid);
                if (viewer != null && viewer.isOnline()) {
                    Packet.sendSetPassengers(viewer, player.getEntityId(), getLivePassengerIds(player));
                    Packet.sendDestroyTextDisplay(viewer, removed.getEntityId());
                }
            }
        }

        for (ClientTextDisplay display : displays.values()) {
            display.removeViewer(player.getUniqueId());
        }
    }

    public void onPlayerMove(Player player) {
        if (!PermanentConfig.NAMETAG_MANAGEMENT_ENABLED || player == null || !player.isOnline()) {
            return;
        }

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            refreshForViewer(viewer, player, false);
        }
        refreshViewer(player);
    }

    public void onVisibilityStateChange(Player player) {
        if (!PermanentConfig.NAMETAG_MANAGEMENT_ENABLED || player == null || !player.isOnline()) {
            return;
        }

        hideVanillaNametag(player);
        refreshViewer(player);
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            refreshForViewer(viewer, player, true);
        }
    }

    public void refreshAllNametags() {
        if (!PermanentConfig.NAMETAG_MANAGEMENT_ENABLED) {
            return;
        }

        for (Player target : targets()) {
            hideVanillaNametag(target);

            ClientTextDisplay display =
                    displays.computeIfAbsent(target.getUniqueId(), ignored -> createDisplay(target));

            applyNametagStyle(display, target);
            display.setText(buildNametagComponent(target));
        }

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            for (Player target : targets()) {
                refreshForViewer(viewer, target, true);
            }
        }
    }

    private void refreshViewer(Player viewer) {
        for (Player target : targets()) {
            refreshForViewer(viewer, target, false);
        }
    }

    private void refreshForViewer(Player viewer, Player target, boolean pushMetadata) {
        ClientTextDisplay display = displays.computeIfAbsent(target.getUniqueId(), ignored -> createDisplay(target));
        boolean shouldDisplay = shouldDisplayTo(viewer, target);

        if (!shouldDisplay) {
            if (display.isViewing(viewer.getUniqueId())) {
                Packet.sendSetPassengers(viewer, target.getEntityId(), getLivePassengerIds(target));
                Packet.sendDestroyTextDisplay(viewer, display.getEntityId());
                display.removeViewer(viewer.getUniqueId());
            }
            return;
        }

        boolean newlyVisible = !display.isViewing(viewer.getUniqueId());
        if (newlyVisible) {
            display.addViewer(viewer.getUniqueId());
            Packet.sendSpawnTextDisplay(
                    viewer, display.getEntityId(), display.getEntityUuid(), display.getSpawnLocation(target));
            Packet.sendMetadataTextDisplay(viewer, display);
            Packet.sendSetPassengers(
                    viewer, target.getEntityId(), getLivePassengerIdsWithDisplay(target, display.getEntityId()));
            return;
        }

        if (pushMetadata) {
            Packet.sendMetadataTextDisplay(viewer, display);
            Packet.sendSetPassengers(
                    viewer, target.getEntityId(), getLivePassengerIdsWithDisplay(target, display.getEntityId()));
        }
    }

    private int[] getLivePassengerIds(Player target) {
        List<Integer> passengerIds = new ArrayList<>();
        target.getPassengers().forEach(entity -> passengerIds.add(entity.getEntityId()));
        return passengerIds.stream().mapToInt(Integer::intValue).toArray();
    }

    private int[] getLivePassengerIdsWithDisplay(Player target, int displayEntityId) {
        List<Integer> passengerIds = new ArrayList<>();
        target.getPassengers().forEach(entity -> passengerIds.add(entity.getEntityId()));
        passengerIds.add(displayEntityId);
        return passengerIds.stream().mapToInt(Integer::intValue).toArray();
    }

    private boolean shouldDisplayTo(Player viewer, Player target) {
        if (viewer == null || target == null || !viewer.isOnline() || !isPresent(target)) {
            return false;
        }

        if (viewer.isDead()) {
            return false;
        }

        if (viewer.equals(target)) {
            return false;
        }

        if (viewer.getWorld() != target.getWorld()) {
            return false;
        }

        if (!viewer.canSee(target)) {
            return false;
        }

        if (viewer.getLocation().distanceSquared(target.getLocation()) > VIEW_DISTANCE_SQUARED) {
            return false;
        }

        return isTargetVisible(target);
    }

    private boolean isTargetVisible(Player target) {
        if (target.isDead()) {
            return false;
        }

        if (target.getGameMode() == GameMode.SPECTATOR) {
            return false;
        }

        return !target.isInvisible();
    }

    public void setBelowNameLine(Player player, Component line) {
        if (!PermanentConfig.NAMETAG_MANAGEMENT_ENABLED
                || player == null
                || belowNamePlayer(player.getUniqueId()) == null) {
            return;
        }

        UUID uuid = player.getUniqueId();
        Component next = line == null || line.equals(Component.empty()) ? null : line;
        // The health refresh runs every 5 ticks; an unchanged line needs no packets.
        if (java.util.Objects.equals(belowNameLines.get(uuid), next)) {
            return;
        }

        if (next == null) {
            belowNameLines.remove(uuid);
        } else {
            belowNameLines.put(uuid, next);
        }

        updateNametag(player);
    }

    public void clearBelowNameLine(Player player) {
        if (player == null) {
            return;
        }

        belowNameLines.remove(player.getUniqueId());
        updateNametag(player);
    }

    private Component buildNametagComponent(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        InventoryUtil.LobbyNametag listing =
                profile != null ? InventoryUtil.getLobbyNametag(profile, player.getName(), player) : null;

        Component basePrefix = listing != null ? listing.getPrefix() : Component.empty();
        Component baseName =
                listing != null ? listing.getName() : Component.text(player.getName(), NamedTextColor.GRAY);
        Component baseSuffix = listing != null ? listing.getSuffix() : Component.empty();

        NametagOverride override = customNametags.get(player.getUniqueId());

        Component composed;
        if (override == null) {
            composed = basePrefix.append(baseName).append(baseSuffix);
        } else {
            Component prefix = override.prefix() != null ? override.prefix() : basePrefix;
            Component suffix = override.suffix() != null ? override.suffix() : baseSuffix;

            Component name = baseName;
            if (override.nameColor() != null) {
                name = name.color(override.nameColor());
            }

            composed = prefix.append(name).append(suffix);
        }

        composed = NameDecorationRegistryImpl.getInstance().decorate(player, NameLocation.NAMETAG, composed);

        if (belowNameUsers.contains(player.getUniqueId())) {
            composed = applyNametagLines(player, composed, topLine, bottomLine);
        }

        if (profile != null
                && (profile.getStatus() == ProfileStatus.LOBBY || profile.getStatus() == ProfileStatus.STAFF_MODE)) {
            composed = applyNametagLines(player, composed, lobbyTopLine, lobbyBottomLine);
        } else if (profile != null && profile.getStatus() == ProfileStatus.FFA) {
            composed = applyNametagLines(player, composed, ffaTopLine, ffaBottomLine);
        }

        Component belowLine = belowNameLines.get(player.getUniqueId());
        return belowLine == null || belowLine.equals(Component.empty())
                ? composed
                : composed.append(Component.newline()).append(belowLine);
    }

    public void initForUser(Player player) {
        if (player == null) {
            return;
        }

        if (PermanentConfig.NAMETAG_MANAGEMENT_ENABLED) {
            belowNameUsers.add(player.getUniqueId());
            if (belowNamePlayer(player.getUniqueId()) != null) {
                setBelowNameLine(player, formatHealth(player, PlayerUtil.getPlayerHealth(player)));
            }
            return;
        }

        getBelowNameObjective();
        belowNameUsers.add(player.getUniqueId());
        belowNameObjectiveManager.addPlayer(player);
        updateBelowNameHealthLines();
    }

    public void cleanUpForUser(Player player) {
        if (player == null) {
            return;
        }

        if (PermanentConfig.NAMETAG_MANAGEMENT_ENABLED) {
            belowNameUsers.remove(player.getUniqueId());
            clearBelowNameLine(player);
            return;
        }

        belowNameUsers.remove(player.getUniqueId());
        removeFromBelowNameObjective(player);
    }

    public boolean isBelowNameUser(UUID uuid) {
        return belowNameUsers.contains(uuid);
    }

    private ScoreboardObjective getBelowNameObjective() {
        if (belowNameObjective == null) {
            belowNameObjectiveManager =
                    SidebarManager.getInstance().getOrLoadScoreboardLibrary().createObjectiveManager();
            belowNameObjective = belowNameObjectiveManager.create(BELOW_NAME_OBJECTIVE);
            belowNameObjective.value(Component.empty());
            belowNameObjective.renderType(ObjectiveRenderType.INTEGER);
            belowNameObjectiveManager.display(ObjectiveDisplaySlot.belowName(), belowNameObjective);
        }
        return belowNameObjective;
    }

    private void removeFromBelowNameObjective(Player player) {
        if (belowNameObjectiveManager == null) {
            return;
        }

        belowNameObjectiveManager.removePlayer(player);
        belowNameObjective.removeScore(player.getName());
    }

    /** Online player, or a bot body: bodies are world entities outside the player list, so Bukkit.getPlayer misses them. */
    private static Player belowNamePlayer(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) return player.isOnline() ? player : null;
        return Bukkit.getEntity(uuid) instanceof Player body && body.isValid() ? body : null;
    }

    private void updateBelowNameHealthLines() {
        if (!PermanentConfig.NAMETAG_MANAGEMENT_ENABLED) {
            if (belowNameObjective == null) {
                return;
            }

            for (UUID uuid : belowNameUsers) {
                Player player = belowNamePlayer(uuid);
                if (player == null) {
                    belowNameUsers.remove(uuid);
                    continue;
                }

                double health = PlayerUtil.getPlayerHealth(player);
                belowNameObjective.score(
                        player.getName(), (int) Math.ceil(health), ScoreFormat.fixed(formatHealth(player, health)));
            }
            return;
        }

        for (UUID uuid : belowNameUsers) {
            Player player = belowNamePlayer(uuid);
            if (player == null) {
                belowNameUsers.remove(uuid);
                continue;
            }

            setBelowNameLine(player, formatHealth(player, PlayerUtil.getPlayerHealth(player)));
        }
    }

    private Component formatHealth(Player player, double health) {
        NamedTextColor heartColor = NamedTextColor.RED;
        if (saturatedHeartIndicator && isSaturated(player)) {
            heartColor = NamedTextColor.YELLOW;
        }

        double scale = Math.clamp(configScale == 0 ? 20.0 : configScale, 10.0, 100.0);
        double maxHealth = java.util.Objects.requireNonNull(player.getAttribute(Attribute.MAX_HEALTH))
                .getValue();
        double displayHealth = (health / maxHealth) * scale;

        if (decimalAlwaysShow || (lowHealthRatio && health < lowHealthThreshold)) {
            return Component.text(String.format(java.util.Locale.US, "%.1f", displayHealth), NamedTextColor.WHITE)
                    .append(Component.text(healthSymbol, heartColor));
        }

        return Component.text((int) Math.ceil(displayHealth), NamedTextColor.WHITE)
                .append(Component.text(healthSymbol, heartColor));
    }

    private boolean isSaturated(Player player) {
        return player.hasPotionEffect(PotionEffectType.SATURATION)
                || (player.getFoodLevel() >= 20 && player.getSaturation() > 0);
    }

    private Component applyNametagLines(Player player, Component nametag, String topLine, String bottomLine) {
        Component top = PAPIUtil.runThroughFormat(player, topLine);
        Component bottom = PAPIUtil.runThroughFormat(player, bottomLine);
        if (!top.equals(Component.empty())) {
            nametag = top.append(Component.newline()).append(nametag);
        }
        return bottom.equals(Component.empty())
                ? nametag
                : nametag.append(Component.newline()).append(bottom);
    }

    private void applyNametagStyle(ClientTextDisplay display, Player player) {
        if (belowNameUsers.contains(player.getUniqueId())) {
            display.setTextShadow(textShadow);
            display.setBackground(background);
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile != null && profile.getStatus() == ProfileStatus.FFA) {
            display.setTextShadow(ffaTextShadow);
            display.setBackground(ffaBackground);
        } else if (profile != null
                && (profile.getStatus() == ProfileStatus.LOBBY || profile.getStatus() == ProfileStatus.STAFF_MODE)) {
            display.setTextShadow(lobbyTextShadow);
            display.setBackground(lobbyBackground);
        } else {
            display.setTextShadow(false);
            display.setBackground(0);
        }
    }

    private ClientTextDisplay createDisplay(Player owner) {
        ClientTextDisplay display = new ClientTextDisplay(owner);
        display.setTextAlignmentCenter();
        display.setTextShadow(false);
        display.setSeeThrough(false);
        display.setBackground(0);
        return display;
    }

    private void ensureHideTeam() {
        if (Bukkit.getScoreboardManager() == null) {
            return;
        }

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Scoreboard scoreboard = viewer.getScoreboard();
            Team team = scoreboard.getTeam(HIDE_TEAM_NAME);
            if (team == null) {
                team = scoreboard.registerNewTeam(HIDE_TEAM_NAME);
            }

            // Each team change broadcasts a packet, even with the same value; only change what differs.
            if (team.getOption(Team.Option.NAME_TAG_VISIBILITY) != Team.OptionStatus.NEVER)
                team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
            if (team.getOption(Team.Option.COLLISION_RULE) != Team.OptionStatus.NEVER)
                team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
            if (team.canSeeFriendlyInvisibles()) team.setCanSeeFriendlyInvisibles(false);
            if (!team.hasEntry(viewer.getName())) team.addEntry(viewer.getName());
        }

        hideVanillaTeam = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(HIDE_TEAM_NAME);
        if (hideVanillaTeam == null) {
            hideVanillaTeam = Bukkit.getScoreboardManager().getMainScoreboard().registerNewTeam(HIDE_TEAM_NAME);
        }
        if (hideVanillaTeam.getOption(Team.Option.NAME_TAG_VISIBILITY) != Team.OptionStatus.NEVER)
            hideVanillaTeam.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
        if (hideVanillaTeam.getOption(Team.Option.COLLISION_RULE) != Team.OptionStatus.NEVER)
            hideVanillaTeam.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
        if (hideVanillaTeam.canSeeFriendlyInvisibles()) hideVanillaTeam.setCanSeeFriendlyInvisibles(false);
    }

    private void addToHideTeam(Player player) {
        if (Bukkit.getScoreboardManager() == null || player == null) {
            return;
        }

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Scoreboard scoreboard = viewer.getScoreboard();
            Team team = scoreboard.getTeam(HIDE_TEAM_NAME);
            if (team == null) {
                team = scoreboard.registerNewTeam(HIDE_TEAM_NAME);
                team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
                team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
                team.setCanSeeFriendlyInvisibles(false);
            }
            if (!team.hasEntry(player.getName())) team.addEntry(player.getName());
        }

        if (hideVanillaTeam != null && !hideVanillaTeam.hasEntry(player.getName())) {
            hideVanillaTeam.addEntry(player.getName());
        }
    }

    private static boolean isEliminated(Player player) {
        if (!ConfigManager.getBoolean("MATCH-SETTINGS.STRIKE-DEAD-PLAYERS-IN-TAB", true)) {
            return false;
        }

        Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
        if (match == null || match.getStatus() == MatchStatus.END || match.getStatus() == MatchStatus.OVER) {
            return false;
        }

        Statistic stat = match.getCurrentStat(player);
        return stat != null && stat.isSet();
    }

    public void preserveTabListName(Player player) {
        try {
            Profile profile = ProfileManager.getInstance().getProfile(player);
            if (profile == null) {
                return;
            }

            InventoryUtil.LobbyNametag lobbyNametag = InventoryUtil.getLobbyNametag(profile, player.getName(), player);

            NametagOverride override = customNametags.get(player.getUniqueId());
            Component prefix =
                    override != null && override.prefix() != null ? override.prefix() : lobbyNametag.getPrefix();
            Component name = lobbyNametag.getName();
            if (override != null && override.nameColor() != null) {
                name = name.color(override.nameColor());
            }
            if (isEliminated(player)) name = name.decorate(TextDecoration.STRIKETHROUGH);
            Component suffix =
                    override != null && override.suffix() != null ? override.suffix() : lobbyNametag.getSuffix();
            NameDecorationRegistryImpl decorations = NameDecorationRegistryImpl.getInstance();
            prefix = Component.textOfChildren(decorations.getPrefix(player, NameLocation.TAB), prefix);
            suffix = Component.textOfChildren(suffix, decorations.getSuffix(player, NameLocation.TAB));

            Component tabListName = prefix.append(name).append(suffix);
            TabIntegration tabIntegration = TeamPacketBlocker.getInstance().getTabIntegration();
            if (tabIntegration == null || !tabIntegration.setTabListName(player, prefix, name, suffix)) {
                PlayerUtil.setPlayerListName(player, tabListName);
            }
        } catch (Exception ignored) {
        }
    }

    public Component getTabListName(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) {
            return Component.text(player.getName(), NamedTextColor.GRAY);
        }

        InventoryUtil.LobbyNametag lobbyNametag = InventoryUtil.getLobbyNametag(profile, player.getName(), player);

        NametagOverride override = customNametags.get(player.getUniqueId());

        Component prefix = override != null && override.prefix() != null ? override.prefix() : lobbyNametag.getPrefix();

        Component name = lobbyNametag.getName();

        if (override != null && override.nameColor() != null) {
            name = name.color(override.nameColor());
        }
        if (isEliminated(player)) name = name.decorate(TextDecoration.STRIKETHROUGH);

        Component suffix = override != null && override.suffix() != null ? override.suffix() : lobbyNametag.getSuffix();
        NameDecorationRegistryImpl decorations = NameDecorationRegistryImpl.getInstance();
        prefix = Component.textOfChildren(decorations.getPrefix(player, NameLocation.TAB), prefix);
        suffix = Component.textOfChildren(suffix, decorations.getSuffix(player, NameLocation.TAB));

        return prefix.append(name).append(suffix);
    }

    private void startRefreshTask() {
        stopRefreshTask();
        refreshTask = Bukkit.getScheduler()
                .runTaskTimer(
                        ZonePractice.getInstance(),
                        this::refreshAllNametags,
                        REFRESH_INTERVAL_TICKS,
                        REFRESH_INTERVAL_TICKS);
    }

    private void startBelowNameRefreshTask() {
        stopBelowNameRefreshTask();
        belowNameRefreshTask = Bukkit.getScheduler()
                .runTaskTimer(
                        ZonePractice.getInstance(),
                        this::updateBelowNameHealthLines,
                        0L,
                        BELOW_NAME_REFRESH_INTERVAL_TICKS);
    }

    private void stopRefreshTask() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
    }

    private void stopBelowNameRefreshTask() {
        if (belowNameRefreshTask != null) {
            belowNameRefreshTask.cancel();
            belowNameRefreshTask = null;
        }
    }

    private void hideVanillaNametag(Player player) {
        if (!PermanentConfig.NAMETAG_MANAGEMENT_ENABLED) {
            return;
        }

        if (player == null) {
            return;
        }

        TabIntegration tabIntegration = TeamPacketBlocker.getInstance().getTabIntegration();
        if (tabIntegration != null && tabIntegration.isAvailable()) {
            tabIntegration.hideNametag(player);
            return;
        }

        ensureHideTeam();
        addToHideTeam(player);
    }

    private record NametagOverride(Component prefix, NamedTextColor nameColor, Component suffix) {}
}

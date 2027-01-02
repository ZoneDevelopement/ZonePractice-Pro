package dev.nandi0813.practice.manager.arena.setup;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.arena.gate.Gate;
import dev.nandi0813.practice.manager.arena.util.ArenaUtil;
import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.manager.arena.util.BedLocation;
import dev.nandi0813.practice.manager.arena.util.PortalLocation;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.util.BedUtil;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;

public class ArenaSetupListener implements Listener {

    private final ArenaSetupManager setupManager;
    private final Set<UUID> markerHitThisTick = new HashSet<>();

    public ArenaSetupListener(ArenaSetupManager setupManager) {
        this.setupManager = setupManager;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();

        if (!setupManager.isSettingUp(player) || !setupManager.isSetupWand(event.getItem())) {
            return;
        }

        event.setCancelled(true);

        ArenaSetupManager.SetupSession session = setupManager.getSession(player);
        DisplayArena displayArena = session.getArena();

        if (displayArena == null) {
            Common.sendMMMessage(player, "<red>Arena not found!");
            setupManager.stopSetup(player);
            return;
        }

        Action action = event.getAction();

        if (player.isSneaking()) {
            handleModeSwitch(player, session, displayArena, action);
            return;
        }

        SetupMode currentMode = session.getCurrentMode();

        // Allow air clicks for FFA (left-click anywhere to remove last)
        boolean isAirAllowed = (currentMode == SetupMode.BUILD_MAX
                || currentMode == SetupMode.DEAD_ZONE
                || currentMode == SetupMode.TOGGLE_STATUS
                || currentMode == SetupMode.FFA_POSITIONS
                || currentMode == SetupMode.PARTY_FFA_POSITIONS
                || currentMode == SetupMode.SAFE_SPOT
                || currentMode == SetupMode.GATES
                || currentMode == SetupMode.SPECTATOR_POSITION);

        if (!isAirAllowed) {
            if (action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK) return;
        } else {
            if (action == Action.PHYSICAL) return;
        }

        switch (currentMode) {
            case CORNERS -> handleCornerSelection(player, displayArena, action, event);
            case POSITIONS -> handleStandardPositions(player, (Arena) displayArena, action, event);
            case FFA_POSITIONS, PARTY_FFA_POSITIONS -> handleFFAPositions(player, displayArena, action, event);
            case SAFE_SPOT -> handleSafeSpot(player, (FFAArena) displayArena, action, event);
            case BUILD_MAX -> handleBuildMax(player, displayArena, action);
            case DEAD_ZONE -> handleDeadZone(player, displayArena, action);
            case SPECTATOR_POSITION -> handleSpectatorPosition(player, displayArena, action, event);
            case BED_LOCATIONS -> handleBedLocations(player, (Arena) displayArena, action, event);
            case PORTALS -> handlePortals(player, (Arena) displayArena, action, event);
            case GATES -> handleGates(player, (Arena) displayArena, action, event, session);
            case TOGGLE_STATUS -> handleToggleStatus(player, displayArena, action);
        }
    }

    @EventHandler
    public void onPlayerLeave(PlayerQuitEvent e) {
        Player player = e.getPlayer();
        markerHitThisTick.remove(e.getPlayer().getUniqueId());

        if (setupManager.isSettingUp(player)) {
            setupManager.stopSetup(player);
        }
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent e) {
        Player player = e.getPlayer();

        if (!setupManager.isSettingUp(player)) {
            return;
        }

        if (setupManager.isSetupWand(e.getItemDrop().getItemStack())) {
            e.getItemDrop().remove();
            setupManager.stopSetup(player);
        }
    }

    private void handleModeSwitch(
            Player player, ArenaSetupManager.SetupSession session, DisplayArena arena, Action action) {
        if (action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK) {
            session.setCurrentMode(setupManager.getNextMode(arena, session.getCurrentMode()));
        } else if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            session.setCurrentMode(setupManager.getPreviousMode(arena, session.getCurrentMode()));
        } else {
            return;
        }
        setupManager.updateWand(player);
        Common.sendMMMessage(
                player,
                "<yellow>Switched to: <white>" + session.getCurrentMode().getDisplayName());
    }

    private void handleStandardPositions(Player player, Arena arena, Action action, PlayerInteractEvent event) {
        if (isEditBlocked(player, arena)) return;
        if (isRegionMissing(player, arena)) return;

        Location loc = getSnappedLocation(event.getClickedBlock(), player);

        if (isOutsideRegion(player, arena, loc)) return;

        // DeadZone check
        if (arena.isDeadZone() && (loc.getY() - 1) <= arena.getDeadZoneValue()) {
            arena.setDeadZone(false);
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.POSITION.DEADZONE-TO-HIGH", "%arena%", arena.getName());
        }

        if (action == Action.LEFT_CLICK_BLOCK) {
            // Check minimum distance from position 2
            if (arena.getPosition2() != null && arena.getPosition2().distance(loc) < 1.0) {
                Common.sendMMMessage(player, "<red>Spawn positions must be at least 1 block apart!");
                return;
            }
            arena.setPosition1(loc);
            Common.sendLang(
                    player,
                    "COMMAND.ARENA.ARGUMENTS.POSITION.SAVED-POSITION",
                    "%arena%",
                    arena.getName(),
                    "%position%",
                    "1.");
        } else {
            // Check minimum distance from position 1
            if (arena.getPosition1() != null && arena.getPosition1().distance(loc) < 1.0) {
                Common.sendMMMessage(player, "<red>Spawn positions must be at least 1 block apart!");
                return;
            }
            arena.setPosition2(loc);
            Common.sendLang(
                    player,
                    "COMMAND.ARENA.ARGUMENTS.POSITION.SAVED-POSITION",
                    "%arena%",
                    arena.getName(),
                    "%position%",
                    "2.");
        }
        SpawnMarkerManager.getInstance().updateMarkers(arena);
        updateGui(arena);
    }

    private void handleFFAPositions(Player player, DisplayArena arena, Action action, PlayerInteractEvent event) {
        if (isEditBlocked(player, arena)) return;

        if (action == Action.RIGHT_CLICK_BLOCK) {
            // Add new spawn
            if (isRegionMissing(player, arena)) return;

            Location loc = getSnappedLocation(event.getClickedBlock(), player);
            if (isOutsideRegion(player, arena, loc)) return;

            if (arena.getFfaPositions().size() >= 18) {
                Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.FFA-POSITIONS.MAX-18", "%arena%", arena.getName());
                return;
            }

            // Check minimum distance from all existing spawns (must be at least 1 block apart)
            for (Location existingSpawn : arena.getFfaPositions()) {
                if (existingSpawn.distance(loc) < 1.0) {
                    Common.sendMMMessage(
                            player, "<red>Spawn positions must be at least 1 block apart from each other!");
                    Common.sendMMMessage(player, "<gray>Too close to an existing spawn position.");
                    return;
                }
            }

            if (arena.isDeadZone() && (loc.getY() - 1) <= arena.getDeadZoneValue()) {
                arena.setDeadZone(false);
                Common.sendLang(
                        player, "COMMAND.ARENA.ARGUMENTS.POSITION.DEADZONE-TO-HIGH", "%arena%", arena.getName());
            }

            arena.getFfaPositions().add(loc);
            SpawnMarkerManager.getInstance().updateMarkers(arena);
            updateGui(arena);
            Common.sendLang(
                    player,
                    "COMMAND.ARENA.ARGUMENTS.FFA-POSITIONS.SET-FFAPOS",
                    "%arena%",
                    arena.getName(),
                    "%posCount%",
                    String.valueOf(arena.getFfaPositions().size()));

        } else if (action == Action.LEFT_CLICK_BLOCK || action == Action.LEFT_CLICK_AIR) {
            // Left-click anywhere else: Remove last spawn
            // A hit on a spawn marker is handled by onMarkerDamage; skip the swing it also fires.
            if (markerHitThisTick.contains(player.getUniqueId())) return;
            if (player.getTargetEntity(6) instanceof Mannequin targeted
                    && SpawnMarkerManager.getInstance().isMarker(targeted)) return;
            removeLastSpawn(player, arena);
        }
    }

    private void removeLastSpawn(Player player, DisplayArena arena) {
        if (arena.getFfaPositions().isEmpty()) {
            Common.sendMMMessage(player, "<red>No spawn points to remove.");
            return;
        }

        int index = arena.getFfaPositions().size() - 1;
        arena.getFfaPositions().remove(index);
        SpawnMarkerManager.getInstance().updateMarkers(arena);
        updateGui(arena);
        Common.sendMMMessage(player, "<red>Removed last spawn point. Remaining: " + index);
    }

    private void handleCornerSelection(Player player, DisplayArena arena, Action action, PlayerInteractEvent event) {
        if (isEditBlocked(player, arena)) return;

        Block targetBlock = event.getClickedBlock();
        if (targetBlock == null || targetBlock.getType().equals(Material.AIR)) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.CORNER.NO-BLOCK");
            return;
        }

        Location cornerLocation = targetBlock.getLocation();
        if (!ArenaWorldUtil.isValidSourceWorld(cornerLocation.getWorld())) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.CORNER.INVALID-WORLD");
            return;
        }

        int cornerId = (action == Action.LEFT_CLICK_BLOCK) ? 1 : 2;
        Location otherCorner = cornerId == 1 ? arena.getCorner2() : arena.getCorner1();
        if (otherCorner != null && !cornerLocation.getWorld().equals(otherCorner.getWorld())) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.CORNER.DIFFERENT-WORLD");
            return;
        }

        if (cornerId == 1) {
            arena.setCorner1(cornerLocation);
        } else {
            arena.setCorner2(cornerLocation);
        }

        arena.createCuboid();
        Common.sendLang(
                player,
                "COMMAND.ARENA.ARGUMENTS.CORNER.SAVED-CORNER",
                "%arena%",
                arena.getName(),
                "%corner%",
                cornerId + ".");

        cleanupAfterRegionChange(player, arena);
    }

    private void handleSafeSpot(Player player, FFAArena arena, Action action, PlayerInteractEvent event) {
        if (isEditBlocked(player, arena)) return;
        if (isRegionMissing(player, arena)) return;

        if (action == Action.LEFT_CLICK_AIR) {
            if (arena.getSafeSpotCorner1() == null && arena.getSafeSpotCorner2() == null) {
                Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.SAFE-SPOT.NOT-SET", "%arena%", arena.getName());
                return;
            }
            arena.clearSafeSpot();
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.SAFE-SPOT.CLEARED", "%arena%", arena.getName());
            return;
        }

        if (action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK) return;

        Block targetBlock = event.getClickedBlock();
        if (targetBlock == null || targetBlock.getType().equals(Material.AIR)) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.CORNER.NO-BLOCK");
            return;
        }

        Location cornerLocation = targetBlock.getLocation();
        if (isOutsideRegion(player, arena, cornerLocation)) return;

        int cornerId = (action == Action.LEFT_CLICK_BLOCK) ? 1 : 2;
        if (cornerId == 1) {
            arena.setSafeSpotCorner1(cornerLocation);
        } else {
            arena.setSafeSpotCorner2(cornerLocation);
        }

        Common.sendLang(
                player,
                "COMMAND.ARENA.ARGUMENTS.SAFE-SPOT.SAVED-CORNER",
                "%arena%",
                arena.getName(),
                "%corner%",
                cornerId + ".");
    }

    private void handleBedLocations(Player player, Arena arena, Action action, PlayerInteractEvent event) {
        if (isEditBlocked(player, arena)) return;
        if (isRegionMissing(player, arena)) return;

        Block block = event.getClickedBlock();
        if (block == null) return;

        String type = block.getType().toString();
        if (!type.contains("_BED") && !type.contains("BED_")) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.BED.NO-BED", "%arena%", arena.getName());
            return;
        }

        if (isOutsideRegion(player, arena, block.getLocation())) return;

        BedLocation bedLocation = BedUtil.getBedLocation(block);

        if (action == Action.LEFT_CLICK_BLOCK) {
            arena.setBedLoc1(bedLocation);
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.BED.SET-BED1", "%arena%", arena.getName());
        } else {
            arena.setBedLoc2(bedLocation);
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.BED.SET-BED2", "%arena%", arena.getName());
        }
        updateGui(arena);
    }

    private void handlePortals(Player player, Arena arena, Action action, PlayerInteractEvent event) {
        if (isEditBlocked(player, arena)) return;
        if (!arena.isBuild()) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PORTAL.NOT-BUILD", "%arena%", arena.getName());
            return;
        }
        if (isRegionMissing(player, arena)) return;

        Block block = event.getClickedBlock();
        if (block == null || block.getType().equals(Material.AIR)) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PORTAL.NO-BLOCK", "%arena%", arena.getName());
            return;
        }

        Location portalLoc = block.getLocation();
        if (isOutsideRegion(player, arena, portalLoc)) return;

        // Determine effective floor: dead zone takes priority, otherwise lowest arena Y
        int floorY;
        String floorType;
        if (arena.isDeadZone()) {
            floorY = arena.getDeadZoneValue();
            floorType = "dead zone";
        } else {
            floorY = arena.getCuboid().getLowerY();
            floorType = "lowest arena Y";
        }

        // Portal center must be more than 1 block above the floor
        if (portalLoc.getBlockY() <= floorY + 1) {
            Common.sendLang(
                    player,
                    "COMMAND.ARENA.ARGUMENTS.PORTAL.TOO-LOW-FOR-FLOOR",
                    "%floor_type%",
                    floorType,
                    "%floor_y%",
                    String.valueOf(floorY));
            return;
        }

        PortalLocation portalLocation = new PortalLocation(portalLoc);

        if (action == Action.LEFT_CLICK_BLOCK) {
            if (arena.getPortalLoc2() != null && arena.getPortalLoc2().isOverlap(portalLocation)) {
                Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PORTAL.PORTAL-OVERLAP", "%arena%", arena.getName());
                return;
            }
            arena.setPortalLoc1(portalLocation);
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PORTAL.SET-PORTAL1", "%arena%", arena.getName());
        } else {
            if (arena.getPortalLoc1() != null && arena.getPortalLoc1().isOverlap(portalLocation)) {
                Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PORTAL.PORTAL-OVERLAP", "%arena%", arena.getName());
                return;
            }
            arena.setPortalLoc2(portalLocation);
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.PORTAL.SET-PORTAL2", "%arena%", arena.getName());
        }
        portalLocation.setPortal();
        updateGui(arena);
    }

    private void handleGates(
            Player player,
            Arena arena,
            Action action,
            PlayerInteractEvent event,
            ArenaSetupManager.SetupSession session) {
        if (isEditBlocked(player, arena)) return;
        if (isRegionMissing(player, arena)) return;

        if (action == Action.LEFT_CLICK_AIR) {
            if (arena.getGates().isEmpty()) {
                Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.GATE.NO-GATES", "%arena%", arena.getName());
                return;
            }
            removeGate(player, arena, arena.getGates().size() - 1);
            return;
        }

        Block clicked = event.getClickedBlock();

        if (action == Action.LEFT_CLICK_BLOCK) {
            if (clicked == null) return;
            Location location = clicked.getLocation();
            if (isOutsideRegion(player, arena, location)) return;

            session.setPendingGateCorner(location);
            Common.sendLang(
                    player,
                    "COMMAND.ARENA.ARGUMENTS.GATE.CORNER1-SET",
                    "%x%",
                    String.valueOf(location.getBlockX()),
                    "%y%",
                    String.valueOf(location.getBlockY()),
                    "%z%",
                    String.valueOf(location.getBlockZ()));
            return;
        }

        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Location first = session.getPendingGateCorner();
        if (action == Action.RIGHT_CLICK_BLOCK && clicked != null && first != null) {
            saveGate(player, arena, session, first, clicked.getLocation());
            return;
        }

        // Without a first corner, right-click removes the gate the player looks at.
        // A ray is used because non-build gates have no blocks left to click.
        // Saving a non-build gate clears its blocks, so the same click's use-item packet would remove the new gate.
        if (Bukkit.getCurrentTick() - session.getGateSavedTick() <= 1) return;
        int index = findLookedAtGate(player, arena);
        if (index != -1) removeGate(player, arena, index);
        else Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.GATE.NO-FIRST-CORNER");
    }

    private void saveGate(
            Player player, Arena arena, ArenaSetupManager.SetupSession session, Location first, Location second) {
        if (isOutsideRegion(player, arena, second)) return;
        if (!second.getWorld().equals(first.getWorld())) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.GATE.NO-FIRST-CORNER");
            return;
        }

        if (Gate.volume(first, second) > Gate.MAX_VOLUME) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.GATE.TOO-LARGE", "%max%", String.valueOf(Gate.MAX_VOLUME));
            return;
        }

        Gate gate = Gate.capture(first, second);
        int blocks = gate.getSolidCount();
        int maxBlocks = ConfigManager.getInt("ARENA.GATES.MAX-BLOCKS", 256);

        if (blocks == 0) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.GATE.EMPTY");
            return;
        }
        if (blocks > maxBlocks) {
            Common.sendLang(
                    player,
                    "COMMAND.ARENA.ARGUMENTS.GATE.TOO-MANY-BLOCKS",
                    "%max%",
                    String.valueOf(maxBlocks),
                    "%blocks%",
                    String.valueOf(blocks));
            return;
        }
        for (Gate other : arena.getGates()) {
            if (other.overlaps(gate)) {
                Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.GATE.OVERLAP");
                return;
            }
        }
        for (Location spawn : arena.getStandingLocations()) {
            int x = spawn.getBlockX();
            int y = spawn.getBlockY();
            int z = spawn.getBlockZ();
            if (gate.isSolidAt(x, y - 1, z) || gate.isSolidAt(x, y, z) || gate.isSolidAt(x, y + 1, z)) {
                Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.GATE.COVERS-SPAWN");
                return;
            }
        }

        arena.getGates().add(gate);
        session.setGateSavedTick(Bukkit.getCurrentTick());
        session.setPendingGateCorner(null);
        Common.sendLang(
                player,
                "COMMAND.ARENA.ARGUMENTS.GATE.GATE-ADDED",
                "%arena%",
                arena.getName(),
                "%gate%",
                String.valueOf(arena.getGates().size()),
                "%blocks%",
                String.valueOf(blocks));

        // Non-build arenas are shared, so their gates exist only as per-match fake blocks.
        if (!arena.isBuild()) {
            gate.clearBlocks();
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.GATE.BLOCKS-CLEARED");
        }
        afterGateChange(arena);
    }

    private void removeGate(Player player, Arena arena, int index) {
        Gate gate = arena.getGates().remove(index);
        Common.sendLang(
                player,
                "COMMAND.ARENA.ARGUMENTS.GATE.GATE-REMOVED",
                "%arena%",
                arena.getName(),
                "%gate%",
                String.valueOf(index + 1));

        if (!arena.isBuild()) {
            gate.placeBlocks();
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.GATE.BLOCKS-RESTORED");
        }
        afterGateChange(arena);
    }

    private static int findLookedAtGate(Player player, Arena arena) {
        Location point = player.getEyeLocation();
        Vector step = point.getDirection().multiply(0.25);
        for (int i = 0; i < 160; i++) { // 40 blocks
            for (int gate = 0; gate < arena.getGates().size(); gate++)
                if (arena.getGates().get(gate).contains(point)) return gate;
            point.add(step);
        }
        return -1;
    }

    private static void afterGateChange(Arena arena) {
        SpawnMarkerManager.getInstance().updateMarkers(arena);
        updateGui(arena);
    }

    private void handleBuildMax(Player player, DisplayArena arena, Action action) {
        if (isEditBlocked(player, arena)) return;

        if (action.name().contains("LEFT")) {
            arena.setBuildMax(false);
            arena.setBuildMaxValue(ConfigManager.getInt("MATCH-SETTINGS.BUILD-LIMIT-DEFAULT"));
            arena.setData();
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.SETBUILDMAX.REMOVED-BUILDMAX", "%arena%", arena.getName());
            return;
        }

        // Set
        if (isRegionMissing(player, arena)) return;
        Location pos = player.getLocation();
        if (isOutsideRegion(player, arena, pos)) return;

        arena.setBuildMaxValue(pos.getBlockY());
        arena.setBuildMax(true);
        arena.setData();

        Common.sendLang(
                player,
                "COMMAND.ARENA.ARGUMENTS.SETBUILDMAX.SET-BUILDMAX",
                "%arena%",
                arena.getName(),
                "%y-level%",
                String.valueOf(pos.getBlockY()));
    }

    private void handleDeadZone(Player player, DisplayArena arena, Action action) {
        if (isEditBlocked(player, arena)) return;

        if (action.name().contains("LEFT")) {
            arena.setDeadZone(false);
            Common.sendMMMessage(player, "<red>Dead Zone disabled for " + arena.getName());
            return;
        }

        // Set
        if (isRegionMissing(player, arena)) return;
        Location pos = player.getLocation();
        if (isOutsideRegion(player, arena, pos)) return;

        int deadZoneY = pos.getBlockY();

        // Check against spawns
        List<Location> spawnPositions = new ArrayList<>();
        if (arena instanceof Arena a) {
            if (a.getPosition1() != null) spawnPositions.add(a.getPosition1());
            if (a.getPosition2() != null) spawnPositions.add(a.getPosition2());
        }
        spawnPositions.addAll(arena.getFfaPositions());

        for (Location spawnPosition : spawnPositions) {
            if ((spawnPosition.getY() - 1) <= deadZoneY) {
                Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.SETDEADZONE.LOWER-THAN-SPAWN");
                return;
            }
        }

        arena.setDeadZoneValue(deadZoneY);
        arena.setDeadZone(true);

        // Invalidate portals that are now at or below the new dead zone floor
        if (arena instanceof Arena a) {
            if (a.getPortalLoc1() != null && a.getPortalLoc1().getCenter().getBlockY() <= deadZoneY + 1) {
                a.setPortalLoc1(null);
                Common.sendLang(
                        player,
                        "COMMAND.ARENA.ARGUMENTS.PORTAL.TOO-LOW-FOR-FLOOR",
                        "%floor_type%",
                        "dead zone (portal 1 removed)",
                        "%floor_y%",
                        String.valueOf(deadZoneY));
            }
            if (a.getPortalLoc2() != null && a.getPortalLoc2().getCenter().getBlockY() <= deadZoneY + 1) {
                a.setPortalLoc2(null);
                Common.sendLang(
                        player,
                        "COMMAND.ARENA.ARGUMENTS.PORTAL.TOO-LOW-FOR-FLOOR",
                        "%floor_type%",
                        "dead zone (portal 2 removed)",
                        "%floor_y%",
                        String.valueOf(deadZoneY));
            }
        }

        Common.sendLang(
                player,
                "COMMAND.ARENA.ARGUMENTS.SETDEADZONE.SET-DEADZONE",
                "%arena%",
                arena.getName(),
                "%y-level%",
                String.valueOf(deadZoneY));
    }

    private void handleSpectatorPosition(Player player, DisplayArena arena, Action action, PlayerInteractEvent event) {
        if (isEditBlocked(player, arena)) return;

        if (action.name().contains("LEFT")) {
            arena.setSpectatorPosition(null);
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.SPECTATOR-POSITION.REMOVED", "%arena%", arena.getName());
            updateGui(arena);
            return;
        }

        if (action != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        if (isRegionMissing(player, arena)) return;

        Location loc = getSnappedLocation(event.getClickedBlock(), player);
        if (isOutsideRegion(player, arena, loc)) return;

        arena.setSpectatorPosition(loc);
        Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.SPECTATOR-POSITION.SET", "%arena%", arena.getName());
        updateGui(arena);
    }

    private void handleToggleStatus(Player player, DisplayArena arena, Action action) {
        if (action.name().contains("RIGHT")) {
            if (arena.isEnabled()) {
                Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.ENABLE.ALREADY-ENABLED", "%arena%", arena.getName());
                return;
            }

            if (ArenaUtil.changeStatus(player, arena)) {
                Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.ENABLE.ARENA-ENABLED", "%arena%", arena.getName());
                updateGui(arena);
            }
        }
    }

    private static boolean isEditBlocked(Player player, DisplayArena arena) {
        if (arena.isEnabled()) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.POSITION.CANT-EDIT2", "%arena%", arena.getName());
            return true;
        }
        if (arena instanceof Arena && ((Arena) arena).hasCopies()) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.POSITION.CANT-EDIT", "%arena%", arena.getName());
            return true;
        }
        return false;
    }

    private static boolean isRegionMissing(Player player, DisplayArena arena) {
        if (arena.getCuboid() == null) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.POSITION.NO-REGION", "%arena%", arena.getName());
            return true;
        }
        return false;
    }

    private static boolean isOutsideRegion(Player player, DisplayArena arena, Location loc) {
        if (!arena.getCuboid().contains(loc)) {
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.POSITION.POS-OUTSIDE-REGION", "%arena%", arena.getName());
            return true;
        }
        return false;
    }

    private static SetupMode getSpawnListMode(DisplayArena arena) {
        return arena instanceof FFAArena ? SetupMode.FFA_POSITIONS : SetupMode.PARTY_FFA_POSITIONS;
    }

    private static Location getSnappedLocation(Block clickedBlock, Player player) {
        Location loc = clickedBlock.getLocation().add(0.5, 1, 0.5);
        float snappedYaw = Math.round(player.getLocation().getYaw() / 45f) * 45f;
        loc.setYaw(snappedYaw);
        loc.setPitch(0.0f);
        return loc;
    }

    private static void updateGui(DisplayArena arena) {
        if (ArenaGUISetupManager.getInstance().getArenaSetupGUIs().containsKey(arena)) {
            ArenaGUISetupManager.update(arena, GUIType.Arena_Main);
        }
    }

    private static void cleanupAfterRegionChange(Player player, DisplayArena arena) {
        Cuboid cuboid = arena.getCuboid();
        if (cuboid == null) {
            updateGui(arena);
            return;
        }

        if (arena.getPosition1() != null && !cuboid.contains(arena.getPosition1())) {
            arena.setPosition1(null);
            arena.setEnabled(false);
            Common.sendLang(
                    player,
                    "COMMAND.ARENA.ARGUMENTS.CORNER.POSITION-REMOVED",
                    "%arena%",
                    arena.getName(),
                    "%position%",
                    "1");
        }
        // Clean Position 2
        if (arena.getPosition2() != null && !cuboid.contains(arena.getPosition2())) {
            arena.setPosition2(null);
            arena.setEnabled(false);
            Common.sendLang(
                    player,
                    "COMMAND.ARENA.ARGUMENTS.CORNER.POSITION-REMOVED",
                    "%arena%",
                    arena.getName(),
                    "%position%",
                    "2");
        }
        // Clean FFA Positions
        if (!arena.getFfaPositions().isEmpty()) {
            arena.getFfaPositions().removeIf(location -> !cuboid.contains(location));
        }
        // Clean Spectator Position
        if (arena.getSpectatorPosition() != null && !cuboid.contains(arena.getSpectatorPosition())) {
            arena.setSpectatorPosition(null);
            Common.sendLang(
                    player, "COMMAND.ARENA.ARGUMENTS.CORNER.SPECTATOR-POSITION-REMOVED", "%arena%", arena.getName());
        }
        // Adjust BuildMax if outside cuboid bounds
        if (arena.isBuildMax()) {
            int buildMaxValue = arena.getBuildMaxValue();
            if (buildMaxValue < cuboid.getLowerY() || buildMaxValue > cuboid.getUpperY()) {
                // Clamp build max to cuboid bounds instead of resetting to relative mode
                int clampedValue = Math.max(cuboid.getLowerY(), Math.min(buildMaxValue, cuboid.getUpperY()));
                arena.setBuildMaxValue(clampedValue);
                // Keep it in absolute mode (buildMax stays true)
                Common.sendLang(
                        player,
                        "COMMAND.ARENA.ARGUMENTS.CORNER.BUILD-MAX-ADJUSTED",
                        "%arena%",
                        arena.getName(),
                        "%old%",
                        String.valueOf(buildMaxValue),
                        "%new%",
                        String.valueOf(clampedValue));
            }
        }
        // Clean DeadZone
        if (arena.isDeadZone()
                && (cuboid.getLowerY() > arena.getDeadZoneValue() || arena.getDeadZoneValue() > cuboid.getUpperY())) {
            arena.setDeadZone(false);
            Common.sendLang(player, "COMMAND.ARENA.ARGUMENTS.CORNER.DEAD-ZONE-REMOVED", "%arena%", arena.getName());
        }
        // Clean Portals — must remain at least 1 block above the effective floor Y
        if (arena instanceof Arena a) {
            int floorY = a.isDeadZone() ? a.getDeadZoneValue() : cuboid.getLowerY();
            if (a.getPortalLoc1() != null && a.getPortalLoc1().getCenter().getBlockY() <= floorY + 1) {
                a.setPortalLoc1(null);
                Common.sendLang(
                        player,
                        "COMMAND.ARENA.ARGUMENTS.PORTAL.TOO-LOW-FOR-FLOOR",
                        "%floor_type%",
                        "new arena floor (portal 1 removed)",
                        "%floor_y%",
                        String.valueOf(floorY));
            }
            if (a.getPortalLoc2() != null && a.getPortalLoc2().getCenter().getBlockY() <= floorY + 1) {
                a.setPortalLoc2(null);
                Common.sendLang(
                        player,
                        "COMMAND.ARENA.ARGUMENTS.PORTAL.TOO-LOW-FOR-FLOOR",
                        "%floor_type%",
                        "new arena floor (portal 2 removed)",
                        "%floor_y%",
                        String.valueOf(floorY));
            }
        }
        // Clean Beds
        if (arena instanceof Arena a && ArenaUtil.isArenaBedRelated(a)) {
            if (a.getBedLoc1() != null && !cuboid.contains(a.getBedLoc1().getLocation())) {
                a.setBedLoc1(null);
                a.setEnabled(false);
                Common.sendLang(
                        player, "COMMAND.ARENA.ARGUMENTS.CORNER.BED-REMOVED", "%arena%", arena.getName(), "%bed%", "1");
            }
            if (a.getBedLoc2() != null && !cuboid.contains(a.getBedLoc2().getLocation())) {
                a.setBedLoc2(null);
                a.setEnabled(false);
                Common.sendLang(
                        player, "COMMAND.ARENA.ARGUMENTS.CORNER.BED-REMOVED", "%arena%", arena.getName(), "%bed%", "2");
            }
        }

        // Clean Gates
        if (arena instanceof Arena a) {
            List<Gate> outside = new ArrayList<>();
            for (Gate gate : a.getGates()) if (!gate.isInside(cuboid)) outside.add(gate);
            if (!outside.isEmpty()) {
                a.getGates().removeAll(outside);
                if (!a.isBuild()) outside.forEach(Gate::placeBlocks);
                Common.sendLang(
                        player,
                        "COMMAND.ARENA.ARGUMENTS.CORNER.GATES-REMOVED",
                        "%arena%",
                        arena.getName(),
                        "%count%",
                        String.valueOf(outside.size()));
            }
        }

        // Update spawn markers after cleanup to remove markers for deleted positions
        SpawnMarkerManager.getInstance().updateMarkers(arena);

        updateGui(arena);
    }

    // Handle right-clicking mannequin markers to remove FFA / Party FFA spawn points
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onMarkerInteract(PlayerInteractAtEntityEvent event) {
        if (!(event.getRightClicked() instanceof Mannequin mannequin)) return;

        Player player = event.getPlayer();

        // Check if this is a spawn marker
        if (!SpawnMarkerManager.getInstance().isMarker(mannequin)) return;

        event.setCancelled(true);

        // Check if player is in setup mode
        if (!setupManager.isSettingUp(player)) {
            Common.sendMMMessage(player, "<red>You must be in setup mode to remove spawn markers.");
            return;
        }

        // Find which arena this marker belongs to
        DisplayArena arena = SpawnMarkerManager.getInstance().getArenaForMarker(mannequin);
        if (arena == null) {
            Common.sendMMMessage(player, "<red>Could not find arena for this marker.");
            return;
        }

        // Check if player is setting up this arena
        ArenaSetupManager.SetupSession session = setupManager.getSession(player);
        if (session == null || !session.getArena().equals(arena)) {
            Common.sendMMMessage(player, "<red>You are not currently setting up this arena.");
            return;
        }

        // Check if in correct mode
        SetupMode spawnMode = getSpawnListMode(arena);
        if (session.getCurrentMode() != spawnMode) {
            Common.sendMMMessage(
                    player, "<red>Switch to " + spawnMode.getDisplayName() + " mode to remove spawn markers.");
            return;
        }

        // Remove the marker and its spawn position
        boolean removed = SpawnMarkerManager.getInstance().removeMarker(mannequin, arena);
        if (removed) {
            SpawnMarkerManager.getInstance().updateMarkers(arena);
            updateGui(arena);

            Common.sendMMMessage(
                    player,
                    "<red>Removed spawn point. Remaining: "
                            + arena.getFfaPositions().size());
        } else {
            Common.sendMMMessage(player, "<red>Only FFA / Party FFA spawn markers can be removed this way.");
        }
    }

    // Prevent damage to marker mannequins AND handle left-click removal
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onMarkerDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Mannequin mannequin)) return;

        if (!SpawnMarkerManager.getInstance().isMarker(mannequin)) return;

        // Cancel damage in all cases
        event.setCancelled(true);

        // Check if the damager is a player (left-click)
        if (!(event.getDamager() instanceof Player player)) return;

        // Check if player is in setup mode
        if (!setupManager.isSettingUp(player)) return;

        // Find which arena this marker belongs to
        DisplayArena arena = SpawnMarkerManager.getInstance().getArenaForMarker(mannequin);
        if (arena == null) return;

        // Check if player is setting up this arena
        ArenaSetupManager.SetupSession session = setupManager.getSession(player);
        if (session == null || !session.getArena().equals(arena)) return;

        // Check if in correct mode
        if (session.getCurrentMode() != getSpawnListMode(arena)) return;

        UUID uuid = player.getUniqueId();
        if (!markerHitThisTick.add(uuid)) return;
        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> markerHitThisTick.remove(uuid));

        // Left-click on a spawn marker = remove that spawn; on a label stand fall back to the last spawn
        SpawnMarkerManager markerManager = SpawnMarkerManager.getInstance();
        if (markerManager.removeMarker(mannequin, arena)) {
            markerManager.updateMarkers(arena);
            updateGui(arena);
            Common.sendMMMessage(
                    player,
                    "<red>Removed spawn point. Remaining: "
                            + arena.getFfaPositions().size());
        } else {
            removeLastSpawn(player, arena);
        }
    }
}

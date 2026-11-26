package dev.nandi0813.practice.manager.arena.gate;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.server.sound.SoundManager;
import dev.nandi0813.practice.manager.server.sound.SoundType;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/**
 * Closes and opens the arena gates of one match.
 * <p>
 * Build ladders lock their arena, so the gates are real blocks. Non-build arenas are shared by
 * several matches, so there the gates are fake blocks sent only to this match's players and spectators.
 */
public class GateController {

    private static final Set<String> WARNED_ARENAS = new HashSet<>();

    private final Match match;
    private final boolean fake;
    private final List<BlockDisplay> displays = new ArrayList<>();
    private final List<BukkitTask> tasks = new ArrayList<>();
    private List<Gate> gates = List.of();
    private boolean closed = false;
    private boolean opening = false;

    public GateController(Match match) {
        this.match = match;
        this.fake = !match.getLadder().isBuild();
    }

    /** Closes the gates for a new round. Called after the players are teleported to their spawns. */
    public void prepare() {
        stop();
        gates = match.getArena().getGates();
        if (gates.isEmpty()) return;

        closed = true;
        if (fake) {
            clearLeftoverBlocks();
            refresh();
            schedule(this::refresh, 2L); // Again once the client has the chunks.
        } else {
            restore();
        }
    }

    /** Non-build gates must be empty in the map; blocks built there later would trap every match. */
    private void clearLeftoverBlocks() {
        for (Gate gate : gates) {
            boolean[] found = {false};
            gate.forEachSolid((x, y, z, data) -> {
                if (!gate.getWorld().getBlockAt(x, y, z).getType().isAir()) found[0] = true;
            });
            if (!found[0]) continue;

            gate.clearBlocks();
            String arenaName = match.getArena().getName();
            if (WARNED_ARENAS.add(arenaName))
                Common.sendConsoleMMMessage("<yellow>Arena " + arenaName
                        + " had blocks inside a gate. They were removed, because gates of non-build arenas"
                        + " must be empty in the map. To change a gate's design, remove and mark it again.");
        }
    }

    /** Puts the real gate blocks back. Build ladders only; called before rounds and after the rollback. */
    public void restore() {
        if (fake) return;
        for (Gate gate : match.getArena().getGates()) {
            gate.forEachSolid((x, y, z, data) -> {
                Block block = gate.getWorld().getBlockAt(x, y, z);
                if (!block.getBlockData().equals(data)) block.setBlockData(data, false);
            });
        }
    }

    /** Resends the fake gate blocks, which the client can lose (e.g. by right-clicking them). */
    public void refresh() {
        if (!fake || !closed) return;
        List<Player> viewers = match.getPeople();
        for (Gate gate : gates) {
            gate.forEachSolid((x, y, z, data) -> {
                Location location = new Location(gate.getWorld(), x, y, z);
                for (Player viewer : viewers)
                    if (viewer.getWorld().equals(gate.getWorld())) viewer.sendBlockChange(location, data);
            });
        }
    }

    /** Opens the gates with the arena's animation. Called when the round goes live. */
    public void open() {
        if (!closed) return;
        closed = false;

        GateAnimation animation = match.getArena().getGateAnimation().resolve();
        int duration = Math.max(5, Math.min(100, ConfigManager.getInt("ARENA.GATES.DURATION", 20)));
        boolean particles = ConfigManager.getBoolean("ARENA.GATES.PARTICLES", true);
        List<Player> viewers = match.getPeople();

        int longest = 0;
        for (Gate gate : gates)
            longest = Math.max(longest, GateAnimator.play(this, gate, animation, duration, particles, viewers, fake));

        SoundManager.getInstance().getSound(SoundType.ARENA_GATE_OPEN).play(viewers);
        if (!displays.isEmpty()) schedule(this::removeDisplays, longest + 3L);
        if (animation != GateAnimation.INSTANT && gates.stream().anyMatch(gate -> gate.getSolidCount() > 0)) {
            opening = true;
            schedule(() -> opening = false, longest);
        }
    }

    /** True while fake gates are closed and the player's feet or head would be inside a gate block. */
    public boolean isBlocking(Location location) {
        if (!fake || !closed || location.getWorld() == null) return false;

        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();
        for (Gate gate : gates) {
            if (!gate.getWorld().equals(location.getWorld())) continue;
            if (gate.isSolidAt(x, y, z) || gate.isSolidAt(x, y + 1, z)) return true;
        }
        return false;
    }

    public boolean isOpening() {
        return opening;
    }

    /** True from prepare() until open() or stop(): the round's gates are closed (fake or real). */
    public boolean isClosed() {
        return closed;
    }

    /** Cancels the running animation and removes its display entities. */
    public void stop() {
        closed = false;
        opening = false;
        for (BukkitTask task : tasks) task.cancel();
        tasks.clear();
        removeDisplays();
    }

    private void removeDisplays() {
        for (BlockDisplay display : displays) if (display.isValid()) display.remove();
        displays.clear();
    }

    void track(BlockDisplay display) {
        displays.add(display);
    }

    void schedule(Runnable runnable, long delay) {
        tasks.add(Bukkit.getScheduler().runTaskLater(ZonePractice.getInstance(), runnable, delay));
    }
}

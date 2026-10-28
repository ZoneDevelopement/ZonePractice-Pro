package dev.nandi0813.practice.manager.arena;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.command.arena.arguments.CreateArg;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.ArenaCopy;
import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.BasicArena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.arena.util.ArenaChunkTickets;
import dev.nandi0813.practice.manager.bot.BotIdentity;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import dev.nandi0813.practice.util.StartUpCallback;
import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

@Getter
public class ArenaManager implements Listener {

    private static ArenaManager instance;

    public static ArenaManager getInstance() {
        if (instance == null) instance = new ArenaManager();
        return instance;
    }

    private final List<DisplayArena> arenaList = new CopyOnWriteArrayList<>();
    private final Map<Cuboid, BasicArena> arenaCuboids = new HashMap<>();

    @Getter(AccessLevel.NONE)
    private final Map<UUID, NormalArena> botArenaLeases = new ConcurrentHashMap<>();

    // Spawn chunk keys each lease holds through ArenaChunkTickets, released with the lease.
    @Getter(AccessLevel.NONE)
    private final Map<UUID, Set<Long>> leaseChunks = new HashMap<>();

    @Getter(AccessLevel.NONE)
    private final Map<NormalArena, Integer> humanStarts = new HashMap<>();

    private final File folder = new File(ZonePractice.getInstance().getDataFolder() + "/arenas");

    private ArenaManager() {}

    /** True when an exclusive bot or addon arena lease (build arena or copy) overlaps the arena. */
    public boolean isBotLeased(NormalArena arena) {
        if (arena == null || arena.getCuboid() == null) return false;
        return botArenaLeases.values().stream().anyMatch(leased -> isExclusive(leased) && overlaps(arena, leased));
    }

    /** Takes a bot match or addon arena lease under sessionId. False when the arena is busy. */
    public boolean tryAcquireBotArena(NormalArena arena, UUID sessionId) {
        BotIdentity.requireMainThread();
        if (arena == null || sessionId == null || !arena.isAvailable() || arena.getCuboid() == null) return false;
        if (isExclusive(arena)) {
            for (NormalArena leased : botArenaLeases.values()) if (overlaps(arena, leased)) return false;
            for (NormalArena started : humanStarts.keySet())
                if (humanStarts.get(started) > 0 && overlaps(arena, started)) return false;
            for (Match match : MatchManager.getInstance().getLiveMatches())
                if (overlaps(arena, match.getArena())) return false;
        } else if (isBotLeased(arena)) return false;
        botArenaLeases.put(sessionId, arena);
        holdLeaseChunks(sessionId, arena);
        return true;
    }

    public void releaseBotArena(NormalArena arena, UUID sessionId) {
        BotIdentity.requireMainThread();
        if (arena != null && sessionId != null && botArenaLeases.remove(sessionId, arena))
            releaseLeaseChunks(sessionId, arena);
    }

    private void holdLeaseChunks(UUID sessionId, NormalArena arena) {
        World world = arena.getCuboid().getWorld();
        if (world == null) return;
        Set<Long> keys = leaseChunkKeys(arena.getCuboid());
        for (long key : keys) ArenaChunkTickets.acquire(world, (int) (key >> 32), (int) key);
        leaseChunks.put(sessionId, keys);
    }

    private void releaseLeaseChunks(UUID sessionId, NormalArena arena) {
        Set<Long> keys = leaseChunks.remove(sessionId);
        World world = arena.getCuboid() == null ? null : arena.getCuboid().getWorld();
        if (keys == null || world == null) return;
        for (long key : keys) ArenaChunkTickets.release(world, (int) (key >> 32), (int) key);
    }

    /** True once every chunk a bot lease holds for this arena is loaded. */
    public static boolean leaseChunksLoaded(NormalArena arena) {
        Cuboid cuboid = arena.getCuboid();
        World world = cuboid == null ? null : cuboid.getWorld();
        if (world == null) return false;
        for (long key : leaseChunkKeys(cuboid)) if (!world.isChunkLoaded((int) (key >> 32), (int) key)) return false;
        return true;
    }

    // The arena plus one chunk around it: bots need the 3x3 chunks around them loaded.
    private static Set<Long> leaseChunkKeys(Cuboid cuboid) {
        Set<Long> keys = new LinkedHashSet<>();
        for (int cx = (cuboid.getLowerX() >> 4) - 1; cx <= (cuboid.getUpperX() >> 4) + 1; cx++)
            for (int cz = (cuboid.getLowerZ() >> 4) - 1; cz <= (cuboid.getUpperZ() >> 4) + 1; cz++)
                keys.add(ArenaChunkTickets.key(cx, cz));
        return keys;
    }

    /** Build arenas and their copies host one match at a time; other arenas host several. */
    public static boolean isExclusive(NormalArena arena) {
        return arena instanceof ArenaCopy || arena instanceof DisplayArena display && display.isBuild();
    }

    public boolean beginHumanStart(NormalArena arena) {
        BotIdentity.requireMainThread();
        if (arena == null || arena.getCuboid() == null || isBotLeased(arena)) return false;
        humanStarts.merge(arena, 1, Integer::sum);
        return true;
    }

    public void endHumanStart(NormalArena arena) {
        BotIdentity.requireMainThread();
        if (arena == null) return;
        humanStarts.computeIfPresent(arena, (ignored, count) -> count <= 1 ? null : count - 1);
    }

    public int getBotLeaseCount() {
        return botArenaLeases.size();
    }

    private boolean overlaps(NormalArena first, NormalArena second) {
        if (first == second) return true;
        Cuboid a = first.getCuboid();
        Cuboid b = second.getCuboid();
        if (a == null
                || b == null
                || a.getWorld() == null
                || b.getWorld() == null
                || !a.getWorld().getUID().equals(b.getWorld().getUID())) return false;
        return a.getLowerX() <= b.getUpperX()
                && a.getUpperX() >= b.getLowerX()
                && a.getLowerY() <= b.getUpperY()
                && a.getUpperY() >= b.getLowerY()
                && a.getLowerZ() <= b.getUpperZ()
                && a.getUpperZ() >= b.getLowerZ();
    }

    public DisplayArena getArena(String arenaName) {
        for (DisplayArena arena : this.arenaList) if (arena.getName().equalsIgnoreCase(arenaName)) return arena;
        return null;
    }

    public Arena getNormalArena(String arenaName) {
        for (Arena arena : this.getNormalArenas()) if (arena.getName().equalsIgnoreCase(arenaName)) return arena;
        return null;
    }

    public List<Arena> getNormalArenas() {
        List<Arena> arenas = new ArrayList<>();
        for (DisplayArena arena : this.arenaList) if (arena instanceof Arena) arenas.add((Arena) arena);
        return arenas;
    }

    public FFAArena getFFAArena(String arenaName) {
        for (FFAArena arena : this.getFFAArenas()) if (arena.getName().equalsIgnoreCase(arenaName)) return arena;
        return null;
    }

    public List<FFAArena> getFFAArenas() {
        List<FFAArena> arenas = new ArrayList<>();
        for (DisplayArena arena : this.arenaList) if (arena instanceof FFAArena) arenas.add((FFAArena) arena);
        return arenas;
    }

    public List<Arena> getEnabledArenas() {
        List<Arena> enabledArenas = new ArrayList<>();
        for (Arena arena : this.getNormalArenas()) if (arena.isEnabled()) enabledArenas.add(arena);
        return enabledArenas;
    }

    public List<FFAArena> getEnabledFFAArenas() {
        List<FFAArena> enabledArenas = new ArrayList<>();
        for (FFAArena arena : this.getFFAArenas()) if (arena.isEnabled()) enabledArenas.add(arena);
        return enabledArenas;
    }

    public void loadArenas(final StartUpCallback boolCallback) {
        Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
            if (folder.isDirectory() && folder.listFiles() != null) {
                for (File arenaFile : Objects.requireNonNull(folder.listFiles())) {
                    if (arenaFile.isFile() && arenaFile.getName().endsWith(".yml")) {
                        YamlConfiguration config = YamlConfiguration.loadConfiguration(arenaFile);

                        String name = config.getString("name");
                        String nameError = name == null ? "missing name" : CreateArg.checkName(name);
                        if (nameError != null) {
                            Common.sendConsoleMMMessage(
                                    "<red>Can't load arena file " + arenaFile.getName() + ": " + nameError);
                        } else {
                            try {
                                ArenaType type = ArenaType.valueOf(config.getString("type"));

                                Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
                                    if (type == ArenaType.FFA) {
                                        arenaList.add(new FFAArena(name));
                                    } else {
                                        arenaList.add(new Arena(name, type));
                                    }
                                });
                            } catch (IllegalArgumentException e) {
                                Common.sendConsoleMMMessage("<red>Can't load arena " + name
                                        + " because the type format isn't set correctly in the config.");
                            }
                        }
                    }
                }
            }

            Bukkit.getScheduler().runTask(ZonePractice.getInstance(), boolCallback::onLoadingDone);
        });
    }

    public void saveArenas() {
        for (DisplayArena arena : arenaList) arena.setData();
    }

    public void removeLadder(NormalLadder ladder) {
        for (DisplayArena arena : arenaList) {
            if (arena.getAssignedLadders().contains(ladder)) {
                // Remember this arena so we can restore the assignment when re-enabled
                ladder.getPreviouslyAssignedArenas().add(arena.getName());

                arena.getAssignedLadders().remove(ladder);

                ArenaGUISetupManager.update(arena, GUIType.Arena_Ladders_Single);
            }

            if (arena instanceof FFAArena) {
                FFA ffa = ((FFAArena) arena).getFfa();

                for (Map.Entry<Player, NormalLadder> ffaPlayer :
                        new ArrayList<>(ffa.getPlayers().entrySet())) {
                    if (ffaPlayer.getValue() == ladder) {
                        ffa.removePlayer(ffaPlayer.getKey());
                        Common.sendLang(ffaPlayer.getKey(), "FFA.LADDER-DISABLED-REMOVED");
                    }
                }
            }
        }
    }
}

package dev.nandi0813.practice.testkit;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.ArenaType;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.ArenaCopy;
import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.manager.arena.util.BedLocation;
import dev.nandi0813.practice.manager.arena.util.PortalLocation;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.events.duel.sumo.SumoData;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.juggernaut.JuggernautData;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.tnttag.TNTTagData;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import java.io.IOException;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.inventory.ItemStack;

public final class Fixtures {

    private Fixtures() {}

    public static NormalLadder ladder(String name, LadderType type, WeightClassType weightClass) {
        NormalLadder ladder;
        try {
            ladder = (NormalLadder) type.getClassInstance()
                    .getConstructor(String.class, LadderType.class)
                    .newInstance(name, type);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        ladder.setData();
        ladder.setWeightClass(weightClass);
        LadderManager.getInstance().getLadders().add(ladder);
        ladder.setIcon(new ItemStack(Material.DIAMOND_SWORD));
        ItemStack[] storage = new ItemStack[36];
        storage[0] = new ItemStack(Material.DIAMOND_SWORD);
        ladder.getKitData().setStorage(storage);
        ladder.getKitData().setArmor(new ItemStack[4]);
        ladder.getKitData().setExtra(new ItemStack[1]);
        ladder.getMatchTypes().add(MatchType.DUEL);
        ladder.setEnabled(true);
        return ladder;
    }

    public static Arena arena(String name, NormalLadder... ladders) {
        return arena(name, ArenaType.BASIC, ladders);
    }

    public static Arena buildArena(String name, NormalLadder... ladders) {
        return arena(name, ArenaType.BUILD, ladders);
    }

    // Each copy is the arena shifted 10000 blocks further along x, so copies never overlap the arena or each other.
    public static Arena buildArena(String name, int copies, NormalLadder... ladders) {
        Arena arena = buildArena(name, ladders);
        for (int i = 1; i <= copies; i++) {
            int shift = 10000 * i;
            ArenaCopy copy = new ArenaCopy(name + "_" + i, arena);
            copy.setCorner1(arena.getCorner1().clone().add(shift, 0, 0));
            copy.setCorner2(arena.getCorner2().clone().add(shift, 0, 0));
            copy.createCuboid();
            copy.setPosition1(arena.getPosition1().clone().add(shift, 0, 0));
            copy.setPosition2(arena.getPosition2().clone().add(shift, 0, 0));
            arena.getCopies().add(copy);
        }
        return arena;
    }

    // Bed and portal data for the bed and portal ladders; beds face the arena centre, portals sit behind each spawn.
    public static Arena ladderArena(String name, NormalLadder ladder) {
        Arena arena = ladder.isBuild() ? buildArena(name, ladder) : arena(name, ladder);
        World world = ArenaWorldUtil.getArenasWorld();
        Location position1 = arena.getPosition1();
        Location position2 = arena.getPosition2();
        arena.setBedLoc1(
                new BedLocation(world, position1.getX() - 3, position1.getY(), position1.getZ(), BlockFace.EAST));
        arena.setBedLoc2(
                new BedLocation(world, position2.getX() + 3, position2.getY(), position2.getZ(), BlockFace.WEST));
        arena.setPortalLoc1(new PortalLocation(world, position1.getX() - 8, position1.getY(), position1.getZ()));
        arena.setPortalLoc2(new PortalLocation(world, position2.getX() + 8, position2.getY(), position2.getZ()));
        return arena;
    }

    private static Arena arena(String name, ArenaType type, NormalLadder... ladders) {
        World world = ArenaWorldUtil.getArenasWorld();
        Arena arena = new Arena(name, type);
        arena.setData();
        ArenaManager.getInstance().getArenaList().add(arena);
        // Each arena gets its own area so their cuboids don't overlap.
        int x = ArenaManager.getInstance().getArenaList().size() * 100;
        arena.setCorner1(new Location(world, x - 20, 60, -20));
        arena.setCorner2(new Location(world, x + 20, 80, 20));
        arena.createCuboid();
        arena.setPosition1(new Location(world, x - 5, 64, 0));
        arena.setPosition2(new Location(world, x + 5, 64, 0));
        arena.setIcon(new ItemStack(Material.GRASS_BLOCK));
        for (NormalLadder ladder : ladders) {
            arena.getAssignedLadderTypes().add(ladder.getType());
            arena.getAssignedLadders().add(ladder);
        }
        arena.setEnabled(true);
        return arena;
    }

    public static FFAArena ffaArena(String name, NormalLadder... ladders) {
        World world = ArenaWorldUtil.getArenasWorld();
        FFAArena arena = new FFAArena(name);
        arena.setData();
        ArenaManager.getInstance().getArenaList().add(arena);
        int x = ArenaManager.getInstance().getArenaList().size() * 100;
        arena.setCorner1(new Location(world, x - 20, 60, -20));
        arena.setCorner2(new Location(world, x + 20, 80, 20));
        arena.createCuboid();
        arena.getFfaPositions().add(new Location(world, x, 64, 0));
        arena.setIcon(new ItemStack(Material.GRASS_BLOCK));
        for (NormalLadder ladder : ladders) {
            arena.getAssignedLadders().add(ladder);
        }
        arena.setEnabled(true);
        arena.getFfa().open();
        return arena;
    }

    public static SumoData sumoEvent() throws IOException {
        World world = ArenaWorldUtil.getArenasWorld();
        SumoData data = (SumoData) EventManager.getInstance().getEventData().get(EventType.SUMO);
        data.setCuboidLoc1(new Location(world, 4980, 50, -20));
        data.setCuboidLoc2(new Location(world, 5020, 80, 20));
        data.addSpawn(new Location(world, 4997, 64, 0));
        data.addSpawn(new Location(world, 5003, 64, 0));
        data.getKitData().setStorage(new ItemStack[36]);
        data.getKitData().setArmor(new ItemStack[4]);
        data.getKitData().setExtra(new ItemStack[1]);
        data.setMinPlayer(2);
        data.setWaitBeforeStart(3);
        data.setEnabled(true);
        return data;
    }

    public static TNTTagData tntTagEvent() throws IOException {
        World world = ArenaWorldUtil.getArenasWorld();
        TNTTagData data = (TNTTagData) EventManager.getInstance().getEventData().get(EventType.TNTTAG);
        if (data.isEnabled()) return data;
        data.setCuboidLoc1(new Location(world, 4980, 50, -20));
        data.setCuboidLoc2(new Location(world, 5020, 80, 20));
        data.addSpawn(new Location(world, 4997, 64, 0));
        data.addSpawn(new Location(world, 5003, 64, 0));
        data.setMinPlayer(2);
        data.setWaitBeforeStart(3);
        data.setEnabled(true);
        return data;
    }

    public static JuggernautData juggernaut() throws IOException {
        World world = ArenaWorldUtil.getArenasWorld();
        JuggernautData data =
                (JuggernautData) EventManager.getInstance().getEventData().get(EventType.JUGGERNAUT);
        if (data.isEnabled()) return data;
        data.setCuboidLoc1(new Location(world, 6980, 50, -20));
        data.setCuboidLoc2(new Location(world, 7020, 80, 20));
        data.addSpawn(new Location(world, 6997, 64, 0));
        data.addSpawn(new Location(world, 7003, 64, 0));
        data.getJuggernautKitData().setStorage(new ItemStack[36]);
        data.getJuggernautKitData().setArmor(new ItemStack[4]);
        data.getJuggernautKitData().setExtra(new ItemStack[1]);
        data.getPlayerKitData().setStorage(new ItemStack[36]);
        data.getPlayerKitData().setArmor(new ItemStack[4]);
        data.getPlayerKitData().setExtra(new ItemStack[1]);
        data.setMinPlayer(2);
        data.setWaitBeforeStart(3);
        data.setEnabled(true);
        return data;
    }
}

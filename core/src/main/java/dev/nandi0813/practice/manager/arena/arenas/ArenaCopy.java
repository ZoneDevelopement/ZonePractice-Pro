package dev.nandi0813.practice.manager.arena.arenas;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.arena.environment.ArenaTime;
import dev.nandi0813.practice.manager.arena.environment.ArenaWeather;
import dev.nandi0813.practice.manager.arena.gate.Gate;
import dev.nandi0813.practice.manager.arena.gate.GateAnimation;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
public class ArenaCopy extends NormalArena {

    protected Arena mainArena;
    private final int number;

    @Setter
    private boolean basic;

    public ArenaCopy(String name, Arena originalArena) {
        super(name);
        this.mainArena = originalArena;
        this.number = getCopyNumber(name);
    }

    public void delete() {
        ZonePractice.getArenaCopyUtilListener().deleteArena(mainArena.getDisplayName(), cuboid);
        mainArena.getArenaFile().getConfig().set("copies." + name, null);
    }

    @Override
    public String getDisplayName() {
        return mainArena.getDisplayName();
    }

    @Override
    public List<Gate> getGates() {
        Cuboid mainCuboid = mainArena.getCuboid();
        if (cuboid == null || mainCuboid == null || mainArena.getGates().isEmpty()) return List.of();

        int dx = cuboid.getLowerX() - mainCuboid.getLowerX();
        int dy = cuboid.getLowerY() - mainCuboid.getLowerY();
        int dz = cuboid.getLowerZ() - mainCuboid.getLowerZ();

        List<Gate> gates = new ArrayList<>(mainArena.getGates().size());
        for (Gate gate : mainArena.getGates()) gates.add(gate.translate(cuboid.getWorld(), dx, dy, dz));
        return gates;
    }

    @Override
    public GateAnimation getGateAnimation() {
        return mainArena.getGateAnimation();
    }

    @Override
    public boolean isStaticBorder() {
        return mainArena.isStaticBorder();
    }

    @Override
    public ArenaTime getArenaTime() {
        return mainArena.getArenaTime();
    }

    @Override
    public ArenaWeather getArenaWeather() {
        return mainArena.getArenaWeather();
    }

    @Override
    public boolean isLocatorBar() {
        return mainArena.isLocatorBar();
    }

    private static int getCopyNumber(final String name) {
        int number;
        try {
            int lastUnderscoreIndex = name.lastIndexOf("_");
            if (lastUnderscoreIndex != -1 && lastUnderscoreIndex < name.length() - 1) {
                String numberPart = name.substring(lastUnderscoreIndex + 1);
                number = Integer.parseInt(numberPart);
                return number;
            } else {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            Common.sendConsoleMMMessage("<red>Invalid copy name: " + name);
        }
        return -1;
    }
}

package dev.nandi0813.practice.manager.arena.gate;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.fight.util.EntityHiderListener;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

final class GateAnimator {

    // The client needs the display's start state before it can interpolate to the target.
    private static final int START_DELAY = 2;

    private GateAnimator() {}

    /** Opens the gate for the viewers and returns the ticks until the animation is over. */
    static int play(
            GateController controller,
            Gate gate,
            GateAnimation animation,
            int duration,
            boolean particles,
            List<Player> viewers,
            boolean fake) {
        World world = gate.getWorld();
        Location center = gate.getCenter();
        boolean alongX = gate.getSizeX() >= gate.getSizeZ();
        int rowStep = Math.max(1, duration / gate.getSizeY());
        int rowDuration = Math.max(3, rowStep);

        Block above = world.getBlockAt(center.getBlockX(), gate.getMaxY() + 1, center.getBlockZ());
        Display.Brightness brightness = new Display.Brightness(above.getLightFromBlocks(), above.getLightFromSky());

        gate.forEachSolid((x, y, z, data) -> {
            Location location = new Location(world, x, y, z);
            if (fake) {
                BlockData real = world.getBlockAt(x, y, z).getBlockData();
                for (Player viewer : viewers) viewer.sendBlockChange(location, real);
            } else {
                world.getBlockAt(x, y, z).setType(Material.AIR, false);
            }

            if (animation == GateAnimation.INSTANT || animation == GateAnimation.SHATTER) {
                if (particles) spawnParticles(viewers, x, y, z, data);
                if (animation == GateAnimation.INSTANT) return;
            }

            BlockDisplay display = world.spawn(location, BlockDisplay.class, entity -> {
                entity.setBlock(data);
                entity.setPersistent(false);
                entity.setVisibleByDefault(false);
                entity.setBrightness(brightness);
            });
            for (Player viewer : viewers) viewer.showEntity(ZonePractice.getInstance(), display);
            controller.track(display);

            boolean wave = animation == GateAnimation.WAVE;
            long delay = wave ? START_DELAY + (long) (gate.getMaxY() - y) * rowStep : START_DELAY;
            int length = wave ? rowDuration : duration;
            Transformation target = target(animation, gate, center, alongX, x, y, z);

            controller.schedule(
                    () -> {
                        if (!display.isValid()) return;
                        display.setInterpolationDelay(0);
                        display.setInterpolationDuration(length);
                        display.setTransformation(target);
                        if (wave && particles) spawnParticles(viewers, x, y, z, data);
                    },
                    delay);
        });

        if (animation == GateAnimation.WAVE) return START_DELAY + gate.getSizeY() * rowStep + rowDuration;
        return START_DELAY + duration;
    }

    private static Transformation target(
            GateAnimation animation, Gate gate, Location center, boolean alongX, int x, int y, int z) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return switch (animation) {
            case SINK -> transform(0, -gate.getSizeY(), 0, 1f, null);
            case RISE -> transform(0, gate.getSizeY() + 2, 0, 0f, null);
            case DOORS -> {
                double half = (alongX ? gate.getSizeX() : gate.getSizeZ()) / 2.0;
                double relative = (alongX ? x - gate.getMinX() : z - gate.getMinZ()) + 0.5;
                float distance = (float) (Math.ceil(half) + 1) * (relative < half ? -1 : 1);
                yield alongX ? transform(distance, 0, 0, 1f, null) : transform(0, 0, distance, 1f, null);
            }
            case SHATTER -> {
                double dx = x + 0.5 - center.getX();
                double dz = z + 0.5 - center.getZ();
                double length = Math.sqrt(dx * dx + dz * dz);
                if (length < 0.01) {
                    double angle = random.nextDouble(Math.PI * 2);
                    dx = Math.cos(angle);
                    dz = Math.sin(angle);
                    length = 1;
                }
                Vector3f axis = new Vector3f((float) random.nextDouble(-1, 1), (float) random.nextDouble(-1, 1), (float)
                        random.nextDouble(-1, 1));
                if (axis.lengthSquared() < 0.01f) axis.set(0, 1, 0);
                axis.normalize();
                yield transform(
                        (float) (dx / length * 3 + random.nextDouble(-1, 1)),
                        (float) (1.5 + random.nextDouble(1.5)),
                        (float) (dz / length * 3 + random.nextDouble(-1, 1)),
                        0.2f,
                        new AxisAngle4f((float) random.nextDouble(-Math.PI, Math.PI), axis));
            }
            default -> transform(0, 0, 0, 0f, null); // SHRINK, WAVE
        };
    }

    /** Moves the block by (tx, ty, tz) and scales it around its own centre. */
    private static Transformation transform(float tx, float ty, float tz, float scale, AxisAngle4f rotation) {
        float offset = 0.5f * (1 - scale);
        return new Transformation(
                new Vector3f(tx + offset, ty + offset, tz + offset),
                rotation != null ? rotation : new AxisAngle4f(),
                new Vector3f(scale, scale, scale),
                new AxisAngle4f());
    }

    private static void spawnParticles(List<Player> viewers, int x, int y, int z, BlockData data) {
        EntityHiderListener listener = EntityHiderListener.getInstance();
        for (Player viewer : viewers) {
            // Arena worlds drop particle packets unless they are allowed first.
            listener.allowNextParticlePackets(viewer, 1);
            viewer.spawnParticle(Particle.BLOCK, x + 0.5, y + 0.5, z + 0.5, 8, 0.3, 0.3, 0.3, 0, data);
        }
    }
}

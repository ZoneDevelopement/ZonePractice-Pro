package dev.nandi0813.practice.testkit;

import org.bukkit.Location;
import org.mockbukkit.mockbukkit.block.BlockMock;

public final class TestBlock extends BlockMock {

    public TestBlock(Location location) {
        super(location);
    }

    // MockBukkit doesn't implement passability; solid blocks block movement, everything else is passable.
    @Override
    public boolean isPassable() {
        return !getType().isSolid();
    }
}

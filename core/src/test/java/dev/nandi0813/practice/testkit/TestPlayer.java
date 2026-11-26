package dev.nandi0813.practice.testkit;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.kyori.adventure.text.object.PlayerHeadObjectContents;
import org.bukkit.GameMode;
import org.bukkit.WorldBorder;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.inventory.InventoryMock;
import org.mockbukkit.mockbukkit.inventory.PlayerInventoryViewMock;

public class TestPlayer extends PlayerMock {

    public TestPlayer(ServerMock server, String name) {
        this(server, name, UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8)));
    }

    public TestPlayer(ServerMock server, String name, UUID uuid) {
        super(server, name, uuid);
    }

    // The sidebar renders player heads; MockBukkit doesn't implement skins.
    @Override
    public void applySkinToPlayerHeadContents(PlayerHeadObjectContents.Builder builder) {}

    // MockBukkit's default view has no top inventory; a real player has the 2x2 crafting grid.
    @Override
    public InventoryView getOpenInventory() {
        InventoryView view = super.getOpenInventory();
        if (view.getTopInventory() != null) return view;
        return new PlayerInventoryViewMock(this, new InventoryMock(null, 5, InventoryType.CRAFTING));
    }

    // MockBukkit doesn't implement attack cooldown; treat every hit as fully charged.
    @Override
    public float getAttackCooldown() {
        return 1.0f;
    }

    // MockBukkit doesn't send per-player world borders; the border tests only check the host's border object.
    @Override
    public void setWorldBorder(WorldBorder border) {}

    // Vanilla grants flight in creative and spectator; MockBukkit doesn't.
    @Override
    public void setGameMode(GameMode mode) {
        super.setGameMode(mode);
        setAllowFlight(mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR);
    }
}

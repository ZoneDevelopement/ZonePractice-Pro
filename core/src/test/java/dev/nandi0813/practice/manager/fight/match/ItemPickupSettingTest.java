package dev.nandi0813.practice.manager.fight.match;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.ItemPickupMode;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ItemPickupSettingTest extends PluginTestBase {

    @Test
    void pickupBlockedWhenLadderDisallows() {
        NormalLadder ladder = Fixtures.ladder("PickBlocked", LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.setItemPickupMode(ItemPickupMode.DISABLED);
        Arena arena = Fixtures.arena("PickBlockedArena", ladder);
        assertTrue(pickupCancelled(ladder, arena, "PickBlockedA", "PickBlockedB"));
    }

    @Test
    void pickupAllowedByDefault() {
        NormalLadder ladder = Fixtures.ladder("PickAllowed", LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.setItemPickupMode(ItemPickupMode.ENABLED);
        Arena arena = Fixtures.arena("PickAllowedArena", ladder);
        assertFalse(pickupCancelled(ladder, arena, "PickAllowedA", "PickAllowedB"));
    }

    private boolean pickupCancelled(NormalLadder ladder, Arena arena, String nameA, String nameB) {
        PlayerMock a = join(nameA);
        PlayerMock b = join(nameB);
        Duel match = new Duel(ladder, arena, List.of(a, b), false, 2);
        match.startMatch();
        tickUntil(() -> match.getStatus() == MatchStatus.LIVE, 300, "match live");

        Item item = a.getWorld().dropItem(a.getLocation(), new ItemStack(Material.STONE));
        EntityPickupItemEvent event = new EntityPickupItemEvent(a, item, 0);
        server.getPluginManager().callEvent(event);

        quit(a);
        quit(b);
        tickUntil(() -> arena.isAvailable(), 600, "arena available after rollback");
        return event.isCancelled();
    }
}

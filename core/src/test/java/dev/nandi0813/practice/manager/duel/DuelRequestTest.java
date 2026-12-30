package dev.nandi0813.practice.manager.duel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.gui.guis.selectors.ArenaSelectorGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import java.util.Set;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class DuelRequestTest extends PluginTestBase {

    static NormalLadder ladder;
    static Arena arena;
    static Arena arena2;
    static Arena arena3;

    @BeforeAll
    static void setUpLadderAndArena() {
        ladder = Fixtures.ladder("DRSword", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("DRArena", ladder);
        arena2 = Fixtures.arena("DRArena2", ladder);
        arena3 = Fixtures.arena("DRArena3", ladder);
    }

    @Test
    void acceptedRequestStartsADuel() {
        PlayerMock a = join("DReqA1");
        PlayerMock b = join("DReqB1");
        DuelManager.getInstance().sendRequest(new DuelRequest(a, b, ladder, arena, 1));
        b.performCommand("accept DReqA1");
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "duel start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        quit(a);
        quit(b);
    }

    @Test
    void acceptWithoutRequestDoesNothing() {
        PlayerMock a = join("DReqA2");
        PlayerMock b = join("DReqB2");
        b.performCommand("accept DReqA2");
        tick(20);
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(b));
        quit(a);
        quit(b);
    }

    @Test
    void requestExpires() {
        PlayerMock a = join("DReqA3");
        PlayerMock b = join("DReqB3");
        DuelManager.getInstance().sendRequest(new DuelRequest(a, b, ladder, arena, 1));
        assertTrue(DuelManager.getInstance().isRequested(a, b));
        tick(20 * ConfigManager.getInt("MATCH-SETTINGS.DUEL.INVITATION-EXPIRY") + 5);
        assertFalse(DuelManager.getInstance().isRequested(a, b));
        b.performCommand("accept DReqA3");
        tick(20);
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(b));
        quit(a);
        quit(b);
    }

    @Test
    void duelCommandSenderQuitClearsPendingTarget() {
        PlayerMock a = join("DReqA4");
        PlayerMock b = join("DReqB4");
        a.addAttachment(plugin, "zpp.duel", true);
        a.performCommand("duel DReqB4");
        assertEquals(b, DuelManager.getInstance().getPendingRequestTarget().get(a));
        quit(a);
        assertFalse(DuelManager.getInstance().getPendingRequestTarget().containsKey(a));
        quit(b);
    }

    @Test
    void targetQuitClearsPendingTarget() {
        PlayerMock a = join("DReqA5");
        PlayerMock b = join("DReqB5");
        a.addAttachment(plugin, "zpp.duel", true);
        a.performCommand("duel DReqB5");
        quit(b);
        assertFalse(DuelManager.getInstance().getPendingRequestTarget().containsValue(b));
        quit(a);
    }

    @Test
    void filteredRandomArenaPoolStartsMatchInOneOfSelectedArenas() {
        PlayerMock a = join("DReqA6");
        PlayerMock b = join("DReqB6");
        List<Arena> pool = List.of(arena, arena2);
        DuelRequest request = DuelRequest.withArenaPool(a, b, ladder, pool, 1);
        assertEquals(pool, request.getSelectedArenas());
        assertEquals(null, request.getArena());

        DuelManager.getInstance().sendRequest(request);
        b.performCommand("accept DReqA6");
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "filtered duel start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        assertTrue(Set.of(arena, arena2).contains(m.getArena()), "expected arena from filtered pool");
        assertTrue(m.isPlayerSelectedArena());

        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        quit(a);
        quit(b);
    }

    @Test
    void arenaSelectorRightClickTogglesFilteredSelectionAndSendsDuelRequest() {
        PlayerMock a = join("DReqA7");
        PlayerMock b = join("DReqB7");
        DuelManager.getInstance().getPendingRequestTarget().put(a, b);

        ArenaSelectorGui gui = new ArenaSelectorGui(ladder, MatchType.DUEL, null);
        gui.open(a);

        // Right-click slots 0 and 1 (DRArena and DRArena2, sorted alphabetically) to add to filtered pool
        click(a, gui, 0, ClickType.RIGHT);
        click(a, gui, 1, ClickType.RIGHT);
        assertTrue(a.getOpenInventory().getTopInventory().getItem(0).hasItemMeta());
        assertFalse(a.getOpenInventory()
                .getTopInventory()
                .getItem(0)
                .getEnchantments()
                .isEmpty());
        assertFalse(a.getOpenInventory()
                .getTopInventory()
                .getItem(1)
                .getEnchantments()
                .isEmpty());
        assertTrue(a.getOpenInventory()
                .getTopInventory()
                .getItem(2)
                .getEnchantments()
                .isEmpty());

        // Right-click slot 49 clears the filter
        click(a, gui, 49, ClickType.RIGHT);
        assertTrue(a.getOpenInventory()
                .getTopInventory()
                .getItem(0)
                .getEnchantments()
                .isEmpty());

        // Select slots 0 and 2, then left-click slot 49 to send filtered duel request
        click(a, gui, 0, ClickType.RIGHT);
        click(a, gui, 2, ClickType.RIGHT);
        click(a, gui, 49, ClickType.LEFT);

        List<DuelRequest> requests = DuelManager.getInstance().getRequests().get(b);
        assertEquals(1, requests.size());
        assertEquals(List.of(arena, arena3), requests.getFirst().getSelectedArenas());
        assertEquals(null, requests.getFirst().getArena());

        DuelManager.getInstance().getRequests().remove(b);
        DuelManager.getInstance().getPendingRequestTarget().remove(a);
        quit(a);
        quit(b);
    }

    private static void click(PlayerMock player, ArenaSelectorGui gui, int slot, ClickType clickType) {
        InventoryClickEvent event = new InventoryClickEvent(
                player.getOpenInventory(),
                InventoryType.SlotType.CONTAINER,
                slot,
                clickType,
                InventoryAction.PICKUP_ALL);
        gui.handleClickEvent(event);
    }
}

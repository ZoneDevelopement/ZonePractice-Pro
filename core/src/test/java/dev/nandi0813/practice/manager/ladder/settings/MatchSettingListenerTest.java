package dev.nandi0813.practice.manager.ladder.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.duel.DuelSettings;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class MatchSettingListenerTest extends PluginTestBase {

    @Test
    void disabledSettingsApplyOnlyInTheMatch() {
        NormalLadder ladder = ladder("MslBasic", LadderType.BASIC);
        PlayerMock a = player("MslA1");
        PlayerMock b = player("MslA2");
        Match match = start(new Duel(ladder, arena(ladder), List.of(a, b), false, 2));

        assertTrue(move(a, 0.1), "no walking in the countdown");
        assertFalse(move(a, 0), "looking around is allowed");
        tickUntil(() -> match.getStatus() == MatchStatus.LIVE, 300, "match live");
        assertFalse(move(a, 0.1));

        assertTrue(regen(a, RegainReason.SATIATED));
        assertFalse(regen(a, RegainReason.MAGIC));
        assertEquals(20, food(a));
        assertFalse(eatGoldenApple(a));
        assertTrue(eatGoldenApple(a), "second apple is on cooldown");

        PlayerMock outsider = player("MslA3");
        assertFalse(regen(outsider, RegainReason.SATIATED));
        assertFalse(eatGoldenApple(outsider));
        assertFalse(eatGoldenApple(outsider));
        end(match, a, b, outsider);
    }

    @Test
    void ladderTypeDecidesAppleAndStartMoveButNotRegenAndHunger() {
        // Sumo lists none of these four settings.
        NormalLadder ladder = ladder("MslSumo", LadderType.SUMO);
        PlayerMock a = player("MslB1");
        PlayerMock b = player("MslB2");
        Match match = start(new Duel(ladder, arena(ladder), List.of(a, b), false, 2));

        assertFalse(eatGoldenApple(a));
        assertFalse(eatGoldenApple(a));
        assertTrue(regen(a, RegainReason.SATIATED));
        assertEquals(20, food(a));
        end(match, a, b);
    }

    @Test
    void failingHitDelayDoesNotStopHealthBelowName() {
        NormalLadder ladder = ladder("MslFail", LadderType.BASIC);
        ladder.setHealthBelowName(true);
        PlayerMock a = player("MslC1");
        PlayerMock b = player("MslC2");
        List<Player> belowName = new ArrayList<>();
        Match match = new Duel(ladder, arena(ladder), List.of(a, b), false, 2) {
            @Override
            public double getEffectiveHitDelay() {
                throw new IllegalStateException("expected by the test");
            }

            @Override
            public void addPlayerToBelowName(Player player) {
                if (belowName != null) belowName.add(player); // null while the super constructor runs
            }
        };
        start(match);

        assertTrue(belowName.containsAll(List.of(a, b)));
        end(match, a, b);
    }

    @Test
    void hitDelayIsSetOnStartAndResetOnEnd() {
        NormalLadder ladder = ladder("MslDelay", LadderType.BOXING);
        PlayerMock a = player("MslD1");
        PlayerMock b = player("MslD2");
        Match match = new Duel(ladder, arena(ladder), List.of(a, b), false, 2);
        DuelSettings settings = DuelSettings.empty();
        settings.setHitDelay(0.5);
        match.setDuelSettings(settings);
        start(match);

        assertEquals(1, a.getAttribute(Attribute.ATTACK_SPEED).getModifiers().size());
        end(match);
        assertTrue(a.getAttribute(Attribute.ATTACK_SPEED).getModifiers().isEmpty());
        quit(a);
        quit(b);
    }

    private static NormalLadder ladder(String name, LadderType type) {
        NormalLadder ladder = Fixtures.ladder(name, type, WeightClassType.UNRANKED);
        ladder.setRegen(false);
        ladder.setHunger(false);
        ladder.setStartMove(false);
        ladder.setGoldenAppleCooldown(6);
        return ladder;
    }

    private static Arena arena(NormalLadder ladder) {
        return Fixtures.arena(ladder.getName() + "Arena", ladder);
    }

    private static PlayerMock player(String name) {
        PlayerMock player = join(name);
        player.registerAttribute(Attribute.ATTACK_SPEED);
        return player;
    }

    private static Match start(Match match) {
        match.startMatch();
        tickUntil(() -> match.getCurrentRound() != null, 100, "round created");
        tick(2);
        return match;
    }

    private static void end(Match match, PlayerMock... players) {
        match.endMatch();
        tick(5);
        for (PlayerMock player : players) quit(player);
    }

    private static boolean cancelled(Event event) {
        server.getPluginManager().callEvent(event);
        return ((Cancellable) event).isCancelled();
    }

    private static boolean regen(Player player, RegainReason reason) {
        return cancelled(new EntityRegainHealthEvent(player, 1, reason));
    }

    @SuppressWarnings("deprecation")
    private static int food(Player player) {
        FoodLevelChangeEvent event = new FoodLevelChangeEvent(player, 7);
        server.getPluginManager().callEvent(event);
        return event.getFoodLevel();
    }

    private static boolean eatGoldenApple(Player player) {
        return cancelled(new PlayerItemConsumeEvent(player, new ItemStack(Material.GOLDEN_APPLE), EquipmentSlot.HAND));
    }

    private static boolean move(Player player, double distance) {
        Location from = player.getLocation();
        Location to = from.clone().add(distance, 0, 0);
        to.setYaw(from.getYaw() + 20);
        return cancelled(new PlayerMoveEvent(player, from, to));
    }
}

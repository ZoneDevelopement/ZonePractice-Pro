package dev.nandi0813.practice.manager.fight.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.attribute.AttributeInstanceMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class LegacyCombatListenerTest extends PluginTestBase {

    // MockBukkit has no default value for this attribute, so players can't get one; use a standalone instance.
    private static AttributeInstance knockback() {
        return new AttributeInstanceMock(Attribute.EXPLOSION_KNOCKBACK_RESISTANCE, 0);
    }

    private static void blast(AttributeInstance attribute, String piece, double amount) {
        attribute.addTransientModifier(new AttributeModifier(
                NamespacedKey.minecraft("enchantment.blast_protection/" + piece),
                amount,
                AttributeModifier.Operation.ADD_NUMBER,
                EquipmentSlotGroup.ANY));
    }

    private static PlayerTeleportEvent pearl(PlayerMock player) {
        return new PlayerTeleportEvent(
                player, player.getLocation(), player.getLocation(), PlayerTeleportEvent.TeleportCause.ENDER_PEARL);
    }

    @Test
    void blastProtectionKeepsOnlyHighestPiece() {
        AttributeInstance a = knockback();
        double base = a.getBaseValue();
        blast(a, "head", 0.6);
        blast(a, "chest", 0.6);
        blast(a, "legs", 0.3);
        a.addTransientModifier(new AttributeModifier(
                NamespacedKey.minecraft("test/unrelated"),
                0.1,
                AttributeModifier.Operation.ADD_NUMBER,
                EquipmentSlotGroup.ANY));

        LegacyCombatListener listener = new LegacyCombatListener();
        listener.refreshBlastProtection(a, true);
        assertEquals(base + 0.7, a.getValue(), 1e-6);

        listener.refreshBlastProtection(a, true);
        assertEquals(base + 0.7, a.getValue(), 1e-6, "refresh is idempotent");

        listener.refreshBlastProtection(a, false);
        assertEquals(base + 1.6, a.getValue(), 1e-6, "disabled ladder keeps vanilla stacking");

        a.removeModifier(NamespacedKey.minecraft("enchantment.blast_protection/head"));
        a.removeModifier(NamespacedKey.minecraft("enchantment.blast_protection/chest"));
        listener.refreshBlastProtection(a, true);
        assertEquals(base + 0.4, a.getValue(), 1e-6);
    }

    @Test
    void singlePieceUnchanged() {
        AttributeInstance a = knockback();
        double base = a.getBaseValue();
        blast(a, "head", 0.6);

        new LegacyCombatListener().refreshBlastProtection(a, true);
        assertEquals(base + 0.6, a.getValue(), 1e-6);
        assertTrue(
                a.getModifiers().stream().noneMatch(m -> m.getKey().getKey().equals("legacy_blast_protection")),
                "no correction modifier for a single piece");
    }

    @Test
    void ladderResolutionOutsideFightsIsNull() {
        PlayerMock p = join("LgLobby");
        assertNull(LegacyCombatListener.ladderOf(p));
        quit(p);
    }

    @Test
    void ffaLadderResolves() {
        NormalLadder ladder = Fixtures.ladder("LegacyFfa", LadderType.BASIC, WeightClassType.UNRANKED);
        Fixtures.ffaArena("LegacyFfaArena", ladder);
        PlayerMock p = join("LgFfa");
        p.performCommand("ffa join LegacyFfaArena");
        tick(2);
        assertSame(ladder, LegacyCombatListener.ladderOf(p));
        quit(p);
    }

    @Test
    void pearlLandingZeroesVelocityOnlyWhenEnabled() {
        PlayerMock lobby = join("LgPearlL");
        lobby.setVelocity(new Vector(1, 0, 0));
        new LegacyCombatListener().onPearlLand(pearl(lobby));
        assertEquals(1, lobby.getVelocity().getX(), 1e-6, "lobby pearl keeps momentum");
        quit(lobby);

        NormalLadder ladder = Fixtures.ladder("LegacyPearlDuel", LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.setLegacyPearlVelocity(true);
        Fixtures.arena("LegacyPearlArena", ladder);
        PlayerMock a = join("LgPearlA");
        PlayerMock b = join("LgPearlB");
        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getCurrentRound().getRoundStatus() == RoundStatus.LIVE, 400, "round live");

        a.setVelocity(new Vector(1, 0, 0));
        PlayerTeleportEvent cancelled = pearl(a);
        cancelled.setCancelled(true);
        Bukkit.getPluginManager().callEvent(cancelled);
        assertEquals(1, a.getVelocity().getX(), 1e-6, "cancelled pearl keeps momentum");

        new LegacyCombatListener().onPearlLand(pearl(a));
        assertEquals(0, a.getVelocity().length(), 1e-6, "enabled ladder zeroes momentum");
        quit(a);
        quit(b);
    }
}

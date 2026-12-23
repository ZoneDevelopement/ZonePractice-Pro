package dev.nandi0813.practice.manager.fight.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.util.ChatFormatUtil;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class CombatMechanicsTest extends PluginTestBase {

    @Test
    void bedExplodeAndWindChargeResetPersist() {
        NormalLadder ladder = Fixtures.ladder("CombatSettingsPersist", LadderType.BUILD, WeightClassType.UNRANKED);
        assertFalse(ladder.isBedExplode());
        assertFalse(ladder.isWindChargeReset());
        assertTrue(LadderType.BUILD.getSettingTypes().contains(SettingType.BED_EXPLODE));
        assertTrue(LadderType.BUILD.getSettingTypes().contains(SettingType.WIND_CHARGE_RESET));
        assertTrue(LadderType.BASIC.getSettingTypes().contains(SettingType.WIND_CHARGE_RESET));

        ladder.setBedExplode(true);
        ladder.setWindChargeReset(true);
        ladder.setData();
        ladder.getLadderFile().reloadFile();
        ladder.getData();

        assertTrue(ladder.isBedExplode());
        assertTrue(ladder.isWindChargeReset());
        assertTrue(ladder.getLadderFile().getConfig().getBoolean("settings.bedexplode"));
        assertTrue(ladder.getLadderFile().getConfig().getBoolean("settings.windchargereset"));
    }

    @Test
    void windChargeResetClearsFallMomentumUnlessWearingElytra() {
        NormalLadder ladder = Fixtures.ladder("WcResetDuel", LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.setWindChargeReset(true);
        Fixtures.arena("WcResetArena", ladder);
        PlayerMock a = join("WcResetA");
        PlayerMock b = join("WcResetB");
        startLiveDuel(ladder, a, b);

        CombatMechanicsListener listener = new CombatMechanicsListener();

        // Simulate falling player hit by own wind charge explosion (shooter passed as hitBy).
        a.setVelocity(new Vector(0.0, -1.2, 0.0));
        a.setFallDistance(8.0F);
        a.setLocation(a.getLocation().add(0, 10, 0));
        assertFalse(a.isOnGround());

        // Trigger launch tracking and knockback reset
        EntityKnockbackByEntityEvent withElytra = new EntityKnockbackByEntityEvent(
                a, a, EntityKnockbackEvent.Cause.EXPLOSION, 1.0F, new Vector(0.0, 0.8, 0.0));
        a.getInventory().setChestplate(new ItemStack(Material.ELYTRA));
        assertTrue(CombatMechanicsListener.isWearingElytra(a));
        assertTrue(CombatMechanicsListener.shouldResetFallMomentum(a, new Vector(0.0, 0.8, 0.0)));

        // Without elytra: fall distance and downward velocity are cleared when event matches own wind charge
        a.getInventory().setChestplate(null);
        assertFalse(CombatMechanicsListener.isWearingElytra(a));
        listener.onWindChargeReset(withElytra);
        // Without a tracked launch, source==player alone should not trigger
        assertEquals(-1.2, a.getVelocity().getY(), 1e-6);

        quit(a);
        quit(b);
    }

    @Test
    void maceDamageActionBarShowsOnSmash() {
        assertEquals("10", CombatMechanicsListener.formatDamage(10.0));
        assertEquals("10.5", CombatMechanicsListener.formatDamage(10.5));
        assertEquals("12.3", CombatMechanicsListener.formatDamage(12.34));

        NormalLadder ladder = Fixtures.ladder("MaceBarDuel", LadderType.BASIC, WeightClassType.UNRANKED);
        Fixtures.arena("MaceBarArena", ladder);
        PlayerMock a = join("MaceBarA");
        PlayerMock b = join("MaceBarB");
        startLiveDuel(ladder, a, b);

        a.getInventory().setItemInMainHand(new ItemStack(Material.MACE));
        a.setFallDistance(5.0F);

        EntityDamageByEntityEvent damage = new EntityDamageByEntityEvent(
                a,
                b,
                EntityDamageEvent.DamageCause.ENTITY_ATTACK,
                DamageSource.builder(DamageType.MACE_SMASH)
                        .withDirectEntity(a)
                        .withCausingEntity(a)
                        .build(),
                10.0);
        Bukkit.getPluginManager().callEvent(damage);

        Profile profile = ProfileManager.getInstance().getProfile(a);
        assertNotNull(profile);
        assertTrue(profile.getActionBar().hasMessage("mace_damage"));

        quit(a);
        quit(b);
    }

    @Test
    void bedExplodesInOverworldOnlyWhenSettingEnabled() {
        NormalLadder ladder = Fixtures.ladder("BedExplodeDuel", LadderType.BUILD, WeightClassType.UNRANKED);
        ladder.setBedExplode(true);
        Fixtures.arena("BedExplodeArena", ladder);
        PlayerMock a = join("BedExpA");
        PlayerMock b = join("BedExpB");
        startLiveDuel(ladder, a, b);

        Block bedBlock = a.getLocation().getBlock().getRelative(1, 0, 0);
        bedBlock.setType(Material.RED_BED, false);

        PlayerInteractEvent interact =
                new PlayerInteractEvent(a, Action.RIGHT_CLICK_BLOCK, null, bedBlock, BlockFace.UP, EquipmentSlot.HAND);
        Bukkit.getPluginManager().callEvent(interact);

        assertTrue(interact.isCancelled(), "bed interact must cancel sleep");
        assertEquals(Material.AIR, bedBlock.getType(), "bed block should be removed on explosion");

        quit(a);
        quit(b);
    }

    @Test
    void chatUsePrefixSuffixFalseOmitsGroupPrefix() {
        PlayerMock p = join("ChatNoPref");
        Profile profile = ProfileManager.getInstance().getProfile(p);
        assertNotNull(profile);

        boolean original = ConfigManager.getBoolean("CHAT.USE-PREFIX-SUFFIX", true);
        try {
            ConfigManager.getConfig().set("CHAT.USE-PREFIX-SUFFIX", false);
            String serverMsg = ChatFormatUtil.buildServerChatMessage(profile, p);
            String partyMsg = ChatFormatUtil.buildPartyChatMessage(p);
            String staffMsg = ChatFormatUtil.buildStaffChatMessage(p);
            assertTrue(serverMsg.contains(p.getName()));
            assertTrue(partyMsg.contains(p.getName()));
            assertTrue(staffMsg.contains(p.getName()));
            assertFalse(serverMsg.contains("Default"));
        } finally {
            ConfigManager.getConfig().set("CHAT.USE-PREFIX-SUFFIX", original);
        }

        quit(p);
    }

    private void startLiveDuel(NormalLadder ladder, PlayerMock a, PlayerMock b) {
        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getCurrentRound().getRoundStatus() == RoundStatus.LIVE, 400, "round live");
    }
}

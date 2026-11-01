package dev.nandi0813.practice.manager.ladder.type;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.interfaces.BasicArena;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.interfaces.Team;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.manager.sidebar.adapter.AdapterUtil;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class GhastPvpMatchTest extends PluginTestBase {

    @Test
    void ghastsSpawnKeepTeamsAliveAndAreRemovedAfterTheMatch() {
        LiveMatch live = startLiveMatch("1");
        Match m = live.match();
        BasicArena arena = m.getArena();

        List<HappyGhast> ghasts = arena.getPosition1().getWorld().getEntitiesByClass(HappyGhast.class).stream()
                .filter(g -> g.isValid())
                .toList();
        assertEquals(2, ghasts.size(), "one ghast per team");
        for (HappyGhast ghast : ghasts)
            assertEquals(100.0, ghast.getAttribute(Attribute.MAX_HEALTH).getValue(), 1e-9);
        assertNotEquals(Material.GLASS, blockUnder(arena.getPosition1()), "TEAM1 platform removed");
        assertNotEquals(Material.GLASS, blockUnder(arena.getPosition2()), "TEAM2 platform removed");

        Team team = (Team) m;
        Player team1 = team.getTeam(live.a()) == TeamEnum.TEAM1 ? live.a() : live.b();
        Player team2 = team1 == live.a() ? live.b() : live.a();

        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("MATCH.GHAST-HEALTH.ALIVE", "%hearts%");
        cfg.set("MATCH.GHAST-HEALTH.DEAD", "dead");
        assertEquals(
                "50|50|50",
                AdapterUtil.replaceGhastPlaceholders(
                        "%playerGhastHealth%|%enemyGhastHealth%|%team1GhastHealth%", m, team1, cfg));

        // The TEAM2 ghast spawns just behind the TEAM2 spawn, so it is the one nearest to position 2.
        HappyGhast enemyGhast = ghasts.stream()
                .min((x, y) -> Double.compare(
                        x.getLocation().distanceSquared(arena.getPosition2()),
                        y.getLocation().distanceSquared(arena.getPosition2())))
                .orElseThrow();
        enemyGhast.damage(1000, team1);
        tickUntil(() -> GhastPvp.slotOf(enemyGhast) == null, 100, "enemy ghast killed");
        assertEquals(
                "50|dead|50",
                AdapterUtil.replaceGhastPlaceholders(
                        "%playerGhastHealth%|%enemyGhastHealth%|%team1GhastHealth%", m, team1, cfg));
        assertEquals("%playerGhastHealth%", AdapterUtil.replaceGhastPlaceholders("%playerGhastHealth%", m, null, cfg));

        team2.damage(1000, team1);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        assertFalse(ghasts.stream().anyMatch(HappyGhast::isValid), "ghasts removed after the match");
        quit(live.a());
        quit(live.b());
    }

    @Test
    void deathWithGhastAliveEliminates() {
        LiveMatch live = startLiveMatch("2");
        Match m = live.match();
        BasicArena arena = m.getArena();

        long liveGhasts = arena.getPosition1().getWorld().getEntitiesByClass(HappyGhast.class).stream()
                .filter(g -> g.isValid())
                .count();
        assertEquals(2, liveGhasts, "both ghasts alive before the death");

        live.b().damage(1000, live.a());
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        quit(live.a());
        quit(live.b());
    }

    @Test
    void playersRideOnlyTheirOwnGhast() {
        LiveMatch live = startLiveMatch("3");
        Match m = live.match();
        BasicArena arena = m.getArena();

        Team team = (Team) m;
        Player team1 = team.getTeam(live.a()) == TeamEnum.TEAM1 ? live.a() : live.b();
        Player team2 = team1 == live.a() ? live.b() : live.a();

        // The TEAM1 ghast spawns just behind the TEAM1 spawn, so it is the one nearest to position 1.
        HappyGhast ownGhast = arena.getPosition1().getWorld().getEntitiesByClass(HappyGhast.class).stream()
                .filter(g -> g.isValid())
                .min((x, y) -> Double.compare(
                        x.getLocation().distanceSquared(arena.getPosition1()),
                        y.getLocation().distanceSquared(arena.getPosition1())))
                .orElseThrow();
        assertEquals(
                GhastPvp.harnessOf(TeamEnum.TEAM1),
                ownGhast.getEquipment().getItem(EquipmentSlot.BODY).getType());

        server.getPluginManager().callEvent(new PlayerInteractEntityEvent(team2, ownGhast, EquipmentSlot.HAND));
        assertFalse(ownGhast.getPassengers().contains(team2), "enemy cannot ride");

        server.getPluginManager().callEvent(new PlayerInteractEntityEvent(team1, ownGhast, EquipmentSlot.HAND));
        assertTrue(ownGhast.getPassengers().contains(team1), "owner rides");

        team2.damage(1000, team1);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        quit(live.a());
        quit(live.b());
    }

    /** Starts a GHAST_PVP match between two players, ticks until it is live. */
    private LiveMatch startLiveMatch(String tag) {
        var ladder = Fixtures.ladder("GhastMatch" + tag, LadderType.GHAST_PVP, WeightClassType.UNRANKED);
        Fixtures.ladderArena("GhastArena" + tag, ladder);
        PlayerMock a = join("GhA" + tag);
        PlayerMock b = join("GhB" + tag);

        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        return new LiveMatch(m, a, b);
    }

    private static Material blockUnder(Location location) {
        return location.getBlock().getRelative(BlockFace.DOWN).getType();
    }

    private record LiveMatch(Match match, PlayerMock a, PlayerMock b) {}
}

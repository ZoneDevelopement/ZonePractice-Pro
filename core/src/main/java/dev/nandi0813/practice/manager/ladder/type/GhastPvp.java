package dev.nandi0813.practice.manager.ladder.type;

import static dev.nandi0813.practice.util.PermanentConfig.PLACED_IN_FIGHT;

import dev.nandi0813.practice.manager.arena.arenas.interfaces.BasicArena;
import dev.nandi0813.practice.manager.arena.util.ArenaUtil;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.util.BlockUtil;
import dev.nandi0813.practice.manager.fight.util.ChangedBlock;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.LadderHandle;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.BedFight;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.util.Common;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

public class GhastPvp extends BedFight implements LadderHandle {

    private static final double HEALTH = ConfigManager.getDouble("MATCH-SETTINGS.GHAST-PVP.HEALTH");
    private static final double DISTANCE = ConfigManager.getDouble("MATCH-SETTINGS.GHAST-PVP.DISTANCE");
    private static final double HEIGHT = ConfigManager.getDouble("MATCH-SETTINGS.GHAST-PVP.HEIGHT");

    /** Ghast entity UUID to its ladder, so the listeners can find the owning match. */
    private static final Map<UUID, GhastPvp> OWNERS = new HashMap<>();

    private final Map<Round, EnumMap<TeamEnum, GhastSlot>> ghasts = new HashMap<>();

    public GhastPvp(String name, LadderType type) {
        super(name, type);
    }

    @Override
    public String getRespawnLanguagePath() {
        return "GHAST-PVP";
    }

    @Override
    public boolean handleEvents(Event e, Match match) {
        if (e instanceof EntityDamageEvent damage) {
            onPlayerDamage(damage, match);
            return true;
        } else if (e instanceof PlayerDropItemEvent drop) {
            onItemDrop(drop);
            return true;
        } else if (e instanceof PlayerMoveEvent move) {
            onPlayerMove(move, match);
            return true;
        } else if (e instanceof BlockPlaceEvent place) {
            onBlockPlace(place, match);
            return true;
        }
        return false;
    }

    private static void onBlockPlace(final @NotNull BlockPlaceEvent e, final @NotNull Match match) {
        Block block = e.getBlockPlaced();
        BlockUtil.setMetadata(block, PLACED_IN_FIGHT, match);
        match.addBlockChange(new ChangedBlock(e));

        Block underBlock = e.getBlockPlaced().getLocation().subtract(0, 1, 0).getBlock();
        if (ArenaUtil.turnsToDirt(underBlock)) match.getFightChange().addArenaBlockChange(new ChangedBlock(underBlock));
    }

    private static void onPlayerDamage(final @NotNull EntityDamageEvent e, final Match match) {
        if (!(e.getEntity() instanceof Player player)) return;

        if (!match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) e.setCancelled(true);
        if (match.getCurrentStat(player).isSet()) return;

        if (e.getCause().equals(EntityDamageEvent.DamageCause.FALL)) e.setCancelled(true);
    }

    /**
     * Spawns both teams' ghasts for the round and marks both teams as alive, so their players respawn.
     */
    public void spawnGhasts(Round round) {
        Match match = round.getMatch();
        BasicArena arena = match.getArena();

        EnumMap<TeamEnum, GhastSlot> slots = new EnumMap<>(TeamEnum.class);
        slots.put(TeamEnum.TEAM1, spawnGhast(match, TeamEnum.TEAM1, arena.getPosition1(), arena.getPosition2()));
        slots.put(TeamEnum.TEAM2, spawnGhast(match, TeamEnum.TEAM2, arena.getPosition2(), arena.getPosition1()));
        ghasts.put(round, slots);

        round.getBedStatus().put(TeamEnum.TEAM1, true);
        round.getBedStatus().put(TeamEnum.TEAM2, true);
    }

    private GhastSlot spawnGhast(Match match, TeamEnum team, Location spawn, Location enemySpawn) {
        Location at = ghastLocation(spawn, enemySpawn, DISTANCE, HEIGHT);
        Component name = Common.deserializeMiniMessage(LanguageManager.getString("MATCH.GHAST-PVP.GHAST-NAME")
                .replace("%team%", team.getNameMM())
                .replace("%teamColor%", team.getColorMM()));

        HappyGhast ghast = at.getWorld().spawn(at, HappyGhast.class, g -> {
            g.setAI(false);
            g.setPersistent(false);
            g.getAttribute(Attribute.MAX_HEALTH).setBaseValue(HEALTH);
            g.setHealth(HEALTH);
            g.customName(name);
            g.setCustomNameVisible(true);
        });

        BossBar bar = BossBar.bossBar(
                name, 1f, team == TeamEnum.TEAM1 ? BossBar.Color.RED : BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);
        for (Player player : match.getPeople()) player.showBossBar(bar);

        match.addEntityChange(ghast);
        OWNERS.put(ghast.getUniqueId(), this);
        return new GhastSlot(ghast, bar, team, match);
    }

    /**
     * Returns the spot {@code distance} blocks behind {@code spawn}, away from {@code enemySpawn},
     * raised by {@code height}. The result faces the enemy spawn.
     */
    public static Location ghastLocation(Location spawn, Location enemySpawn, double distance, double height) {
        double dx = spawn.getX() - enemySpawn.getX();
        double dz = spawn.getZ() - enemySpawn.getZ();
        if (dx == 0 && dz == 0) {
            // Same spot: the player's facing usually points at the enemy, so go behind it.
            Vector facing = spawn.getDirection().setY(0);
            dx = -facing.getX();
            dz = -facing.getZ();
            if (dx == 0 && dz == 0) dx = 1;
        }
        double length = Math.hypot(dx, dz);

        double x = spawn.getX() + dx / length * distance;
        double z = spawn.getZ() + dz / length * distance;
        Location result = new Location(spawn.getWorld(), x, spawn.getY() + height, z);
        result.setDirection(new Vector(enemySpawn.getX() - x, 0, enemySpawn.getZ() - z));
        return result;
    }

    /**
     * Removes the round's ghasts and boss bars. Safe to call more than once.
     */
    public void removeGhasts(Round round) {
        EnumMap<TeamEnum, GhastSlot> slots = ghasts.remove(round);
        if (slots == null) return;

        for (GhastSlot slot : slots.values()) {
            for (Player player : Bukkit.getOnlinePlayers()) player.hideBossBar(slot.bar());
            if (slot.entity().isValid()) slot.entity().remove();
            OWNERS.remove(slot.entity().getUniqueId());
        }
    }

    /**
     * Returns the live ghast slot of the entity, or null if it is not a match ghast (or already dead).
     */
    public static GhastSlot slotOf(Entity entity) {
        GhastPvp ladder = OWNERS.get(entity.getUniqueId());
        if (ladder == null) return null;

        for (EnumMap<TeamEnum, GhastSlot> slots : ladder.ghasts.values())
            for (GhastSlot slot : slots.values()) if (slot.entity().equals(entity)) return slot;
        return null;
    }

    /**
     * Forgets a ghast that was killed, so it is no longer a match ghast.
     */
    public static void forgetGhast(Entity entity) {
        OWNERS.remove(entity.getUniqueId());
    }

    public record GhastSlot(HappyGhast entity, BossBar bar, TeamEnum team, Match match) {}
}

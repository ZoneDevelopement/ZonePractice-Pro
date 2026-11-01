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
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.jetbrains.annotations.NotNull;

public class GhastPvp extends NormalLadder implements LadderHandle {

    private static final double HEALTH = ConfigManager.getDouble("MATCH-SETTINGS.GHAST-PVP.HEALTH");
    private static final double GHAST_HEIGHT = 4.0; // adult happy ghast hitbox height

    /** Ghast entity UUID to its ladder, so the listeners can find the owning match. */
    private static final Map<UUID, GhastPvp> OWNERS = new HashMap<>();

    private final Map<Round, EnumMap<TeamEnum, GhastSlot>> ghasts = new HashMap<>();
    private final Map<Round, List<Block>> platforms = new HashMap<>();

    public GhastPvp(String name, LadderType type) {
        super(name, type);
        this.startMove = false;
    }

    @Override
    public boolean handleEvents(Event e, Match match) {
        if (e instanceof EntityDamageEvent damage) {
            onPlayerDamage(damage, match);
            return true;
        } else if (e instanceof PlayerDropItemEvent drop) {
            drop.setCancelled(true);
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
     * Spawns both teams' ghasts and the glass platforms under the spawns for the round.
     */
    public void spawnGhasts(Round round) {
        Match match = round.getMatch();
        BasicArena arena = match.getArena();

        EnumMap<TeamEnum, GhastSlot> slots = new EnumMap<>(TeamEnum.class);
        slots.put(TeamEnum.TEAM1, spawnGhast(match, TeamEnum.TEAM1, arena.getPosition1()));
        slots.put(TeamEnum.TEAM2, spawnGhast(match, TeamEnum.TEAM2, arena.getPosition2()));
        ghasts.put(round, slots);

        placePlatform(round, arena.getPosition1());
        placePlatform(round, arena.getPosition2());
    }

    private void placePlatform(Round round, Location spawn) {
        Block platform = spawn.getBlock().getRelative(BlockFace.DOWN);
        if (!platform.getType().isAir()) return;

        round.getMatch().getFightChange().addArenaBlockChange(new ChangedBlock(platform));
        platform.setType(Material.GLASS);
        platforms.computeIfAbsent(round, r -> new ArrayList<>()).add(platform);
    }

    /**
     * Removes the round's glass platforms, so the players drop onto their ghasts. Safe to call more than once.
     */
    public void removePlatforms(Round round) {
        List<Block> blocks = platforms.remove(round);
        if (blocks == null) return;

        for (Block block : blocks) if (block.getType() == Material.GLASS) block.setType(Material.AIR);
    }

    private GhastSlot spawnGhast(Match match, TeamEnum team, Location spawn) {
        Location at = ghastLocation(spawn);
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
     * Spot under the spawn where the ghast's top touches the platform block below the player's feet.
     */
    public static Location ghastLocation(Location spawn) {
        return new Location(
                spawn.getWorld(),
                spawn.getBlockX() + 0.5,
                spawn.getBlockY() - 1 - GHAST_HEIGHT,
                spawn.getBlockZ() + 0.5,
                spawn.getYaw(),
                0f);
    }

    /**
     * Removes the round's ghasts, platforms and boss bars. Safe to call more than once.
     */
    public void removeGhasts(Round round) {
        platforms.remove(round);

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

    /**
     * Sets the ghast's boss bar to its health and shows it to the match players.
     */
    public static void updateBar(GhastSlot slot) {
        if (slotOf(slot.entity()) == null) return;

        double maxHealth = slot.entity().getAttribute(Attribute.MAX_HEALTH).getValue();
        slot.bar().progress((float) Math.clamp(slot.entity().getHealth() / maxHealth, 0, 1));
        for (Player player : slot.match().getPeople()) player.showBossBar(slot.bar());
    }

    /** Health of the team's ghast in the match's current round, or -1 if it is dead or not spawned. */
    public static double ghastHealth(Match match, TeamEnum team) {
        if (!(match.getLadder() instanceof GhastPvp ladder)) return -1;
        EnumMap<TeamEnum, GhastSlot> slots = ladder.ghasts.get(match.getCurrentRound());
        GhastSlot slot = slots == null ? null : slots.get(team);
        if (slot == null || slot.entity().isDead() || !slot.entity().isValid()) return -1;
        return slot.entity().getHealth();
    }

    public record GhastSlot(HappyGhast entity, BossBar bar, TeamEnum team, Match match) {}
}

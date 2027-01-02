package dev.nandi0813.practice.manager.ladder.type;

import static dev.nandi0813.practice.util.PermanentConfig.PLACED_IN_FIGHT;

import dev.nandi0813.practice.manager.arena.arenas.interfaces.BasicArena;
import dev.nandi0813.practice.manager.arena.util.ArenaUtil;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.border.ShrinkingBorder;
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
import dev.nandi0813.practice.util.Cuboid;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class GhastPvp extends NormalLadder implements LadderHandle {

    private static final double HEALTH = ConfigManager.getDouble("MATCH-SETTINGS.GHAST-PVP.HEALTH");
    private static final double GHAST_HEIGHT = 4.0; // adult happy ghast hitbox height
    private static final double GHAST_HALF_WIDTH = 2.0; // adult happy ghast is 4 blocks wide
    private static final double RIDER_HEADROOM = 2.0;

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

        if (e.getCause().equals(EntityDamageEvent.DamageCause.FALL) && !match.isFallDamageEnabled())
            e.setCancelled(true);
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
            g.setAware(false);
            g.setPersistent(false);
            g.getAttribute(Attribute.MAX_HEALTH).setBaseValue(HEALTH);
            g.setHealth(HEALTH);
            AttributeInstance kb = g.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
            if (kb != null) kb.setBaseValue(1.0);
            g.getEquipment().setItem(EquipmentSlot.BODY, new ItemStack(harnessOf(team)));
            g.getEquipment().setDropChance(EquipmentSlot.BODY, 0f);
            g.customName(name);
            g.setCustomNameVisible(true);
        });

        BossBar bar = BossBar.bossBar(name, 1f, barColorOf(team), BossBar.Overlay.PROGRESS);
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

    /** Harness that marks the team's ghast in the team's name color. */
    public static Material harnessOf(TeamEnum team) {
        NamedTextColor color = team.getNameColor();
        if (color == NamedTextColor.BLACK) return Material.BLACK_HARNESS;
        if (color == NamedTextColor.DARK_BLUE || color == NamedTextColor.BLUE) return Material.BLUE_HARNESS;
        if (color == NamedTextColor.DARK_GREEN) return Material.GREEN_HARNESS;
        if (color == NamedTextColor.DARK_AQUA) return Material.CYAN_HARNESS;
        if (color == NamedTextColor.DARK_RED || color == NamedTextColor.RED) return Material.RED_HARNESS;
        if (color == NamedTextColor.DARK_PURPLE) return Material.PURPLE_HARNESS;
        if (color == NamedTextColor.GOLD) return Material.ORANGE_HARNESS;
        if (color == NamedTextColor.GRAY) return Material.LIGHT_GRAY_HARNESS;
        if (color == NamedTextColor.DARK_GRAY) return Material.GRAY_HARNESS;
        if (color == NamedTextColor.GREEN) return Material.LIME_HARNESS;
        if (color == NamedTextColor.AQUA) return Material.LIGHT_BLUE_HARNESS;
        if (color == NamedTextColor.LIGHT_PURPLE) return Material.MAGENTA_HARNESS;
        if (color == NamedTextColor.YELLOW) return Material.YELLOW_HARNESS;
        return Material.WHITE_HARNESS;
    }

    /** Boss bar color closest to the team's name color. */
    private static BossBar.Color barColorOf(TeamEnum team) {
        NamedTextColor color = team.getNameColor();
        if (color == NamedTextColor.BLUE
                || color == NamedTextColor.DARK_BLUE
                || color == NamedTextColor.AQUA
                || color == NamedTextColor.DARK_AQUA) return BossBar.Color.BLUE;
        if (color == NamedTextColor.RED || color == NamedTextColor.DARK_RED) return BossBar.Color.RED;
        if (color == NamedTextColor.GREEN || color == NamedTextColor.DARK_GREEN) return BossBar.Color.GREEN;
        if (color == NamedTextColor.YELLOW || color == NamedTextColor.GOLD) return BossBar.Color.YELLOW;
        if (color == NamedTextColor.DARK_PURPLE) return BossBar.Color.PURPLE;
        if (color == NamedTextColor.LIGHT_PURPLE) return BossBar.Color.PINK;
        return BossBar.Color.WHITE;
    }

    /** Keeps a ridden ghast inside the arena and the round border; null when the move is allowed. */
    public static @Nullable Location confineMove(GhastSlot slot, Location from, Location to) {
        Match match = slot.match();
        BasicArena arena = match.getArena();
        Cuboid cuboid = arena.getCuboid();

        double minX = cuboid.getLowerX() + GHAST_HALF_WIDTH;
        double maxX = cuboid.getUpperX() + 1 - GHAST_HALF_WIDTH;
        double minZ = cuboid.getLowerZ() + GHAST_HALF_WIDTH;
        double maxZ = cuboid.getUpperZ() + 1 - GHAST_HALF_WIDTH;

        ShrinkingBorder border = match.getCurrentRound().getBorder();
        if (border != null) {
            double half = border.getCurrentSize() / 2.0 - GHAST_HALF_WIDTH;
            minX = Math.max(minX, border.getCenterX() - half);
            maxX = Math.min(maxX, border.getCenterX() + half);
            minZ = Math.max(minZ, border.getCenterZ() - half);
            maxZ = Math.min(maxZ, border.getCenterZ() + half);
        }

        double minY = (arena.isDeadZone() ? arena.getDeadZoneValue() : cuboid.getLowerY()) + 1;
        double maxY = cuboid.getUpperY() + 1 - GHAST_HEIGHT - RIDER_HEADROOM;

        double x = confineAxis(from.getX(), to.getX(), minX, maxX);
        double y = confineAxis(from.getY(), to.getY(), minY, maxY);
        double z = confineAxis(from.getZ(), to.getZ(), minZ, maxZ);
        if (x == to.getX() && y == to.getY() && z == to.getZ()) return null;
        return new Location(to.getWorld(), x, y, z, to.getYaw(), to.getPitch());
    }

    /** Blocks only outward moves past a limit, so a ghast the border has overtaken can still fly back in. */
    static double confineAxis(double from, double to, double min, double max) {
        if (to > max && to > from) return Math.max(from, max);
        if (to < min && to < from) return Math.min(from, min);
        return to;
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

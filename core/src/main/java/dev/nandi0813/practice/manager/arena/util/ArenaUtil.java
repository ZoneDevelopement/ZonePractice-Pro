package dev.nandi0813.practice.manager.arena.util;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.ArenaCopy;
import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.BasicArena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.arena.setup.ArenaSetupManager;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.util.BasicItem;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.NumberUtil;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public enum ArenaUtil {
    ;

    private static final String DIFFICULTY_FILE = "zpp_difficulty";

    public static World createEmptyWorld(String worldName) {
        return createEmptyWorld(worldName, World.Environment.NORMAL);
    }

    public static World createEmptyWorld(String worldName, World.Environment environment) {
        // A 1.21 world with its own level.dat already has a difficulty; 26.x plugin worlds never get one.
        boolean legacyLevelDat = new File(new File(Bukkit.getWorldContainer(), worldName), "level.dat").exists();
        WorldCreator wc = new WorldCreator(worldName);
        wc.environment(environment);
        wc.type(WorldType.FLAT);
        wc.generateStructures(false);
        wc.generatorSettings(
                "{\"layers\": [{\"block\": \"air\", \"height\": 1}, {\"block\": \"air\", \"height\": 1}], \"biome\":\"plains\"}");
        World world = wc.createWorld();
        if (world == null) return null;

        // Paper loads plugin-created worlds on EASY, so the saved difficulty is re-applied on every start.
        Difficulty saved = readDifficulty(new File(worldFolder(world), DIFFICULTY_FILE));
        if (saved != null) world.setDifficulty(saved);
        else {
            // A 1.21 world that already exists keeps its difficulty; new worlds start on the main world's.
            if (!legacyLevelDat)
                world.setDifficulty(Bukkit.getWorlds().getFirst().getDifficulty());
            saveDifficulty(world);
        }
        return world;
    }

    /** Writes the world's current difficulty to the plugin's file in the world folder, so it survives restarts. */
    public static void saveDifficulty(World world) {
        try {
            Files.writeString(
                    new File(worldFolder(world), DIFFICULTY_FILE).toPath(),
                    world.getDifficulty().name());
        } catch (IOException e) {
            Common.sendConsoleMMMessage(
                    "<red>Could not save the difficulty of " + world.getName() + ": " + e.getMessage());
        }
    }

    // MockBukkit does not implement getWorldFolder(), so fall back to the container path there.
    static File worldFolder(World world) {
        try {
            return world.getWorldFolder();
        } catch (RuntimeException e) {
            return new File(Bukkit.getWorldContainer(), world.getName());
        }
    }

    // A missing or unreadable file means no saved difficulty.
    private static Difficulty readDifficulty(File file) {
        try {
            return Difficulty.valueOf(Files.readString(file.toPath()).trim());
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }

    public static Arena getArena(BasicArena arena) {
        if (arena instanceof ArenaCopy) return ((ArenaCopy) arena).getMainArena();
        else if (arena instanceof Arena) return (Arena) arena;
        return null;
    }

    public static String convertLocation(final Location location) {
        if (location != null) {
            return LanguageManager.getString("ARENA.LOCATION-CONVERSION.CONVERSION")
                    .replace("%x%", String.valueOf(NumberUtil.doubleToInt(Math.ceil(location.getX()))))
                    .replace("%y%", String.valueOf(NumberUtil.doubleToInt(Math.ceil(location.getY()))))
                    .replace("%z%", String.valueOf(NumberUtil.doubleToInt(Math.ceil(location.getZ()))));
        }
        return LanguageManager.getString("ARENA.LOCATION-CONVERSION.LOCATION-NULL");
    }

    public static String convertLocation(final PortalLocation portalLocation) {
        if (portalLocation != null && portalLocation.getCenter() != null) {
            return LanguageManager.getString("ARENA.LOCATION-CONVERSION.CONVERSION")
                    .replace(
                            "%x%",
                            String.valueOf(NumberUtil.doubleToInt(
                                    Math.ceil(portalLocation.getCenter().getX()))))
                    .replace(
                            "%y%",
                            String.valueOf(NumberUtil.doubleToInt(
                                    Math.ceil(portalLocation.getCenter().getY()))))
                    .replace(
                            "%z%",
                            String.valueOf(NumberUtil.doubleToInt(
                                    Math.ceil(portalLocation.getCenter().getZ()))));
        }
        return LanguageManager.getString("ARENA.LOCATION-CONVERSION.LOCATION-NULL");
    }

    public static List<String> getLadderTypeNames(Arena arena) {
        List<String> names = new ArrayList<>();
        for (LadderType ladderType : arena.getAssignedLadderTypes()) names.add(ladderType.name());
        return names;
    }

    public static List<String> getLadderNames(DisplayArena arena) {
        List<String> ladderStrings = new ArrayList<>();
        for (Ladder ladder : arena.getAssignedLadders()) ladderStrings.add(ladder.getName());
        return ladderStrings;
    }

    public static boolean changeStatus(Player player, DisplayArena arena) {
        boolean returnVal = true;

        if (!arena.isEnabled()) {
            if (arena.getIcon() == null || arena.getIcon().getType().equals(Material.AIR)) {
                Common.sendLang(player, "ARENA.STATUS-CHANGE.NO-ICON");
                returnVal = false;
            }

            if (arena.getCuboid() == null) {
                Common.sendLang(player, "ARENA.STATUS-CHANGE.NO-CUBOID");
                returnVal = false;
            }

            //            if (arena.getAssignedLadders().isEmpty()) {
            //                Common.sendMMMessage(player,
            // LanguageManager.getString("ARENA.STATUS-CHANGE.NO-LADDER-ASSIGNED"));
            //                returnVal = false;
            //            }

            if (arena instanceof Arena) {
                if (isArenaBedRelated((Arena) arena) && !arena.isBedSet()) {
                    Common.sendLang(player, "ARENA.STATUS-CHANGE.NO-BED");
                    returnVal = false;
                }

                if (isArenaPortalRelated((Arena) arena) && !arena.isPortalSet()) {
                    Common.sendLang(player, "ARENA.STATUS-CHANGE.NO-PORTAL");
                    returnVal = false;
                }

                if (arena.getPosition1() == null || arena.getPosition2() == null) {
                    Common.sendLang(player, "ARENA.STATUS-CHANGE.NO-SPAWN-POSITIONS");
                    returnVal = false;
                }
            } else if (arena instanceof FFAArena) {
                if (arena.getFfaPositions().isEmpty()) {
                    Common.sendLang(player, "ARENA.STATUS-CHANGE.NO-FFA-POSITIONS");
                    returnVal = false;
                }
                if (arena.getAssignedLadders().isEmpty()) {
                    Common.sendMMMessage(player, "<red>Please assign at least one ladder to the arena!");
                    return false;
                }
            }
        } else {
            if (!MatchManager.getInstance().getLiveMatchesByArena(arena).isEmpty()) {
                Common.sendLang(player, "ARENA.STATUS-CHANGE.CANT-DISABLE1");
                returnVal = false;
            } else if (arena.isBuild()) {
                if (arena instanceof Arena && ((Arena) arena).isCopying()) {
                    Common.sendLang(player, "ARENA.STATUS-CHANGE.CANT-DISABLE2");
                    returnVal = false;
                }
            }
        }

        if (!returnVal) {
            return false;
        }

        if (!arena.isEnabled()) {
            ArenaSetupManager setupManager = ArenaSetupManager.getInstance();

            List<Player> editors = new ArrayList<>(setupManager.getPlayersSettingUpArena(arena));
            for (Player editor : editors) {
                setupManager.stopSetup(editor);
                Common.sendMMMessage(
                        editor, "<red>Setup mode force ended because the arena has been <green>ENABLED<red>!");
            }
        }

        arena.setEnabled(!arena.isEnabled());
        arena.setData();

        if (arena instanceof FFAArena) {
            FFA ffa = ((FFAArena) arena).getFfa();

            if (ffa != null) {
                if (arena.isEnabled()) {
                    ffa.open();
                } else {
                    ffa.close("");
                }
            }
        }

        return true;
    }

    public static void setGamerules(World world) {
        world.setSpawnLocation(0, 60, 0);
        world.setGameRule(GameRules.SPAWN_MOBS, false);
        world.setGameRule(GameRules.SHOW_DEATH_MESSAGES, false);
        world.setGameRule(GameRules.ADVANCE_WEATHER, false);
        world.setGameRule(GameRules.LOCATOR_BAR, true); // The per-player range in ArenaEnvironment decides
        world.setGameRule(GameRules.ALLOW_ENTERING_NETHER_USING_PORTALS, false);
        world.setGameRule(GameRules.RAIDS, false);
        world.setGameRule(GameRules.SHOW_ADVANCEMENT_MESSAGES, false);
        // Arena chunks are force-loaded, so random ticks would run on every chunk every tick.
        world.setGameRule(GameRules.RANDOM_TICK_SPEED, 0);
        applyDistances(world);
    }

    /** Applies ARENA.VIEW-DISTANCE and ARENA.SIMULATION-DISTANCE (2-32, -1 keeps the server value) to an arena world. */
    public static void applyDistances(World world) {
        int view = ConfigManager.getInt("ARENA.VIEW-DISTANCE");
        int simulation = ConfigManager.getInt("ARENA.SIMULATION-DISTANCE");
        if (view >= 2 && view <= 32) world.setViewDistance(view);
        if (simulation >= 2 && simulation <= 32) world.setSimulationDistance(simulation);
    }

    public static void saveBedData(final YamlConfiguration config, final String path, final BedLocation bedLocation) {
        config.set(path + ".world", bedLocation.getWorld().getName());
        config.set(path + ".x", bedLocation.getX());
        config.set(path + ".y", bedLocation.getY());
        config.set(path + ".z", bedLocation.getZ());
        config.set(path + ".face", bedLocation.getFacing().name());
    }

    public static BedLocation getBedData(final YamlConfiguration config, final String path) {
        return new BedLocation(
                Bukkit.getWorld(config.getString(path + ".world")),
                config.getInt(path + ".x"),
                config.getInt(path + ".y"),
                config.getInt(path + ".z"),
                BlockFace.valueOf(config.getString(path + ".face")));
    }

    public static boolean isArenaBedRelated(Arena arena) {
        Set<LadderType> assignedLadders = arena.getAssignedLadderTypes();
        return assignedLadders.contains(LadderType.BEDWARS)
                || assignedLadders.contains(LadderType.FIREBALL_FIGHT)
                || assignedLadders.contains(LadderType.MLG_RUSH);
    }

    public static boolean isArenaPortalRelated(Arena arena) {
        Set<LadderType> assignedLadders = arena.getAssignedLadderTypes();
        return assignedLadders.contains(LadderType.BRIDGES) || assignedLadders.contains(LadderType.BATTLE_RUSH);
    }

    public static boolean turnsToDirt(Block block) {
        Material type = block.getType();
        return type.equals(Material.GRASS_BLOCK)
                || type.equals(Material.MYCELIUM)
                || type.equals(Material.DIRT_PATH)
                || type.equals(Material.FARMLAND)
                || type.equals(Material.WARPED_NYLIUM);
    }

    public static boolean containsDestroyableBlock(Ladder ladder, Block block) {
        if (!(ladder instanceof NormalLadder normalLadder)) return false;

        if (!ladder.isBuild()) return false;
        if (normalLadder.getDestroyableBlocks().isEmpty()) return false;
        if (block == null) return false;

        for (BasicItem basicItem : normalLadder.getDestroyableBlocks()) {
            if (block.getType().equals(basicItem.getMaterial())) return true;
        }
        return false;
    }

    public static boolean requiresSupport(Block block) {
        Material type = block.getType();
        return Tag.FLOWERS.isTagged(type)
                || Tag.SAPLINGS.isTagged(type)
                || Tag.CROPS.isTagged(type)
                || Tag.WALL_POST_OVERRIDE.isTagged(type) // torches, signs on walls, etc.
                || type == Material.DEAD_BUSH
                || type == Material.SHORT_GRASS
                || type == Material.TALL_GRASS
                || type == Material.FERN
                || type == Material.LARGE_FERN
                || type.name().equals("VINE")
                || type.name().contains("_VINE")
                || type.name().contains("_VINES")
                || type == Material.SUGAR_CANE
                || type == Material.CACTUS
                || type == Material.SNOW
                || type == Material.TORCH
                || type == Material.SOUL_TORCH
                || type == Material.REDSTONE_WIRE
                || type == Material.REDSTONE_TORCH
                || type == Material.LEVER
                || type == Material.COMPARATOR
                || type == Material.REPEATER
                || type == Material.TRIPWIRE_HOOK
                || type == Material.TRIPWIRE
                || type == Material.LILY_PAD
                || type == Material.NETHER_WART;
    }

    public static void setMannequinItemInHand(Mannequin mannequin, ItemStack item, boolean rightHand) {
        if (mannequin == null) return;
        if (mannequin.getEquipment() == null) return;

        if (rightHand) {
            mannequin.getEquipment().setItemInMainHand(item);
        } else {
            mannequin.getEquipment().setItemInOffHand(item);
        }
    }

    public static void setMannequinInvulnerable(Mannequin mannequin) {
        if (mannequin == null) return;
        mannequin.setInvulnerable(true);
        // Keep setup markers non-persistent so they do not survive server restarts.
        mannequin.setPersistent(false);
    }
}

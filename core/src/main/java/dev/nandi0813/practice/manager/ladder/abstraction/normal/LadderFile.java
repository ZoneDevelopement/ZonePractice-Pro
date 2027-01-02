package dev.nandi0813.practice.manager.ladder.abstraction.normal;

import dev.nandi0813.practice.manager.backend.ConfigFile;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.BlockReturnDelay;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.CustomConfig;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.RespawnableLadder;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.TempBuildReturnDelay;
import dev.nandi0813.practice.manager.ladder.enums.ItemPickupMode;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.ladder.type.Creeper;
import dev.nandi0813.practice.manager.ladder.type.FireballFight;
import dev.nandi0813.practice.manager.ladder.util.LadderFileUtil;
import dev.nandi0813.practice.util.BasicItem;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.ItemSerializationUtil;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;

public class LadderFile extends ConfigFile {

    private final NormalLadder ladder;

    public LadderFile(NormalLadder ladder) {
        super("/ladders/", ladder.getName().toLowerCase());
        this.ladder = ladder;

        saveFile();
        reloadFile();
    }

    @Override
    public void setData() {
        config.set("name", ladder.getName());
        config.set("enabled", ladder.isEnabled());
        config.set("type", ladder.getType().toString());

        config.set("settings.regen", ladder.isRegen());
        config.set("settings.hunger", ladder.isHunger());
        config.set("settings.weightClass", ladder.getWeightClass().toString());
        config.set("settings.editable", ladder.isEditable());
        config.set("settings.drop-inventory", ladder.isDropInventory());
        config.set("settings.multiRoundStartCountdown", ladder.isMultiRoundStartCountdown());
        config.set("settings.hitdelay", ladder.getAttackCooldownModifier());
        config.set("settings.rounds", ladder.getRounds());
        config.set("settings.hearts", ladder.getHearts());
        config.set("settings.maxduration", ladder.getMaxDuration());
        config.set("settings.epcooldown", ladder.getEnderPearlCooldown());
        config.set("settings.gacooldown", ladder.getGoldenAppleCooldown());
        config.set("settings.fireworkcooldown", ladder.getFireworkRocketCooldown());
        config.set("settings.windchargecooldown", ladder.getWindChargeCooldown());
        config.set("settings.startcountdown", ladder.getStartCountdown());
        config.set("settings.elytrastartdelay", ladder.getElytraStartDelay());
        config.set("settings.startmove", ladder.isStartMove());
        config.set("settings.matchtypes", LadderFileUtil.getMatchTypeNames(ladder.getMatchTypes()));
        config.set("settings.knockback", ladder.getLadderKnockback().get());
        config.set("settings.tntfusetime", ladder.getTntFuseTime());
        config.set("settings.tntautoignite", ladder.isTntAutoIgnite());
        config.set("settings.pullplayerswithrod", ladder.isPullPlayersWithRod());
        config.set("settings.itempickup", ladder.getItemPickupMode().name());
        config.set("settings.legacypearlvelocity", ladder.isLegacyPearlVelocity());
        config.set("settings.legacyblastprotection", ladder.isLegacyBlastProtection());
        config.set("settings.bedexplode", ladder.isBedExplode());
        config.set("settings.windchargereset", ladder.isWindChargeReset());
        config.set("settings.healthbelowname", ladder.isHealthBelowName());
        config.set("settings.resetbuildafterround", ladder.isResetBuildAfterRound());
        config.set("settings.breakallblocks", ladder.isBreakAllBlocks());
        config.set("settings.crafting", ladder.isCrafting());

        if (ladder instanceof Creeper creeper) {
            config.set("settings.creeper-explosion-delay", creeper.getCreeperExplosionDelay());
        }
        config.set("settings.roundenddelay", ladder.getRoundEndDelay());
        config.set("settings.roundstatustitles", ladder.isRoundStatusTitles());
        config.set("settings.countdowntitles", ladder.isCountdownTitles());
        config.set("settings.duel-settings", ladder.isDuelSettings());
        ladder.getBorderSettings().save(config, "settings.border");

        if (ladder instanceof RespawnableLadder respawnableLadder) {
            config.set("settings.respawntime", respawnableLadder.getRespawnTime());
        }

        if (ladder instanceof BlockReturnDelay blockReturnDelay) {
            config.set("settings.block-return-delay", blockReturnDelay.getBlockReturnDelaySeconds());
        }

        if (ladder instanceof TempBuildReturnDelay tempBuildReturnDelay) {
            config.set("settings.temp-build-return-delay", tempBuildReturnDelay.getTempBuildReturnDelaySeconds());
        }

        if (ladder.getIcon() != null) config.set("icon", ladder.getIcon());
        else config.set("icon", null);

        if (ladder.getKitData() != null) ladder.getKitData().saveData(config, null);

        if (ladder.isBuild()) {
            List<String> destroyableBlocks = new ArrayList<>();
            for (BasicItem destroyableBlock : ladder.getDestroyableBlocks()) {
                if (destroyableBlock.getDamage() == 0)
                    destroyableBlocks.add(destroyableBlock.getMaterial().name());
                else destroyableBlocks.add(destroyableBlock.getMaterial().name() + "::" + destroyableBlock.getDamage());
            }

            if (destroyableBlocks.isEmpty()) config.set("destroyable-blocks", null);
            else config.set("destroyable-blocks", destroyableBlocks);
        }

        if (ladder.getCustomKitExtraItems().get(false) != null)
            config.set(
                    "custom-kit-extra-items.unranked",
                    ItemSerializationUtil.itemStackArrayToBase64(
                            ladder.getCustomKitExtraItems().get(false)));
        else config.set("custom-kit-extra-items.unranked", null);

        if (ladder.getCustomKitExtraItems().get(true) != null)
            config.set(
                    "custom-kit-extra-items.ranked",
                    ItemSerializationUtil.itemStackArrayToBase64(
                            ladder.getCustomKitExtraItems().get(true)));
        else config.set("custom-kit-extra-items.ranked", null);

        if (ladder instanceof CustomConfig) ((CustomConfig) ladder).setCustomConfig(config);

        saveFile();
    }

    @Override
    public void getData() {
        ladder.setEnabled(config.getBoolean("enabled", ladder.isEnabled()));
        ladder.setRegen(config.getBoolean("settings.regen", ladder.isRegen()));
        ladder.setHunger(config.getBoolean("settings.hunger", ladder.isHunger()));

        if (config.isBoolean("settings.ranked")) {
            ladder.setWeightClass(
                    config.getBoolean("settings.ranked")
                            ? WeightClassType.UNRANKED_AND_RANKED
                            : WeightClassType.UNRANKED);
        }

        if (config.isString("settings.weightClass")) {
            ladder.setWeightClass(WeightClassType.valueOf(config.getString("settings.weightClass")));
        }

        ladder.setEditable(config.getBoolean("settings.editable", ladder.isEditable()));
        ladder.setDropInventory(config.getBoolean("settings.drop-inventory", ladder.isDropInventory()));
        ladder.setMultiRoundStartCountdown(
                config.getBoolean("settings.multiRoundStartCountdown", ladder.isMultiRoundStartCountdown()));
        ladder.setStartMove(config.getBoolean("settings.startmove", ladder.isStartMove()));
        ladder.setElytraStartDelay(config.getInt("settings.elytrastartdelay", ladder.getElytraStartDelay()));
        ladder.setHealthBelowName(config.getBoolean("settings.healthbelowname", ladder.isHealthBelowName()));
        ladder.setResetBuildAfterRound(
                config.getBoolean("settings.resetbuildafterround", ladder.isResetBuildAfterRound()));
        ladder.setBreakAllBlocks(config.getBoolean("settings.breakallblocks", ladder.isBreakAllBlocks()));
        // Older Pillars ladder files used the other key name.
        ladder.setCrafting(config.getBoolean(
                "settings.crafting", config.getBoolean("settings.pillars.crafting", ladder.isCrafting())));

        ladder.setRoundEndDelay(readInt("settings.roundenddelay", 0, 30, 3));
        ladder.setRoundStatusTitles(config.getBoolean("settings.roundstatustitles", true));
        ladder.setCountdownTitles(config.getBoolean("settings.countdowntitles", true));
        ladder.setDuelSettings(config.getBoolean("settings.duel-settings", ladder.isDuelSettings()));

        ladder.getBorderSettings().load(config, "settings.border");

        if (config.isInt("settings.hitdelay")) {
            int hitDelay = config.getInt("settings.hitdelay");
            // Convert old int-based hitdelay (ticks) to multiplier: divide by 20 (default ticks)
            double multiplier = Math.clamp(hitDelay / 20.0, 0, 3.0);
            ladder.setAttackCooldownModifier(multiplier);
        } else if (config.isDouble("settings.hitdelay")) {
            double hitDelay = config.getDouble("settings.hitdelay");
            if (hitDelay < 0 || hitDelay > 3.0) hitDelay = 1.0;
            ladder.setAttackCooldownModifier(hitDelay);
        } else ladder.setAttackCooldownModifier(1.0);

        ladder.setRounds(readInt("settings.rounds", 1, 10, 1));
        ladder.setHearts(config.getInt("settings.hearts", 10));
        ladder.setMaxDuration(config.getInt("settings.maxduration", 600));

        ladder.setEnderPearlCooldown(readDouble("settings.epcooldown", 0.0, 60.0, ladder.getEnderPearlCooldown()));
        ladder.setGoldenAppleCooldown(readDouble("settings.gacooldown", 0.0, 30.0, ladder.getGoldenAppleCooldown()));
        ladder.setFireworkRocketCooldown(
                readDouble("settings.fireworkcooldown", 0.0, 30.0, ladder.getFireworkRocketCooldown()));
        ladder.setWindChargeCooldown(readDouble("settings.windchargecooldown", 0.0, 30.0, 0));

        ladder.setStartCountdown(readInt("settings.startcountdown", 2, 5, 3));
        ladder.setTntFuseTime(readInt("settings.tntfusetime", 1, 10, 4));

        ladder.setTntAutoIgnite(config.getBoolean("settings.tntautoignite", ladder instanceof FireballFight));
        ladder.setPullPlayersWithRod(config.getBoolean("settings.pullplayerswithrod", true));
        ladder.setItemPickupMode(ItemPickupMode.parse(config.get("settings.itempickup")));
        ladder.setLegacyPearlVelocity(config.getBoolean("settings.legacypearlvelocity", false));
        ladder.setLegacyBlastProtection(config.getBoolean("settings.legacyblastprotection", false));
        ladder.setBedExplode(config.getBoolean("settings.bedexplode", false));
        ladder.setWindChargeReset(config.getBoolean("settings.windchargereset", false));

        if (ladder instanceof Creeper creeper) {
            creeper.setCreeperExplosionDelay(readDouble("settings.creeper-explosion-delay", 0.5, 10.0, 2.0));
        }

        if (ladder instanceof RespawnableLadder respawnableLadder) {
            respawnableLadder.setRespawnTime(readInt("settings.respawntime", 0, 10, 3));
        }

        if (ladder instanceof BlockReturnDelay blockReturnDelay) {
            // Older ladder files used the other key names.
            int buildDelay = readFirstInt(
                    6,
                    "settings.block-return-delay",
                    "settings.tempbuild-delay",
                    "tempbuild-delay",
                    "block-return-delay-seconds");
            if (buildDelay < -1 || buildDelay > 30) buildDelay = 6;
            blockReturnDelay.setBlockReturnDelaySeconds(buildDelay);
        }

        if (ladder instanceof TempBuildReturnDelay tempBuildReturnDelay) {
            // Older ladder files used the other key names.
            int buildDelay = readFirstInt(
                    6,
                    "settings.temp-build-return-delay",
                    "settings.tempbuild-delay",
                    "tempbuild-delay",
                    "settings.block-return-delay",
                    "block-return-delay-seconds");
            if (buildDelay < -1 || buildDelay > 30) buildDelay = 6;
            tempBuildReturnDelay.setTempBuildReturnDelaySeconds(buildDelay);
        }

        if (config.isString("settings.knockback"))
            ladder.getLadderKnockback().get(config.getString("settings.knockback"));

        if (config.isList("settings.matchtypes"))
            LadderFileUtil.getLadderMatchTypes(ladder.getMatchTypes(), config.getStringList("settings.matchtypes"));

        ladder.getKitData().getData(config, null);

        if (ladder.isBuild() && config.isList("destroyable-blocks")) {
            List<String> dbList = config.getStringList("destroyable-blocks");
            for (String destroyableBlock : dbList) {
                try {
                    if (destroyableBlock.contains("::")) {
                        String[] s2 = destroyableBlock.split("::");
                        ladder.getDestroyableBlocks()
                                .add(new BasicItem(Material.valueOf(s2[0]), Short.parseShort(s2[1])));
                    } else {
                        ladder.getDestroyableBlocks().add(new BasicItem(Material.valueOf(destroyableBlock), (short) 0));
                    }
                } catch (IllegalArgumentException e) {
                    Common.sendConsoleMMMessage("<red>Incorrectly formatted destroyable block: " + destroyableBlock);
                }
            }
        }

        if (config.isItemStack("icon")) ladder.setIcon(config.getItemStack("icon"));
        if (config.isString("custom-kit-extra-items.unranked"))
            ladder.getCustomKitExtraItems()
                    .put(
                            false,
                            ItemSerializationUtil.itemStackArrayFromBase64(
                                    config.getString("custom-kit-extra-items.unranked")));
        if (config.isString("custom-kit-extra-items.ranked"))
            ladder.getCustomKitExtraItems()
                    .put(
                            true,
                            ItemSerializationUtil.itemStackArrayFromBase64(
                                    config.getString("custom-kit-extra-items.ranked")));

        if (ladder instanceof CustomConfig) ((CustomConfig) ladder).getCustomConfig(config);

        if (ladder.isEnabled() && !ladder.isReadyToEnable()) ladder.setEnabled(false);
    }

    private Number getNumeric(String path) {
        Object value = config.get(path);
        return value instanceof Number ? (Number) value : null;
    }

    /** Returns the int at path, or def when it is missing, not an int, or outside [min, max]. */
    private int readInt(String path, int min, int max, int def) {
        if (!config.isInt(path)) return def;
        int value = config.getInt(path);
        return value < min || value > max ? def : value;
    }

    /** Returns the number at path clamped to [min, max], or def when it is missing. */
    private double readDouble(String path, double min, double max, double def) {
        Number value = getNumeric(path);
        return value != null ? Math.clamp(value.doubleValue(), min, max) : def;
    }

    /** Returns the first int found at the given paths (oldest names last), or def. */
    private int readFirstInt(int def, String... paths) {
        for (String path : paths) if (config.isInt(path)) return config.getInt(path);
        return def;
    }
}

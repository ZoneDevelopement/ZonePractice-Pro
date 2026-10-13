package dev.nandi0813.practice.command.singlecommands;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.inventory.InventoryUtil;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.NameFormatUtil;
import dev.nandi0813.practice.util.StringUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class NickCommand implements CommandExecutor, TabCompleter {

    private static final PlainTextComponentSerializer PLAIN_TEXT_SERIALIZER = PlainTextComponentSerializer.plainText();
    private static final String DIFFERENT_NAME_PERMISSION = "zpp.nick.different-name";

    private static String joinArgs(String[] args, int start) {
        StringBuilder builder = new StringBuilder();
        for (int i = start; i < args.length; i++) {
            if (i != start) builder.append(" ");
            builder.append(args[i]);
        }
        return builder.toString();
    }

    private static void applyNameTemplate(Player target, String nameTemplate) {
        Profile targetProfile = ProfileManager.getInstance().getProfile(target);
        targetProfile.setNameTemplate(NameFormatUtil.normalizePlayerNameTemplate(nameTemplate));
        InventoryUtil.setLobbyNametag(target, targetProfile);
    }

    private static boolean isTemplateKeepingRealName(Player player, String rawTemplate) {
        String normalizedTemplate = NameFormatUtil.normalizePlayerNameTemplate(rawTemplate);
        String plainName = PLAIN_TEXT_SERIALIZER
                .serialize(NameFormatUtil.applyPlayerPlaceholders(
                        NameFormatUtil.parseConfiguredComponent(normalizedTemplate), player.getName()))
                .trim();

        return plainName.equals(player.getName());
    }

    private static String renderNamePreview(Player target, String rawTemplate) {
        String normalizedTemplate = NameFormatUtil.normalizePlayerNameTemplate(rawTemplate);
        return ZonePractice.getMiniMessage()
                .serialize(NameFormatUtil.applyPlayerPlaceholders(
                        NameFormatUtil.parseConfiguredComponent(normalizedTemplate), target.getName()));
    }

    private static String getPlainName(String rawTemplate, String playerName) {
        String normalizedTemplate =
                NameFormatUtil.normalizePlayerNameTemplate(StringUtil.stripObfuscationTags(rawTemplate));
        return PLAIN_TEXT_SERIALIZER
                .serialize(NameFormatUtil.applyPlayerPlaceholders(
                        NameFormatUtil.parseConfiguredComponent(normalizedTemplate), playerName))
                .trim();
    }

    private static boolean isValidNickname(String rawTemplate, String playerName) {
        String plainName = getPlainName(rawTemplate, playerName);
        return Pattern.compile(ConfigManager.getString("PLAYER.NICKNAME.VALIDATION-PATTERN"))
                .matcher(plainName)
                .matches();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Common.sendConsoleMMMessage(LanguageManager.getString("CANT-USE-CONSOLE"));
            return false;
        }

        if (!ConfigManager.getBoolean("PLAYER.LOBBY-NAMETAG.ENABLED")) {
            Common.sendLang(player, "COMMAND.PRACTICE.ARGUMENTS.NAMETAG.NAMETAG-DISABLED");
            return false;
        }

        if (!player.hasPermission("zpp.nick.use")) {
            Common.sendLang(player, "COMMAND.PRACTICE.NO-PERMISSION");
            return false;
        }

        if (args.length == 0) {
            Common.sendLang(player, "COMMAND.NICK.HELP", "%label%", label);
            return false;
        }

        if (args[0].equalsIgnoreCase("reset")) {
            if (args.length == 1) {
                Profile profile = ProfileManager.getInstance().getProfile(player);
                profile.setNameTemplate(null);
                InventoryUtil.setLobbyNametag(player, profile);
                Common.sendLang(player, "COMMAND.NICK.RESET-SELF");
                return true;
            }

            if (!player.hasPermission("zpp.nick.reset.others")) {
                Common.sendLang(player, "COMMAND.PRACTICE.NO-PERMISSION");
                return false;
            }

            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                Common.sendLang(player, "COMMAND.NICK.TARGET-OFFLINE", "%target%", args[1]);
                return false;
            }

            Profile targetProfile = ProfileManager.getInstance().getProfile(target);
            targetProfile.setNameTemplate(null);
            InventoryUtil.setLobbyNametag(target, targetProfile);

            Common.sendLang(player, "COMMAND.NICK.RESET-OTHER", "%target%", target.getName());
            if (!target.equals(player)) {
                Common.sendLang(target, "COMMAND.NICK.RESETED-BY", "%player%", player.getName());
            }
            return true;
        }

        Player target = player;
        int templateStartIndex = 0;

        if (args.length >= 2 && player.hasPermission("zpp.nick.others")) {
            Player selectedTarget = Bukkit.getPlayer(args[0]);
            if (selectedTarget != null) {
                target = selectedTarget;
                templateStartIndex = 1;
            }
        }

        String nameTemplate = joinArgs(args, templateStartIndex).trim();
        if (nameTemplate.isEmpty()) {
            Common.sendLang(player, "COMMAND.NICK.HELP", "%label%", label);
            return false;
        }

        if (!player.hasPermission(DIFFERENT_NAME_PERMISSION) && !isTemplateKeepingRealName(target, nameTemplate)) {
            Common.sendLang(player, "COMMAND.NICK.DIFFERENT-NAME-NO-PERM");
            return false;
        }

        if (!isValidNickname(nameTemplate, target.getName())) {
            Common.sendLang(player, "COMMAND.NICK.INVALID-NAME");
            return false;
        }

        applyNameTemplate(target, nameTemplate);
        String formattedNamePreview = renderNamePreview(target, nameTemplate);

        if (target.equals(player)) {
            Common.sendLang(player, "COMMAND.NICK.SET-SELF", "%name%", formattedNamePreview);
        } else {
            Common.sendLang(
                    player, "COMMAND.NICK.SET-OTHER", "%target%", target.getName(), "%name%", formattedNamePreview);
            Common.sendLang(
                    target, "COMMAND.NICK.SET-BY", "%player%", player.getName(), "%name%", formattedNamePreview);
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> arguments = new ArrayList<>();
        List<String> completion = new ArrayList<>();

        if (!(sender instanceof Player player)) return arguments;
        if (!player.hasPermission("zpp.nick.use")) return arguments;

        if (args.length == 1) {
            arguments.add("reset");

            if (player.hasPermission("zpp.nick.others") || player.hasPermission("zpp.nick.reset.others")) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    arguments.add(online.getName());
                }
            }
            org.bukkit.util.StringUtil.copyPartialMatches(args[0], arguments, completion);
        } else if (args.length == 2
                && args[0].equalsIgnoreCase("reset")
                && player.hasPermission("zpp.nick.reset.others")) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                arguments.add(online.getName());
            }
            org.bukkit.util.StringUtil.copyPartialMatches(args[1], arguments, completion);
        }

        Collections.sort(completion);
        return completion;
    }
}

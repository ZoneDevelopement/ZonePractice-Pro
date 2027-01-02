package dev.nandi0813.practice.command.practice.arguments;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.inventory.InventoryUtil;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.NameFormatUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class NametagArg {

    private static final String PATH = "COMMAND.PRACTICE.ARGUMENTS.NAMETAG.";

    private NametagArg() {}

    /** The nametag part named by the argument: "prefix", "suffix", "name", or null. */
    private static String part(String arg) {
        return Stream.of("prefix", "suffix", "name")
                .filter(arg::equalsIgnoreCase)
                .findFirst()
                .orElse(null);
    }

    public static void run(CommandSender sender, String label, String[] args) {
        if (!ConfigManager.getBoolean("PLAYER.LOBBY-NAMETAG.ENABLED")) {
            Common.sendLang(sender, PATH + "NAMETAG-DISABLED");
            return;
        }

        final boolean reset = args.length == 3 && args[1].equalsIgnoreCase("reset");
        final String part = args.length >= 4 ? part(args[1]) : null;
        if (!reset && part == null) {
            if (!(sender instanceof Player)
                    || sender.hasPermission("zpp.practice.nametag.set")
                    || sender.hasPermission("zpp.practice.nametag.reset"))
                for (String line : LanguageManager.getList(PATH + "COMMAND-HELP"))
                    Common.sendMMMessage(sender, line.replace("%label%", label));
            else Common.sendLang(sender, "COMMAND.PRACTICE.NO-PERMISSION");
            return;
        }

        if (!Common.checkPermission(
                sender,
                reset ? "zpp.practice.nametag.reset" : "zpp.practice.nametag.set",
                "COMMAND.PRACTICE.NO-PERMISSION")) return;

        final Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            Common.sendLang(sender, PATH + "TARGET-OFFLINE", "%target%", args[2]);
            return;
        }

        final boolean otherPlayer = sender instanceof Player && sender != target;
        if (otherPlayer && target.hasPermission("zpp.bypass.nametag")) {
            Common.sendLang(sender, PATH + "TARGET-BYPASS", "%target%", target.getName());
            return;
        }

        final Profile targetProfile = ProfileManager.getInstance().getProfile(target);
        if (reset) {
            targetProfile.setPrefix(null);
            targetProfile.setSuffix(null);
            targetProfile.setNameTemplate(null);
            InventoryUtil.setLobbyNametag(target, targetProfile);

            Common.sendLang(sender, PATH + "RELOADED", "%target%", target.getName());
            return;
        }

        final String text = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
        switch (part) {
            case "prefix" -> targetProfile.setPrefix(NameFormatUtil.parseConfiguredComponent(text));
            case "suffix" -> targetProfile.setSuffix(NameFormatUtil.parseConfiguredComponent(text));
            default -> {
                if (otherPlayer && !sender.hasPermission("zpp.practice.nametag.name.others")) {
                    Common.sendLang(sender, "COMMAND.PRACTICE.NO-PERMISSION");
                    return;
                }
                targetProfile.setNameTemplate(NameFormatUtil.normalizePlayerNameTemplate(text));
            }
        }
        InventoryUtil.setLobbyNametag(target, targetProfile);

        final String key = part.toUpperCase(Locale.ROOT) + "-SET";
        final String placeholder = "%" + part + "%";
        final String shownText = Common.mmToNormal(text);
        Common.sendLang(sender, PATH + key, "%target%", target.getName(), placeholder, shownText);
        Common.sendLang(
                target,
                PATH + "PLAYER-" + key,
                "%player%",
                sender instanceof Player ? sender.getName() : LanguageManager.getString("CONSOLE-NAME"),
                placeholder,
                shownText);
    }

    public static List<String> tabComplete(Player player, String[] args) {
        final boolean canSet = player.hasPermission("zpp.practice.nametag.set");
        final boolean canReset = player.hasPermission("zpp.practice.nametag.reset");

        if (args.length == 2) {
            final List<String> arguments = new ArrayList<>();
            if (canReset) arguments.add("reset");
            if (canSet) arguments.addAll(List.of("prefix", "suffix", "name"));
            return Common.startingWith(args[1], arguments.stream());
        }

        final String part = part(args[1]);
        if (args.length != 3 || !(part != null ? canSet : canReset && args[1].equalsIgnoreCase("reset")))
            return new ArrayList<>();
        if ("name".equals(part) && !player.hasPermission("zpp.practice.nametag.name.others"))
            return Common.startingWith(args[2], Stream.of(player.getName()));
        return Common.startingWith(args[2], Bukkit.getOnlinePlayers().stream().map(Player::getName));
    }
}

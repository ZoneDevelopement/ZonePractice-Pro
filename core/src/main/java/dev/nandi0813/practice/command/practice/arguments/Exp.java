package dev.nandi0813.practice.command.practice.arguments;

import static dev.nandi0813.practice.util.StringUtil.parseIntOrZero;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.division.DivisionManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class Exp {

    private static final String PATH = "COMMAND.PRACTICE.ARGUMENTS.EXPERIENCE.";

    private Exp() {}

    /** {@code /practice exp reset <player>} and {@code /practice exp add|set <player> <number>} */
    public static void run(CommandSender sender, String label, String[] args) {
        final boolean reset = args.length == 3 && args[1].equalsIgnoreCase("reset");
        final boolean add = args.length == 4 && args[1].equalsIgnoreCase("add");
        final boolean set = args.length == 4 && args[1].equalsIgnoreCase("set");
        if (!reset && !add && !set) {
            if (!(sender instanceof Player)
                    || sender.hasPermission("zpp.practice.exp.reset")
                    || sender.hasPermission("zpp.practice.exp.set")
                    || sender.hasPermission("zpp.practice.exp.add")) {
                for (String line : LanguageManager.getList(PATH + "COMMAND-HELP"))
                    Common.sendMMMessage(sender, line.replace("%label%", label));
            }
            return;
        }

        if (!Common.checkPermission(
                sender,
                "zpp.practice.exp." + (reset ? "reset" : add ? "add" : "set"),
                "COMMAND.PRACTICE.NO-PERMISSION")) return;

        final Profile target = ProfileManager.getInstance().getProfile(Bukkit.getPlayer(args[2]));
        if (target == null) {
            Common.sendLang(sender, PATH + "TARGET-NOT-FOUND", "%target%", args[2]);
            return;
        }

        if (sender instanceof Player player
                && ProfileManager.getInstance().getProfile(player) != target
                && target.getPlayer().isOp()
                && ConfigManager.getBoolean("ADMIN-SETTINGS.OP-BYPASS-EXP-CHANGE")) {
            Common.sendLang(sender, PATH + "TARGET-OP", "%target%", args[2]);
            return;
        }

        final int amount = reset ? 0 : parseIntOrZero(args[3]);
        if (!reset && amount <= 0) {
            Common.sendLang(sender, PATH + "INVALID-NUMBER");
            return;
        }

        target.getStats().setExperience(add ? target.getStats().getExperience() + amount : amount);
        target.getStats().setDivision(DivisionManager.getInstance().getDivision(target));

        final String name = target.getPlayer().getName();
        if (reset) Common.sendLang(sender, PATH + "TARGET-RESET", "%target%", name);
        else if (add)
            Common.sendLang(
                    sender,
                    PATH + "ADD-EXTRA-EXP",
                    "%extraExp%",
                    String.valueOf(amount),
                    "%target%",
                    name,
                    "%newExp%",
                    String.valueOf(target.getStats().getExperience()));
        else Common.sendLang(sender, PATH + "SET-EXP", "%newExp%", String.valueOf(amount), "%target%", name);
    }

    public static List<String> tabComplete(Player player, String[] args) {
        final List<String> arguments = new ArrayList<>();
        if (player.hasPermission("zpp.practice.exp.reset")) arguments.add("reset");
        if (player.hasPermission("zpp.practice.exp.add")) arguments.add("add");
        if (player.hasPermission("zpp.practice.exp.set")) arguments.add("set");

        if (args.length == 2) return Common.startingWith(args[1], arguments.stream());
        if (args.length != 3 || arguments.isEmpty()) return new ArrayList<>();
        return Common.startingWith(args[2], Bukkit.getOnlinePlayers().stream().map(Player::getName));
    }
}

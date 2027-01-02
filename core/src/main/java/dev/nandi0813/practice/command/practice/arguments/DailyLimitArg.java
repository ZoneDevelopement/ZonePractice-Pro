package dev.nandi0813.practice.command.practice.arguments;

import static dev.nandi0813.practice.util.StringUtil.parseIntOrZero;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.group.Group;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** /practice ranked and /practice unranked: the daily match limits, and for players the ranked bans. */
public final class DailyLimitArg {

    private static final String PATH = "COMMAND.PRACTICE.ARGUMENTS.";

    private DailyLimitArg() {}

    public static void run(CommandSender sender, String label, String[] args, boolean ranked) {
        if (ranked && sender instanceof Player player) {
            if (args.length >= 3 && args[1].equalsIgnoreCase("ban")) {
                ban(player, args);
                return;
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("unban")) {
                unban(player, args[2]);
                return;
            }
        }

        final String path = PATH + (ranked ? "RANKED." : "UNRANKED.");
        final String permission = ranked ? "zpp.practice.ranked." : "zpp.practice.unranked.";
        final boolean reset = args.length == 3 && args[1].equalsIgnoreCase("reset");

        if (!reset && !(args.length == 4 && args[1].equalsIgnoreCase("add"))) {
            if (!(sender instanceof Player)
                    || sender.hasPermission(permission + "default")
                    || sender.hasPermission(permission + "add")) {
                for (String line : LanguageManager.getList(path + "COMMAND-HELP"))
                    Common.sendMMMessage(sender, line.replace("%label%", label));
            }
            return;
        }

        if (!Common.checkPermission(sender, permission + (reset ? "default" : "add"), "COMMAND.PRACTICE.NO-PERMISSION"))
            return;

        final Profile target = ProfileManager.getInstance()
                .getProfile(ServerManager.getInstance().resolvePlayer(args[2]));
        if (target == null) {
            if (ranked) Common.sendLang(sender, path + "TARGET-NOT-FOUND", "%target%", args[2]);
            else if (reset && sender instanceof Player)
                Common.sendLang(sender, path + "TARGET-OFFLINE", "%target%", args[2]);
            else Common.sendLang(sender, path + "TARGET-OFFLINE");
            return;
        }

        if (sender instanceof Player
                && sender != target.getPlayer()
                && target.getPlayer().isOp()
                && ConfigManager.getBoolean(
                        ranked
                                ? "ADMIN-SETTINGS.OP-BYPASS-RANKED-CHANGE"
                                : "ADMIN-SETTINGS.OP-BYPASS-UNRANKED-CHANGE")) {
            Common.sendLang(sender, path + "TARGET-OP");
            return;
        }

        final String name = target.getPlayer().getName();
        if (reset) {
            final Group group = target.getGroup();
            if (group == null) {
                Common.sendLang(sender, path + "NO-GROUP", "%target%", name);
                return;
            }

            final int limit = ranked ? group.getRankedLimit() : group.getUnrankedLimit();
            setLeft(target, ranked, limit);
            Common.sendLang(
                    sender,
                    path + "RESET-DAILY-LIMIT",
                    "%target%",
                    name,
                    ranked ? "%dailyRankedLimit%" : "%dailyUnrankedLimit%",
                    Group.format(limit));
            return;
        }

        final int extra = parseIntOrZero(args[3]);
        if (extra <= 0) {
            Common.sendLang(sender, path + "INVALID-NUMBER");
            return;
        }

        final int left = Group.add(ranked ? target.getRankedLeft() : target.getUnrankedLeft(), extra);
        setLeft(target, ranked, left);
        Common.sendLang(
                sender,
                path + (ranked ? "ADD-EXTRA-RANKED" : "ADD-EXTRA-UNRANKED"),
                ranked ? "%extraRanked%" : "%extraUnranked%",
                String.valueOf(extra),
                "%target%",
                name,
                ranked ? "%newRanked%" : "%newUnranked%",
                Group.format(left));
    }

    private static void setLeft(Profile target, boolean ranked, int left) {
        if (ranked) target.setRankedLeft(left);
        else target.setUnrankedLeft(left);
    }

    private static void ban(Player player, String[] args) {
        if (!Common.checkPermission(player, "zpp.practice.ranked.ban", "COMMAND.PRACTICE.NO-PERMISSION")) return;

        final Profile target = ProfileManager.getInstance()
                .getProfile(ServerManager.getInstance().resolvePlayer(args[2]));
        if (target == null) {
            Common.sendLang(player, PATH + "RANKED.TARGET-NOT-FOUND", "%target%", args[2]);
            return;
        }

        final String name = target.getPlayer().getName();
        if (target.getPlayer().isOp()) {
            Common.sendLang(player, PATH + "RANKED.CANT-BAN-PLAYER", "%target%", name);
            return;
        }

        final String reason = args.length > 3 ? String.join(" ", Arrays.copyOfRange(args, 3, args.length)) : null;
        if (!target.getRankedBan().ban(ProfileManager.getInstance().getProfile(player), reason)) {
            Common.sendLang(player, PATH + "BAN.PLAYER-ALREADY-BANNED", "%target%", name);
            return;
        }

        final String shownReason = reason == null ? LanguageManager.getString(PATH + "BAN.NO-REASON") : reason;
        Common.sendLang(player, PATH + "BAN.BANNED-FROM-RANKED", "%target%", name, "%reason%", shownReason);
        if (target.getPlayer().isOnline()) {
            Common.sendLang(
                    target.getPlayer().getPlayer(),
                    PATH + "BAN.BANNED-FROM-RANKED-PLAYER",
                    "%banner%",
                    player.getName(),
                    "%reason%",
                    shownReason);
        }
    }

    private static void unban(Player player, String targetName) {
        if (!Common.checkPermission(player, "zpp.practice.ranked.unban", "COMMAND.PRACTICE.NO-PERMISSION")) return;

        final Profile target = ProfileManager.getInstance()
                .getProfile(ServerManager.getInstance().resolvePlayer(targetName));
        if (target == null) {
            Common.sendLang(player, PATH + "RANKED.TARGET-NOT-FOUND", "%target%", targetName);
            return;
        }

        final String name = target.getPlayer().getName();
        if (!target.getRankedBan().unban()) {
            Common.sendLang(player, PATH + "UNBAN.PLAYER-NOT-BANNED", "%target%", name);
            return;
        }

        Common.sendLang(player, PATH + "UNBAN.UNBANNED-FROM-RANKED", "%target%", name);
        if (target.getPlayer().isOnline()) {
            Common.sendLang(
                    target.getPlayer().getPlayer(),
                    PATH + "UNBAN.UNBANNED-FROM-RANKED-PLAYER",
                    "%unbanner%",
                    player.getName());
        }
    }

    public static List<String> tabComplete(Player player, String[] args, boolean ranked) {
        final String permission = ranked ? "zpp.practice.ranked." : "zpp.practice.unranked.";
        final List<String> arguments = new ArrayList<>();
        if (player.hasPermission(permission + "default")) arguments.add("reset");
        if (player.hasPermission(permission + "add")) arguments.add("add");
        if (ranked && player.hasPermission("zpp.practice.ranked.ban")) arguments.add("ban");
        if (ranked && player.hasPermission("zpp.practice.ranked.unban")) arguments.add("unban");

        if (args.length == 2) return Common.startingWith(args[1], arguments.stream());
        if (args.length != 3 || arguments.isEmpty()) return new ArrayList<>();

        final Stream<String> names = Bukkit.getOnlinePlayers().stream().map(Player::getName);
        // Unranked suggests every player, whatever is typed.
        return ranked ? Common.startingWith(args[2], names) : names.collect(Collectors.toCollection(ArrayList::new));
    }
}

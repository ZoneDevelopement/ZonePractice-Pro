package dev.nandi0813.practice.command.staff.arguments;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.Arrays;
import org.bukkit.entity.Player;

public final class ChatArg {

    private ChatArg() {}

    public static void run(Player player, String[] args) {
        if (!Common.checkPermission(player, "zpp.staffmode.chat", "COMMAND.STAFF.NO-PERMISSION")) return;

        if (!ConfigManager.getBoolean("CHAT.STAFF-CHAT.ENABLED")) {
            Common.sendLang(player, "COMMAND.STAFF.ARGUMENTS.CHAT.DISABLED");
            return;
        }

        if (args.length == 1) {
            Profile profile = ProfileManager.getInstance().getProfile(player);
            profile.setStaffChat(!profile.isStaffChat());

            if (profile.isStaffChat()) Common.sendLang(player, "COMMAND.STAFF.ARGUMENTS.CHAT.CHAT-ENABLED");
            else Common.sendLang(player, "COMMAND.STAFF.ARGUMENTS.CHAT.CHAT-DISABLED");
        } else {
            String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));

            PlayerUtil.sendStaffMessage(player, message);
        }
    }

    public static void run(String[] args) {
        if (!ConfigManager.getBoolean("CHAT.STAFF-CHAT.ENABLED")) {
            Common.sendConsoleMMMessage(LanguageManager.getString("COMMAND.STAFF.ARGUMENTS.CHAT.DISABLED"));
            return;
        }

        if (args.length == 1) Common.sendConsoleMMMessage("<red>Use: /staff chat <message>");
        else {
            String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));

            PlayerUtil.sendStaffMessage(null, message);
        }
    }
}

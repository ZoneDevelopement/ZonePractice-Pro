package dev.nandi0813.practice.util;

import dev.nandi0813.api.Enum.NameLocation;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.api.NameDecorationRegistryImpl;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.group.Group;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class ChatFormatUtil {

    private ChatFormatUtil() {}

    private static String normalizeStaticSpacing(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        return text.replaceAll(" {2,}", " ");
    }

    public static String buildPartyChatMessage(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);

        String playerName = profile != null
                ? ZonePractice.getMiniMessage()
                        .serialize(NameDecorationRegistryImpl.getInstance()
                                .decorate(
                                        player,
                                        NameLocation.CHAT,
                                        NameFormatUtil.resolveFullName(profile, player.getName())))
                : player.getName();

        return normalizeStaticSpacing(
                LanguageManager.getString("GENERAL-CHAT.PARTY-CHAT").replace("%%player%%", playerName));
    }

    public static String buildStaffChatMessage(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);

        String playerName = profile != null
                ? ZonePractice.getMiniMessage()
                        .serialize(NameDecorationRegistryImpl.getInstance()
                                .decorate(
                                        player,
                                        NameLocation.CHAT,
                                        NameFormatUtil.resolveFullName(profile, player.getName())))
                : player.getName();

        return normalizeStaticSpacing(
                LanguageManager.getString("GENERAL-CHAT.STAFF-CHAT").replace("%%player%%", playerName));
    }

    public static String buildServerChatMessage(Profile profile, Player player) {
        String format;

        if (ConfigManager.getBoolean("PLAYER.GROUP-CHAT.ENABLED")) {
            Group group = profile.getGroup();

            if (group != null && group.getChatFormat() != null) {
                format = group.getChatFormat();
            } else {
                format = LanguageManager.getString("GENERAL-CHAT.SERVER-CHAT");
            }
        } else {
            format = LanguageManager.getString("GENERAL-CHAT.SERVER-CHAT");
        }

        String decoratedPlayer = ZonePractice.getMiniMessage()
                .serialize(NameDecorationRegistryImpl.getInstance()
                        .decorate(
                                player, NameLocation.CHAT, NameFormatUtil.resolveFullName(profile, player.getName())));

        return normalizeStaticSpacing(format.replace("%%player%%", decoratedPlayer));
    }

    public static List<Player> getStaffRecipients() {
        List<Player> staff = new ArrayList<>();

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.hasPermission("zpp.staffmode.chat")) {
                staff.add(online);
            }
        }

        return staff;
    }
}

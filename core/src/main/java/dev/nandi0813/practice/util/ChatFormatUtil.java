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
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class ChatFormatUtil {

    private static final String MESSAGE_PLACEHOLDER = "<zpp-message>";

    private ChatFormatUtil() {}

    /**
     * Parses the format for one viewer (PlaceholderAPI applied when enabled) and inserts the message
     * as literal text where %%message%% / %message% stands, so the message itself is never parsed.
     *
     * @param viewer the receiver of the message, null for non-player viewers
     */
    public static Component renderMessage(Player viewer, String format, String message) {
        if (format == null) return Component.empty();
        if (message == null) message = "";

        String prepared = format.replace("%%message%%", MESSAGE_PLACEHOLDER).replace("%message%", MESSAGE_PLACEHOLDER);

        Component component = viewer != null
                ? PAPIUtil.runThroughFormat(viewer, prepared)
                : ZonePractice.getMiniMessage().deserialize(StringUtil.legacyToMiniMessage(prepared));

        return component.replaceText(TextReplacementConfig.builder()
                .matchLiteral(MESSAGE_PLACEHOLDER)
                .replacement(Component.text(message))
                .build());
    }

    public static void sendMessage(Player receiver, String format, String message) {
        if (format == null) return;

        Common.send(receiver, renderMessage(receiver, format, message));
    }

    /** Sends the language format with %sender%/%receiver% filled in and the message inserted as literal text. */
    public static void sendPrivateMessage(Player receiver, String key, Player sender, Player target, String message) {
        String format = LanguageManager.getString(key);
        if (format == null) return;

        sendMessage(
                receiver,
                format.replace("%sender%", sender.getName()).replace("%receiver%", target.getName()),
                message);
    }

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

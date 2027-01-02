package dev.nandi0813.practice.command.event.arguments;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.events.duel.brackets.BracketsData;
import dev.nandi0813.practice.manager.fight.event.events.duel.sumo.SumoData;
import dev.nandi0813.practice.manager.fight.event.events.ffa.lms.LMSData;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.juggernaut.JuggernautData;
import dev.nandi0813.practice.manager.fight.event.interfaces.EventData;
import dev.nandi0813.practice.manager.fight.event.util.EventUtil;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.KitData;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

/** {@code /event <type> enable|disable|setkit|help} for every event type. */
public final class EventSetupArg {

    private EventSetupArg() {}

    public static void run(Player player, EventType type, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.setup", "COMMAND.EVENT.NO-PERMISSION")) return;

        String path = "COMMAND.EVENT.ARGUMENTS." + type.name() + ".";
        if (EventManager.getInstance().isEventLive(type)) {
            Common.sendLang(player, path + "EVENT-LIVE");
            return;
        }

        EventData data = EventManager.getInstance().getEventData().get(type);
        String action = args.length == 2 ? args[1] : "";
        if (action.equalsIgnoreCase("enable")) {
            if (!data.isEnabled()) EventUtil.changeStatus(data, player);
            else Common.sendLang(player, path + "EVENT-ALREADY-ENABLED");
        } else if (action.equalsIgnoreCase("disable")) {
            if (data.isEnabled()) EventUtil.changeStatus(data, player);
            else Common.sendLang(player, path + "EVENT-ALREADY-DISABLED");
        } else if (action.equalsIgnoreCase("help") || !hasKit(data)) {
            sendHelp(player, path, label, args[0]);
        } else if (data.isEnabled()) {
            Common.sendLang(player, path + "CANT-EDIT");
        } else if (data instanceof JuggernautData juggernaut) {
            if (args.length == 3 && args[1].equalsIgnoreCase("setkit"))
                setJuggernautKit(player, juggernaut, path, label, args);
            else sendHelp(player, path, label, args[0]);
        } else if (action.equalsIgnoreCase("setkit")) {
            kitOf(data).setKitData(player, true);
            Common.sendLang(player, path + "KIT-SET");
        } else {
            sendHelp(player, path, label, args[0]);
        }
    }

    private static void setJuggernautKit(Player player, JuggernautData data, String path, String label, String[] args) {
        if (args[2].equalsIgnoreCase("juggernaut")) {
            data.getJuggernautKitData().setKitData(player, true);
            Common.sendLang(player, path + "JUGGERNAUT-KIT-SET");
        } else if (args[2].equalsIgnoreCase("players")) {
            data.getPlayerKitData().setKitData(player, true);
            Common.sendLang(player, path + "PLAYERS-KIT-SET");
        } else {
            Common.sendLang(player, path + "KIT-COMMAND-HELP", "%label%", label, "%label2%", args[0]);
        }
    }

    private static boolean hasKit(EventData data) {
        return data instanceof JuggernautData || kitOf(data) != null;
    }

    private static KitData kitOf(EventData data) {
        return switch (data) {
            case LMSData lms -> lms.getKitData();
            case BracketsData brackets -> brackets.getKitData();
            case SumoData sumo -> sumo.getKitData();
            default -> null;
        };
    }

    private static void sendHelp(Player player, String path, String label, String label2) {
        for (String line : LanguageManager.getList(path + "COMMAND-HELP"))
            Common.sendMMMessage(player, line.replace("%label%", label).replace("%label2%", label2));
    }

    public static List<String> tabComplete(Player player, EventType type, String[] args) {
        if (!player.hasPermission("zpp.setup")) return new ArrayList<>();

        List<String> arguments = List.of();
        if (args.length == 2) {
            arguments = hasKit(EventManager.getInstance().getEventData().get(type))
                    ? List.of("enable", "disable", "setkit")
                    : List.of("enable", "disable");
        } else if (args.length == 3 && type == EventType.JUGGERNAUT && args[1].equalsIgnoreCase("setkit")) {
            arguments = List.of("juggernaut", "players");
        }
        return StringUtil.copyPartialMatches(args[args.length - 1], arguments, new ArrayList<>());
    }
}

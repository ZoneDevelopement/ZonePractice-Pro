package dev.nandi0813.practice.command.staff.arguments;

import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import org.bukkit.entity.Player;

public final class EnableArg {

    private EnableArg() {}

    public static void run(Player player, String label, String[] args) {
        if (!Common.checkPermission(player, "zpp.staff", "COMMAND.STAFF.NO-PERMISSION")) return;

        if (args.length != 1) {
            Common.sendLang(player, "COMMAND.STAFF.ARGUMENTS.ENABLE.COMMAND-HELP", "%label%", label);
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (!profile.getStatus().equals(ProfileStatus.LOBBY)) {
            Common.sendLang(player, "COMMAND.STAFF.ARGUMENTS.ENABLE.ONLY-IN-LOBBY");
            return;
        }

        profile.setStaffMode(true);
        InventoryManager.getInstance().setLobbyInventory(player, false);
        PlayerHider.getInstance().toggleStaffVisibility(player);
    }
}

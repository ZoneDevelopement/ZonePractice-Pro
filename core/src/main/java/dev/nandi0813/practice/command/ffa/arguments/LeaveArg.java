package dev.nandi0813.practice.command.ffa.arguments;

import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.util.Common;
import org.bukkit.entity.Player;

public final class LeaveArg {

    private LeaveArg() {}

    public static void run(Player player) {
        // First check if player is in an FFA as a participant
        FFA ffa = FFAManager.getInstance().getFFAByPlayer(player);

        if (ffa != null) {
            if (ffa.isFfaLeaveBlocked() && ffa.isFfaInCombat(player)) {
                Common.sendLang(player, "FFA.COMMAND.LEAVE.IN-COMBAT");
                return;
            }

            ffa.removePlayer(player);
            return;
        }

        // Then check if player is waiting to join an FFA
        FFA joiningFfa = FFAManager.getInstance().getFFAByJoiningPlayer(player);
        if (joiningFfa != null) {
            joiningFfa.cancelJoin(player);
            return;
        }

        // Then check if player is spectating an FFA
        FFA spectatingFfa = FFAManager.getInstance().getFFABySpectator(player);
        if (spectatingFfa != null) {
            spectatingFfa.removeSpectator(player);
            return;
        }

        // Player is not in any FFA
        Common.sendLang(player, "FFA.COMMAND.LEAVE.NOT-IN-FFA");
    }
}

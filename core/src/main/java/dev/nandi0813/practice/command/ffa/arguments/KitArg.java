package dev.nandi0813.practice.command.ffa.arguments;

import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.util.Common;
import org.bukkit.entity.Player;

public final class KitArg {

    private KitArg() {}

    public static void run(Player player) {
        FFA ffa = FFAManager.getInstance().getFFAByPlayer(player);
        if (ffa == null) {
            Common.sendLang(player, "FFA.COMMAND.KIT.NOT-IN-FFA");
            return;
        }

        if (ffa.isFfaKitBlocked() && ffa.isFfaInCombat(player)) {
            Common.sendLang(player, "FFA.COMMAND.KIT.IN-COMBAT");
            return;
        }

        ffa.getLadderSelectorGui().update();
        ffa.getLadderSelectorGui().open(player);
    }
}

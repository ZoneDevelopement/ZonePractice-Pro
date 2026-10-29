package dev.nandi0813.practice.manager.fight.ffa;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.ffa.game.FFAArenaSelectorGui;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.bukkit.entity.Player;

@Getter
public class FFAManager {

    private static FFAManager instance;

    public static FFAManager getInstance() {
        if (instance == null) instance = new FFAManager();
        return instance;
    }

    private final FFAArenaSelectorGui arenaSelectorGui;

    private FFAManager() {
        this.arenaSelectorGui = new FFAArenaSelectorGui();
        GUIManager.getInstance().addGUI(this.arenaSelectorGui);
    }

    public List<FFA> getOpenFFAs() {
        List<FFA> ffas = new ArrayList<>();
        for (FFAArena ffaArena : ArenaManager.getInstance().getFFAArenas())
            if (ffaArena.getFfa().isOpen()) ffas.add(ffaArena.getFfa());
        return ffas;
    }

    public void endFFAs() {
        for (FFAArena ffaArena : ArenaManager.getInstance().getFFAArenas())
            ffaArena.getFfa().close("");
    }

    public FFA getFFAByPlayer(Player player) {
        for (FFAArena ffaArena : ArenaManager.getInstance().getFFAArenas()) {
            FFA ffa = ffaArena.getFfa();
            if (ffa.getPlayers().containsKey(player)) {
                return ffa;
            }

            // Fallback for stale Player-object map keys.
            for (Player ffaPlayer : ffa.getPlayers().keySet()) {
                if (player.getUniqueId().equals(ffaPlayer.getUniqueId())) {
                    return ffa;
                }
            }
        }
        return null;
    }

    /** The FFA a player asked to join and is still waiting for, or null. */
    public FFA getFFAByJoiningPlayer(Player player) {
        for (FFAArena ffaArena : ArenaManager.getInstance().getFFAArenas())
            if (ffaArena.getFfa().isJoining(player)) return ffaArena.getFfa();
        return null;
    }

    public FFA getFFABySpectator(Player player) {
        Spectatable spectatable = SpectatorManager.getInstance().getSpectators().get(player);
        if (spectatable instanceof FFA) return (FFA) spectatable;
        else return null;
    }
}

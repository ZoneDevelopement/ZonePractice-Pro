package dev.nandi0813.practice.manager.fight.border;

import dev.nandi0813.practice.util.Cuboid;
import java.util.Collection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public interface BorderHost {

    /** Area the border is centred on; the border starts at its larger horizontal side. */
    @Nullable Cuboid getBorderArea();

    /** Players damaged while outside the border. */
    Collection<Player> getBorderTargets();

    /** Players who see the border. It blocks their movement client-side, so hosts should leave spectators out. */
    Collection<Player> getBorderViewers();
}

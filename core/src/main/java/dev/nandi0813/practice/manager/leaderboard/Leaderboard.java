package dev.nandi0813.practice.manager.leaderboard;

import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.leaderboard.types.LbMainType;
import dev.nandi0813.practice.manager.leaderboard.types.LbSecondaryType;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.OfflinePlayer;

@Getter
public class Leaderboard {

    private final LbMainType mainType;
    private final LbSecondaryType secondaryType;

    private final NormalLadder ladder;

    private Map<OfflinePlayer, Integer> list;

    // 1-based position per player, taken from the list's iteration order
    private Map<UUID, Integer> positions;

    @Setter
    private boolean isUpdating;

    public Leaderboard(
            LbMainType mainType, LbSecondaryType secondaryType, NormalLadder ladder, Map<OfflinePlayer, Integer> list) {
        this.mainType = mainType;
        this.secondaryType = secondaryType;

        this.ladder = ladder;
        setList(list);
    }

    public void setList(Map<OfflinePlayer, Integer> list) {
        this.list = list;

        Map<UUID, Integer> newPositions = new HashMap<>();
        int position = 1;
        for (OfflinePlayer player : list.keySet()) {
            newPositions.put(player.getUniqueId(), position++);
        }
        this.positions = newPositions;
    }

    public int positionOf(UUID uuid) {
        return positions.getOrDefault(uuid, 0);
    }

    public boolean isEmpty() {
        return list.isEmpty();
    }
}

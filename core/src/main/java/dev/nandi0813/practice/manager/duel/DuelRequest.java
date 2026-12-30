package dev.nandi0813.practice.manager.duel;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.util.ArenaPicker;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.util.PlayerUtil;
import dev.nandi0813.practice.manager.gui.guis.selectors.DuelSettingsGui;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.util.LadderUtil;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;

@Getter
@Setter
public class DuelRequest {

    private Player sender;
    private Player target;
    private Ladder ladder;
    private Arena arena;
    private List<Arena> selectedArenas;
    private int rounds;
    private DuelSettings duelSettings = DuelSettings.empty();
    private final Runnable expireHandler;

    public DuelRequest(Player sender, Player target, Ladder ladder, Arena arena, int rounds) {
        this(sender, target, ladder, arena, rounds, null);
    }

    public DuelRequest(Player sender, Player target, Ladder ladder, Arena arena, int rounds, Runnable expireHandler) {
        this.sender = sender;
        this.target = target;
        this.ladder = ladder;
        this.arena = arena;
        this.selectedArenas = arena == null ? List.of() : List.of(arena);
        this.rounds = rounds;
        this.expireHandler = expireHandler;
    }

    public static DuelRequest withArenaPool(
            Player sender, Player target, Ladder ladder, List<Arena> selectedArenas, int rounds) {
        List<Arena> cleaned = selectedArenas == null
                ? List.of()
                : selectedArenas.stream().filter(Objects::nonNull).distinct().toList();
        Arena single = cleaned.size() == 1 ? cleaned.getFirst() : null;
        DuelRequest request = new DuelRequest(sender, target, ladder, single, rounds, null);
        request.selectedArenas = cleaned;
        return request;
    }

    public static String formatFilteredArenaName(List<Arena> arenas) {
        String joined = arenas.stream().map(Arena::getDisplayName).collect(Collectors.joining(", "));
        return LanguageManager.getString("COMMAND.DUEL.REQUEST-MESSAGE.FILTERED-RANDOM-ARENA-NAME")
                .replace("%count%", String.valueOf(arenas.size()))
                .replace("%arenas%", joined);
    }

    String formatArenaDisplayName() {
        if (arena != null) return arena.getDisplayName();
        if (selectedArenas.size() > 1) return formatFilteredArenaName(selectedArenas);
        return LanguageManager.getString("COMMAND.DUEL.REQUEST-MESSAGE.RANDOM-ARENA-NAME");
    }

    public void setDuelSettings(DuelSettings duelSettings) {
        this.duelSettings = duelSettings == null ? DuelSettings.empty() : duelSettings.copy();
    }

    public String formatModifiedSettingsSummary() {
        List<DuelSettingType> modified = duelSettings.getModifiedSettings(ladder, arena, MatchType.DUEL);
        if (modified.isEmpty()) return "";
        return modified.stream()
                .map(type -> DuelSettingsGui.getSettingDisplayName(type)
                        + ": "
                        + duelSettings.formatValue(type, ladder, arena, MatchType.DUEL))
                .collect(Collectors.joining(", "));
    }

    public void sendRequest() {
        String arenaName = formatArenaDisplayName();
        String customSummary = formatModifiedSettingsSummary();
        String customLine = customSummary.isEmpty()
                ? null
                : LanguageManager.getString("COMMAND.DUEL.REQUEST-MESSAGE.CUSTOM-SETTINGS")
                        .replace("%settings%", customSummary);

        for (String line : LanguageManager.getList("COMMAND.DUEL.REQUEST-MESSAGE.SENDER")) {
            Common.sendMMMessage(
                    sender,
                    line.replace("%ladder%", ladder.getDisplayName())
                            .replace("%arena%", arenaName)
                            .replace("%rounds%", String.valueOf(rounds))
                            .replace("%target%", target.getName())
                            .replace("%targetPing%", String.valueOf(PlayerUtil.getPing(target))));
        }
        if (customLine != null && !customLine.isBlank()) Common.sendMMMessage(sender, customLine);

        for (String line : LanguageManager.getList("COMMAND.DUEL.REQUEST-MESSAGE.TARGET")) {
            Common.sendMMMessage(
                    target,
                    line.replace("%ladder%", ladder.getDisplayName())
                            .replace("%arena%", arenaName)
                            .replace("%rounds%", String.valueOf(rounds))
                            .replace("%sender%", sender.getName())
                            .replace("%senderPing%", String.valueOf(PlayerUtil.getPing(sender))));
        }
        if (customLine != null && !customLine.isBlank()) Common.sendMMMessage(target, customLine);
    }

    public void acceptRequest() {
        DuelManager.getInstance().getRequests().get(target).remove(this);

        boolean playerSelected;
        Arena arena;
        if (this.getArena() != null) {
            playerSelected = true;
            arena = this.getArena();

            if (arena.getAvailableArena(ladder) == null) {
                Common.sendLang(
                        sender,
                        "COMMAND.DUEL.ARENA-BUSY",
                        "%arena%",
                        this.getArena().getDisplayName());
                arena = LadderUtil.getAvailableArena(ladder);
                playerSelected = false;
            }
        } else if (this.selectedArenas.size() > 1) {
            arena = pickAvailableFromPool(this.selectedArenas, ladder);
            if (arena != null) {
                playerSelected = true;
            } else {
                String joined =
                        this.selectedArenas.stream().map(Arena::getDisplayName).collect(Collectors.joining(", "));
                Common.sendLang(sender, "COMMAND.DUEL.FILTERED-ARENAS-BUSY", "%arenas%", joined);
                arena = LadderUtil.getAvailableArena(ladder);
                playerSelected = false;
            }
        } else {
            playerSelected = false;
            arena = LadderUtil.getAvailableArena(ladder);
        }

        if (arena != null) {
            Duel duel = new Duel(ladder, arena, Arrays.asList(sender, target), false, rounds);
            duel.setPlayerSelectedArena(playerSelected);
            duel.setDuelSettings(this.duelSettings);
            duel.startMatch();
        } else {
            Common.sendLang(sender, "COMMAND.DUEL.NO-AVAILABLE-ARENA");
            Common.sendLang(target, "COMMAND.DUEL.NO-AVAILABLE-ARENA");
        }
    }

    static Arena pickAvailableFromPool(List<Arena> pool, Ladder ladder) {
        List<Arena> available = new ArrayList<>();
        for (Arena candidate : pool) {
            if (candidate == null || !candidate.isEnabled() || candidate.isFrozen()) continue;
            if (candidate.getAvailableArena(ladder) != null) available.add(candidate);
        }
        return ArenaPicker.pick(ladder, available, ThreadLocalRandom.current());
    }

    public void handleExpiry() {
        if (expireHandler != null) {
            expireHandler.run();
        }
    }
}

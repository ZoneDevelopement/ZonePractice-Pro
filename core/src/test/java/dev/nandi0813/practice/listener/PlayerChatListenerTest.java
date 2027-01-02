package dev.nandi0813.practice.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.HashSet;
import java.util.Set;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class PlayerChatListenerTest extends PluginTestBase {

    private static Set<Player> playersWhoSee(Player sender) {
        Set<Audience> viewers = new HashSet<>(server.getOnlinePlayers());
        Component text = Component.text("hi");
        new PlayerChatListener()
                .onPlayerChat(new AsyncChatEvent(
                        false,
                        sender,
                        viewers,
                        ChatRenderer.defaultRenderer(),
                        text,
                        text,
                        SignedMessage.system("hi", text)));
        Set<Player> players = new HashSet<>();
        for (Audience viewer : viewers) if (viewer instanceof Player player) players.add(player);
        return players;
    }

    @Test
    void onlyFightersWhoTurnedItOnSeeTheirOwnSpectators() {
        NormalLadder ladder = Fixtures.ladder("ChatSword", LadderType.BASIC, WeightClassType.UNRANKED);
        Fixtures.arena("ChatArena", ladder);
        PlayerMock a = join("ChatA");
        PlayerMock b = join("ChatB");
        PlayerMock spectator = join("ChatSpec");
        PlayerMock lobby = join("ChatLobby");
        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(() -> MatchManager.getInstance().getPlayerMatches().containsKey(a), 200, "match start");
        Match match = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> match.getStatus() == MatchStatus.LIVE, 300, "match live");
        match.addSpectator(spectator, null, false, false);

        assertEquals(Set.of(spectator, lobby), playersWhoSee(spectator));

        ProfileManager.getInstance().getProfile(a).setSpectatorMessages(true);
        assertEquals(Set.of(a, spectator, lobby), playersWhoSee(spectator));
        assertEquals(Set.of(spectator, lobby), playersWhoSee(lobby));
        assertEquals(Set.of(a, b, spectator), playersWhoSee(a));

        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(match), 400, "match end");
        quit(a);
        quit(b);
        quit(spectator);
        quit(lobby);
    }
}

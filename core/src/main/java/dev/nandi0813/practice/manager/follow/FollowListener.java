package dev.nandi0813.practice.manager.follow;

import dev.nandi0813.api.Event.Match.MatchStartEvent;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public class FollowListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMatchStart(MatchStartEvent e) {
        Match match = (Match) e.getMatch();
        List<Player> fighters = new ArrayList<>(match.getPlayers());

        // Delayed so the followers don't join the match while the start countdown is still running.
        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> {
                            if (match.getStatus() == MatchStatus.END || match.getStatus() == MatchStatus.OVER) return;

                            for (Player fighter : fighters) {
                                for (UUID followerUuid :
                                        FollowManager.getInstance().getFollowers(fighter.getUniqueId())) {
                                    Player follower = Bukkit.getPlayer(followerUuid);
                                    if (follower == null || !follower.isOnline()) continue;

                                    Profile profile =
                                            ProfileManager.getInstance().getProfile(follower);
                                    if (profile == null
                                            || profile.getStatus() != ProfileStatus.LOBBY
                                            || profile.isParty()) continue;

                                    match.addSpectator(follower, fighter, true, true);
                                }
                            }
                        },
                        20L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        FollowManager.getInstance().unfollow(e.getPlayer().getUniqueId());
    }
}

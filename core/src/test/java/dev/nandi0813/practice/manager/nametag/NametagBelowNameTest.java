package dev.nandi0813.practice.manager.nametag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.util.PermanentConfig;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Team;
import org.junit.jupiter.api.Test;

final class NametagBelowNameTest extends PluginTestBase {

    private static final String HIDE_TEAM_NAME = "zpp_hidden_nametag";

    @Test
    void unchangedLineIsNotResent() {
        assumeTrue(PermanentConfig.NAMETAG_MANAGEMENT_ENABLED);
        Player player = join("BelowNameSame");
        NametagManager manager = NametagManager.getInstance();
        try {
            manager.initForUser(player);
            manager.setBelowNameLine(player, Component.text("10"));
            // updateNametag rewrites the tab list name, so the marker survives only when nothing was re-sent.
            player.playerListName(Component.text("marker"));

            manager.setBelowNameLine(player, Component.text("10"));
            assertEquals(Component.text("marker"), player.playerListName());

            manager.setBelowNameLine(player, Component.text("9"));
            assertNotEquals(Component.text("marker"), player.playerListName());
        } finally {
            manager.cleanUpForUser(player);
        }
    }

    @Test
    void hideTeamSetUpOnRepeatedUpdates() {
        assumeTrue(PermanentConfig.NAMETAG_MANAGEMENT_ENABLED);
        Player player = join("BelowNameHide");
        NametagManager manager = NametagManager.getInstance();
        try {
            manager.updateNametag(player);
            manager.updateNametag(player);

            Team team = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(HIDE_TEAM_NAME);
            assertNotNull(team);
            assertEquals(Team.OptionStatus.NEVER, team.getOption(Team.Option.NAME_TAG_VISIBILITY));
            assertEquals(Team.OptionStatus.NEVER, team.getOption(Team.Option.COLLISION_RULE));
            assertFalse(team.canSeeFriendlyInvisibles());
            assertTrue(team.hasEntry(player.getName()));
        } finally {
            manager.cleanUpForUser(player);
        }
    }
}

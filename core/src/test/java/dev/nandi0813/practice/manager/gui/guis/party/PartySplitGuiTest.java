package dev.nandi0813.practice.manager.gui.guis.party;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class PartySplitGuiTest extends PluginTestBase {

    @SuppressWarnings("unchecked")
    private static Map<Player, TeamEnum> assignments(PartySplitGui gui) throws ReflectiveOperationException {
        Field field = PartySplitGui.class.getDeclaredField("assignments");
        field.setAccessible(true);
        return (Map<Player, TeamEnum>) field.get(gui);
    }

    @Test
    void unassignedMembersFillTeamOneFirstInPartyOrder() throws ReflectiveOperationException {
        PlayerMock l = join("PsgL1");
        PlayerMock m1 = join("PsgM1");
        PlayerMock m2 = join("PsgM2");
        PlayerMock m3 = join("PsgM3");
        l.addAttachment(plugin, "zpp.party.create", true);
        l.performCommand("party create");
        Party party = PartyManager.getInstance().getParty(l);
        assertNotNull(party, "party created");
        for (PlayerMock member : List.of(m1, m2, m3)) {
            l.performCommand("party invite " + member.getName());
            member.performCommand("party accept " + l.getName());
        }

        PartySplitGui gui = new PartySplitGui(party, null, null, 1, null);
        gui.assignUnassignedMembers();

        Map<Player, TeamEnum> assigned = assignments(gui);
        List<Player> members = party.getMembers();
        assertEquals(TeamEnum.TEAM1, assigned.get(members.get(0)), "first member in team 1");
        assertEquals(TeamEnum.TEAM1, assigned.get(members.get(1)), "second member in team 1");
        assertEquals(TeamEnum.TEAM2, assigned.get(members.get(2)), "third member in team 2");
        assertEquals(TeamEnum.TEAM2, assigned.get(members.get(3)), "fourth member in team 2");

        quit(m3);
        quit(m2);
        quit(m1);
        quit(l);
    }
}

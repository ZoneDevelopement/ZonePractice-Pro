package dev.nandi0813.practice.manager.party;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partysplit.PartySplit;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class PartyTest extends PluginTestBase {

    private static NormalLadder ladder;
    private static Arena arena;

    @BeforeAll
    static void setUpLadderAndArena() {
        ladder = Fixtures.ladder("PtyLadder", LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.getMatchTypes().add(MatchType.PARTY_SPLIT);
        arena = Fixtures.arena("PtyArena", ladder);
    }

    private static Party getParty(PlayerMock player) {
        return PartyManager.getInstance().getParty(player);
    }

    private static Profile profile(PlayerMock player) {
        return ProfileManager.getInstance().getProfile(player);
    }

    private static PlayerMock leader(String name) {
        PlayerMock p = join(name);
        p.addAttachment(plugin, "zpp.party.create", true);
        p.performCommand("party create");
        assertNotNull(PartyManager.getInstance().getParty(p), "party created");
        return p;
    }

    private static void joinParty(PlayerMock leader, PlayerMock member) {
        leader.performCommand("party invite " + member.getName());
        member.performCommand("party accept " + leader.getName());
    }

    @Test
    void inviteAndAcceptJoinsTheParty() {
        PlayerMock l = leader("PtyL1");
        PlayerMock m = join("PtyM1");
        joinParty(l, m);
        Party party = getParty(l);
        assertSame(party, getParty(m));
        assertTrue(profile(m).isParty());
        assertFalse(party.getInvites().containsKey(m));
        quit(m);
        quit(l);
    }

    @Test
    void acceptWithoutInviteIsRejected() {
        PlayerMock l = leader("PtyL2");
        PlayerMock m = join("PtyM2");
        m.performCommand("party accept PtyL2");
        assertNull(getParty(m));
        quit(m);
        quit(l);
    }

    @Test
    void reinviteWithinCooldownIsNotSentAgain() {
        PlayerMock l = leader("PtyL3");
        PlayerMock m = join("PtyM3");
        l.performCommand("party invite PtyM3");
        messages(m);
        l.performCommand("party invite PtyM3");
        assertTrue(messages(m).isEmpty(), "second invite within cooldown must not reach the target");
        quit(m);
        quit(l);
    }

    @Test
    void kickRemovesTheMemberAndTheOldInviteCannotBeReused() {
        PlayerMock l = leader("PtyL4");
        PlayerMock m = join("PtyM4");
        joinParty(l, m);
        l.performCommand("party kick PtyM4");
        assertNull(getParty(m));
        assertFalse(profile(m).isParty());
        m.performCommand("party accept PtyL4");
        assertNull(getParty(m));
        quit(m);
        quit(l);
    }

    @Test
    void leaveRemovesTheMember() {
        PlayerMock l = leader("PtyL5");
        PlayerMock m = join("PtyM5");
        joinParty(l, m);
        m.performCommand("party leave");
        assertNull(getParty(m));
        assertFalse(getParty(l).getMembers().contains(m));
        quit(m);
        quit(l);
    }

    @Test
    void leaderCanBeTransferred() {
        PlayerMock l = leader("PtyL6");
        PlayerMock m = join("PtyM6");
        joinParty(l, m);
        l.performCommand("party leader PtyM6");
        assertEquals(m, getParty(l).getLeader());
        quit(m);
        quit(l);
    }

    @Test
    void leaderQuitDisbandsTheParty() {
        PlayerMock l = leader("PtyL7");
        PlayerMock m = join("PtyM7");
        joinParty(l, m);
        Party party = getParty(l);
        quit(l);
        assertNull(getParty(m));
        assertFalse(profile(m).isParty());
        assertFalse(PartyManager.getInstance().getParties().contains(party));
        quit(m);
    }

    @Test
    void broadcastMessageShowsMemberCountAndLimit() {
        PlayerMock l = leader("PtyBc1");
        Party party = getParty(l);
        String msg = BroadcastTask.formatMessage(party);
        assertTrue(msg.contains("(1/" + party.getMaxPlayerLimit() + ")"));
        assertFalse(msg.contains("%memberSize%"));
        assertFalse(msg.contains("%maxPlayerLimit%"));
        quit(l);
    }

    @Test
    void broadcastIsSentTheConfiguredNumberOfTimes() {
        PlayerMock l = leader("PtyBc2");
        PlayerMock reader = join("PtyBc3");
        int times = ConfigManager.getInt("PARTY.BROADCAST-TIMES");
        messages(reader);
        getParty(l).getBroadcastTask().begin();
        tick((times + 2) * ConfigManager.getInt("PARTY.PUBLIC-BROADCAST-TIME") * 20);
        assertEquals(
                times,
                messages(reader).stream().filter(m -> m.contains("PtyBc2")).count());
        quit(reader);
        quit(l);
    }

    @Test
    void memberQuitLeavesTheParty() {
        PlayerMock l = leader("PtyL8");
        PlayerMock m = join("PtyM8");
        joinParty(l, m);
        quit(m);
        assertFalse(getParty(l).getMembers().contains(m));
        quit(l);
    }

    @Test
    void leaderLeavingDuringAMatchPassesTheLeadAndKeepsTheMatch() {
        PlayerMock l = leader("PtyL9");
        PlayerMock m = join("PtyM9");
        PlayerMock n = join("PtyM10");
        joinParty(l, m);
        joinParty(l, n);
        Party party = getParty(l);
        PartySplit match = new PartySplit(
                ladder, arena, party, 1, Map.of(TeamEnum.TEAM1, List.<Player>of(l, m), TeamEnum.TEAM2, List.of(n)));
        party.setMatch(match);
        match.startMatch();
        tickUntil(() -> match.getStatus() == MatchStatus.LIVE, 300, "match live");

        party.removeMember(l, false);

        assertTrue(PartyManager.getInstance().getParties().contains(party), "party survives the leader leaving");
        assertEquals(m, party.getLeader(), "next member in join order leads the party");
        assertTrue(MatchManager.getInstance().getLiveMatches().contains(match), "match keeps running");

        match.endMatch();
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(match), 600, "match ended");
        quit(l);
        quit(m);
        quit(n);
    }

    @Test
    void inviteToAFullPartyIsRejected() {
        PlayerMock l = leader("PtyFullL");
        Party party = getParty(l);
        List<PlayerMock> members = new ArrayList<>();
        for (int i = 1; i < party.getMaxPlayerLimit(); i++) {
            PlayerMock m = join("PtyFullM" + i);
            joinParty(l, m);
            members.add(m);
        }
        PlayerMock extra = join("PtyFullX");

        l.performCommand("party invite PtyFullX");

        assertFalse(party.getInvites().containsKey(extra), "no invite stored for a full party");
        assertTrue(messages(extra).isEmpty(), "full party invite must not reach the target");
        for (PlayerMock m : members) quit(m);
        quit(extra);
        quit(l);
    }

    @Test
    void inviteWithoutPartyCreatesPartyAndInvites() {
        PlayerMock s = join("PtyNoP1");
        PlayerMock t = join("PtyNoT1");
        s.addAttachment(plugin, "zpp.party.create", true);
        s.performCommand("party invite PtyNoT1");
        assertNotNull(getParty(s), "party created by invite");
        assertTrue(getParty(s).getInvites().containsKey(t));
        quit(t);
        quit(s);
    }

    @Test
    void shorthandInvites() {
        PlayerMock s = join("PtyNoP2");
        PlayerMock t = join("PtyNoT2");
        s.addAttachment(plugin, "zpp.party.create", true);
        s.performCommand("party PtyNoT2");
        assertNotNull(getParty(s), "party created by shorthand invite");
        assertTrue(getParty(s).getInvites().containsKey(t));
        quit(t);
        quit(s);
    }

    @Test
    void inviteWithoutPartyToOfflinePlayerCreatesNoParty() {
        PlayerMock s = join("PtyNoP3");
        s.addAttachment(plugin, "zpp.party.create", true);
        s.performCommand("party invite Nobody123");
        assertNull(getParty(s));
        quit(s);
    }

    @Test
    void inviteWithoutPermissionCreatesNoParty() {
        PlayerMock s = join("PtyNoP4");
        PlayerMock t = join("PtyNoT4");
        s.performCommand("party invite PtyNoT4");
        assertNull(getParty(s));
        quit(t);
        quit(s);
    }

    @Test
    void leaderLeavingALobbyPartyStillDisbandsIt() {
        PlayerMock l = leader("PtyL10");
        PlayerMock m = join("PtyM11");
        joinParty(l, m);
        Party party = getParty(l);

        party.removeMember(l, false);

        assertFalse(PartyManager.getInstance().getParties().contains(party), "lobby party disbanded");
        assertNull(getParty(m));
        quit(m);
        quit(l);
    }
}

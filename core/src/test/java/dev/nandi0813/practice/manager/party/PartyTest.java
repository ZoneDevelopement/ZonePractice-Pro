package dev.nandi0813.practice.manager.party;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class PartyTest extends PluginTestBase {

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
    void memberQuitLeavesTheParty() {
        PlayerMock l = leader("PtyL8");
        PlayerMock m = join("PtyM8");
        joinParty(l, m);
        quit(m);
        assertFalse(getParty(l).getMembers().contains(m));
        quit(l);
    }
}

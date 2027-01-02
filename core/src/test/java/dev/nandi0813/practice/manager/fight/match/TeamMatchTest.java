package dev.nandi0813.practice.manager.fight.match;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import dev.nandi0813.practice.command.party.arguments.PartySurrenderArg;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.PlayersVsPlayers;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partysplit.PartySplit;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partyvsparty.PartyVsParty;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.nametag.NametagManager;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.StubPacketEvents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.entity.PotionSplashEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class TeamMatchTest extends PluginTestBase {

    static NormalLadder ladder;
    static Arena arena;

    @BeforeAll
    static void setUpLadderAndArena() {
        ladder = Fixtures.ladder("TSword", LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.getMatchTypes().add(MatchType.PARTY_SPLIT);
        ladder.getMatchTypes().add(MatchType.PARTY_VS_PARTY);
        arena = Fixtures.arena("TArena", ladder);
    }

    private static Party party(PlayerMock leader, PlayerMock... members) {
        leader.addAttachment(plugin, "zpp.party.create", true);
        leader.performCommand("party create");
        Party party = PartyManager.getInstance().getParty(leader);
        assertNotNull(party, "party created");
        for (PlayerMock member : members) {
            leader.performCommand("party invite " + member.getName());
            member.performCommand("party accept " + leader.getName());
        }
        return party;
    }

    private static Match beginSplit(Party party, List<Player> team1, List<Player> team2, int winsNeeded) {
        PartySplit match =
                new PartySplit(ladder, arena, party, winsNeeded, Map.of(TeamEnum.TEAM1, team1, TeamEnum.TEAM2, team2));
        party.setMatch(match);
        match.startMatch();
        return match;
    }

    private static Match startSplit(Party party, List<Player> team1, List<Player> team2, int winsNeeded) {
        Match match = beginSplit(party, team1, team2, winsNeeded);
        tickUntil(() -> match.getStatus() == MatchStatus.LIVE, 300, "match live");
        return match;
    }

    private static void killAll(PlayerMock killer, PlayerMock... victims) {
        for (PlayerMock victim : victims) victim.damage(1000, killer);
    }

    private static void awaitEnd(Match match) {
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(match), 600, "match end");
    }

    private static void quitAll(PlayerMock... players) {
        for (PlayerMock player : players) {
            if (player.isOnline()) quit(player);
        }
    }

    private static Component leftMessage(PlayerMock player) {
        Component message;
        while ((message = player.nextComponentMessage()) != null) {
            if (PlainTextComponentSerializer.plainText().serialize(message).contains("left the match")) return message;
        }
        return null;
    }

    private static boolean struck(Component component) {
        if (component.decoration(TextDecoration.STRIKETHROUGH) == TextDecoration.State.TRUE) return true;
        for (Component child : component.children()) {
            if (struck(child)) return true;
        }
        return false;
    }

    private static TextComponent nameComponent(Component component, String name) {
        if (component instanceof TextComponent text && text.content().contains(name)) return text;
        for (Component child : component.children()) {
            TextComponent found = nameComponent(child, name);
            if (found != null) return found;
        }
        return null;
    }

    private static boolean receivedStruckEntry(PlayerMock viewer, PlayerMock target) {
        for (StubPacketEvents.SentPacket sent : new ArrayList<>(StubPacketEvents.SENT)) {
            if (sent.receiver() != viewer || !(sent.packet() instanceof WrapperPlayServerPlayerInfoUpdate update)) {
                continue;
            }
            for (WrapperPlayServerPlayerInfoUpdate.PlayerInfo entry : update.getEntries()) {
                if (entry.getGameProfile().getUUID().equals(target.getUniqueId())
                        && entry.isListed()
                        && entry.getDisplayName() != null
                        && struck(entry.getDisplayName())) return true;
            }
        }
        return false;
    }

    @Test
    void teammatesCannotHurtEachOther() {
        PlayerMock a1 = join("TmA1");
        PlayerMock a2 = join("TmA2");
        PlayerMock b1 = join("TmB1");
        PlayerMock b2 = join("TmB2");
        Party party = party(a1, a2, b1, b2);
        Match m = startSplit(party, List.of(a1, a2), List.of(b1, b2), 1);

        a1.simulateDamage(4, a2);
        assertEquals(a1.getMaxHealth(), a1.getHealth(), "teammate hit ignored");

        b1.simulateDamage(4, a1);
        assertTrue(b1.getHealth() < b1.getMaxHealth(), "opponent hit lands");

        killAll(a1, b1, b2);
        awaitEnd(m);
        quitAll(a1, a2, b1, b2);
    }

    @Test
    void oneDeathKeepsTheRoundLive() {
        PlayerMock a1 = join("TmA6");
        PlayerMock a2 = join("TmA7");
        PlayerMock b1 = join("TmB6");
        PlayerMock b2 = join("TmB7");
        Party party = party(a1, a2, b1, b2);
        Match m = startSplit(party, List.of(a1, a2), List.of(b1, b2), 1);

        b1.damage(1000, a1);
        tick(5);
        assertEquals(MatchStatus.LIVE, m.getStatus(), "match still live");
        assertTrue(m.getCurrentStat(b1).isSet(), "b1 eliminated");
        assertFalse(m.getCurrentStat(b2).isSet(), "b2 still alive");

        killAll(a1, b2);
        awaitEnd(m);
        quitAll(a1, a2, b1, b2);
    }

    @Test
    void eliminatedPlayerIsStruckInTabListOnlyWhileTheMatchRuns() {
        PlayerMock a1 = join("TmA9");
        PlayerMock a2 = join("TmA10");
        PlayerMock b1 = join("TmB9");
        PlayerMock b2 = join("TmB10");
        Party party = party(a1, a2, b1, b2);
        Match m = startSplit(party, List.of(a1, a2), List.of(b1, b2), 1);
        assertFalse(struck(b1.playerListName()), "not struck before elimination");

        StubPacketEvents.SENT.clear();
        b1.damage(1000, a1);
        tick(5);
        assertEquals(MatchStatus.LIVE, m.getStatus(), "match still live");
        assertTrue(struck(b1.playerListName()), "eliminated b1 struck in tab list");
        assertTrue(receivedStruckEntry(a1, b1), "teammate a1 keeps eliminated b1 listed with a struck name");
        assertFalse(struck(b2.playerListName()), "b2 still alive, not struck");

        ConfigManager.getConfig().set("MATCH-SETTINGS.STRIKE-DEAD-PLAYERS-IN-TAB", false);
        try {
            NametagManager.getInstance().preserveTabListName(b1);
            assertFalse(struck(b1.playerListName()), "not struck when the option is off");
        } finally {
            ConfigManager.getConfig().set("MATCH-SETTINGS.STRIKE-DEAD-PLAYERS-IN-TAB", true);
        }

        killAll(a1, b2);
        awaitEnd(m);
        quitAll(a1, a2, b1, b2);
    }

    @Test
    void lastTeamAliveWins() {
        PlayerMock a1 = join("TmA8");
        PlayerMock a2 = join("TmA9");
        PlayerMock b1 = join("TmB8");
        PlayerMock b2 = join("TmB9");
        Party party = party(a1, a2, b1, b2);
        Match m = startSplit(party, List.of(a1, a2), List.of(b1, b2), 1);

        killAll(a1, b1, b2);
        awaitEnd(m);

        assertEquals(TeamEnum.TEAM1, m.getMatchWinner());
        for (PlayerMock p : List.of(a1, a2, b1, b2)) {
            assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(p), p.getName() + " unmatched");
            assertNotEquals(
                    ProfileStatus.MATCH,
                    ProfileManager.getInstance().getProfile(p).getStatus());
        }
        assertTrue(PartyManager.getInstance().getParties().contains(party), "party still exists");
        assertEquals(4, party.getMembers().size());
        quitAll(a1, a2, b1, b2);
    }

    @Test
    void quitOfTheLastOpponentEndsTheMatch() {
        PlayerMock a1 = join("TmA10");
        PlayerMock a2 = join("TmA11");
        PlayerMock b1 = join("TmB10");
        PlayerMock b2 = join("TmB11");
        Party party = party(a1, a2, b1, b2);
        Match m = startSplit(party, List.of(a1, a2), List.of(b1, b2), 1);

        b1.damage(1000, a1);
        quit(b2);
        awaitEnd(m);

        assertEquals(TeamEnum.TEAM1, m.getMatchWinner());
        quitAll(a1, a2, b1, b2);
    }

    @Test
    void leftMessageUsesTheLeaversTeamColor() {
        PlayerMock a1 = join("TmA12");
        PlayerMock a2 = join("TmA13");
        PlayerMock b1 = join("TmB12");
        PlayerMock b2 = join("TmB13");
        // a2 leads the party: quitting the leader would disband it and pull everyone out of the match.
        Party party = party(a2, a1, b1, b2);
        Match m = startSplit(party, List.of(a1, a2), List.of(b1, b2), 1);
        messages(b1);

        quit(a1);
        Component left = leftMessage(b1);
        assertNotNull(left, "left message reached the opponent");
        TextComponent named = nameComponent(left, "TmA12");
        assertNotNull(named, "leaver name in message");
        assertEquals(
                MiniMessage.miniMessage()
                        .deserialize(TeamEnum.TEAM1.getColorMM() + "x")
                        .color(),
                named.color());
        assertNotEquals(
                MiniMessage.miniMessage()
                        .deserialize(TeamEnum.TEAM2.getColorMM() + "x")
                        .color(),
                named.color());

        killAll(a2, b1, b2);
        awaitEnd(m);
        quitAll(a2, b1, b2);
    }

    @Test
    void secondRoundStartsWhenWinsNeededIsTwo() {
        PlayerMock a1 = join("TmA14");
        PlayerMock a2 = join("TmA15");
        PlayerMock b1 = join("TmB14");
        PlayerMock b2 = join("TmB15");
        Party party = party(a1, a2, b1, b2);
        Match m = startSplit(party, List.of(a1, a2), List.of(b1, b2), 2);

        killAll(a1, b1, b2);
        tick(5);
        assertTrue(MatchManager.getInstance().getLiveMatches().contains(m), "match not ended after one round");

        tickUntil(() -> m.getRounds().size() == 2, 1200, "second round created");
        tickUntil(() -> m.getCurrentRound().getRoundStatus() == RoundStatus.LIVE, 600, "second round live");
        assertEquals(MatchStatus.LIVE, m.getStatus());
        assertFalse(m.getCurrentStat(b1).isSet(), "b1 reset for the second round");

        killAll(a1, b1, b2);
        awaitEnd(m);
        assertEquals(TeamEnum.TEAM1, m.getMatchWinner());
        quitAll(a1, a2, b1, b2);
    }

    @Test
    void quitDuringTheStartCountdownEndsWithoutAWinner() {
        PlayerMock a1 = join("TmA16");
        PlayerMock a2 = join("TmA17");
        PlayerMock b1 = join("TmB16");
        PlayerMock b2 = join("TmB17");
        Party party = party(a1, a2, b1, b2);
        Match m = beginSplit(party, List.of(a1, a2), List.of(b1, b2), 1);
        assertNotEquals(MatchStatus.LIVE, m.getStatus(), "round still starting");

        quit(b1);
        quit(b2);
        awaitEnd(m);

        assertNull(m.getMatchWinner());
        assertEquals(
                ProfileStatus.LOBBY, ProfileManager.getInstance().getProfile(a1).getStatus());
        assertEquals(
                ProfileStatus.LOBBY, ProfileManager.getInstance().getProfile(a2).getStatus());
        quitAll(a1, a2);
    }

    @Test
    void partyVsPartyEndsWhenOnePartyIsOut() {
        PlayerMock pa1 = join("TmPA1");
        PlayerMock pa2 = join("TmPA2");
        PlayerMock pb1 = join("TmPB1");
        PlayerMock pb2 = join("TmPB2");
        Party p1 = party(pa1, pa2);
        Party p2 = party(pb1, pb2);

        List<Player> matchPlayers = new ArrayList<>(p1.getMembers());
        matchPlayers.addAll(p2.getMembers());
        PartyVsParty m = new PartyVsParty(ladder, arena, p1, p2, matchPlayers, 1);
        p1.setMatch(m);
        p2.setMatch(m);
        m.startMatch();
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");

        killAll(pa1, pb1, pb2);
        awaitEnd(m);

        assertEquals(TeamEnum.TEAM1, m.getMatchWinner());
        assertTrue(PartyManager.getInstance().getParties().contains(p1), "first party exists");
        assertTrue(PartyManager.getInstance().getParties().contains(p2), "second party exists");
        quitAll(pa1, pa2, pb1, pb2);
    }

    @Test
    void leaderQuitMidMatchKeepsTheMatchAndPassesTheLead() {
        PlayerMock a1 = join("TmA18");
        PlayerMock a2 = join("TmA19");
        PlayerMock b1 = join("TmB18");
        PlayerMock b2 = join("TmB19");
        Party party = party(a1, a2, b1, b2);
        Match m = startSplit(party, List.of(a1, a2), List.of(b1, b2), 1);

        quit(a1);
        tick(5);
        assertTrue(MatchManager.getInstance().getLiveMatches().contains(m), "match keeps running after leader quit");
        assertSame(party, PartyManager.getInstance().getParty(a2), "party survives");
        assertEquals(a2, party.getLeader(), "second member in join order leads the party");

        killAll(a2, b1, b2);
        awaitEnd(m);

        assertTrue(arena.isAvailable(), "arena available again");
        for (PlayerMock p : List.of(a2, b1, b2)) {
            assertEquals(
                    ProfileStatus.LOBBY,
                    ProfileManager.getInstance().getProfile(p).getStatus());
        }
        quitAll(a2, b1, b2);
    }

    @Test
    void partyLeaderQuitMidMatchKeepsPartyVsParty() {
        PlayerMock pa1 = join("TmPA3");
        PlayerMock pa2 = join("TmPA4");
        PlayerMock pb1 = join("TmPB3");
        PlayerMock pb2 = join("TmPB4");
        Party p1 = party(pa1, pa2);
        Party p2 = party(pb1, pb2);

        List<Player> matchPlayers = new ArrayList<>(p1.getMembers());
        matchPlayers.addAll(p2.getMembers());
        PartyVsParty m = new PartyVsParty(ladder, arena, p1, p2, matchPlayers, 1);
        p1.setMatch(m);
        p2.setMatch(m);
        m.startMatch();
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");

        quit(pa1);
        tick(5);
        assertTrue(MatchManager.getInstance().getLiveMatches().contains(m), "match keeps running after leader quit");
        assertTrue(PartyManager.getInstance().getParties().contains(p1), "first party survives");
        assertEquals(pa2, p1.getLeader(), "second member leads the first party");

        killAll(pa2, pb1, pb2);
        awaitEnd(m);

        assertEquals(TeamEnum.TEAM1, m.getMatchWinner());
        quitAll(pa2, pb1, pb2);
    }

    @Test
    void partyVsPartySurrenderGivesTheOtherPartyTheWin() {
        PlayerMock pa1 = join("TmPA5");
        PlayerMock pa2 = join("TmPA6");
        PlayerMock pb1 = join("TmPB5");
        PlayerMock pb2 = join("TmPB6");
        Party p1 = party(pa1, pa2);
        Party p2 = party(pb1, pb2);

        List<Player> matchPlayers = new ArrayList<>(p1.getMembers());
        matchPlayers.addAll(p2.getMembers());
        PartyVsParty m = new PartyVsParty(ladder, arena, p1, p2, matchPlayers, 1);
        p1.setMatch(m);
        p2.setMatch(m);
        m.startMatch();
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");

        PartySurrenderArg.SurrenderCommand(pa1, "party", new String[] {"surrender"});
        awaitEnd(m);

        assertEquals(TeamEnum.TEAM2, m.getMatchWinner());
        assertTrue(PartyManager.getInstance().getParties().contains(p1), "first party still exists");
        assertTrue(PartyManager.getInstance().getParties().contains(p2), "second party still exists");
        for (PlayerMock p : List.of(pa1, pa2, pb1, pb2)) {
            assertEquals(
                    ProfileStatus.LOBBY,
                    ProfileManager.getInstance().getProfile(p).getStatus());
        }
        quitAll(pa1, pa2, pb1, pb2);
    }

    @Test
    void splitSurrenderEndsTheMatch() {
        PlayerMock a1 = join("TmA25");
        PlayerMock a2 = join("TmA26");
        PlayerMock b1 = join("TmB25");
        PlayerMock b2 = join("TmB26");
        Party party = party(a1, a2, b1, b2);
        Match m = startSplit(party, List.of(a1, a2), List.of(b1, b2), 1);

        PartySurrenderArg.SurrenderCommand(a1, "party", new String[] {"surrender"});
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 600, "match ended by surrender");

        assertTrue(PartyManager.getInstance().getParties().contains(party), "party still exists");
        for (PlayerMock p : List.of(a1, a2, b1, b2)) {
            assertEquals(
                    ProfileStatus.LOBBY,
                    ProfileManager.getInstance().getProfile(p).getStatus());
        }
        quitAll(a1, a2, b1, b2);
    }

    @Test
    void nonLeaderCannotSurrender() {
        PlayerMock a1 = join("TmA27");
        PlayerMock a2 = join("TmA28");
        PlayerMock b1 = join("TmB27");
        PlayerMock b2 = join("TmB28");
        Party party = party(a1, a2, b1, b2);
        Match m = startSplit(party, List.of(a1, a2), List.of(b1, b2), 1);

        PartySurrenderArg.SurrenderCommand(a2, "party", new String[] {"surrender"});
        tick(5);
        assertEquals(MatchStatus.LIVE, m.getStatus(), "match still live after a member's surrender");

        killAll(a1, b1, b2);
        awaitEnd(m);
        quitAll(a1, a2, b1, b2);
    }

    @Test
    void deadPlayerGetsNoExperienceOrSplashFromTheMatch() {
        PlayerMock a1 = join("TmA23");
        PlayerMock a2 = join("TmA24");
        PlayerMock b1 = join("TmB23");
        PlayerMock b2 = join("TmB24");
        Party party = party(a1, a2, b1, b2);
        Match m = startSplit(party, List.of(a1, a2), List.of(b1, b2), 1);

        b1.damage(1000, a1);
        tick(5);
        assertTrue(m.getCurrentStat(b1).isSet(), "b1 eliminated");

        ExperienceOrb orb = arena.getPosition1().getWorld().spawn(arena.getPosition1(), ExperienceOrb.class);
        PlayerPickupExperienceEvent pickup = new PlayerPickupExperienceEvent(b1, orb);
        server.getPluginManager().callEvent(pickup);
        assertTrue(pickup.isCancelled(), "dead player cannot pick up xp");

        ThrownPotion potion = arena.getPosition1().getWorld().spawn(arena.getPosition1(), ThrownPotion.class);
        potion.setShooter(b2);
        Map<LivingEntity, Double> affected = new HashMap<>();
        affected.put(b1, 1.0);
        PotionSplashEvent splash = new PotionSplashEvent(potion, affected);
        server.getPluginManager().callEvent(splash);
        assertEquals(0, splash.getIntensity(b1), "dead player is not splashed by a teammate");

        killAll(a1, b2);
        awaitEnd(m);
        quitAll(a1, a2, b1, b2);
    }

    @Test
    void teamListsTolerateChangesWhileIterating() {
        PlayerMock a1 = join("TmA20");
        PlayerMock a2 = join("TmA21");
        PlayerMock a3 = join("TmA22");
        PlayerMock b1 = join("TmB20");
        PlayerMock b2 = join("TmB21");
        PlayerMock b3 = join("TmB22");
        Party party = party(a1, a2, a3, b1, b2, b3);
        PlayersVsPlayers m = (PlayersVsPlayers) startSplit(party, List.of(a1, a2, a3), List.of(b1, b2, b3), 1);

        assertDoesNotThrow(() -> {
            for (Player p : m.getTeamPlayers(TeamEnum.TEAM1))
                m.getTeamPlayers(TeamEnum.TEAM1).remove(p);
        });
        assertDoesNotThrow(() -> {
            for (Player p : m.getTeamPlayers(TeamEnum.TEAM2)) {
                m.getTeamAlivePlayers(TeamEnum.TEAM2);
                m.getTeamPlayers(TeamEnum.TEAM2).remove(p);
            }
        });
        quitAll(a1, a2, a3, b1, b2, b3);
        awaitEnd(m);
    }
}

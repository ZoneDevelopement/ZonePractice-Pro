package dev.nandi0813.practice.manager.sidebar.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.juggernaut.Juggernaut;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partysplit.PartySplit;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partyvsparty.PartyVsParty;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.sidebar.SidebarManager;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class SidebarLinesTest extends PluginTestBase {

    private static String line(Player player, String path, String line) {
        SidebarManager.getInstance().getConfig().set(path, List.of(line));
        return PlainTextComponentSerializer.plainText()
                .serialize(new PracticeAdapter().getLines(player).getFirst());
    }

    private static void status(Player player, ProfileStatus status) {
        ProfileManager.getInstance().getProfile(player).setStatus(status);
    }

    private static String matchLine(Player player, Match match, String path, String line) {
        MatchManager.getInstance().getPlayerMatches().put(player, match);
        status(player, ProfileStatus.MATCH);
        try {
            return line(player, path, line);
        } finally {
            MatchManager.getInstance().getPlayerMatches().remove(player);
            status(player, ProfileStatus.LOBBY);
        }
    }

    @Test
    void lobbyPlaceholdersAreCaseSensitive() {
        PlayerMock player = join("SlLobby");
        assertEquals("1 %ONLINEPLAYERS%", line(player, "LOBBY.NORMAL", "%onlinePlayers% %ONLINEPLAYERS%"));
        quit(player);
    }

    @Test
    void bedStatusIsParsedInSplitsButRawInPartyVsParty() {
        PlayerMock a = join("SlBedA");
        PlayerMock b = join("SlBedB");
        var ladder = Fixtures.ladder("SlBed", LadderType.BEDWARS, WeightClassType.UNRANKED);
        var arena = Fixtures.ladderArena("SlBedArena", ladder);
        SidebarManager.getInstance().getConfig().set("MATCH.BED-STATUS.DESTROYED", "<red>gone");
        Party party = new Party(a);
        party.getMembers().add(b);

        var split =
                new PartySplit(ladder, arena, party, 1, Map.of(TeamEnum.TEAM1, List.of(a), TeamEnum.TEAM2, List.of(b)));
        assertEquals("gone", matchLine(a, split, "MATCH.LADDER.BEDWARS.PARTY_SPLIT", "%team1BedStatus%"));

        var partyVsParty = new PartyVsParty(ladder, arena, new Party(a), new Party(b), List.of(a, b), 1);
        assertEquals(
                "<red>gone", matchLine(a, partyVsParty, "MATCH.LADDER.BEDWARS.PARTY_VS_PARTY", "%partyTeamBedStatus%"));
        quit(a);
        quit(b);
    }

    @Test
    void juggernautIsNotCountedAsAlive() throws Exception {
        PlayerMock fighter = join("SlJugA");
        PlayerMock spectator = join("SlJugB");
        Fixtures.juggernaut();
        var event = new Juggernaut(
                null, (dev.nandi0813.practice.manager.fight.event.events.onevsall.juggernaut.JuggernautData)
                        EventManager.getInstance().getEventData().get(EventType.JUGGERNAUT));
        event.getPlayers().addAll(List.of(fighter, spectator));
        EventManager.getInstance().getEvents().add(event);
        status(fighter, ProfileStatus.EVENT);
        assertEquals("1 of 0", line(fighter, "EVENT.JUGGERNAUT", "%alivePlayers% of %players%"));

        SpectatorManager.getInstance().getSpectators().put(spectator, event);
        status(spectator, ProfileStatus.SPECTATE);
        assertEquals("1 of 0", line(spectator, "SPECTATE.EVENT.JUGGERNAUT", "%alivePlayers% of %players%"));

        EventManager.getInstance().getEvents().remove(event);
        SpectatorManager.getInstance().getSpectators().remove(spectator);
        status(fighter, ProfileStatus.LOBBY);
        status(spectator, ProfileStatus.LOBBY);
        quit(fighter);
        quit(spectator);
    }
}

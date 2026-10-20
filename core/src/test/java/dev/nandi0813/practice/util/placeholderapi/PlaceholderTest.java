package dev.nandi0813.practice.util.placeholderapi;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class PlaceholderTest extends PluginTestBase {

    static NormalLadder ladder;
    static PlayerExpansion expansion;

    @BeforeAll
    static void setUp() {
        ladder = Fixtures.ladder("PSword", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        Fixtures.arena("PArena", ladder);
        Fixtures.ffaArena("PFfa", ladder);
        expansion = new PlayerExpansion("zpp");
    }

    private static List<String> documented() throws IOException {
        String doc = Files.readString(Path.of("../gitbook/extra/placeholder-api.md"));
        Matcher matcher = Pattern.compile("`%zpp_([^%`]+)%`").matcher(doc);
        Set<String> params = new TreeSet<>();
        while (matcher.find()) {
            String param = matcher.group(1);
            if (param.equals("x")) continue;
            params.add(param.replace("<ladder>", "PSword")
                    .replace("<arena>", "PFfa")
                    .replace("<1-10>", "1"));
        }
        return new ArrayList<>(params);
    }

    private static String resolve(List<String> failures, String label, OfflinePlayer player, String param) {
        try {
            return expansion.onRequest(player, param);
        } catch (Throwable t) {
            Throwable root = t;
            while (root.getCause() != null) root = root.getCause();
            String at = Arrays.stream(root.getStackTrace())
                    .filter(f -> f.getClassName().startsWith("dev.nandi0813"))
                    .findFirst()
                    .map(StackTraceElement::toString)
                    .orElse("?");
            failures.add(label + " " + param + " -> " + root + " at " + at);
            return null;
        }
    }

    private static boolean mayBeEmpty(String param) {
        return param.startsWith("lb_");
    }

    @Test
    void documentationListsPlaceholders() throws IOException {
        assertTrue(documented().size() > 30);
    }

    @Test
    void everyPlaceholderResolvesForAnOnlinePlayer() throws IOException {
        List<String> failures = new ArrayList<>();
        PlayerMock player = join("PhOnline");
        tick(2);
        for (String param : documented()) {
            int before = failures.size();
            String value = resolve(failures, "online", player, param);
            if (failures.size() == before && value == null && !mayBeEmpty(param)) {
                failures.add("online " + param + " -> null");
            }
        }
        quit(player);
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void everyPlaceholderResolvesForAnOfflinePlayerWithAProfile() throws IOException {
        List<String> failures = new ArrayList<>();
        PlayerMock player = join("PhOffline");
        UUID uuid = player.getUniqueId();
        quit(player);
        tick(2);
        OfflinePlayer offline = server.getOfflinePlayer(uuid);
        for (String param : documented()) {
            int before = failures.size();
            String value = resolve(failures, "offline", offline, param);
            boolean nullAllowed = param.equals("ping") || param.equals("nametag_color") || mayBeEmpty(param);
            if (failures.size() == before && value == null && !nullAllowed) {
                failures.add("offline " + param + " -> null");
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void unknownPlayerDoesNotThrow() throws IOException {
        List<String> failures = new ArrayList<>();
        OfflinePlayer unknown =
                server.getOfflinePlayer(UUID.nameUUIDFromBytes("nobody".getBytes(StandardCharsets.UTF_8)));
        for (String param : documented()) {
            resolve(failures, "unknown", unknown, param);
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void relationalNametagColorResolves() {
        PlayerMock a = join("PhRelA");
        PlayerMock b = join("PhRelB");
        assertNotNull(expansion.onPlaceholderRequest(a, b, "nametag_color"));
        assertNull(expansion.onPlaceholderRequest(a, b, "unknown"));
        quit(a);
        quit(b);
    }
}

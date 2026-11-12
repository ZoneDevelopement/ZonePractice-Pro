package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.json.JSONArray;
import org.junit.jupiter.api.Test;

final class UpdateCheckerTest {

    @Test
    void parsesStableModrinthReleases() {
        JSONArray releases = new JSONArray("""
                [
                  {"version_type":"beta","version_number":"9.0.0-dev-300-hash-build.300"},
                  {"version_type":"alpha","version_number":"9.0.0-alpha"},
                  {"version_type":"release","version_number":"v8.1.0"},
                  {"version_type":"release","version_number":"V8.0.0"},
                  {"version_type":"release","version_number":"7.10.0-SNAPSHOT"},
                  {"version_number":"9.0.0"}
                ]
                """);

        assertEquals(List.of("8.1.0", "8.0.0", "7.10.0-SNAPSHOT"), UpdateChecker.parseReleaseVersions(releases, false));
    }

    @Test
    void sortsReleasesByVersionRatherThanPublicationOrder() {
        JSONArray releases = new JSONArray("""
                [
                  {"version_type":"release","version_number":"7.9.0"},
                  {"version_type":"release","version_number":"8.0.0"},
                  {"version_type":"release","version_number":"7.10.0-SNAPSHOT"}
                ]
                """);

        assertEquals(List.of("8.0.0", "7.10.0-SNAPSHOT", "7.9.0"), UpdateChecker.parseReleaseVersions(releases, false));
    }

    @Test
    void skipsMissingAndBlankVersionNumbers() {
        JSONArray releases = new JSONArray("""
                [
                  {"version_type":"release"},
                  {"version_type":"release","version_number":"   "},
                  {"version_type":"release","version_number":"v"},
                  {"version_type":"release","version_number":"  v8.1.0  "}
                ]
                """);

        assertEquals(List.of("8.1.0"), UpdateChecker.parseReleaseVersions(releases, false));
    }

    @Test
    void returnsNoReleasesForEmptyOrPrereleaseOnlyResponses() {
        assertEquals(List.of(), UpdateChecker.parseReleaseVersions(new JSONArray(), false));
        assertEquals(List.of(), UpdateChecker.parseReleaseVersions(new JSONArray("""
                        [
                          {"version_type":"beta","version_number":"9.0.0-beta"},
                          {"version_type":"alpha","version_number":"9.0.0-alpha"}
                        ]
                        """), false));
    }

    @Test
    void includesDevBuildsOnlyWhenEnabled() {
        JSONArray releases = new JSONArray("""
                [
                  {"version_type":"release","version_number":"8.1.0"},
                  {"version_type":"beta","version_number":"8.1.0-dev-285-b8daff8-build.285"},
                  {"version_type":"beta","version_number":"8.1.0-dev-284-a87ac95-build.284"},
                  {"version_type":"alpha","version_number":"9.0.0-dev-300-hash"},
                  {"version_type":"beta","version_number":"9.0.0-beta"}
                ]
                """);

        assertEquals(List.of("8.1.0"), UpdateChecker.parseReleaseVersions(releases, false));
        assertEquals(
                List.of("8.1.0-dev-285-b8daff8-build.285", "8.1.0-dev-284-a87ac95-build.284", "8.1.0"),
                UpdateChecker.parseReleaseVersions(releases, true));
    }

    @Test
    void comparesDevCountersNumerically() {
        assertTrue(UpdateChecker.isNewerThan("8.1.0-dev-10-deadbee-build.10", "8.1.0-dev-9-1234567"));
        assertFalse(UpdateChecker.isNewerThan("8.1.0-dev-9-1234567", "8.1.0-dev-10-deadbee-build.10"));
    }

    @Test
    void ignoresHashAndModrinthPublishingSuffix() {
        assertFalse(UpdateChecker.isNewerThan("8.1.0-dev-285-b8daff8", "8.1.0-dev-285-b8daff8-build.285"));
        assertFalse(UpdateChecker.isNewerThan("8.1.0-dev-285-b8daff8-build.285", "8.1.0-dev-285-b8daff8"));
        assertFalse(UpdateChecker.isNewerThan("8.1.0-dev-285-1234567", "8.1.0-dev-285-7654321"));
        assertFalse(UpdateChecker.isNewerThan("8.1.0-dev-285-7654321", "8.1.0-dev-285-1234567"));
    }

    @Test
    void comparesStableAndDevVersions() {
        assertTrue(UpdateChecker.isNewerThan("8.1.0-dev-285-b8daff8", "8.1.0"));
        assertTrue(UpdateChecker.isNewerThan("8.2.0", "8.1.0-dev-285"));
        assertFalse(UpdateChecker.isNewerThan("8.0.0", "8.1.0-dev-285"));
        assertFalse(UpdateChecker.isNewerThan("8.1.0", "8.1.0-dev-285"));
    }

    @Test
    void devUpdatesAreEnabledByDefault() throws Exception {
        var config = TestResources.load("config.yml");

        assertTrue(config.getBoolean("UPDATE-CHECKER.ENABLED"));
        assertTrue(config.getBoolean("UPDATE-CHECKER.INCLUDE-DEV-BUILDS", false));
    }
}

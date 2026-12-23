package dev.nandi0813.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SupportedServerVersionsTest {

    @Test
    void listsSupportedServerVersions() {
        assertEquals("1.21.11, 26.1, 26.2, 26.3, or 26.4", ZonePractice.SUPPORTED_SERVER_VERSIONS);
    }
}

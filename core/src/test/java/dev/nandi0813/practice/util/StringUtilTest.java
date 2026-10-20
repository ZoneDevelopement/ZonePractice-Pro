package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class StringUtilTest {

    @Test
    void legacyToMiniMessageConvertsColors() {
        assertEquals("<green>Hi", StringUtil.legacyToMiniMessage("&aHi"));
        assertEquals("<red><bold>X", StringUtil.legacyToMiniMessage("§c&lX"));
        assertEquals("<#ff00aa>X", StringUtil.legacyToMiniMessage("&#ff00aaX"));
    }

    @Test
    void legacyToMiniMessageKeepsUnknownCodes() {
        assertEquals("&zX", StringUtil.legacyToMiniMessage("&zX"));
        assertEquals("a&", StringUtil.legacyToMiniMessage("a&"));
        assertNull(StringUtil.legacyToMiniMessage(null));
        assertEquals("", StringUtil.legacyToMiniMessage(""));
    }

    @Test
    void formatMillisecondsToMinutes() {
        assertEquals("02:05", StringUtil.formatMillisecondsToMinutes(125000L));
        assertEquals("00:00", StringUtil.formatMillisecondsToMinutes(0L));
        assertEquals("59:59", StringUtil.formatMillisecondsToMinutes(3599000L));
    }

    @Test
    void isInteger() {
        assertTrue(StringUtil.isInteger("123", 10));
        assertTrue(StringUtil.isInteger("-5", 10));
        assertFalse(StringUtil.isInteger("-", 10));
        assertFalse(StringUtil.isInteger("", 10));
        assertFalse(StringUtil.isInteger("1a", 10));
        assertTrue(StringUtil.isNotInteger("x"));
    }

    @Test
    void stripObfuscationTags() {
        assertEquals("abc", StringUtil.stripObfuscationTags("<obf>a</obf>&kb§kc"));
        assertEquals("x", StringUtil.stripObfuscationTags("<obfuscated>x"));
    }

    @Test
    void getNormalizedName() {
        assertEquals("Diamond sword", StringUtil.getNormalizedName("DIAMOND_SWORD"));
    }

    @Test
    void ccTranslatesAmpersand() {
        assertEquals("§aX", StringUtil.CC("&aX"));
        assertEquals("", StringUtil.CC((String) null));
    }
}

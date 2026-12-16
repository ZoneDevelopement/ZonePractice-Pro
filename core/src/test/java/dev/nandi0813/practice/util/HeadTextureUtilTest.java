package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

final class HeadTextureUtilTest {

    @Test
    void blankValuesReturnNull() {
        assertNull(HeadTextureUtil.toBase64(null));
        assertNull(HeadTextureUtil.toBase64(""));
        assertNull(HeadTextureUtil.toBase64("   "));
    }

    @Test
    void base64ValueIsKeptTrimmed() {
        assertEquals("abc=", HeadTextureUtil.toBase64("  abc=  "));
    }

    @Test
    void skinUrlIsWrappedInTexturesJson() {
        assertEquals(
                "{\"textures\":{\"SKIN\":{\"url\":\"https://textures.minecraft.net/texture/abc\"}}}",
                decode(HeadTextureUtil.toBase64("https://textures.minecraft.net/texture/abc")));
        assertEquals(
                "{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/abc\"}}}",
                decode(HeadTextureUtil.toBase64("http://textures.minecraft.net/texture/abc")));
    }

    private static String decode(String base64) {
        return new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
    }
}

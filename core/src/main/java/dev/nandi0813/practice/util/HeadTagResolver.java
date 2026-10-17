package dev.nandi0813.practice.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.Context;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.ArgumentQueue;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.object.PlayerHeadObjectContents;

/**
 * MiniMessage tags that render textured player heads.
 * <ul>
 *   <li>{@code <head_texture:VALUE[:false]>} (alias {@code headtexture}) always expects a texture.</li>
 *   <li>{@code <head:VALUE[:false]>} renders a texture, anything else is left to the standard head tag.</li>
 * </ul>
 * VALUE is a texture URL, a 64 character texture hash or a Base64 encoded textures property. The optional
 * {@code false} turns off the hat layer.
 */
public final class HeadTagResolver {

    private static final String TEXTURE_URL = "https://textures.minecraft.net/texture/";
    private static final Pattern TEXTURE_HASH = Pattern.compile("[0-9a-fA-F]{64}");
    private static final Pattern BASE64 = Pattern.compile("[A-Za-z0-9+/_-]+={0,2}");

    private static final TagResolver HEAD_TEXTURE =
            TagResolver.resolver(Set.of("head_texture", "headtexture"), (args, ctx) -> {
                HeadArguments head = readArguments(args, ctx);
                Texture texture = parseTexture(head.value());
                if (texture == null) throw ctx.newException("Invalid head texture", args);

                return createTag(texture, head.hat());
            });

    private static final TagResolver HEAD = TagResolver.resolver("head", (args, ctx) -> {
        if (!args.hasNext()) return null;

        HeadArguments head = readArguments(args, ctx);
        Texture texture = parseTexture(head.value());
        if (texture == null) {
            // Not a texture, let the standard head tag handle it.
            args.reset();
            return null;
        }

        return createTag(texture, head.hat());
    });

    private HeadTagResolver() {}

    public static MiniMessage createMiniMessage() {
        return MiniMessage.builder()
                .tags(TagResolver.builder()
                        .resolver(StandardTags.defaults())
                        .resolver(HEAD_TEXTURE)
                        .resolver(HEAD)
                        .build())
                .build();
    }

    private record HeadArguments(String value, boolean hat) {}

    private record Texture(String url, String base64) {}

    private static HeadArguments readArguments(ArgumentQueue args, Context ctx) {
        List<String> parts = new ArrayList<>();
        parts.add(args.popOr("Missing head texture").value());
        while (args.hasNext()) parts.add(args.pop().value());

        // An unquoted URL is split on its colon by MiniMessage, put it back together.
        boolean hat = true;
        if (parts.size() > 1 && parts.getLast().equalsIgnoreCase("false")) {
            hat = false;
            parts.removeLast();
        } else if (parts.size() > 1 && parts.getLast().equalsIgnoreCase("true")) {
            parts.removeLast();
        }

        return new HeadArguments(String.join(":", parts), hat);
    }

    private static Tag createTag(Texture texture, boolean hat) {
        UUID id = UUID.nameUUIDFromBytes(texture.url().getBytes(StandardCharsets.UTF_8));

        return Tag.selfClosingInserting(Component.object(ObjectContents.playerHead()
                .id(id)
                .profileProperty(PlayerHeadObjectContents.property("textures", texture.base64()))
                .hat(hat)
                .build()));
    }

    private static Texture parseTexture(String rawValue) {
        String value = rawValue.trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1).trim();
        }
        if (value.isEmpty()) return null;

        if (value.startsWith("https://") || value.startsWith("http://")) {
            return fromUrl(value);
        }

        if (TEXTURE_HASH.matcher(value).matches()) {
            return fromUrl(TEXTURE_URL + value);
        }

        if (BASE64.matcher(value).matches()) {
            String url = readUrl(value);
            if (url != null) return new Texture(url, value);
        }

        return null;
    }

    private static Texture fromUrl(String url) {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\""
                + url.replace("\\", "\\\\").replace("\"", "\\\"") + "\"}}}";
        String base64 = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return new Texture(url, base64);
    }

    /** Returns textures.SKIN.url of a Base64 encoded textures property, or null if it has none. */
    private static String readUrl(String base64) {
        try {
            String json = new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
            JsonObject textures = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("textures");
            if (textures == null) return null;

            JsonObject skin = textures.getAsJsonObject("SKIN");
            if (skin == null) return null;

            JsonElement url = skin.get("url");
            return url != null && url.isJsonPrimitive() ? url.getAsString() : null;
        } catch (RuntimeException e) {
            return null;
        }
    }
}

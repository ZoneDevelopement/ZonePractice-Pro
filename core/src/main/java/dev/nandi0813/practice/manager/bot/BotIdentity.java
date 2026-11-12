package dev.nandi0813.practice.manager.bot;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;

public final class BotIdentity {

    private static final ConcurrentHashMap<UUID, Token> OWNERS = new ConcurrentHashMap<>();

    private BotIdentity() {}

    public record Token(UUID sessionId, UUID playerId, long generation) {
        public Token {
            if (sessionId == null || playerId == null || generation <= 0) {
                throw new IllegalArgumentException("Invalid bot identity token");
            }
        }
    }

    public static Token reserve(UUID sessionId, UUID playerId, long generation) {
        requireMainThread();
        Token token = new Token(sessionId, playerId, generation);
        if (Bukkit.getPlayer(playerId) != null || Bukkit.getEntity(playerId) != null) {
            throw new IllegalArgumentException("Bot identity is already used by a Bukkit entity");
        }
        if (OWNERS.putIfAbsent(playerId, token) != null) {
            throw new IllegalArgumentException("Bot identity is already reserved");
        }
        return token;
    }

    public static boolean isManaged(UUID playerId) {
        return playerId != null && OWNERS.containsKey(playerId);
    }

    public static boolean owns(Token token) {
        return token != null && token.equals(OWNERS.get(token.playerId()));
    }

    public static void release(Token token) {
        requireMainThread();
        if (token != null) {
            OWNERS.remove(token.playerId(), token);
        }
    }

    public static int size() {
        return OWNERS.size();
    }

    public static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Bot identities must be managed on the main thread");
        }
    }
}

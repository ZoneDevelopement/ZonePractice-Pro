package dev.nandi0813.practice.manager.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.statistics.LadderStats;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.testcontainers.mariadb.MariaDBContainer;

@Tag("mysql")
final class MysqlTest extends PluginTestBase {

    private static final MariaDBContainer DB = new MariaDBContainer("mariadb:11.4");
    static NormalLadder ladder;

    @BeforeAll
    static void startDatabase() {
        DB.start();
        YamlConfiguration config = ConfigManager.getConfig();
        config.set("MYSQL-DATABASE.ENABLED", true);
        config.set("MYSQL-DATABASE.CONNECTION.HOST", DB.getHost());
        config.set("MYSQL-DATABASE.CONNECTION.PORT", DB.getMappedPort(3306));
        config.set("MYSQL-DATABASE.CONNECTION.DATABASE", DB.getDatabaseName());
        config.set("MYSQL-DATABASE.CONNECTION.USER", DB.getUsername());
        config.set("MYSQL-DATABASE.CONNECTION.PASSWORD", DB.getPassword());
        MysqlManager.openConnection();
        assertTrue(MysqlManager.isConnected(false), "connected");
        ladder = Fixtures.ladder("MSword", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
    }

    @AfterAll
    static void stopDatabase() {
        MysqlManager.closeConnection();
        ConfigManager.getConfig().set("MYSQL-DATABASE.ENABLED", false);
        DB.stop();
    }

    private static void await(CompletableFuture<?> future) throws Exception {
        long deadline = System.currentTimeMillis() + 10_000;
        while (!future.isDone() && System.currentTimeMillis() < deadline) {
            tick(1);
            Thread.sleep(10);
        }
        future.get(1, TimeUnit.SECONDS);
        tick(2);
    }

    private static int count(String sql, UUID uuid) throws SQLException {
        try (Connection connection = MysqlManager.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, uuid.toString());
            try (ResultSet rs = stmt.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static List<String> consoleMessages(ConsoleCommandSenderMock console) {
        List<String> messages = new ArrayList<>();
        Component message;
        while ((message = console.nextComponentMessage()) != null)
            messages.add(PlainTextComponentSerializer.plainText().serialize(message));
        return messages;
    }

    @Test
    void schemaIsCreated() throws SQLException {
        try (Connection connection = MysqlManager.getConnection()) {
            DatabaseMetaData meta = connection.getMetaData();
            for (String table : List.of("global_stats", "ladder_stats")) {
                try (ResultSet rs = meta.getTables(DB.getDatabaseName(), null, table, null)) {
                    assertTrue(rs.next(), table);
                }
            }
        }
    }

    @Test
    void reapplyingTheSchemaHasNoFailures() {
        MysqlManager.closeConnection();
        ConsoleCommandSenderMock console = (ConsoleCommandSenderMock) server.getConsoleSender();
        consoleMessages(console);
        MysqlManager.openConnection();
        assertTrue(MysqlManager.isConnected(false), "reconnected");
        List<String> output = consoleMessages(console);
        assertTrue(output.stream().anyMatch(s -> s.contains("failed=0")), "migration output: " + output);
    }

    @Test
    void statsRoundTrip() throws Exception {
        PlayerMock player = join("MyStats");
        Profile profile = ProfileManager.getInstance().getProfile(player);
        profile.getStats().setExperience(4321);
        profile.getStats().setWinStreak(7);
        LadderStats stats = profile.getStats().getLadderStat(ladder);
        stats.setElo(1234);
        stats.setUnRankedWins(5);
        stats.setKills(9);
        await(MysqlManager.saveProfileAsync(profile));

        profile.getStats().setExperience(0);
        profile.getStats().setWinStreak(0);
        stats.setElo(1000);
        stats.setUnRankedWins(0);
        stats.setKills(0);
        await(MysqlManager.loadProfileAsync(profile));

        assertEquals(4321, profile.getStats().getExperience());
        assertEquals(7, profile.getStats().getWinStreak());
        LadderStats loaded = profile.getStats().getLadderStat(ladder);
        assertEquals(1234, loaded.getElo());
        assertEquals(5, loaded.getUnRankedWins());
        assertEquals(9, loaded.getKills());
        quit(player);
    }

    @Test
    void savingTwiceUpdatesOneRow() throws Exception {
        PlayerMock player = join("MyUpsert");
        Profile profile = ProfileManager.getInstance().getProfile(player);
        profile.getStats().getLadderStat(ladder).setElo(1100);
        await(MysqlManager.saveProfileAsync(profile));
        profile.getStats().setExperience(5);
        MysqlManager.saveProfilesBlocking(List.of(profile));
        UUID uuid = player.getUniqueId();
        assertEquals(1, count("SELECT COUNT(*) FROM global_stats WHERE uuid=?", uuid));
        assertEquals(5, count("SELECT experience FROM global_stats WHERE uuid=?", uuid));
        assertEquals(1, count("SELECT COUNT(*) FROM ladder_stats WHERE uuid=? AND ladder='MSword'", uuid));
        quit(player);
    }

    @Test
    void deleteRemovesTheStats() throws Exception {
        PlayerMock player = join("MyDelete");
        Profile profile = ProfileManager.getInstance().getProfile(player);
        UUID uuid = player.getUniqueId();
        await(MysqlManager.saveProfileAsync(profile));
        assertEquals(1, count("SELECT COUNT(*) FROM global_stats WHERE uuid=?", uuid));
        await(MysqlManager.deleteProfileStatsAsync(uuid));
        assertEquals(0, count("SELECT COUNT(*) FROM global_stats WHERE uuid=?", uuid));
        assertEquals(0, count("SELECT COUNT(*) FROM ladder_stats WHERE uuid=?", uuid));
        quit(player);
    }
}

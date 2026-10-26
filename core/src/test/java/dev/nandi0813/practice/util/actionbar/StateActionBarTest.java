package dev.nandi0813.practice.util.actionbar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class StateActionBarTest extends PluginTestBase {

    private static final String STATE_MESSAGE_ID = "player_state";
    private static final List<String> STATE_KEYS =
            List.of("LOBBY", "QUEUE", "MATCH", "SPECTATE", "FFA", "EVENT", "STAFF_MODE");

    private PlayerMock player;
    private Profile profile;
    private ProfileStatus originalStatus;
    private boolean originalEnabled;
    private final Map<String, Object> originalMessages = new LinkedHashMap<>();
    private ActionBar actionBar;

    @BeforeEach
    void setUp() {
        player = join("StateActionBarPlayer");
        profile = ProfileManager.getInstance().getProfile(player);
        originalStatus = profile.getStatus();
        originalEnabled = ConfigManager.getBoolean("ACTION-BAR.ENABLED");
        for (String key : STATE_KEYS) {
            originalMessages.put(key, LanguageManager.getConfig().get("ACTION-BAR." + key));
            LanguageManager.getConfig().set("ACTION-BAR." + key, key);
        }
        actionBar = profile.getActionBar();
        actionBar.resetForReconnect();
        ConfigManager.getConfig().set("ACTION-BAR.ENABLED", true);
    }

    @AfterEach
    void tearDown() {
        ConfigManager.getConfig().set("ACTION-BAR.ENABLED", originalEnabled);
        for (String key : STATE_KEYS) {
            LanguageManager.getConfig().set("ACTION-BAR." + key, originalMessages.get(key));
        }
        if (profile != null && player != null && player.isOnline()) profile.setStatus(originalStatus);
        if (actionBar != null) actionBar.resetForReconnect();
        if (player != null && player.isOnline()) quit(player);
    }

    @Test
    void eachSupportedStatusImmediatelyReplacesTheStateMessage() {
        Map<ProfileStatus, String> states = Map.of(
                ProfileStatus.LOBBY, "LOBBY",
                ProfileStatus.QUEUE, "QUEUE",
                ProfileStatus.MATCH, "MATCH",
                ProfileStatus.SPECTATE, "SPECTATE",
                ProfileStatus.FFA, "FFA",
                ProfileStatus.EVENT, "EVENT",
                ProfileStatus.STAFF_MODE, "STAFF_MODE");

        for (Map.Entry<ProfileStatus, String> state : states.entrySet()) {
            profile.setStatus(state.getKey());
            assertEquals(STATE_MESSAGE_ID, actionBar.getLastWinnerId());
            assertEquals(state.getValue(), actionBar.getLastWinnerPlainText());
        }
    }

    @Test
    void blankAndUnsupportedStatesRemoveOnlyTheStateMessage() {
        LanguageManager.getConfig().set("ACTION-BAR.LOBBY", "");
        profile.setStatus(ProfileStatus.LOBBY);
        assertFalse(actionBar.getActiveMessages().containsKey(STATE_MESSAGE_ID));

        for (ProfileStatus status : List.of(ProfileStatus.EDITOR, ProfileStatus.CUSTOM_EDITOR, ProfileStatus.OFFLINE)) {
            LanguageManager.getConfig().set("ACTION-BAR.LOBBY", "LOBBY");
            profile.setStatus(ProfileStatus.LOBBY);
            assertTrue(actionBar.getActiveMessages().containsKey(STATE_MESSAGE_ID));
            profile.setStatus(status);
            assertFalse(actionBar.getActiveMessages().containsKey(STATE_MESSAGE_ID));
        }
    }

    @Test
    void disabledConfigurationDoesNotCreateAStateMessageOrRunnable() {
        ConfigManager.getConfig().set("ACTION-BAR.ENABLED", false);
        profile.setStatus(ProfileStatus.QUEUE);

        assertFalse(actionBar.getActiveMessages().containsKey(STATE_MESSAGE_ID));
        assertNull(actionBar.getActionBarRunnable());
    }

    @Test
    void higherPriorityGameplayMessageWinsUntilRemoved() {
        profile.setStatus(ProfileStatus.LOBBY);
        actionBar.setMessage("test_alert", "Alert", -1, ActionBarPriority.HIGH);
        assertEquals("test_alert", actionBar.getLastWinnerId());

        profile.setStatus(ProfileStatus.MATCH);
        assertEquals("test_alert", actionBar.getLastWinnerId());

        actionBar.removeMessage("test_alert");
        assertEquals(STATE_MESSAGE_ID, actionBar.getLastWinnerId());
        assertEquals("MATCH", actionBar.getLastWinnerPlainText());
    }

    @Test
    void messageRefreshReadsUpdatedLanguageAndPlayerName() {
        LanguageManager.getConfig().set("ACTION-BAR.LOBBY", "Hello %player%");
        profile.setStatus(ProfileStatus.LOBBY);
        assertEquals("Hello " + player.getName(), actionBar.getLastWinnerPlainText());

        LanguageManager.getConfig().set("ACTION-BAR.LOBBY", "Updated %player%");
        tick(20);
        assertEquals("Updated " + player.getName(), actionBar.getLastWinnerPlainText());
    }

    @Test
    void quitClearsMessagesAndStopsTheRunnable() {
        profile.setStatus(ProfileStatus.LOBBY);
        actionBar.setMessage("test_alert", "Alert", -1, ActionBarPriority.HIGH);
        assertFalse(actionBar.getActiveMessages().isEmpty());
        assertTrue(actionBar.getActionBarRunnable() != null);

        quit(player);

        assertTrue(actionBar.getActiveMessages().isEmpty());
        assertNull(actionBar.getActionBarRunnable());
    }
}

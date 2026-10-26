package dev.nandi0813.practice.manager.queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.util.placeholderapi.PlayerExpansion;
import org.bukkit.Material;
import org.bukkit.entity.ItemDisplay;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class QueueHeadIconTest extends PluginTestBase {

    private static final String CONFIG_PATH = "QUEUE.HEAD-ICON.ENABLED";

    private static NormalLadder ladder;

    private boolean originalEnabled;
    private PlayerMock owner;
    private PlayerMock viewer;

    @BeforeAll
    static void setUpLadder() {
        ladder = Fixtures.ladder("QIconSword", LadderType.BASIC, WeightClassType.UNRANKED);
    }

    @BeforeEach
    void setUp() {
        originalEnabled = ConfigManager.getBoolean(CONFIG_PATH);
        owner = join("QIconOwner");
        viewer = join("QIconViewer");
    }

    @AfterEach
    void tearDown() {
        ConfigManager.getConfig().set(CONFIG_PATH, originalEnabled);
        if (owner.isOnline()) QueueManager.getInstance().leaveAllQueues(owner);
        if (viewer.isOnline()) QueueManager.getInstance().leaveAllQueues(viewer);
        if (owner.isOnline()) quit(owner);
        if (viewer.isOnline()) quit(viewer);
    }

    @Test
    void disabledByDefaultSpawnsNothing() {
        ConfigManager.getConfig().set(CONFIG_PATH, false);
        QueueManager.getInstance().createUnrankedQueue(owner, ladder);
        tick(11);

        assertNull(QueueManager.getInstance().getQueue(owner).getHeadIcon().getDisplay());
    }

    @Test
    void enabledShowsLadderIconToLobbyViewersAndFollowsOwner() {
        ConfigManager.getConfig().set(CONFIG_PATH, true);
        QueueManager.getInstance().createUnrankedQueue(owner, ladder);
        tick(11);

        ItemDisplay display =
                QueueManager.getInstance().getQueue(owner).getHeadIcon().getDisplay();
        assertNotNull(display);
        assertTrue(display.isValid());
        assertEquals(Material.DIAMOND_SWORD, display.getItemStack().getType());
        assertFalse(display.isVisibleByDefault());
        assertTrue(viewer.canSee(display));

        Profile viewerProfile = ProfileManager.getInstance().getProfile(viewer);
        viewerProfile.setStatus(ProfileStatus.MATCH);
        tick(11);
        assertFalse(viewer.canSee(display));
        viewerProfile.setStatus(ProfileStatus.LOBBY);

        owner.teleport(owner.getLocation().add(5, 0, 0));
        tick(1);
        assertEquals(owner.getLocation().getX(), display.getLocation().getX(), 0.01);
        assertEquals(owner.getLocation().getY() + 2.5, display.getLocation().getY(), 0.01);
    }

    @Test
    void leavingQueueRemovesIcon() {
        ConfigManager.getConfig().set(CONFIG_PATH, true);
        QueueManager.getInstance().createUnrankedQueue(owner, ladder);
        tick(11);
        ItemDisplay display =
                QueueManager.getInstance().getQueue(owner).getHeadIcon().getDisplay();
        assertNotNull(display);
        assertTrue(viewer.canSee(display));

        QueueManager.getInstance().leaveAllQueues(owner);

        assertFalse(display.isValid());
        assertFalse(viewer.canSee(display));
    }

    @Test
    void quitRemovesIcon() {
        ConfigManager.getConfig().set(CONFIG_PATH, true);
        QueueManager.getInstance().createUnrankedQueue(owner, ladder);
        tick(2);
        ItemDisplay display =
                QueueManager.getInstance().getQueue(owner).getHeadIcon().getDisplay();
        assertNotNull(display);

        quit(owner);

        assertFalse(display.isValid());
    }

    @Test
    void queueLadderPlaceholderReturnsQueuedLadder() {
        PlayerExpansion expansion = new PlayerExpansion("zpp");
        QueueManager.getInstance().createUnrankedQueue(owner, ladder);
        assertEquals(ladder.getDisplayName(), expansion.onRequest(owner, "queue_ladder"));

        QueueManager.getInstance().leaveAllQueues(owner);
        assertEquals("", expansion.onRequest(owner, "queue_ladder"));
    }
}

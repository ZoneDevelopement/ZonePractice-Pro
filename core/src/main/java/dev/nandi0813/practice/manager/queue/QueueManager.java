package dev.nandi0813.practice.manager.queue;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.util.ArenaPrefetch;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.division.Division;
import dev.nandi0813.practice.manager.division.DivisionManager;
import dev.nandi0813.practice.manager.fight.match.enums.WeightClass;
import dev.nandi0813.practice.manager.fight.util.PlayerUtil;
import dev.nandi0813.practice.manager.follow.FollowManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.group.Group;
import dev.nandi0813.practice.util.Common;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

@Getter
public class QueueManager implements Listener {

    private static final String MULTI_QUEUE_CONFIG_PATH = "QUEUE.MULTI";
    private static final String MULTI_QUEUE_PERMISSION_DEFAULT = "zpp.queue.multi";

    private static QueueManager instance;

    public static QueueManager getInstance() {
        if (instance == null) instance = new QueueManager();
        return instance;
    }

    /** Removes queue head icons on disable without creating the manager late. */
    public static void removeHeadIcons() {
        if (instance != null) instance.queues.forEach(Queue::removeHeadIcon);
    }

    private final List<Queue> queues = new CopyOnWriteArrayList<>();

    private QueueManager() {
        Bukkit.getPluginManager().registerEvents(this, ZonePractice.getInstance());
    }

    public Queue getQueue(final Player queuePlayer) {
        for (Queue queue : queues) if (queue.getPlayer() == queuePlayer) return queue;
        return null;
    }

    public int getQueueSize(final Ladder ladder, final boolean ranked) {
        if (!(ladder instanceof NormalLadder normalLadder)) {
            return 0;
        }

        int size = 0;
        for (Queue queue : queues) if (queue.isRanked() == ranked && queue.isQueued(normalLadder)) size++;
        return size;
    }

    public int getQueueSize(final Ladder ladder) {
        if (!(ladder instanceof NormalLadder normalLadder)) {
            return 0;
        }

        int size = 0;
        for (Queue queue : queues) if (queue.isQueued(normalLadder)) size++;
        return size;
    }

    public void createUnrankedQueue(Player player, NormalLadder ladder) {
        createUnrankedQueue(player, ladder, false);
    }

    public void createUnrankedQueue(Player player, NormalLadder ladder, boolean keepInventoryOpen) {
        if (!QueueModes.unrankedEnabled()) {
            Common.sendLang(player, "COMMAND.QUEUES.UNRANKED.DISABLED");
            return;
        }

        if (ladder.isFrozen()) {
            Common.sendLang(player, "QUEUES.UNRANKED.LADDER-FROZEN", "%ladder%", ladder.getDisplayName());
            return;
        }

        if (!ladder.isEnabled()) {
            Common.sendLang(player, "QUEUES.UNRANKED.LADDER-DISABLED", "%ladder%", ladder.getDisplayName());
            return;
        }

        toggleQueue(player, ladder, false, keepInventoryOpen);
        if (getQueue(player) != null) ArenaPrefetch.prefetch(ladder); // Warm a likely arena while the player waits.
    }

    public void createRankedQueue(Player player, NormalLadder ladder) {
        createRankedQueue(player, ladder, false);
    }

    public void createRankedQueue(Player player, NormalLadder ladder, boolean keepInventoryOpen) {
        if (!QueueModes.rankedEnabled()) {
            Common.sendLang(player, "COMMAND.QUEUES.RANKED.DISABLED");
            return;
        }

        if (ladder.isFrozen()) {
            Common.sendLang(player, "QUEUES.RANKED.LADDER-FROZEN", "%ladder%", ladder.getDisplayName());
            return;
        }

        if (!ladder.isEnabled()) {
            Common.sendLang(player, "QUEUES.RANKED.LADDER-DISABLED", "%ladder%", ladder.getDisplayName());
            return;
        }

        if (PlayerUtil.getPing(player) > ConfigManager.getInt("QUEUE.RANKED.MAX-PING")) {
            Common.sendLang(player, "QUEUES.RANKED.HIGH-PING");
            if (!keepInventoryOpen) {
                player.closeInventory();
            }
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);

        if (!player.hasPermission("zpp.bypass.ranked.requirements")) {
            Division requirement = DivisionManager.getInstance().getMinimumForRanked();
            if (requirement != null && !DivisionManager.getInstance().meetsMinimumForRanked(profile)) {
                DivisionManager.getInstance().sendRankedRequirement(player, profile);

                if (!keepInventoryOpen) {
                    player.closeInventory();
                }
                return;
            }
        }

        if (!Group.hasLeft(profile.getRankedLeft()) && !player.hasPermission("zpp.bypass.ranked.limit")) {
            Common.sendLang(player, "COMMAND.QUEUES.RANKED.NO-RANKED-LEFT");
            if (!keepInventoryOpen) {
                player.closeInventory();
            }
            return;
        }

        if (profile.getRankedBan().isBanned()) {
            String bannerName = "Console";
            if (profile.getRankedBan().getBanner() != null
                    && profile.getRankedBan().getBanner().getPlayer() != null) {
                bannerName = profile.getRankedBan().getBanner().getPlayer().getName();
            }

            Common.sendLang(
                    player,
                    "QUEUES.RANKED.BANNED",
                    "%banner%",
                    bannerName != null ? bannerName : "",
                    "%reason%",
                    profile.getRankedBan().getReason() == null
                            ? LanguageManager.getString("QUEUES.RANKED.NO-REASON")
                            : profile.getRankedBan().getReason());

            if (!keepInventoryOpen) {
                player.closeInventory();
            }
            return;
        }

        toggleQueue(player, ladder, true, keepInventoryOpen);
        if (getQueue(player) != null) ArenaPrefetch.prefetch(ladder); // Warm a likely arena while the player waits.
    }

    public void endAllQueuesForPlayer(Player player, boolean foundMatch, String message) {
        Queue queue = getQueue(player);
        if (queue != null) {
            queue.endQueue(foundMatch, message);
        }
    }

    /** Ends the regular queue, custom-kit join search or hosted custom-kit queue of the player. */
    public void leaveAllQueues(Player player) {
        Queue queue = getQueue(player);
        if (queue != null) {
            endAllQueuesForPlayer(player, false, null);
            return;
        }

        if (CustomKitQueueManager.getInstance().cancelJoinSearch(player, true, true)) {
            return;
        }

        CustomKitQueueManager.getInstance().cancelHostedQueue(player, true, true);
    }

    public void leaveQueue(Player player, NormalLadder ladder) {
        Queue queue = getQueue(player);
        if (queue == null || !queue.isQueued(ladder)) {
            return;
        }

        String weightClass = queue.isRanked() ? WeightClass.RANKED.getMMName() : WeightClass.UNRANKED.getMMName();
        if (queue.getQueuedLadders().size() <= 1) {
            endAllQueuesForPlayer(
                    player,
                    false,
                    LanguageManager.getString("QUEUES.QUEUE-STOPPED")
                            .replace("%weightClass%", weightClass)
                            .replace("%ladder%", ladder.getDisplayName()));
            return;
        }

        queue.removeLadder(ladder);
        Common.sendLang(
                player, "QUEUES.QUEUE-STOPPED", "%weightClass%", weightClass, "%ladder%", ladder.getDisplayName());
    }

    public boolean isMultiQueueAllowed(Player player) {
        if (!ConfigManager.getBoolean(MULTI_QUEUE_CONFIG_PATH + ".ENABLED")) {
            return false;
        }

        String permission = getMultiQueuePermissionNode();
        return player.hasPermission(permission);
    }

    private String getMultiQueuePermissionNode() {
        String path = MULTI_QUEUE_CONFIG_PATH + ".PERMISSION";
        String permission = ConfigManager.getString(path);
        return permission.isEmpty() ? MULTI_QUEUE_PERMISSION_DEFAULT : permission;
    }

    private int getMultiQueueLimit() {
        return ConfigManager.getInt(MULTI_QUEUE_CONFIG_PATH + ".MAX-LADDERS", 3);
    }

    private void toggleQueue(Player player, NormalLadder ladder, boolean ranked, boolean keepInventoryOpen) {
        if (FollowManager.getInstance().isFollowing(player.getUniqueId())) {
            Common.sendLang(player, "COMMAND.FOLLOW.CANT-QUEUE");
            return;
        }

        Queue existingQueue = getQueue(player);
        boolean allowMultiQueue = isMultiQueueAllowed(player);
        boolean preserveOpenInventory = keepInventoryOpen && allowMultiQueue;

        if (existingQueue != null && existingQueue.isRanked() != ranked) {
            Common.sendLang(player, "QUEUES.MULTI.CANT-MIX-TYPES");
            return;
        }

        if (existingQueue == null) {
            if (!preserveOpenInventory) {
                player.closeInventory();
            }

            Queue queue = new Queue(player, ladder, ranked, preserveOpenInventory);
            queue.startQueue();
            return;
        }

        if (!allowMultiQueue) {
            if (existingQueue.isQueued(ladder)) {
                endAllQueuesForPlayer(
                        player,
                        false,
                        LanguageManager.getString("QUEUES.QUEUE-STOPPED")
                                .replace(
                                        "%weightClass%",
                                        ranked ? WeightClass.RANKED.getMMName() : WeightClass.UNRANKED.getMMName())
                                .replace("%ladder%", ladder.getDisplayName()));
                return;
            }

            endAllQueuesForPlayer(player, false, null);

            player.closeInventory();

            Queue queue = new Queue(player, ladder, ranked, false);
            queue.startQueue();
            return;
        }

        if (existingQueue.isQueued(ladder)) {
            existingQueue.removeLadder(ladder);

            if (existingQueue.getQueuedLadders().isEmpty()) {
                endAllQueuesForPlayer(
                        player,
                        false,
                        LanguageManager.getString("QUEUES.QUEUE-STOPPED")
                                .replace(
                                        "%weightClass%",
                                        ranked ? WeightClass.RANKED.getMMName() : WeightClass.UNRANKED.getMMName())
                                .replace("%ladder%", ladder.getDisplayName()));
            } else {
                Common.sendLang(
                        player,
                        "QUEUES.QUEUE-STOPPED",
                        "%weightClass%",
                        ranked ? WeightClass.RANKED.getMMName() : WeightClass.UNRANKED.getMMName(),
                        "%ladder%",
                        ladder.getDisplayName());
            }
            return;
        }

        int limit = getMultiQueueLimit();
        if (limit > 0 && existingQueue.getQueuedLadders().size() >= limit) {
            Common.sendLang(player, "QUEUES.MULTI.MAX-LADDERS", "%max%", String.valueOf(limit));
            return;
        }

        existingQueue.addLadder(ladder);
        Common.sendLang(
                player,
                "QUEUES.QUEUE-START",
                "%weightClass%",
                ranked ? WeightClass.RANKED.getMMName() : WeightClass.UNRANKED.getMMName(),
                "%ladder%",
                ladder.getDisplayName());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        Player player = e.getPlayer();
        endAllQueuesForPlayer(player, false, null);
    }
}

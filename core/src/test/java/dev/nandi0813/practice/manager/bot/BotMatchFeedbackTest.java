package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.inventory.inventoryitem.spectatoritems.spectatormodeitems.Match.EliminatedTargetsItem;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Item;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BotMatchFeedbackTest extends PluginTestBase {

    private BotManager manager;
    private Location originalLobby;
    private final List<PlayerMock> players = new ArrayList<>();
    private final List<BotMatch> matches = new ArrayList<>();

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        manager = ZonePractice.getInstance().getBotManager();
        originalLobby = ServerManager.getLobby();
        setField(
                ServerManager.class,
                null,
                "lobby",
                new Location(ArenaWorldUtil.getArenasWorld(), -300, 80, 120, 35, 10));
    }

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        MatchManager registry = MatchManager.getInstance();
        for (BotMatch match : matches) {
            for (PlayerMock player : players) {
                registry.getPlayerMatches().remove(player, match);
                activeMatches().remove(player.getUniqueId(), match);
            }
            registry.getMatches().remove(match.getId(), match);
        }
        for (PlayerMock player : players) quit(player);
        setField(ServerManager.class, null, "lobby", originalLobby);
    }

    @Test
    void eliminatedPartyHumanGetsTargetsItem() throws ReflectiveOperationException {
        PlayerMock humanA = joinTracked("FeedbackHumanA");
        PlayerMock humanB = joinTracked("FeedbackHumanB");
        NormalLadder ladder = Fixtures.ladder("feedback-eliminated", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("feedback-eliminated", ladder);
        BotMatch match = liveMatch(ladder, arena, 2, humanA, humanB);

        eliminate(match, humanA.getUniqueId());

        assertTrue(Arrays.stream(humanA.getInventory().getContents()).anyMatch(EliminatedTargetsItem::isItem));
    }

    @Test
    void eliminatedHumanOpensTargetsWithLivingTeammate() throws ReflectiveOperationException {
        PlayerMock humanA = joinTracked("FeedbackTargetsA");
        PlayerMock humanB = joinTracked("FeedbackTargetsB");
        NormalLadder ladder = Fixtures.ladder("feedback-targets", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("feedback-targets", ladder);
        BotMatch match = liveMatch(ladder, arena, 2, humanA, humanB);

        eliminate(match, humanA.getUniqueId());
        ItemStack targetsItem = Arrays.stream(humanA.getInventory().getContents())
                .filter(EliminatedTargetsItem::isItem)
                .findFirst()
                .orElseThrow();
        humanA.getInventory().setHeldItemSlot(humanA.getInventory().first(targetsItem));

        Bukkit.getPluginManager()
                .callEvent(new PlayerInteractEvent(
                        humanA, Action.RIGHT_CLICK_AIR, targetsItem, null, BlockFace.SELF, EquipmentSlot.HAND));

        assertTrue(Arrays.stream(humanA.getOpenInventory().getTopInventory().getContents())
                .anyMatch(item -> item != null && item.getType() == Material.PLAYER_HEAD));
        assertTrue(match.getSpectatorTargets().contains(humanB));
        assertFalse(match.getSpectatorTargets().contains(humanA));
    }

    @Test
    void closingExclusiveArenaRemovesFloorItems() throws ReflectiveOperationException {
        PlayerMock human = joinTracked("FeedbackFloor");
        NormalLadder ladder = Fixtures.ladder("feedback-floor", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.buildArena("feedback-floor", ladder);
        assertTrue(ArenaManager.isExclusive(arena));
        BotMatch match = liveMatch(ladder, arena, 1, human);
        // On a server the human at the spawn keeps its chunk loaded; MockBukkit loads nothing on teleport.
        arena.getPosition1().getWorld().getChunkAt(arena.getPosition1());
        Item inside = arena.getPosition1().getWorld().dropItem(arena.getPosition1(), new ItemStack(Material.DIRT));
        Location outsideLocation = arena.getPosition2().clone().add(0, 20, 0);
        Item outside = outsideLocation.getWorld().dropItem(outsideLocation, new ItemStack(Material.DIRT));

        match.endMatch();

        assertFalse(inside.isValid());
        assertTrue(outside.isValid());
    }

    @Test
    void shulkerCanBeBrokenAndOpened() throws ReflectiveOperationException {
        PlayerMock human = joinTracked("FeedbackShulker");
        NormalLadder ladder = Fixtures.ladder("feedback-shulker", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("feedback-shulker", ladder);
        liveMatch(ladder, arena, 1, human);
        Block block = arena.getPosition1().getBlock();
        block.setType(Material.SHULKER_BOX);

        PlayerInteractEvent left = new PlayerInteractEvent(human, Action.LEFT_CLICK_BLOCK, null, block, BlockFace.UP);
        Bukkit.getPluginManager().callEvent(left);
        assertFalse(left.isCancelled());
        assertNotEquals(Event.Result.DENY, left.useInteractedBlock());

        PlayerInteractEvent right = new PlayerInteractEvent(human, Action.RIGHT_CLICK_BLOCK, null, block, BlockFace.UP);
        Bukkit.getPluginManager().callEvent(right);
        assertNotEquals(Event.Result.DENY, right.useInteractedBlock());

        Block chest = arena.getPosition1().clone().add(1, 0, 0).getBlock();
        chest.setType(Material.CHEST);
        PlayerInteractEvent chestRight =
                new PlayerInteractEvent(human, Action.RIGHT_CLICK_BLOCK, null, chest, BlockFace.UP);
        Bukkit.getPluginManager().callEvent(chestRight);
        assertEquals(Event.Result.DENY, chestRight.useInteractedBlock());
    }

    @Test
    void shulkerInventoryOpensInLiveMatch() throws ReflectiveOperationException {
        PlayerMock human = joinTracked("FeedbackShulkerInv");
        NormalLadder ladder = Fixtures.ladder("feedback-shulker-inv", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("feedback-shulker-inv", ladder);
        liveMatch(ladder, arena, 1, human);

        human.openInventory(Bukkit.createInventory(null, InventoryType.SHULKER_BOX));
        assertTrue(showsInventory(human, InventoryType.SHULKER_BOX));

        human.openInventory(Bukkit.createInventory(null, InventoryType.CHEST));
        assertFalse(showsInventory(human, InventoryType.CHEST));
    }

    private static boolean showsInventory(PlayerMock human, InventoryType type) {
        Inventory top = human.getOpenInventory().getTopInventory();
        return top != null && top.getType() == type;
    }

    @Test
    void lastHumanKilledIsHealed() throws ReflectiveOperationException {
        PlayerMock human = joinTracked("FeedbackHealed");
        NormalLadder ladder = Fixtures.ladder("feedback-healed", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("feedback-healed", ladder);
        BotMatch match = liveMatch(ladder, arena, 1, human);
        human.setHealth(1.0);

        eliminate(match, human.getUniqueId());

        assertEquals(human.getAttribute(Attribute.MAX_HEALTH).getValue(), human.getHealth());
    }

    @Test
    void enterLivePlaysMatchStartedSound() throws ReflectiveOperationException {
        PlayerMock human = joinTracked("FeedbackSound");
        NormalLadder ladder = Fixtures.ladder("feedback-sound", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("feedback-sound", ladder);
        BotMatch match = liveMatch(ladder, arena, 1, human);
        human.getHeardSounds().clear();

        Method enterLive = BotMatch.class.getDeclaredMethod("enterLive");
        enterLive.setAccessible(true);
        enterLive.invoke(match);

        assertFalse(human.getHeardSounds().isEmpty(), "entering live bot match should play the match-started sound");
    }

    private BotMatch liveMatch(NormalLadder ladder, Arena arena, int teamSize, PlayerMock... humans)
            throws ReflectiveOperationException {
        BotMatch match = new BotMatch(
                manager,
                List.of(humans),
                ladder,
                arena,
                UUID.randomUUID(),
                1,
                teamSize,
                null,
                new BotOptions("test", Map.of()),
                200,
                600);
        matches.add(match);
        for (PlayerMock human : humans) {
            ProfileManager.getInstance().getProfile(human).setStatus(ProfileStatus.MATCH);
            activeMatches().put(human.getUniqueId(), match);
            MatchManager.getInstance().getPlayerMatches().put(human, match);
        }
        setField(BotMatch.class, match, "profileChangedToMatch", true);
        setField(BotMatch.class, match, "state", BotMatch.State.LIVE);
        match.setStatus(MatchStatus.START);
        MatchManager.getInstance().getMatches().put(match.getId(), match);
        match.startNextRound();
        return match;
    }

    private PlayerMock joinTracked(String name) {
        PlayerMock player = join(name);
        players.add(player);
        return player;
    }

    private void eliminate(BotMatch match, UUID id) throws ReflectiveOperationException {
        Method method = BotMatch.class.getDeclaredMethod("eliminate", UUID.class);
        method.setAccessible(true);
        method.invoke(match, id);
    }

    @SuppressWarnings("unchecked")
    private Map<UUID, BotMatch> activeMatches() throws ReflectiveOperationException {
        Field field = BotManager.class.getDeclaredField("active");
        field.setAccessible(true);
        return (Map<UUID, BotMatch>) field.get(manager);
    }

    private static void setField(Class<?> owner, Object target, String name, Object value)
            throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}

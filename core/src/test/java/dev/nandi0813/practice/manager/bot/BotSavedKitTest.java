package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.fight.match.util.CustomKit;
import dev.nandi0813.practice.manager.fight.match.util.MatchFightPlayer;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BotSavedKitTest extends PluginTestBase {

    private BotManager manager;
    private BotMatch match;
    private NormalLadder ladder;
    private Arena arena;
    private PlayerMock humanA;
    private PlayerMock humanB;
    private Profile profileA;
    private Profile profileB;
    private ProfileStatus priorStatusA;
    private ProfileStatus priorStatusB;
    private CustomKit savedKit;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        humanA = join("SavedKitHumanA");
        humanB = join("SavedKitHumanB");
        manager = ZonePractice.getInstance().getBotManager();
        ladder = Fixtures.ladder("bot-saved-kit", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("bot-saved-kit", ladder);
        profileA = ProfileManager.getInstance().getProfile(humanA);
        profileB = ProfileManager.getInstance().getProfile(humanB);
        priorStatusA = profileA.getStatus();
        priorStatusB = profileB.getStatus();
        profileA.setAllowedCustomKits(2);
        profileB.setAllowedCustomKits(2);

        ItemStack[] inventory = new ItemStack[36];
        inventory[4] = new ItemStack(Material.DIAMOND_SWORD);
        inventory[7] = new ItemStack(Material.END_CRYSTAL, 2);
        ItemStack[] armor = new ItemStack[4];
        ItemStack[] extra = new ItemStack[1];
        extra[0] = new ItemStack(Material.TOTEM_OF_UNDYING);
        savedKit = new CustomKit(null, inventory, armor, extra);
        profileA.getUnrankedCustomKits().put(ladder, new HashMap<>(Map.of(1, savedKit)));

        ItemStack[] rankedInventory = new ItemStack[36];
        rankedInventory[0] = new ItemStack(Material.BOW);
        profileA.getRankedCustomKits()
                .put(ladder, new HashMap<>(Map.of(1, new CustomKit(null, rankedInventory, armor, extra))));

        match = new BotMatch(
                manager,
                List.of(humanA, humanB),
                ladder,
                arena,
                UUID.randomUUID(),
                1,
                2,
                null,
                new BotOptions("test", Map.of()),
                200,
                600);
        managerActive().put(humanA.getUniqueId(), match);
        managerActive().put(humanB.getUniqueId(), match);
        match.startNextRound();
        match.setStatus(MatchStatus.START);
        for (PlayerMock human : List.of(humanA, humanB)) {
            ProfileManager.getInstance().getProfile(human).setStatus(ProfileStatus.MATCH);
            MatchManager.getInstance().getPlayerMatches().put(human, match);
        }
    }

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        if (match != null) {
            MatchManager matches = MatchManager.getInstance();
            matches.getPlayerMatches().remove(humanA, match);
            matches.getPlayerMatches().remove(humanB, match);
            managerActive().remove(humanA.getUniqueId(), match);
            managerActive().remove(humanB.getUniqueId(), match);
        }
        if (profileA != null) profileA.setStatus(priorStatusA);
        if (profileB != null) profileB.setStatus(priorStatusB);
        if (humanB != null && humanB.isOnline()) quit(humanB);
        if (humanA != null && humanA.isOnline()) quit(humanA);
    }

    @Test
    void humanSelectsSavedUnrankedLayoutAndItPersistsAcrossRounds() {
        MatchFightPlayer fighter = match.getMatchPlayers().get(humanA);
        assertFalse(fighter.isHasChosenKit());

        fighter.setKitChooserOrKit(null);
        assertEquals(Material.ENCHANTED_BOOK, humanA.getInventory().getItem(0).getType());
        assertEquals(Material.ENCHANTED_BOOK, humanA.getInventory().getItem(8).getType());
        assertNull(humanA.getInventory().getItem(7));

        fireKitChoice(humanA, 0);
        assertTrue(fighter.isHasChosenKit());
        assertEquals(Material.DIAMOND_SWORD, humanA.getInventory().getItem(4).getType());
        assertEquals(Material.END_CRYSTAL, humanA.getInventory().getItem(7).getType());
        assertEquals(2, humanA.getInventory().getItem(7).getAmount());
        assertEquals(
                Material.TOTEM_OF_UNDYING,
                humanA.getInventory().getItemInOffHand().getType());
        assertFalse(hasMaterial(humanA, Material.BOW));

        humanA.getInventory().clear();
        fighter.setKitChooserOrKit(null);
        assertEquals(Material.DIAMOND_SWORD, humanA.getInventory().getItem(4).getType());
        assertEquals(Material.END_CRYSTAL, humanA.getInventory().getItem(7).getType());
        assertEquals(
                Material.TOTEM_OF_UNDYING,
                humanA.getInventory().getItemInOffHand().getType());

        humanA.getInventory().getItem(7).setAmount(1);
        assertEquals(2, savedKit.getInventory()[7].getAmount());
    }

    @Test
    void humanCanSelectDefaultKitAndItPersistsAcrossRounds() {
        MatchFightPlayer fighter = match.getMatchPlayers().get(humanA);
        fighter.setKitChooserOrKit(null);
        fireKitChoice(humanA, 8);

        assertTrue(fighter.isHasChosenKit());
        assertEquals(Material.DIAMOND_SWORD, humanA.getInventory().getItem(0).getType());
        assertFalse(hasMaterial(humanA, Material.END_CRYSTAL));
        assertFalse(hasMaterial(humanA, Material.TOTEM_OF_UNDYING));

        humanA.getInventory().clear();
        fighter.setKitChooserOrKit(null);
        assertEquals(Material.DIAMOND_SWORD, humanA.getInventory().getItem(0).getType());
        assertFalse(hasMaterial(humanA, Material.END_CRYSTAL));
        assertFalse(hasMaterial(humanA, Material.TOTEM_OF_UNDYING));
    }

    @Test
    void noSavedKitsOrNoPermissionUsesOnlyDefaultKit() {
        MatchFightPlayer humanBPlayer = match.getMatchPlayers().get(humanB);
        assertTrue(humanBPlayer.isHasChosenKit());
        humanBPlayer.setKitChooserOrKit(null);
        assertEquals(Material.DIAMOND_SWORD, humanB.getInventory().getItem(0).getType());

        profileA.setAllowedCustomKits(0);
        BotMatch noPermissionMatch = new BotMatch(
                manager,
                List.of(humanA, humanB),
                ladder,
                arena,
                UUID.randomUUID(),
                1,
                2,
                null,
                new BotOptions("test", Map.of()),
                200,
                600);
        MatchFightPlayer noPermissionFighter =
                noPermissionMatch.getMatchPlayers().get(humanA);
        assertTrue(noPermissionFighter.isHasChosenKit());
        noPermissionFighter.setKitChooserOrKit(null);
        assertEquals(Material.DIAMOND_SWORD, humanA.getInventory().getItem(0).getType());
        assertFalse(hasMaterial(humanA, Material.END_CRYSTAL));
    }

    private static void fireKitChoice(Player player, int slot) {
        player.getInventory().setHeldItemSlot(slot);
        PlayerInteractEvent event = new PlayerInteractEvent(
                player, Action.RIGHT_CLICK_AIR, player.getInventory().getItemInMainHand(), null, BlockFace.SELF);
        Bukkit.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
    }

    private static boolean hasMaterial(Player player, Material material) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) return true;
        }
        for (ItemStack item : player.getInventory().getArmorContents()) {
            if (item != null && item.getType() == material) return true;
        }
        for (ItemStack item : player.getInventory().getExtraContents()) {
            if (item != null && item.getType() == material) return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private Map<UUID, BotMatch> managerActive() throws ReflectiveOperationException {
        Field active = BotManager.class.getDeclaredField("active");
        active.setAccessible(true);
        return (Map<UUID, BotMatch>) active.get(manager);
    }
}

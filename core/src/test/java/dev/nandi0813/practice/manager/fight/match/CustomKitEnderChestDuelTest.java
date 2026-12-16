package dev.nandi0813.practice.manager.fight.match;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.util.CustomKit;
import dev.nandi0813.practice.manager.fight.match.util.MatchFightPlayer;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class CustomKitEnderChestDuelTest extends PluginTestBase {

    private static NormalLadder ladderWithEnderChest(String name) {
        NormalLadder ladder = Fixtures.ladder(name, LadderType.BASIC, WeightClassType.UNRANKED);
        Fixtures.arena(name + "Arena", ladder);
        ItemStack[] enderChest = new ItemStack[27];
        enderChest[3] = new ItemStack(Material.DIAMOND, 2);
        enderChest[5] = new ItemStack(Material.GOLD_INGOT, 1);
        ladder.getKitData().setEnderChest(enderChest);
        return ladder;
    }

    private static void saveKitWithEnderChest(PlayerMock player, NormalLadder ladder, ItemStack[] layout) {
        ItemStack[] inventory = new ItemStack[36];
        inventory[4] = new ItemStack(Material.DIAMOND_SWORD);
        CustomKit kit = new CustomKit(null, inventory, new ItemStack[4], new ItemStack[1]);
        kit.setEnderChest(layout);

        Profile profile = ProfileManager.getInstance().getProfile(player);
        profile.setAllowedCustomKits(1);
        profile.getUnrankedCustomKits().put(ladder, new HashMap<>(Map.of(1, kit)));
    }

    private static Match startDuelChoosingKitOne(PlayerMock a, PlayerMock b, NormalLadder ladder) {
        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        Match match = MatchManager.getInstance().getPlayerMatches().get(a);
        MatchFightPlayer fight = match.getMatchPlayers().get(a);
        fight.setChosenKit(0, null);
        tickUntil(() -> match.getStatus() == MatchStatus.LIVE, 300, "match live");
        return match;
    }

    @Test
    void validReorderedLayoutIsUsedAfterTheKitIsApplied() {
        NormalLadder ladder = ladderWithEnderChest("CkEcValid");
        PlayerMock a = join("CkEcValidA");
        PlayerMock b = join("CkEcValidB");

        ItemStack[] layout = new ItemStack[27];
        layout[0] = new ItemStack(Material.GOLD_INGOT, 1);
        layout[8] = new ItemStack(Material.DIAMOND, 2);
        saveKitWithEnderChest(a, ladder, layout);

        Match match = startDuelChoosingKitOne(a, b, ladder);
        MatchFightPlayer fight = match.getMatchPlayers().get(a);
        assertEquals(Material.GOLD_INGOT, fight.getEnderChest().getItem(0).getType());
        assertEquals(Material.DIAMOND, fight.getEnderChest().getItem(8).getType());

        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(match), 400, "match end");
        quit(a);
        quit(b);
    }

    @Test
    void invalidLayoutFallsBackToTheLadderDefault() {
        NormalLadder ladder = ladderWithEnderChest("CkEcInvalid");
        PlayerMock a = join("CkEcInvalidA");
        PlayerMock b = join("CkEcInvalidB");

        ItemStack[] layout = new ItemStack[27];
        layout[0] = new ItemStack(Material.GOLD_INGOT, 1);
        saveKitWithEnderChest(a, ladder, layout);

        Match match = startDuelChoosingKitOne(a, b, ladder);
        MatchFightPlayer fight = match.getMatchPlayers().get(a);
        assertEquals(Material.DIAMOND, fight.getEnderChest().getItem(3).getType());
        assertEquals(2, fight.getEnderChest().getItem(3).getAmount());
        assertEquals(Material.GOLD_INGOT, fight.getEnderChest().getItem(5).getType());

        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(match), 400, "match end");
        quit(a);
        quit(b);
    }
}

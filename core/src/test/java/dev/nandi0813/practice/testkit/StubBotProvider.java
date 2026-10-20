package dev.nandi0813.practice.testkit;

import dev.nandi0813.api.Interface.BotOpponent;
import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.api.Interface.BotProvider;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

public final class StubBotProvider implements BotProvider {

    private final boolean throwing;

    public StubBotProvider(boolean throwing) {
        this.throwing = throwing;
    }

    @Override
    public String getId() {
        return "test-bots";
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public String getUnavailableReason() {
        return null;
    }

    @Override
    public BotOptions getDefaultOptions() {
        return new BotOptions("Test", Map.of());
    }

    @Override
    public String getSetupCommand() {
        return "botpractice";
    }

    @Override
    public boolean isSupportedItem(ItemStack item) {
        if (throwing) throw new IllegalStateException("kit check failed");
        Material type = item.getType();
        if (type == Material.DIAMOND_AXE || type == Material.FISHING_ROD) return false;
        return !(item.getItemMeta() instanceof PotionMeta meta && meta.getBasePotionType() == PotionType.STRONG_POISON);
    }

    @Override
    public BotOpponent spawn(UUID entityId, Location location, BotOptions options) {
        throw new UnsupportedOperationException();
    }
}

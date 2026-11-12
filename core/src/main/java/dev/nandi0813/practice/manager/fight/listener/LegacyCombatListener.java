package dev.nandi0813.practice.manager.fight.listener;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.bot.BotManager;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.util.Vector;

public class LegacyCombatListener implements Listener {

    private static final String BLAST_PREFIX = "enchantment.blast_protection/";

    private final NamespacedKey blastKey;

    public LegacyCombatListener() {
        blastKey = new NamespacedKey(ZonePractice.getInstance(), "legacy_blast_protection");
    }

    /** Resolves the ladder the player is fighting on, or null outside a fight (same order as the pearl cooldown). */
    static Ladder ladderOf(Player player) {
        BotManager manager = ZonePractice.getInstance().getBotManager();
        BotMatch botMatch = manager == null ? null : manager.getCombatMatch(player);
        if (botMatch != null) return botMatch.getState() == BotMatch.State.LIVE ? botMatch.getLadder() : null;

        Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
        if (match != null) return match.getLadder();

        FFA ffa = FFAManager.getInstance().getFFAByPlayer(player);
        if (ffa != null) return ffa.getPlayers().get(player);

        return null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPearlLand(PlayerTeleportEvent e) {
        if (e.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) return;

        Ladder ladder = ladderOf(e.getPlayer());
        if (ladder != null && ladder.isLegacyPearlVelocity()) e.getPlayer().setVelocity(new Vector());
    }

    // Explosions read knockback resistance after a non-cancelled damage event, so refreshing here is exact.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplosionDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player player)) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_EXPLOSION
                && e.getCause() != EntityDamageEvent.DamageCause.BLOCK_EXPLOSION) return;

        Ladder ladder = ladderOf(player);
        refreshBlastProtection(player, ladder != null && ladder.isLegacyBlastProtection());
    }

    void refreshBlastProtection(Player player, boolean legacy) {
        AttributeInstance attribute = player.getAttribute(Attribute.EXPLOSION_KNOCKBACK_RESISTANCE);
        if (attribute != null) refreshBlastProtection(attribute, legacy);
    }

    // Split out so tests can pass a standalone attribute: MockBukkit has no default for this attribute.
    void refreshBlastProtection(AttributeInstance attribute, boolean legacy) {
        attribute.removeModifier(blastKey);
        if (!legacy) return;

        double sum = 0;
        double max = 0;
        for (AttributeModifier modifier : attribute.getModifiers()) {
            NamespacedKey key = modifier.getKey();
            if (!key.getNamespace().equals(NamespacedKey.MINECRAFT)
                    || !key.getKey().startsWith(BLAST_PREFIX)
                    || modifier.getOperation() != AttributeModifier.Operation.ADD_NUMBER
                    || modifier.getAmount() <= 0) continue;
            sum += modifier.getAmount();
            max = Math.max(max, modifier.getAmount());
        }
        if (sum > max)
            attribute.addTransientModifier(new AttributeModifier(
                    blastKey, max - sum, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
    }

    public void shutdown() {
        for (Player player : Bukkit.getOnlinePlayers()) refreshBlastProtection(player, false);
    }
}

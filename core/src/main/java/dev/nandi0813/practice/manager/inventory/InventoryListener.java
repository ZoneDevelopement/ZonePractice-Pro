package dev.nandi0813.practice.manager.inventory;

import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.api.HotbarItemRegistryImpl;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.util.PlayerUtil;
import dev.nandi0813.practice.manager.inventory.inventories.LobbyInventory;
import dev.nandi0813.practice.manager.inventory.inventories.StaffInventory;
import dev.nandi0813.practice.manager.inventory.inventoryitem.InvItem;
import dev.nandi0813.practice.manager.inventory.inventoryitem.lobbyitems.QueueInvItem;
import dev.nandi0813.practice.manager.inventory.inventoryitem.lobbyitems.UnrankedInvItem;
import dev.nandi0813.practice.manager.inventory.inventoryitem.staffitems.CheckInventoryInvItem;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.cosmetics.CosmeticsData;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.manager.server.WorldEnum;
import dev.nandi0813.practice.util.Common;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.NPC;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.util.Vector;

public class InventoryListener implements Listener, PacketListener {

    private static final String LOBBY_PROTECTION_PATH = "PLAYER.LOBBY-PROTECTION.";
    // Entity clicks are recorded on the netty thread; the click event runs on the main thread a few ticks later under
    // load.
    private static final int ENTITY_INTERACT_WINDOW_TICKS = 5;

    private final Map<UUID, Integer> spearLungeTicks = new HashMap<>();
    private final Map<UUID, Integer> lastEntityInteractTicks = new ConcurrentHashMap<>();

    @Override
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPacketType() != PacketType.Play.Client.INTERACT_ENTITY) {
            return;
        }

        UUID uuid = event.getUser().getUUID();
        if (uuid != null) {
            lastEntityInteractTicks.put(uuid, Bukkit.getCurrentTick());
        }
    }

    private boolean isTargetingInteractable(PlayerInteractEvent event) {
        Integer interactTick = lastEntityInteractTicks.get(event.getPlayer().getUniqueId());
        if (interactTick != null && Bukkit.getCurrentTick() - interactTick <= ENTITY_INTERACT_WINDOW_TICKS) {
            return true;
        }

        Block clickedBlock = event.getClickedBlock();
        return event.getAction() == Action.RIGHT_CLICK_BLOCK
                && clickedBlock != null
                && clickedBlock.getType().isInteractable();
    }

    @EventHandler
    public void onPlayerInteractWithInvItem(PlayerInteractEvent e) {
        if (e.getHand() == EquipmentSlot.OFF_HAND) {
            Action action = e.getAction();
            if ((action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK)
                    && isTaggedCosmetic(e.getPlayer().getInventory().getItemInOffHand())
                    && !e.getPlayer()
                            .getInventory()
                            .getItemInMainHand()
                            .getType()
                            .isAir()) {
                e.setCancelled(true);
                e.setUseItemInHand(Event.Result.DENY);
            }
            return;
        }

        if (e.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        switch (profile.getStatus()) {
            case EVENT:
            case MATCH:
            case FFA:
            case CUSTOM_EDITOR:
            case EDITOR:
                return;
        }

        Inventory inventory = InventoryManager.getInstance().getPlayerInventory(player);
        if (inventory == null) return;

        ItemStack item = e.getItem();
        if (item == null || item.getType().equals(Material.AIR)) return;

        Action action = e.getAction();
        if (!action.equals(Action.RIGHT_CLICK_AIR) && !action.equals(Action.RIGHT_CLICK_BLOCK)) return;
        if (HotbarItemRegistryImpl.getInstance().handleUse(player, item)) {
            e.setCancelled(true);
            e.setUseItemInHand(Event.Result.DENY);
            return;
        }

        if (ServerManager.getLobby() == null) {
            Common.sendConsoleMMMessage(
                    "<red>Please set the lobby (/prac lobby set) and restart the server before doing anything.");
            return;
        }

        InvItem invItem =
                inventory instanceof LobbyInventory lobbyInventory ? lobbyInventory.getRematchHoldItem(item) : null;
        if (invItem == null) {
            String itemDisplayName = Common.getItemDisplayName(item);
            if (isInLobbyWorld(player) && !player.hasPermission("zpp.admin")) {
                invItem = inventory.getHoldItem(
                        itemDisplayName,
                        item.getType(),
                        e.getPlayer().getInventory().getHeldItemSlot());
            } else {
                int slot = -1;
                if (profile.getStatus().equals(ProfileStatus.QUEUE)) {
                    slot = e.getPlayer().getInventory().getHeldItemSlot();
                }

                invItem = inventory.getHoldItem(itemDisplayName, item.getType(), slot);
            }
        }

        if (invItem != null) {
            e.setCancelled(true);
            e.setUseItemInHand(Event.Result.DENY);
            invItem.handleClickEvent(player);
        }
    }

    @EventHandler
    public void onLobbyInteractProtection(PlayerInteractEvent e) {
        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;
        ProfileStatus profileStatus = profile.getStatus();

        if (isLobbyStatus(profileStatus)) {
            if (!isLobbyProtectionAllowed("allow-lobby-interact") && !player.hasPermission("zpp.admin")) {

                Block clickedBlock = e.getClickedBlock();
                if (clickedBlock == null) return;

                Action action = e.getAction();
                Material type = clickedBlock.getType();

                if (action == Action.PHYSICAL && Tag.PRESSURE_PLATES.isTagged(type)) {
                    e.setCancelled(true);
                    return;
                }

                if ((action == Action.RIGHT_CLICK_BLOCK || action == Action.LEFT_CLICK_BLOCK)
                        && (Tag.TRAPDOORS.isTagged(type) || isProtectedWorkstation(type))) {
                    e.setCancelled(true);
                }
            }

            return;
        }
    }

    @EventHandler
    public void onLobbyWorkstationOpen(InventoryOpenEvent e) {
        if (!(e.getPlayer() instanceof Player player)) {
            return;
        }

        if (!isInLobbyWorld(player) || player.hasPermission("zpp.admin")) {
            return;
        }

        if (e.getInventory().getHolder() instanceof BlockState blockState
                && isProtectedWorkstation(blockState.getType())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerInteractWithEntity(PlayerInteractEntityEvent e) {
        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        switch (profile.getStatus()) {
            case EVENT:
            case MATCH:
            case FFA:
            case CUSTOM_EDITOR:
            case EDITOR:
                return;
        }

        if (!(e.getRightClicked() instanceof Player target)) return;
        if (ProfileManager.getInstance().getProfile(target) == null) return;

        // Staff mode: check inventory item
        if (profile.isStaffMode()) {
            Inventory inventory = InventoryManager.getInstance().getPlayerInventory(player);
            if (inventory == null) return;

            if (inventory instanceof StaffInventory) {
                ItemStack itemInHand = PlayerUtil.getPlayerMainHand(player);
                InvItem invItem = inventory.getInvItem(Common.getItemDisplayName(itemInHand), itemInHand.getType());

                if (invItem instanceof CheckInventoryInvItem checkInventoryInvItem) {
                    checkInventoryInvItem.handleClickEvent(player, target);
                }
            }
        }
    }

    // Sword-to-duel: when in lobby, hitting a player with the unranked sword sends a duel request
    // Only triggers when the player is holding the unranked item
    @EventHandler
    public void onPlayerAttackEntity(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player player)) return;

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        if (isNpcEntity(e.getEntity())) {
            return;
        }

        if (!(e.getEntity() instanceof Player target)) return;

        if (ConfigManager.getBoolean("MATCH-SETTINGS.DUEL.SWORD-TO-DUEL")
                && profile.getStatus().equals(ProfileStatus.LOBBY)
                && !profile.isParty()
                && player.hasPermission("zpp.duel")) {

            Profile targetProfile = ProfileManager.getInstance().getProfile(target);
            if (targetProfile == null) {
                return;
            }

            Inventory inventory = InventoryManager.getInstance().getPlayerInventory(player);
            if (inventory == null) return;
            ItemStack itemInHand = PlayerUtil.getPlayerMainHand(player);
            if (itemInHand.getType() == Material.AIR || !itemInHand.hasItemMeta()) return;

            InvItem heldInvItem = inventory.getInvItem(Common.getItemDisplayName(itemInHand), itemInHand.getType());
            if (!(heldInvItem instanceof UnrankedInvItem) && !(heldInvItem instanceof QueueInvItem)) return;

            e.setCancelled(true);
            player.performCommand("duel " + target.getName());
        }
    }

    /*
     * Disable player from interacting with the inventory
     */
    @EventHandler
    public void onBlockBreak(BlockBreakEvent e) {
        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;
        ProfileStatus profileStatus = profile.getStatus();

        if (isLobbyStatus(profileStatus)) {
            if (!isLobbyProtectionAllowed("allow-block-break") && !player.hasPermission("zpp.admin")) {
                e.setCancelled(true);
            }
            return;
        }

        switch (profileStatus) {
            case QUEUE:
            case STAFF_MODE:
            case CUSTOM_EDITOR:
            case EDITOR:
                e.setCancelled(true);
                break;
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent e) {
        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;
        ProfileStatus profileStatus = profile.getStatus();

        if (isLobbyStatus(profileStatus)) {
            if (!isLobbyProtectionAllowed("allow-block-place") && !player.hasPermission("zpp.admin")) {
                e.setCancelled(true);
            }
            return;
        }

        switch (profileStatus) {
            case QUEUE:
            case STAFF_MODE:
            case CUSTOM_EDITOR:
            case EDITOR:
                e.setCancelled(true);
                break;
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;
        ProfileStatus profileStatus = profile.getStatus();

        ItemStack currentItem = e.getCurrentItem();
        ItemStack cursorItem = e.getCursor();
        // A number key moves the hotbar item without it ever being on the cursor.
        ItemStack hotbarItem = e.getClick() == ClickType.NUMBER_KEY && e.getHotbarButton() >= 0
                ? player.getInventory().getItem(e.getHotbarButton())
                : null;
        if (isProtectedItem(currentItem)
                || isProtectedItem(cursorItem)
                || (hotbarItem != null && isProtectedItem(hotbarItem))) {
            e.setCancelled(true);
            return;
        }

        if (isLobbyStatus(profileStatus)) {
            if (!isLobbyProtectionAllowed("allow-inventory-interact") && !player.hasPermission("zpp.admin")) {
                e.setCancelled(true);
            }
            return;
        }

        switch (profileStatus) {
            case QUEUE:
            case STAFF_MODE:
                e.setCancelled(true);
                break;
        }
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent e) {
        Player player = e.getPlayer();

        Profile profile = ProfileManager.getInstance().getProfile(player);
        ProfileStatus profileStatus = profile != null ? profile.getStatus() : null;

        if (profileStatus != ProfileStatus.OFFLINE
                && isProtectedItem(e.getItemDrop().getItemStack())) {
            e.setCancelled(true);
            return;
        }

        if (profileStatus == null) return;

        switch (profileStatus) {
            case LOBBY:
                if (!isLobbyProtectionAllowed("allow-item-drop")) {
                    e.setCancelled(!player.hasPermission("zpp.admin"));
                }
                break;
            case QUEUE:
            case STAFF_MODE:
                e.setCancelled(!player.hasPermission("zpp.admin"));
                break;
            case CUSTOM_EDITOR:
                e.setCancelled(true);
                e.getItemDrop().remove();
                break;
        }
    }

    @EventHandler
    public void onPlayerPickupItem(EntityPickupItemEvent e) {
        if (!(e.getEntity() instanceof Player player)) return;

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;
        ProfileStatus profileStatus = profile.getStatus();

        if (ServerManager.getInstance().getInWorld().containsKey(player)
                && ServerManager.getInstance().getInWorld().get(player).equals(WorldEnum.OTHER)) {
            return;
        }

        if (isLobbyStatus(profileStatus)) {
            if (!isLobbyProtectionAllowed("allow-item-pickup") && !player.hasPermission("zpp.admin")) {
                e.setCancelled(true);
            }
            return;
        }

        switch (profileStatus) {
            case QUEUE:
            case STAFF_MODE:
            case CUSTOM_EDITOR:
            case EDITOR:
                e.setCancelled(true);
                break;
        }
    }

    @EventHandler
    public void onHunger(FoodLevelChangeEvent e) {
        if (!(e.getEntity() instanceof Player player)) return;

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;
        ProfileStatus profileStatus = profile.getStatus();

        if (isLobbyStatus(profileStatus)) {
            if (!isLobbyProtectionAllowed("allow-hunger")) {
                e.setCancelled(true);
                e.setFoodLevel(20);
            }
            return;
        }

        switch (profileStatus) {
            case QUEUE:
            case STAFF_MODE:
            case CUSTOM_EDITOR:
            case EDITOR:
                e.setCancelled(true);
                e.setFoodLevel(20);
                break;
        }
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player player)) return;

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;
        ProfileStatus profileStatus = profile.getStatus();

        if (isLobbyStatus(profileStatus)) {
            if (!isLobbyProtectionAllowed("allow-damage")) {
                // Keep knockback from entity hits while preventing HP loss.
                if (isLobbyProtectionAllowed("allow-velocity") && e instanceof EntityDamageByEntityEvent) {
                    e.setDamage(0.0D);
                    return;
                }

                e.setCancelled(true);
            }
            return;
        }

        switch (profileStatus) {
            case QUEUE:
            case STAFF_MODE:
            case CUSTOM_EDITOR:
            case EDITOR:
                e.setCancelled(true);
                break;
        }
    }

    @EventHandler
    public void onItemSwitchHand(PlayerSwapHandItemsEvent e) {
        Player player = e.getPlayer();

        if (isTaggedCosmetic(e.getMainHandItem()) || isTaggedCosmetic(e.getOffHandItem())) {
            e.setCancelled(true);
            swapLobbyCosmeticItem(player);
            return;
        }

        if (isProtectedItem(e.getMainHandItem()) || isProtectedItem(e.getOffHandItem())) {
            e.setCancelled(true);
            return;
        }

        if (player.isOp() || player.hasPermission("*")) return;

        Profile profile = ProfileManager.getInstance().getProfile(player);

        if (profile == null) return;

        switch (profile.getStatus()) {
            case LOBBY, QUEUE, EDITOR, SPECTATE -> e.setCancelled(true);
        }
    }

    private boolean isLobbyStatus(ProfileStatus profileStatus) {
        return profileStatus == ProfileStatus.LOBBY;
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent e) {
        for (ItemStack itemStack : e.getNewItems().values()) {
            if (isProtectedItem(itemStack)) {
                e.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent e) {
        for (ItemStack matrixItem : e.getInventory().getMatrix()) {
            if (isProtectedItem(matrixItem)) {
                e.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onLobbyWindChargeLaunch(ProjectileLaunchEvent e) {
        if (!(e.getEntity().getShooter() instanceof Player player)) {
            return;
        }

        if (!"WIND_CHARGE".equals(e.getEntityType().name())) {
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null || !InventoryManager.getInstance().shouldRenderLobbyCosmetics(profile)) {
            return;
        }

        Bukkit.getScheduler()
                .runTask(
                        ZonePractice.getInstance(),
                        () -> InventoryManager.getInstance().applyLobbyCosmetics(player));
    }

    @EventHandler(ignoreCancelled = true)
    public void onLobbyWindChargeExplosion(EntityExplodeEvent e) {
        if (!isLobbyWorld(e.getLocation().getWorld())) {
            return;
        }

        String entityTypeName = e.getEntityType().name();
        if (!entityTypeName.contains("WIND_CHARGE")) {
            return;
        }

        // Prevent decorated pots and all other lobby blocks from being damaged by wind charges.
        e.blockList().clear();
    }

    @EventHandler
    public void onLobbyTridentBoost(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR
                && action != Action.RIGHT_CLICK_BLOCK
                && action != Action.LEFT_CLICK_AIR
                && action != Action.LEFT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack item = findLobbyMovementItem(event, CosmeticsData.LobbyItemType.TRIDENT);
        if (item == null) {
            return;
        }

        // 3. Profil és státusz ellenőrzése
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null || !InventoryManager.getInstance().shouldRenderLobbyCosmetics(profile)) {
            return;
        }

        // 4. Cooldown ellenőrzése
        if (player.hasCooldown(Material.TRIDENT)) {
            event.setCancelled(true);
            return;
        }

        // Itt nem cancel-öljük egyből az eventet, hogy a Riptide animáció el tudjon indulni.
        // Ehelyett a Riptide fogja feldobni, mi pedig adunk rá egy extra lökőerőt.

        Vector direction = player.getLocation().getDirection();
        Vector velocity = direction.multiply(2.5).setY(1.2);

        player.setVelocity(velocity);
        // player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_3, 1.0f, 1.0f);

        // Elindítjuk a Riptide animációt (20 tick = 1 másodperc)
        player.startRiptideAttack(20, 2.5f, item);
        player.setCooldown(Material.TRIDENT, 12);

        Bukkit.getScheduler()
                .runTask(
                        ZonePractice.getInstance(),
                        () -> InventoryManager.getInstance().applyLobbyCosmetics(player));
    }

    @EventHandler
    public void onLobbySpearLunge(PlayerInteractEvent event) {
        Action action = event.getAction();
        boolean rightClick = action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK;
        if (!rightClick && action != Action.LEFT_CLICK_AIR && action != Action.LEFT_CLICK_BLOCK) {
            return;
        }

        if (!rightClick && event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        ItemStack item = findLobbyMovementItem(event, CosmeticsData.LobbyItemType.SPEAR);
        if (item == null) {
            return;
        }

        if (rightClick) {
            event.setCancelled(true);
            event.setUseItemInHand(Event.Result.DENY);
        }

        Player player = event.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null || !InventoryManager.getInstance().shouldRenderLobbyCosmetics(profile)) {
            return;
        }

        Material material = item.getType();
        if (player.hasCooldown(material)) {
            return;
        }

        UUID uuid = player.getUniqueId();
        clearSpearLungeIfLanded(player);
        if (spearLungeTicks.containsKey(uuid)) {
            return;
        }
        spearLungeTicks.put(uuid, Bukkit.getCurrentTick());

        Vector velocity = player.getLocation().getDirection().multiply(1.8);
        velocity.setY(Math.max(velocity.getY(), 0.4));

        player.setVelocity(velocity);
        player.setCooldown(material, 15);
    }

    @EventHandler
    public void onSpearLungeLand(PlayerMoveEvent e) {
        if (!spearLungeTicks.isEmpty()) {
            clearSpearLungeIfLanded(e.getPlayer());
        }
    }

    private void clearSpearLungeIfLanded(Player player) {
        Integer lungeTick = spearLungeTicks.get(player.getUniqueId());
        if (lungeTick != null && Bukkit.getCurrentTick() - lungeTick >= 5 && player.isOnGround()) {
            spearLungeTicks.remove(player.getUniqueId());
        }
    }

    @EventHandler
    public void onQuitClearSpearLunge(PlayerQuitEvent e) {
        spearLungeTicks.remove(e.getPlayer().getUniqueId());
        lastEntityInteractTicks.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onLobbyRocketUse(PlayerInteractEvent e) {
        Action action = e.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = e.getItem();
        if (item == null || item.getType() != Material.FIREWORK_ROCKET || !isTaggedCosmetic(item)) {
            return;
        }

        if (e.getHand() == EquipmentSlot.OFF_HAND
                && !e.getPlayer().getInventory().getItemInMainHand().getType().isAir()) {
            return;
        }

        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null || !InventoryManager.getInstance().shouldRenderLobbyCosmetics(profile)) {
            return;
        }

        if (!player.isGliding() || player.hasCooldown(Material.FIREWORK_ROCKET)) {
            e.setCancelled(true);
            e.setUseItemInHand(Event.Result.DENY);
            return;
        }

        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
            player.setCooldown(Material.FIREWORK_ROCKET, 20);
            refillLobbyRockets(player);
        });
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onLobbyCosmeticUseOnTarget(PlayerInteractEvent e) {
        Action action = e.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        if (isTaggedCosmetic(e.getItem()) && isTargetingInteractable(e)) {
            e.setUseItemInHand(Event.Result.DENY);
        }
    }

    private ItemStack findLobbyMovementItem(PlayerInteractEvent event, CosmeticsData.LobbyItemType type) {
        if (isTargetingInteractable(event)) {
            return null;
        }

        Action action = event.getAction();
        boolean leftClick = action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK;
        if (leftClick && !ConfigManager.getBoolean("PLAYER.LOBBY-COSMETICS.LEFT-CLICK-TRIGGER", true)) {
            return null;
        }

        if (event.getHand() == EquipmentSlot.OFF_HAND
                && !event.getPlayer()
                        .getInventory()
                        .getItemInMainHand()
                        .getType()
                        .isAir()) {
            return null;
        }

        ItemStack item = event.getItem();
        if (isLobbyMovementItem(item, type)) {
            return item;
        }

        if (event.getHand() == EquipmentSlot.HAND && leftClick) {
            ItemStack offHand = event.getPlayer().getInventory().getItemInOffHand();
            if (isLobbyMovementItem(offHand, type)) {
                return offHand;
            }
        }

        return null;
    }

    private boolean isLobbyMovementItem(ItemStack item, CosmeticsData.LobbyItemType type) {
        return item != null
                && isTaggedCosmetic(item)
                && InventoryManager.getInstance().getLobbyCosmeticType(item) == type;
    }

    private void swapLobbyCosmeticItem(Player player) {
        if (!InventoryManager.getInstance().isPlayerSwapEnabled()) {
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null || !InventoryManager.getInstance().shouldRenderLobbyCosmetics(profile)) {
            return;
        }

        boolean inOffHand = isTaggedCosmetic(player.getInventory().getItemInOffHand());
        profile.getCosmeticsData().setLobbyItemInOffHand(!inOffHand);
        profile.save();
        InventoryManager.getInstance().applyLobbyCosmetics(player);
    }

    private void refillLobbyRockets(Player player) {
        PlayerInventory inventory = player.getInventory();
        ItemStack offHand = inventory.getItemInOffHand();
        if (offHand.getType() == Material.FIREWORK_ROCKET && isTaggedCosmetic(offHand)) {
            offHand.setAmount(64);
            inventory.setItemInOffHand(offHand);
            return;
        }

        for (int i = 0; i < inventory.getStorageContents().length; i++) {
            ItemStack item = inventory.getItem(i);
            if (item != null && item.getType() == Material.FIREWORK_ROCKET && isTaggedCosmetic(item)) {
                item.setAmount(64);
                inventory.setItem(i, item);
                return;
            }
        }
    }

    private boolean isNpcEntity(Entity entity) {
        return switch (entity) {
            case NPC _, Mannequin _ -> true;

            case Player targetPlayer -> ProfileManager.getInstance().getProfile(targetPlayer) == null;
            case null, default -> false;
        };
    }

    private boolean isTaggedCosmetic(ItemStack itemStack) {
        return InventoryManager.getInstance().isLobbyCosmeticItem(itemStack);
    }

    private boolean isProtectedItem(ItemStack itemStack) {
        return isTaggedCosmetic(itemStack)
                || HotbarItemRegistryImpl.getInstance().getItemId(itemStack) != null;
    }

    private boolean isLobbyProtectionAllowed(String setting) {
        return ConfigManager.getConfig().getBoolean(LOBBY_PROTECTION_PATH + setting, false);
    }

    private boolean isInLobbyWorld(Player player) {
        WorldEnum worldEnum = ServerManager.getInstance().getInWorld().get(player);
        if (worldEnum != null) {
            return worldEnum == WorldEnum.LOBBY;
        }
        return isLobbyWorld(player.getWorld());
    }

    private boolean isLobbyWorld(org.bukkit.World world) {
        return world != null
                && ServerManager.getLobby() != null
                && ServerManager.getLobby().getWorld() != null
                && world.equals(ServerManager.getLobby().getWorld());
    }

    private boolean isProtectedWorkstation(Material material) {
        return switch (material) {
            case CRAFTING_TABLE,
                    FURNACE,
                    BLAST_FURNACE,
                    SMOKER,
                    CARTOGRAPHY_TABLE,
                    LOOM,
                    SMITHING_TABLE,
                    STONECUTTER,
                    GRINDSTONE,
                    BREWING_STAND,
                    ENCHANTING_TABLE,
                    ANVIL,
                    CHIPPED_ANVIL,
                    DAMAGED_ANVIL -> true;
            default -> false;
        };
    }
}

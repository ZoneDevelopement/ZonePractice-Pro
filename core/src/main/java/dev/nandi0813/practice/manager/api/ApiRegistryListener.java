package dev.nandi0813.practice.manager.api;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;

public class ApiRegistryListener implements Listener {

    @EventHandler
    public void onPluginDisable(PluginDisableEvent e) {
        CosmeticsRegistryImpl.getInstance().unregisterAll(e.getPlugin());
        HotbarItemRegistryImpl.getInstance().unregisterAll(e.getPlugin());
        QueueMenuRegistryImpl.getInstance().unregisterAll(e.getPlugin());
        NameDecorationRegistryImpl.getInstance().unregisterAll(e.getPlugin());
        BotRegistryImpl.getInstance().unregisterAll(e.getPlugin());
        ArenaLeaseRegistry.getInstance().unregisterAll(e.getPlugin());
    }
}

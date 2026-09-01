package ru.optimizator.server.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import ru.optimizator.server.OptimizatorPlugin;

/**
 * Слушатель воронок и перемещения предметов между контейнерами.
 */
public class HopperListener implements Listener {

    private final OptimizatorPlugin plugin;

    public HopperListener(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryMove(InventoryMoveItemEvent event) {
        if (plugin.getHopperOptimizerEngine().processInventoryMove(event)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryPickup(InventoryPickupItemEvent event) {
        if (plugin.getHopperOptimizerEngine().processPickupItem(event)) {
            event.setCancelled(true);
        }
    }
}

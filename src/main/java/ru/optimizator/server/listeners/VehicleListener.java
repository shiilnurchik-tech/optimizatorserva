package ru.optimizator.server.listeners;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.vehicle.VehicleCreateEvent;
import ru.optimizator.server.OptimizatorPlugin;

/**
 * Слушатель спавна и установки лодок, вагонеток и транспорта.
 */
public class VehicleListener implements Listener {

    private final OptimizatorPlugin plugin;

    public VehicleListener(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVehicleCreate(VehicleCreateEvent event) {
        Location loc = event.getVehicle().getLocation();
        if (plugin.getVehicleProtectorEngine().checkVehiclePlacement(loc, null)) {
            event.getVehicle().remove();
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityPlace(EntityPlaceEvent event) {
        Player player = event.getPlayer();
        Location loc = event.getEntity().getLocation();
        if (plugin.getVehicleProtectorEngine().checkVehiclePlacement(loc, player)) {
            event.setCancelled(true);
        }
    }
}

package ru.optimizator.server.listeners;

import org.bukkit.Chunk;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

/**
 * Слушатель событий взрывов и динамита.
 */
public class ExplosionListener implements Listener {

    private final OptimizatorPlugin plugin;

    public ExplosionListener(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntitySpawn(EntitySpawnEvent event) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isExplosionsEnabled()) {
            return;
        }

        Entity entity = event.getEntity();
        if (entity instanceof TNTPrimed || entity.getType().name().contains("TNT")) {
            Chunk chunk = entity.getLocation().getChunk();
            if (plugin.getExplosionOptimizerEngine().checkTntSpawn(chunk)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isExplosionsEnabled()) {
            return;
        }

        plugin.getExplosionOptimizerEngine().optimizeBlockList(event.blockList());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isExplosionsEnabled()) {
            return;
        }

        plugin.getExplosionOptimizerEngine().optimizeBlockList(event.blockList());
    }
}

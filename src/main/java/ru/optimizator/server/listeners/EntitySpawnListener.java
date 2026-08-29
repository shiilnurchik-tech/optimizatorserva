package ru.optimizator.server.listeners;

import org.bukkit.Chunk;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

/**
 * Слушатель событий спавна сущностей и предметов.
 */
public class EntitySpawnListener implements Listener {

    private final OptimizatorPlugin plugin;

    public EntitySpawnListener(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isEntityOptimizerEnabled()) {
            return;
        }

        LivingEntity entity = event.getEntity();
        if (entity instanceof Player) {
            return;
        }

        // Пропуск спавнов от плагинов или кастомных причин, если не настроено иначе
        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM) {
            return;
        }

        Chunk chunk = entity.getLocation().getChunk();
        if (plugin.getEntityOptimizerEngine().checkAndLimitChunkEntities(chunk, entity)) {
            if (cfg.isRemoveExcessOnSpawn()) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isEntityOptimizerEnabled()) {
            return;
        }

        Chunk chunk = event.getEntity().getLocation().getChunk();
        if (plugin.getEntityOptimizerEngine().checkAndLimitChunkEntities(chunk, event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isEntityOptimizerEnabled()) {
            return;
        }

        Chunk chunk = event.getEntity().getLocation().getChunk();
        if (plugin.getEntityOptimizerEngine().checkAndLimitChunkEntities(chunk, event.getEntity())) {
            event.setCancelled(true);
        }
    }
}

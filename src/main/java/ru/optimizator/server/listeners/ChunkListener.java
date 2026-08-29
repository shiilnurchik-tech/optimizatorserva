package ru.optimizator.server.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import ru.optimizator.server.OptimizatorPlugin;

/**
 * Слушатель событий загрузки и выгрузки чанков.
 */
public class ChunkListener implements Listener {

    private final OptimizatorPlugin plugin;

    public ChunkListener(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        // Дополнительная логика при необходимости
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkUnload(ChunkUnloadEvent event) {
        // Очистка кешей чанков при необходимости
    }
}

package ru.optimizator.server.listeners;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.block.BlockRedstoneEvent;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

/**
 * Слушатель редстоуна и физических обновлений блоков.
 */
public class RedstoneListener implements Listener {

    private final OptimizatorPlugin plugin;

    public RedstoneListener(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockRedstone(BlockRedstoneEvent event) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isRedstoneOptimizerEnabled()) {
            return;
        }

        // Проверяем только изменение сигнала (активацию)
        if (event.getNewCurrent() > event.getOldCurrent()) {
            Block block = event.getBlock();
            if (plugin.getRedstoneOptimizerEngine().processRedstonePulse(block)) {
                event.setNewCurrent(0);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPhysics(BlockPhysicsEvent event) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isRedstoneOptimizerEnabled() || !cfg.isThrottleRapidLiquidUpdates()) {
            return;
        }

        Block block = event.getBlock();
        Material mat = block.getType();

        // Проверяем воду и лаву
        if (mat == Material.WATER || mat == Material.LAVA) {
            if (plugin.getRedstoneOptimizerEngine().processLiquidPhysics(block)) {
                event.setCancelled(true);
            }
        }
    }
}

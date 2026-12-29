package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Движок защиты от моб-лаг-машин на спавнерах (Mob Spawner Lag Machine Protector).
 * Ограничивает количество активных спавнеров на один чанк и временно глушит избыточные
 * спавнеры, которые создают бесконечный поток мобов и просадку TPS.
 */
public class MobSpawnerOptimizerEngine {

    private final OptimizatorPlugin plugin;
    private int lastDisabledCount = 0;
    private long totalDisabled = 0;

    public MobSpawnerOptimizerEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isMobLagMachineEnabled() || !cfg.isSpawnerCapEnabled()) {
            return;
        }
        disableExcessSpawners();
    }

    /**
     * Сканирует загруженные чанки и глушит спавнеры сверх установленного лимита на чанк.
     * @return количество спавнеров, которые были временно отключены в этом тике
     */
    private int disableExcessSpawners() {
        ConfigManager cfg = plugin.getConfiguration();
        int maxSpawners = cfg.getMaxSpawnersPerChunk();
        int disabled = 0;

        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                BlockState[] tiles = chunk.getTileEntities();
                if (tiles == null) {
                    continue;
                }

                List<CreatureSpawner> spawners = new ArrayList<>();
                for (BlockState tile : tiles) {
                    if (tile instanceof CreatureSpawner spawner) {
                        spawners.add(spawner);
                    }
                }

                if (spawners.size() <= maxSpawners) {
                    continue;
                }

                // Глушат избыточные спавнеры: устанавливаем большую задержку до следующего спавна
                int excess = spawners.size() - maxSpawners;
                for (int i = 0; i < excess; i++) {
                    CreatureSpawner spawner = spawners.get(i);
                    try {
                        spawner.setDelay(60000);
                    } catch (Exception ignored) {
                    }
                }
                disabled += excess;
            }
        }

        if (disabled > 0) {
            lastDisabledCount = disabled;
            totalDisabled += disabled;
            if (cfg.isDebug()) {
                plugin.getLogger().info("[MobSpawner] Временно отключено спавнеров: " + disabled);
            }
        }
        return disabled;
    }

    public int getLastDisabledCount() {
        return lastDisabledCount;
    }

    public long getTotalDisabled() {
        return totalDisabled;
    }

    public void resetStats() {
        lastDisabledCount = 0;
        totalDisabled = 0;
    }
}

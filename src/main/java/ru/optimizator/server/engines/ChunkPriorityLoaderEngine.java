package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

/**
 * Движок приоритетной и плавной загрузки чанков (Chunk Priority Loader).
 * Предварительно загружает чанки вокруг игроков небольшими партиями за тик, чтобы чанки
 * грузились быстрее и без резких скачков на главном потоке сервера.
 */
public class ChunkPriorityLoaderEngine {

    private final OptimizatorPlugin plugin;
    private int lastPreloaded = 0;
    private long totalPreloaded = 0;

    public ChunkPriorityLoaderEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isChunkProtectorEnabled() || !cfg.isPriorityLoaderEnabled()) {
            return;
        }

        int batch = cfg.getPreloadBatchPerTick();
        int radius = cfg.getPreloadRadius();
        int loaded = 0;

        for (World world : Bukkit.getWorlds()) {
            for (Player player : world.getPlayers()) {
                Location loc = player.getLocation();
                int cx = loc.getBlockX() >> 4;
                int cz = loc.getBlockZ() >> 4;

                for (int dx = -radius; dx <= radius && loaded < batch; dx++) {
                    for (int dz = -radius; dz <= radius && loaded < batch; dz++) {
                        int tx = cx + dx;
                        int tz = cz + dz;
                        if (tx == cx && tz == cz) {
                            continue;
                        }
                        if (world.isChunkLoaded(tx, tz)) {
                            continue;
                        }
                        try {
                            world.getChunkAt(tx, tz);
                            loaded++;
                        } catch (Exception ignored) {
                        }
                    }
                }
                if (loaded >= batch) {
                    break;
                }
            }
        }

        if (loaded > 0) {
            lastPreloaded = loaded;
            totalPreloaded += loaded;
        }
    }

    public int getLastPreloaded() {
        return lastPreloaded;
    }

    public long getTotalPreloaded() {
        return totalPreloaded;
    }

    public void resetStats() {
        lastPreloaded = 0;
        totalPreloaded = 0;
    }
}

package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

import java.util.HashSet;
import java.util.Set;

/**
 * Движок оптимизации оперативной памяти (RAM Optimizer & Garbage Collection Manager).
 * Предотвращает утечки памяти и высвобождает неиспользуемые ресурсы Java Heap.
 */
public class MemoryOptimizerEngine {

    private final OptimizatorPlugin plugin;
    private long lastEmergencyGcTime = 0;

    public MemoryOptimizerEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Периодическая фоновая оптимизация памяти
     */
    public void runPeriodicCleanup() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isMemoryOptimizerEnabled()) {
            return;
        }

        if (cfg.isUnloadUnusedChunks()) {
            unloadInactiveChunks();
        }

        // Проверка на необходимость экстренного GC
        checkEmergencyGc(cfg);
    }

    /**
     * Экстренная очистка при критической нехватке памяти
     */
    public void runEmergencyCleanup() {
        ConfigManager cfg = plugin.getConfiguration();
        unloadInactiveChunks();
        checkEmergencyGc(cfg);
    }

    /**
     * Выгрузка чанков, в которых нет игроков и которые не требуются для тикирования.
     * Выполняется безопасно с использованием хеш-ключей координат без триггера загрузки с диска.
     */
    public int unloadInactiveChunks() {
        int unloaded = 0;

        for (World world : Bukkit.getWorlds()) {
            Set<Long> playerChunkKeys = new HashSet<>();
            int viewDistance = world.getViewDistance();

            for (Player player : world.getPlayers()) {
                Location pLoc = player.getLocation();
                int px = pLoc.getBlockX() >> 4;
                int pz = pLoc.getBlockZ() >> 4;

                for (int dx = -viewDistance; dx <= viewDistance; dx++) {
                    for (int dz = -viewDistance; dz <= viewDistance; dz++) {
                        long key = (((long) (px + dx)) << 32) | ((pz + dz) & 0xFFFFFFFFL);
                        playerChunkKeys.add(key);
                    }
                }
            }

            // Добавляем спавн-чанки, если мир их сохраняет в памяти
            if (world.getKeepSpawnInMemory()) {
                Location spawn = world.getSpawnLocation();
                int sx = spawn.getBlockX() >> 4;
                int sz = spawn.getBlockZ() >> 4;
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        long key = (((long) (sx + dx)) << 32) | ((sz + dz) & 0xFFFFFFFFL);
                        playerChunkKeys.add(key);
                    }
                }
            }

            for (Chunk chunk : world.getLoadedChunks()) {
                long chunkKey = (((long) chunk.getX()) << 32) | (chunk.getZ() & 0xFFFFFFFFL);

                if (!playerChunkKeys.contains(chunkKey) && !chunk.isForceLoaded()) {
                    if (world.unloadChunk(chunk.getX(), chunk.getZ(), true)) {
                        unloaded++;
                    }
                }
            }
        }
        return unloaded;
    }

    private void checkEmergencyGc(ConfigManager cfg) {
        if (!cfg.isEmergencyGcEnabled()) {
            return;
        }

        long maxRam = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        long totalRam = Runtime.getRuntime().totalMemory() / (1024 * 1024);
        long freeRam = Runtime.getRuntime().freeMemory() / (1024 * 1024);
        long usedRam = totalRam - freeRam;
        double ramPercent = ((double) usedRam / (double) Math.max(1, maxRam)) * 100.0;

        long now = System.currentTimeMillis();
        long minIntervalMs = cfg.getEmergencyGcMinIntervalSeconds() * 1000L;

        if (ramPercent >= cfg.getEmergencyGcRamTriggerPercent() && (now - lastEmergencyGcTime > minIntervalMs)) {
            lastEmergencyGcTime = now;
            if (cfg.isDebug()) {
                plugin.getLogger().warning(String.format("[MemoryOptimizer] Память заполнена на %.1f%%. Запуск System.gc()...", ramPercent));
            }
            System.gc();
        }
    }

    /**
     * Ручной запуск глубокой очистки памяти (/opti gc).
     * ВАЖНО: Выгрузка чанков вызывается в основном потоке, затем сборщик мусора.
     */
    public GcResult runManualGc() {
        long beforeUsed = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024);

        int chunksUnloaded = unloadInactiveChunks();
        System.gc();

        long afterUsed = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024);
        long freed = Math.max(0, beforeUsed - afterUsed);

        return new GcResult(beforeUsed, afterUsed, freed, chunksUnloaded);
    }

    public static class GcResult {
        public final long beforeMb;
        public final long afterMb;
        public final long freedMb;
        public final int chunksUnloaded;

        public GcResult(long beforeMb, long afterMb, long freedMb, int chunksUnloaded) {
            this.beforeMb = beforeMb;
            this.afterMb = afterMb;
            this.freedMb = freedMb;
            this.chunksUnloaded = chunksUnloaded;
        }
    }
}

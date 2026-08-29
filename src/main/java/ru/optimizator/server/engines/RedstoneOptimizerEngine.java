package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Движок оптимизации редстоуна и физики (Redstone Optimizer & Anti-Lag-Machine).
 * Выявляет и глушит быстрые тактовые генераторы (fast clocks) и лаг-машины.
 */
public class RedstoneOptimizerEngine {

    private final OptimizatorPlugin plugin;
    private final Map<Location, PulseTracker> pulseTrackers = new ConcurrentHashMap<>();
    private final Map<Long, Integer> liquidUpdatesPerChunk = new ConcurrentHashMap<>();
    private long lastCleanTime = 0;

    public RedstoneOptimizerEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Проверяет редстоун сигнал. Возвращает true, если сигнал нужно заглушить (лаг-машина).
     */
    public boolean processRedstonePulse(Block block) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isRedstoneOptimizerEnabled() || !cfg.isFastClockDetectorEnabled()) {
            return false;
        }

        Location loc = block.getLocation();
        long now = System.currentTimeMillis();

        PulseTracker tracker = pulseTrackers.computeIfAbsent(loc, k -> new PulseTracker());
        boolean isFast = tracker.addPulseAndCheck(now, cfg.getMaxPulsesPer2Seconds());

        if (isFast) {
            String action = cfg.getFastClockAction();
            if (action.equalsIgnoreCase("BREAK")) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    block.setType(Material.AIR);
                });
            }

            if (cfg.isNotifyAdminsOnClock() && tracker.shouldNotify(now)) {
                String fallback = "&6&l[Редстоун] &7Обнаружена быстрая лаг-машина на &e{x}, {y}, {z} &7в мире &b{world}&7. Сигнал заблокирован.";
                String msg = plugin.getMessages().get("alert-redstone-clock", fallback,
                        "{x}", String.valueOf(loc.getBlockX()),
                        "{y}", String.valueOf(loc.getBlockY()),
                        "{z}", String.valueOf(loc.getBlockZ()),
                        "{world}", loc.getWorld() != null ? loc.getWorld().getName() : "world");
                Bukkit.broadcast(plugin.getMessages().getPrefix() + msg, "optimizator.notify");
            }

            return !action.equalsIgnoreCase("NOTIFY");
        }

        return false;
    }

    /**
     * Проверяет физику жидкостей (воды и лавы) в чанке
     */
    public boolean processLiquidPhysics(Block block) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isRedstoneOptimizerEnabled() || !cfg.isThrottleRapidLiquidUpdates()) {
            return false;
        }

        long chunkKey = (((long) block.getChunk().getX()) << 32) | (block.getChunk().getZ() & 0xFFFFFFFFL);
        int current = liquidUpdatesPerChunk.merge(chunkKey, 1, Integer::sum);
        return current > cfg.getMaxLiquidSpreadPerChunkPerSec();
    }

    /**
     * Периодическая очистка устаревших трекеров для экономии RAM
     */
    public void cleanupOldTrackers() {
        long now = System.currentTimeMillis();
        liquidUpdatesPerChunk.clear();

        if (now - lastCleanTime < 10000) {
            return;
        }
        lastCleanTime = now;

        Iterator<Map.Entry<Location, PulseTracker>> it = pulseTrackers.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Location, PulseTracker> entry = it.next();
            if (now - entry.getValue().lastPulseTime > 3000) {
                it.remove();
            }
        }
    }

    private static class PulseTracker {
        private int pulseCount = 0;
        private long windowStart = System.currentTimeMillis();
        private long lastPulseTime = System.currentTimeMillis();
        private long lastNotifyTime = 0;

        public synchronized boolean addPulseAndCheck(long now, int maxPulses) {
            this.lastPulseTime = now;
            if (now - windowStart > 2000) {
                windowStart = now;
                pulseCount = 0;
            }

            pulseCount++;
            return pulseCount > maxPulses;
        }

        public synchronized boolean shouldNotify(long now) {
            if (now - lastNotifyTime > 15000) {
                lastNotifyTime = now;
                return true;
            }
            return false;
        }
    }
}

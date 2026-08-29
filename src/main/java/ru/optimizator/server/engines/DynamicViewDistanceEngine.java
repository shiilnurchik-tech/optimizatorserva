package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.World;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.utils.PaperCompatibility;

/**
 * Движок динамической дистанции прорисовки и симуляции (Dynamic View & Simulation Distance).
 * Автоматически адаптирует нагрузку в зависимости от текущего TPS сервера.
 */
public class DynamicViewDistanceEngine {

    private final OptimizatorPlugin plugin;
    private int stableTicksCounter = 0;

    public DynamicViewDistanceEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isDynamicDistanceEnabled()) {
            return;
        }

        double[] tps = PaperCompatibility.getTPS();
        double currentTps = tps[0];
        double targetTps = cfg.getTargetTps();

        int minView = cfg.getMinViewDistance();
        int maxView = cfg.getMaxViewDistance();
        int minSim = cfg.getMinSimDistance();
        int maxSim = cfg.getMaxSimDistance();

        for (World world : Bukkit.getWorlds()) {
            int currentView = PaperCompatibility.getViewDistance(world);
            int currentSim = PaperCompatibility.getSimulationDistance(world);

            if (currentTps < 15.0) {
                // Экстренное снижение до минимума при критическом TPS
                if (currentView > minView) {
                    PaperCompatibility.setViewDistance(world, minView);
                    logAdjustment(world, "View Distance", currentView, minView, "критический TPS");
                }
                if (currentSim > minSim) {
                    PaperCompatibility.setSimulationDistance(world, minSim);
                    logAdjustment(world, "Sim Distance", currentSim, minSim, "критический TPS");
                }
                stableTicksCounter = 0;
            } else if (currentTps < 18.0) {
                // Умеренное снижение на 1 шаг
                if (currentView > minView) {
                    int next = Math.max(minView, currentView - 1);
                    PaperCompatibility.setViewDistance(world, next);
                    logAdjustment(world, "View Distance", currentView, next, "просадка TPS");
                }
                if (currentSim > minSim) {
                    int next = Math.max(minSim, currentSim - 1);
                    PaperCompatibility.setSimulationDistance(world, next);
                    logAdjustment(world, "Sim Distance", currentSim, next, "просадка TPS");
                }
                stableTicksCounter = 0;
            } else if (currentTps >= targetTps) {
                // TPS стабилен — постепенно восстанавливаем
                stableTicksCounter++;
                if (stableTicksCounter >= 3) { // 3 последовательных проверки со стабильным TPS
                    if (currentView < maxView) {
                        int next = Math.min(maxView, currentView + 1);
                        PaperCompatibility.setViewDistance(world, next);
                        logAdjustment(world, "View Distance", currentView, next, "стабилизация TPS");
                    }
                    if (currentSim < maxSim) {
                        int next = Math.min(maxSim, currentSim + 1);
                        PaperCompatibility.setSimulationDistance(world, next);
                        logAdjustment(world, "Sim Distance", currentSim, next, "стабилизация TPS");
                    }
                    stableTicksCounter = 0;
                }
            } else {
                stableTicksCounter = 0;
            }
        }
    }

    private void logAdjustment(World world, String type, int from, int to, String reason) {
        if (plugin.getConfiguration().isDebug()) {
            plugin.getLogger().info(String.format("[DynamicDistance] Мир '%s': %s изменен с %d на %d (Причина: %s)",
                    world.getName(), type, from, to, reason));
        }
    }
}

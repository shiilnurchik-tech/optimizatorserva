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
    private int stableChecksCount = 0;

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

        int minView = Math.max(2, cfg.getMinViewDistance());
        int maxView = Math.min(32, cfg.getMaxViewDistance());
        int minSim = Math.max(2, cfg.getMinSimDistance());
        int maxSim = Math.min(32, cfg.getMaxSimDistance());

        if (currentTps < 15.0) {
            // Критическая просадка TPS — экстренное снижение до минимума
            stableChecksCount = 0;
            for (World world : Bukkit.getWorlds()) {
                int currentView = PaperCompatibility.getViewDistance(world);
                int currentSim = PaperCompatibility.getSimulationDistance(world);

                if (currentView > minView) {
                    PaperCompatibility.setViewDistance(world, minView);
                    logAdjustment(world, "View Distance", currentView, minView, "критический TPS (<15)");
                }
                if (currentSim > minSim) {
                    PaperCompatibility.setSimulationDistance(world, minSim);
                    logAdjustment(world, "Sim Distance", currentSim, minSim, "критический TPS (<15)");
                }
            }
        } else if (currentTps < 18.0) {
            // Заметная просадка TPS — снижение на 1 шаг
            stableChecksCount = 0;
            for (World world : Bukkit.getWorlds()) {
                int currentView = PaperCompatibility.getViewDistance(world);
                int currentSim = PaperCompatibility.getSimulationDistance(world);

                if (currentView > minView) {
                    int next = Math.max(minView, currentView - 1);
                    PaperCompatibility.setViewDistance(world, next);
                    logAdjustment(world, "View Distance", currentView, next, "просадка TPS (<18)");
                }
                if (currentSim > minSim) {
                    int next = Math.max(minSim, currentSim - 1);
                    PaperCompatibility.setSimulationDistance(world, next);
                    logAdjustment(world, "Sim Distance", currentSim, next, "просадка TPS (<18)");
                }
            }
        } else if (currentTps >= targetTps) {
            // TPS стабилен — постепенно восстанавливаем после нескольких стабильных проверок
            stableChecksCount++;
            if (stableChecksCount >= 3) {
                stableChecksCount = 0;
                for (World world : Bukkit.getWorlds()) {
                    int currentView = PaperCompatibility.getViewDistance(world);
                    int currentSim = PaperCompatibility.getSimulationDistance(world);

                    if (currentView < maxView) {
                        int next = Math.min(maxView, currentView + 1);
                        PaperCompatibility.setViewDistance(world, next);
                        logAdjustment(world, "View Distance", currentView, next, "стабильный TPS");
                    }
                    if (currentSim < maxSim) {
                        int next = Math.min(maxSim, currentSim + 1);
                        PaperCompatibility.setSimulationDistance(world, next);
                        logAdjustment(world, "Sim Distance", currentSim, next, "стабильный TPS");
                    }
                }
            }
        } else {
            stableChecksCount = 0;
        }
    }

    private void logAdjustment(World world, String type, int from, int to, String reason) {
        if (plugin.getConfiguration().isDebug()) {
            plugin.getLogger().info(String.format("[DynamicDistance] Мир '%s': %s изменен с %d на %d (Причина: %s)",
                    world.getName(), type, from, to, reason));
        }
    }
}

package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Tameable;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Движок детекции и разборки моб-лаг-машин (Mob Hotspot Detector).
 * Находит чанки с аномально высоким количеством мобов (горячие точки) и удаляет избыточную
 * часть мобов до допустимого порога, устраняя источник лага.
 */
public class MobHotspotDetectorEngine {

    private final OptimizatorPlugin plugin;
    private int lastRemoved = 0;
    private long totalRemoved = 0;

    public MobHotspotDetectorEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isMobLagMachineEnabled() || !cfg.isHotspotRemoveEnabled()) {
            return;
        }
        int threshold = cfg.getHotspotMobThreshold();
        int removed = purgeHotspotChunks(threshold);
        if (removed > 0) {
            lastRemoved = removed;
            totalRemoved += removed;
            if (cfg.isDebug()) {
                plugin.getLogger().info("[MobHotspot] Удалено лишних мобов в горячих чанках: " + removed);
            }
        }
    }

    private int purgeHotspotChunks(int threshold) {
        int removed = 0;

        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                List<Mob> mobs = new ArrayList<>();
                for (Entity e : chunk.getEntities()) {
                    if (e instanceof Mob mob && !isProtected(mob)) {
                        mobs.add(mob);
                    }
                }

                if (mobs.size() <= threshold) {
                    continue;
                }

                // Удаляем самых старых мобов до достижения порога
                mobs.sort(Comparator.comparingInt(Mob::getTicksLived));
                int excess = mobs.size() - threshold;
                for (int i = 0; i < excess; i++) {
                    Mob mob = mobs.get(i);
                    if (mob.isValid() && !mob.isDead()) {
                        mob.remove();
                        removed++;
                    }
                }
            }
        }
        return removed;
    }

    private boolean isProtected(Mob mob) {
        ConfigManager cfg = plugin.getConfiguration();
        if (cfg.isProtectNamedMobs() && (mob.getCustomName() != null || mob.isCustomNameVisible())) {
            return true;
        }
        if (cfg.isProtectTameable() && mob instanceof Tameable tameable && tameable.isTamed()) {
            return true;
        }
        if (cfg.isProtectLeashed() && mob.isLeashed()) {
            return true;
        }
        return false;
    }

    public int getLastRemoved() {
        return lastRemoved;
    }

    public long getTotalRemoved() {
        return totalRemoved;
    }

    public void resetStats() {
        lastRemoved = 0;
        totalRemoved = 0;
    }
}

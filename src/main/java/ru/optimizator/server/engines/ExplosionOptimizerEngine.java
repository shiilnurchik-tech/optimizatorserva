package ru.optimizator.server.engines;

import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TNTPrimed;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

import java.util.List;

/**
 * Движок оптимизации взрывов и динамита (Explosion & TNT Optimizer).
 * Защищает сервер от лаг-пушек, TNT-дюперов и массовых взрывов.
 */
public class ExplosionOptimizerEngine {

    private final OptimizatorPlugin plugin;

    public ExplosionOptimizerEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Проверяет спавн зажженного TNT в чанке. Возвращает true, если превышен лимит.
     */
    public boolean checkTntSpawn(Chunk chunk) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isExplosionsEnabled()) {
            return false;
        }

        int maxTnt = cfg.getMaxPrimedTntPerChunk();
        int currentTnt = 0;

        for (Entity entity : chunk.getEntities()) {
            if (entity instanceof TNTPrimed || entity.getType().name().contains("TNT")) {
                currentTnt++;
                if (currentTnt >= maxTnt) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Оптимизирует список разрушаемых взрывом блоков для предотвращения микрофризов
     */
    public void optimizeBlockList(List<Block> blockList) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isExplosionsEnabled() || !cfg.isOptimizeBlockDamage() || blockList == null) {
            return;
        }

        // Ограничиваем максимальное число разрушаемых блоков за один взрыв (до 250)
        if (blockList.size() > 250) {
            blockList.subList(250, blockList.size()).clear();
        }
    }
}

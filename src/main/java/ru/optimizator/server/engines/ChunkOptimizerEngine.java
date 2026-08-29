package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Player;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

import java.util.HashSet;
import java.util.Set;

/**
 * Движок оптимизации чанков (Chunk Optimizer).
 * Управляет выгрузкой неактивных чанков для снижения нагрузки на CPU и RAM.
 */
public class ChunkOptimizerEngine {

    private final OptimizatorPlugin plugin;

    public ChunkOptimizerEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isChunksEnabled() || !cfg.isUnloadUninhabitedChunks()) {
            return;
        }

        unloadUninhabitedChunks();
    }

    public int unloadUninhabitedChunks() {
        int count = 0;
        for (World world : Bukkit.getWorlds()) {
            Set<Chunk> playerChunks = new HashSet<>();
            int vd = world.getViewDistance();

            for (Player p : world.getPlayers()) {
                Chunk center = p.getLocation().getChunk();
                int cx = center.getX();
                int cz = center.getZ();

                for (int dx = -vd; dx <= vd; dx++) {
                    for (int dz = -vd; dz <= vd; dz++) {
                        if (world.isChunkLoaded(cx + dx, cz + dz)) {
                            playerChunks.add(world.getChunkAt(cx + dx, cz + dz));
                        }
                    }
                }
            }

            for (Chunk chunk : world.getLoadedChunks()) {
                if (!chunk.isForceLoaded() && !playerChunks.contains(chunk)) {
                    if (world.unloadChunk(chunk.getX(), chunk.getZ(), true)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }
}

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
            Set<Long> playerChunkKeys = new HashSet<>();
            int vd = world.getViewDistance();

            for (Player p : world.getPlayers()) {
                Location pLoc = p.getLocation();
                int cx = pLoc.getBlockX() >> 4;
                int cz = pLoc.getBlockZ() >> 4;

                for (int dx = -vd; dx <= vd; dx++) {
                    for (int dz = -vd; dz <= vd; dz++) {
                        long key = (((long) (cx + dx)) << 32) | ((cz + dz) & 0xFFFFFFFFL);
                        playerChunkKeys.add(key);
                    }
                }
            }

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
                long key = (((long) chunk.getX()) << 32) | (chunk.getZ() & 0xFFFFFFFFL);
                if (!chunk.isForceLoaded() && !playerChunkKeys.contains(key)) {
                    if (world.unloadChunk(chunk.getX(), chunk.getZ(), true)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }
}

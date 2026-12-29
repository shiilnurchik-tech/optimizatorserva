package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

import java.util.List;

/**
 * Движок защиты от накопления фантомных принудительно загруженных чанков (Force-Load Protector).
 * Выгружает принудительно загруженные (force-loaded) чанки, далекие от игроков и спавна,
 * чтобы предотвратить накопление чанков и неконтролируемый рост RAM.
 */
public class ChunkForceLoadProtectorEngine {

    private final OptimizatorPlugin plugin;
    private int lastUnloaded = 0;
    private long totalUnloaded = 0;

    public ChunkForceLoadProtectorEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isChunkProtectorEnabled() || !cfg.isForceLoadProtectorEnabled()) {
            return;
        }
        if (!cfg.isUnloadFarForceLoaded()) {
            return;
        }

        int farChunks = cfg.getFarForceLoadedChunks();
        double farDistSq = (farChunks * 16.0) * (farChunks * 16.0);
        int unloaded = 0;

        for (World world : Bukkit.getWorlds()) {
            List<Player> players = world.getPlayers();

            for (Chunk chunk : world.getLoadedChunks()) {
                if (!chunk.isForceLoaded()) {
                    continue;
                }
                if (isNearPlayerOrSpawn(world, players, chunk, farDistSq)) {
                    continue;
                }
                if (world.unloadChunk(chunk.getX(), chunk.getZ(), true)) {
                    unloaded++;
                }
            }
        }

        if (unloaded > 0) {
            lastUnloaded = unloaded;
            totalUnloaded += unloaded;
            if (cfg.isDebug()) {
                plugin.getLogger().info("[ChunkForceLoad] Выгружено фантомных force-load чанков: " + unloaded);
            }
        }
    }

    private boolean isNearPlayerOrSpawn(World world, List<Player> players, Chunk chunk, double farDistSq) {
        Location center = new Location(world, (chunk.getX() << 4) + 8, 0, (chunk.getZ() << 4) + 8);

        for (Player p : players) {
            if (center.distanceSquared(p.getLocation()) <= farDistSq) {
                return true;
            }
        }

        if (world.getKeepSpawnInMemory()) {
            Location spawn = world.getSpawnLocation();
            if (center.distanceSquared(spawn) <= farDistSq) {
                return true;
            }
        }
        return false;
    }

    public int getLastUnloaded() {
        return lastUnloaded;
    }

    public long getTotalUnloaded() {
        return totalUnloaded;
    }

    public void resetStats() {
        lastUnloaded = 0;
        totalUnloaded = 0;
    }
}

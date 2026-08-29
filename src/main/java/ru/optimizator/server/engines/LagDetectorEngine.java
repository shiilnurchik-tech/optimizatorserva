package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Monster;
import ru.optimizator.server.OptimizatorPlugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Движок анализа и поиска главных источников лагов на сервере (Top Lag Chunks).
 * Находит чанки с наибольшим количеством мобов, воронок и тайл-сущностей.
 */
public class LagDetectorEngine {

    private final OptimizatorPlugin plugin;

    public LagDetectorEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Сканирует все загруженные чанки и возвращает топ по заданной категории.
     * @param category "mobs", "tiles", "entities"
     * @param limit количество записей в топе (например, 10)
     */
    public List<ChunkLagInfo> getTopLagChunks(String category, int limit) {
        List<ChunkLagInfo> list = new ArrayList<>();

        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                Entity[] entities = chunk.getEntities();
                int totalEntities = entities.length;
                int monsters = 0;
                for (Entity e : entities) {
                    if (e instanceof Monster) {
                        monsters++;
                    }
                }

                BlockState[] tileEntities = chunk.getTileEntities();
                int totalTiles = tileEntities != null ? tileEntities.length : 0;

                list.add(new ChunkLagInfo(world.getName(), chunk.getX(), chunk.getZ(), totalEntities, monsters, totalTiles));
            }
        }

        Comparator<ChunkLagInfo> comparator;
        if (category.equalsIgnoreCase("mobs") || category.equalsIgnoreCase("mob")) {
            comparator = Comparator.comparingInt(c -> c.monsters);
        } else if (category.equalsIgnoreCase("tiles") || category.equalsIgnoreCase("tile") || category.equalsIgnoreCase("hoppers")) {
            comparator = Comparator.comparingInt(c -> c.tileEntities);
        } else {
            comparator = Comparator.comparingInt(c -> c.totalEntities);
        }

        list.sort(comparator.reversed());
        return list.subList(0, Math.min(limit, list.size()));
    }

    /**
     * Получает локацию центра чанка
     */
    public Location getChunkCenter(World world, int chunkX, int chunkZ) {
        int blockX = (chunkX << 4) + 8;
        int blockZ = (chunkZ << 4) + 8;
        int blockY = world.getHighestBlockYAt(blockX, blockZ);
        return new Location(world, blockX + 0.5, Math.max(world.getMinHeight() + 1, blockY + 1.0), blockZ + 0.5);
    }

    public static class ChunkLagInfo {
        public final String worldName;
        public final int chunkX;
        public final int chunkZ;
        public final int totalEntities;
        public final int monsters;
        public final int tileEntities;

        public ChunkLagInfo(String worldName, int chunkX, int chunkZ, int totalEntities, int monsters, int tileEntities) {
            this.worldName = worldName;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.totalEntities = totalEntities;
            this.monsters = monsters;
            this.tileEntities = tileEntities;
        }

        public int getBlockX() {
            return (chunkX << 4) + 8;
        }

        public int getBlockZ() {
            return (chunkZ << 4) + 8;
        }
    }
}

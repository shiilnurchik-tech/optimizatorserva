package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

/**
 * Движок агрессивного десанта мобов (Aggressive Mob Despawn Optimizer).
 * Удаляет мобов, находящихся вне радиуса действия игроков, чтобы сократить нагрузку
 * на тик сущностей и предотвратить накопление моб-лаг-машин.
 */
public class MobDespawnOptimizerEngine {

    private final OptimizatorPlugin plugin;
    private int lastRemoved = 0;
    private long totalRemoved = 0;

    public MobDespawnOptimizerEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isMobLagMachineEnabled() || !cfg.isAggressiveDespawnEnabled()) {
            return;
        }

        double distance = cfg.getDespawnDistance();
        double distSq = distance * distance;
        int removed = 0;

        for (World world : Bukkit.getWorlds()) {
            // В мирах без игроков чанки выгружаются движком выгрузки — обрабатываем только мира с игроками
            var players = world.getPlayers();
            if (players.isEmpty()) {
                continue;
            }

            for (Entity e : world.getEntities()) {
                if (!(e instanceof Mob mob)) {
                    continue;
                }
                if (!mob.isValid() || mob.isDead()) {
                    continue;
                }
                if (isProtected(mob)) {
                    continue;
                }

                Location loc = mob.getLocation();
                boolean near = false;
                for (Player p : players) {
                    if (loc.distanceSquared(p.getLocation()) <= distSq) {
                        near = true;
                        break;
                    }
                }

                if (!near) {
                    mob.remove();
                    removed++;
                }
            }
        }

        if (removed > 0) {
            lastRemoved = removed;
            totalRemoved += removed;
            if (cfg.isDebug()) {
                plugin.getLogger().info("[MobDespawn] Десантировано мобов вне радиуса: " + removed);
            }
        }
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

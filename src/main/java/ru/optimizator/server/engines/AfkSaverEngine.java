package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.utils.PaperCompatibility;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Движок оптимизации AFK-игроков (AFK Saver Engine).
 * Снижает нагрузку на сервер от неподвижных игроков на AFK-фермах.
 */
public class AfkSaverEngine {

    private final OptimizatorPlugin plugin;
    private final Map<UUID, Long> lastActivity = new ConcurrentHashMap<>();
    private final Set<UUID> afkPlayers = ConcurrentHashMap.newKeySet();

    public AfkSaverEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void recordActivity(Player player) {
        UUID id = player.getUniqueId();
        lastActivity.put(id, System.currentTimeMillis());

        if (afkPlayers.remove(id)) {
            // Игрок вернулся из AFK — восстанавливаем стандартную дистанцию
            restorePlayerDistances(player);
        }
    }

    public void removePlayer(Player player) {
        UUID id = player.getUniqueId();
        lastActivity.remove(id);
        afkPlayers.remove(id);
    }

    public boolean isAfk(Player player) {
        return afkPlayers.contains(player.getUniqueId());
    }

    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isAfkSaverEnabled()) {
            return;
        }

        long now = System.currentTimeMillis();
        long afkTimeoutMs = cfg.getAfkTimeoutSeconds() * 1000L;

        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            Long last = lastActivity.get(id);

            if (last == null) {
                lastActivity.put(id, now);
                continue;
            }

            if (now - last > afkTimeoutMs) {
                if (!afkPlayers.contains(id)) {
                    afkPlayers.add(id);
                    applyAfkOptimizations(player);
                }
            }
        }
    }

    private void applyAfkOptimizations(Player player) {
        try {
            // Снижаем персональную дистанцию симуляции и прорисовки игрока
            player.setViewDistance(3);
            player.setSimulationDistance(3);
        } catch (Exception ignored) {
        }
    }

    private void restorePlayerDistances(Player player) {
        try {
            int defaultView = plugin.getConfiguration().getDefaultViewDistance();
            int defaultSim = plugin.getConfiguration().getDefaultSimDistance();
            player.setViewDistance(defaultView);
            player.setSimulationDistance(defaultSim);
        } catch (Exception ignored) {
        }
    }
}

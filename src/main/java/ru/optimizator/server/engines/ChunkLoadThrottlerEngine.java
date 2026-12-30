package ru.optimizator.server.engines;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.utils.FormatUtils;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Движок троттлинга загрузки чанков (Chunk Load Throttler).
 * Защищает сервер от абузуса быстрой загрузки чанков (быстрый полёт, лаг-машины на загрузку).
 * При превышении лимита переходов чанков за секунду временно снижает дистанцию игрока
 * и уведомляет его, после чего возвращает дистанцию в норму.
 */
public class ChunkLoadThrottlerEngine {

    private final OptimizatorPlugin plugin;
    private final Map<UUID, Deque<Long>> crossingHistory = new ConcurrentHashMap<>();
    private final Set<UUID> throttled = ConcurrentHashMap.newKeySet();
    private long lastNotifyTime = 0;

    public ChunkLoadThrottlerEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Отслеживает переход игроком границы чанка. Возвращает true, если загрузку нужно троттлить.
     */
    public boolean trackChunkCrossing(Player player) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isChunkProtectorEnabled() || !cfg.isLoadThrottleEnabled()) {
            return false;
        }

        long now = System.currentTimeMillis();
        int max = cfg.getMaxChunkLoadsPerSecond();
        UUID id = player.getUniqueId();

        Deque<Long> history = crossingHistory.computeIfAbsent(id, k -> new ArrayDeque<>());
        synchronized (history) {
            history.addLast(now);
            while (!history.isEmpty() && now - history.peekFirst() > 1000L) {
                history.removeFirst();
            }
            if (history.size() > max) {
                applyThrottle(player);
                return true;
            }
        }
        return false;
    }

    private void applyThrottle(Player player) {
        ConfigManager cfg = plugin.getConfiguration();
        UUID id = player.getUniqueId();

        if (!throttled.contains(id)) {
            throttled.add(id);
            try {
                int minView = Math.max(2, cfg.getMinViewDistance());
                int minSim = Math.max(2, cfg.getMinSimDistance());
                player.setViewDistance(minView);
                player.setSimulationDistance(minSim);
            } catch (Exception ignored) {
            }
            if (cfg.isDebug()) {
                plugin.getLogger().info("[ChunkLoad] Игрок " + player.getName() + " троттлит загрузку чанков.");
            }
        }

        long now = System.currentTimeMillis();
        if (now - lastNotifyTime > 10000) {
            lastNotifyTime = now;
            if (cfg.isChunkThrottleNotify()) {
                String msg = plugin.getMessages().get("alert-chunk-throttled",
                        "&6[Оптимизация] &7Загрузка чанков временно ограничена для предотвращения перегрузки.");
                player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(FormatUtils.colorize(msg)));
            }
        }
    }

    /**
     * Позволяет троттлу нормализовать дистанцию, когда игрок перестал быстро перемещаться.
     */
    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isChunkProtectorEnabled() || !cfg.isLoadThrottleEnabled()) {
            return;
        }

        long now = System.currentTimeMillis();
        for (UUID id : throttled) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || !p.isOnline()) {
                throttled.remove(id);
                continue;
            }
            Deque<Long> history = crossingHistory.get(id);
            boolean stillFast = false;
            if (history != null) {
                synchronized (history) {
                    for (Long t : history) {
                        if (now - t <= 1000) {
                            stillFast = true;
                            break;
                        }
                    }
                }
            }
            if (!stillFast) {
                throttled.remove(id);
                restore(p);
            }
        }
        cleanupHistory(now);
    }

    private void restore(Player player) {
        try {
            player.setViewDistance(plugin.getConfiguration().getDefaultViewDistance());
            player.setSimulationDistance(plugin.getConfiguration().getDefaultSimDistance());
        } catch (Exception ignored) {
        }
    }

    private void cleanupHistory(long now) {
        crossingHistory.entrySet().removeIf(entry -> {
            Deque<Long> q = entry.getValue();
            synchronized (q) {
                while (!q.isEmpty() && now - q.peekFirst() > 5000) {
                    q.removeFirst();
                }
                return q.isEmpty();
            }
        });
    }

    public boolean isThrottled(Player player) {
        return throttled.contains(player.getUniqueId());
    }

    public void removePlayer(Player player) {
        crossingHistory.remove(player.getUniqueId());
        throttled.remove(player.getUniqueId());
    }
}

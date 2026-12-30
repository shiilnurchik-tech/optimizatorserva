package ru.optimizator.server.engines;

import org.bukkit.entity.Player;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.utils.FormatUtils;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Античит-движок ограничения частоты действий игрока (Player Action Rate Limiter).
 * Ограничивает скорость разрушения/размещения блоков и взаимодействий, чтобы предотвратить
 * лаг-машины на скорость кликов и генерацию избыточных физических обновлений.
 */
public class PlayerActionRateLimiterEngine {

    private final OptimizatorPlugin plugin;
    private final Map<UUID, Deque<Long>> actionHistory = new ConcurrentHashMap<>();

    public PlayerActionRateLimiterEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Проверяет действие игрока (ломать/ставить блок, взаимодействовать).
     * Возвращает true, если действие нужно отменить.
     */
    public boolean checkAction(Player player) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isAntiCheatEnabled() || !cfg.isActionRateLimitEnabled()) {
            return false;
        }

        long now = System.currentTimeMillis();
        long windowMs = cfg.getActionWindowMs();
        int max = cfg.getActionPerSecond();
        UUID id = player.getUniqueId();

        Deque<Long> history = actionHistory.computeIfAbsent(id, k -> new ArrayDeque<>());
        synchronized (history) {
            history.addLast(now);
            while (!history.isEmpty() && now - history.peekFirst() > windowMs) {
                history.removeFirst();
            }
            if (history.size() > max) {
                notifyPlayer(player, cfg.getActionRateMessage());
                return true;
            }
        }
        return false;
    }

    private void notifyPlayer(Player player, String messageKey) {
        if (!plugin.getConfiguration().isAntiCheatNotify()) {
            return;
        }
        String msg = plugin.getMessages().get(messageKey, "&c[Античит] &7Слишком быстрое выполнение действий!");
        player.sendMessage(FormatUtils.colorize(plugin.getMessages().getPrefix() + msg));
    }

    public void cleanup() {
        long now = System.currentTimeMillis();
        long windowMs = plugin.getConfiguration().getActionWindowMs();
        actionHistory.entrySet().removeIf(entry -> {
            Deque<Long> q = entry.getValue();
            synchronized (q) {
                while (!q.isEmpty() && now - q.peekFirst() > windowMs) {
                    q.removeFirst();
                }
                return q.isEmpty();
            }
        });
    }

    public void removePlayer(Player player) {
        actionHistory.remove(player.getUniqueId());
    }
}

package ru.optimizator.server.engines;

import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.projectiles.ProjectileSource;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.utils.FormatUtils;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Античит-движок защиты от спама снарядами (Projectile Spam Anti-Cheat).
 * Отменяет запуск снарядов (спеллы, стрелы, снежки) игроком при превышении лимита за заданный
 * промежуток времени — предотвращает лаг от массовых спам-снарядов и лаг-машин на стрельбу.
 */
public class ProjectileSpamAntiCheatEngine {

    private final OptimizatorPlugin plugin;
    private final Map<UUID, Deque<Long>> launchHistory = new ConcurrentHashMap<>();

    public ProjectileSpamAntiCheatEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Проверяет запуск снаряда. Возвращает true, если запуск нужно отменить.
     */
    public boolean checkProjectileLaunch(Projectile projectile) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isAntiCheatEnabled() || !cfg.isProjectileSpamEnabled()) {
            return false;
        }

        ProjectileSource shooter = projectile.getShooter();
        if (!(shooter instanceof Player player)) {
            return false;
        }

        long now = System.currentTimeMillis();
        long windowMs = cfg.getProjectileWindowMs();
        int max = cfg.getProjectilePerTick();
        UUID id = player.getUniqueId();

        Deque<Long> history = launchHistory.computeIfAbsent(id, k -> new ArrayDeque<>());
        synchronized (history) {
            history.addLast(now);
            while (!history.isEmpty() && now - history.peekFirst() > windowMs) {
                history.removeFirst();
            }
            if (history.size() > max) {
                notifyPlayer(player, cfg.getProjectileSpamMessage());
                return true;
            }
        }
        return false;
    }

    private void notifyPlayer(Player player, String messageKey) {
        if (!plugin.getConfiguration().isAntiCheatNotify()) {
            return;
        }
        String msg = plugin.getMessages().get(messageKey, "&c[Античит] &7Слишком много снарядов за короткое время!");
        player.sendMessage(FormatUtils.colorize(plugin.getMessages().getPrefix() + msg));
    }

    public void cleanup() {
        long now = System.currentTimeMillis();
        long windowMs = plugin.getConfiguration().getProjectileWindowMs();
        launchHistory.entrySet().removeIf(entry -> {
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
        launchHistory.remove(player.getUniqueId());
    }
}

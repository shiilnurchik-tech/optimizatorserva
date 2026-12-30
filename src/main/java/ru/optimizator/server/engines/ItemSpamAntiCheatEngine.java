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
 * Античит-движок защиты от спама выбрасываемыми предметами (Item Spam Anti-Cheat).
 * Отменяет выбросы предметов игроком, если за заданный промежуток времени выброшено слишком много
 * предметов (дупли/эксплойты, создающие лаг через горы предметов на земле).
 */
public class ItemSpamAntiCheatEngine {

    private final OptimizatorPlugin plugin;
    private final Map<UUID, Deque<Long>> dropHistory = new ConcurrentHashMap<>();

    public ItemSpamAntiCheatEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Проверяет выброс предмета игроком. Возвращает true, если выброс нужно отменить.
     */
    public boolean checkItemDrop(Player player) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isAntiCheatEnabled() || !cfg.isItemSpamEnabled()) {
            return false;
        }

        long now = System.currentTimeMillis();
        long windowMs = cfg.getItemDropWindowMs();
        int max = cfg.getItemDropPerSecond();
        UUID id = player.getUniqueId();

        Deque<Long> history = dropHistory.computeIfAbsent(id, k -> new ArrayDeque<>());
        synchronized (history) {
            history.addLast(now);
            while (!history.isEmpty() && now - history.peekFirst() > windowMs) {
                history.removeFirst();
            }
            if (history.size() > max) {
                notifyPlayer(player, cfg.getItemSpamMessage());
                return true;
            }
        }
        return false;
    }

    private void notifyPlayer(Player player, String messageKey) {
        if (!plugin.getConfiguration().isAntiCheatNotify()) {
            return;
        }
        String msg = plugin.getMessages().get(messageKey, "&c[Античит] &7Слишком много выброшенных предметов за короткое время!");
        player.sendMessage(FormatUtils.colorize(plugin.getMessages().getPrefix() + msg));
    }

    /**
     * Очистка устаревших записей для экономии RAM.
     */
    public void cleanup() {
        long now = System.currentTimeMillis();
        long windowMs = plugin.getConfiguration().getItemDropWindowMs();
        dropHistory.entrySet().removeIf(entry -> {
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
        dropHistory.remove(player.getUniqueId());
    }
}

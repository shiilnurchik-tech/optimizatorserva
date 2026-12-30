package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.utils.FormatUtils;

/**
 * Планировщик автоматических задач по расписанию с предупреждениями в чат (Auto-Task Scheduler).
 */
public class AutoTaskScheduler {

    private final OptimizatorPlugin plugin;
    private BukkitTask mainTask = null;
    private int secondsUntilCleanup = 0;

    public AutoTaskScheduler(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isAutoTasksEnabled()) {
            return;
        }

        secondsUntilCleanup = cfg.getAutoCleanupIntervalMinutes() * 60;

        mainTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickSecond, 20L, 20L);
    }

    public void stop() {
        if (mainTask != null) {
            mainTask.cancel();
            mainTask = null;
        }
    }

    private void tickSecond() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isAutoTasksEnabled()) {
            return;
        }

        secondsUntilCleanup--;

        // Оповещения перед очисткой (по умолчанию отключены — без спама в чат)
        if (cfg.isAutoCleanupAnnounce()) {
            if (secondsUntilCleanup == 60) {
                broadcastWarning(60);
            } else if (secondsUntilCleanup == 30) {
                broadcastWarning(30);
            } else if (secondsUntilCleanup == 10) {
                broadcastWarning(10);
            } else if (secondsUntilCleanup == 3) {
                broadcastWarning(3);
            }
        }

        if (secondsUntilCleanup <= 0) {
            executeAutoCleanup(cfg);
            secondsUntilCleanup = cfg.getAutoCleanupIntervalMinutes() * 60;
        }
    }

    private void broadcastWarning(int seconds) {
        String msg = plugin.getMessages().get("alert-auto-cleanup-warning",
                "&6[Очистка] &7Очистка выброшенных предметов через &e{seconds} сек&7...",
                "{seconds}", String.valueOf(seconds));
        Bukkit.broadcastMessage(FormatUtils.colorize(plugin.getMessages().getPrefix() + msg));
    }

    private void executeAutoCleanup(ConfigManager cfg) {
        long start = System.currentTimeMillis();
        EntityOptimizerEngine.PurgeResult result = plugin.getEntityOptimizerEngine().purgeEntities("items");
        int unloadedChunks = plugin.getMemoryOptimizerEngine().unloadInactiveChunks();

        // Очистка мобов: только в регионе global от WorldGuard (без NPC и голограмм)
        int mobsRemoved = 0;
        if (cfg.isAutoCleanupMobsEnabled()) {
            EntityOptimizerEngine.PurgeResult mobResult =
                    plugin.getEntityOptimizerEngine().purgeMobs(cfg.getWorldGuardRegion());
            mobsRemoved = mobResult.mobs;
        }

        long elapsed = System.currentTimeMillis() - start;

        if (cfg.isAutoCleanupAnnounce()) {
            String msg = plugin.getMessages().get("alert-auto-cleanup-done",
                    "&a[Очистка] &7Автоматическая очистка завершена! Удалено предметов: &e{items}&7, мобов: &e{mobs}&7, выгружено чанков: &e{chunks}&7 (&e{ms}мс&7).",
                    "{items}", String.valueOf(result.items),
                    "{mobs}", String.valueOf(mobsRemoved),
                    "{chunks}", String.valueOf(unloadedChunks),
                    "{ms}", String.valueOf(elapsed));
            Bukkit.broadcastMessage(FormatUtils.colorize(plugin.getMessages().getPrefix() + msg));
        }
    }
}

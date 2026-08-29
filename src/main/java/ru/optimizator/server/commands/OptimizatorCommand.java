package ru.optimizator.server.commands;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.engines.EntityOptimizerEngine;
import ru.optimizator.server.engines.MemoryOptimizerEngine;
import ru.optimizator.server.monitor.ServerMonitor;
import ru.optimizator.server.utils.FormatUtils;
import ru.optimizator.server.utils.PaperCompatibility;

import java.lang.management.ManagementFactory;

/**
 * Обработчик основных команд оптимизатора (/opti, /optimizator, /tpsram, /lagfix).
 */
public class OptimizatorCommand implements CommandExecutor {

    private final OptimizatorPlugin plugin;

    public OptimizatorCommand(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("optimizator.admin")) {
            plugin.getMessages().send(sender, "no-permission", "&cУ вас нет прав для выполнения этой команды!");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            sendServerStatus(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "tps" -> {
                sendCompactTps(sender);
            }
            case "purge" -> {
                String target = args.length > 1 ? args[1] : "all";
                handlePurge(sender, target);
            }
            case "unload" -> {
                handleUnload(sender);
            }
            case "gc", "ram" -> {
                handleGc(sender);
            }
            case "benchmark", "bench" -> {
                handleBenchmark(sender);
            }
            case "recommend", "advisor", "tips" -> {
                handleRecommendations(sender);
            }
            case "toggle" -> {
                if (args.length < 2) {
                    sender.sendMessage(FormatUtils.colorize("&cИспользование: /" + label + " toggle <distance|memory|entities|redstone|explosions|chunks|monitoring>"));
                    return true;
                }
                handleToggle(sender, args[1]);
            }
            case "reload" -> {
                handleReload(sender);
            }
            case "help" -> {
                sendHelp(sender, label);
            }
            default -> {
                sender.sendMessage(FormatUtils.colorize("&cНеизвестная подкоманда! Используйте &e/" + label + " help &cдля списка команд."));
            }
        }

        return true;
    }

    private void sendServerStatus(CommandSender sender) {
        ServerMonitor monitor = plugin.getServerMonitor();
        double[] tps = PaperCompatibility.getTPS();
        double mspt = PaperCompatibility.getMSPT();

        long maxRam = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        long totalRam = Runtime.getRuntime().totalMemory() / (1024 * 1024);
        long freeRam = Runtime.getRuntime().freeMemory() / (1024 * 1024);
        long usedRam = totalRam - freeRam;
        long ramPercent = Math.round(((double) usedRam / (double) Math.max(1, maxRam)) * 100.0);
        String ramBar = FormatUtils.createRamBar(usedRam, maxRam, 15);

        ServerMonitor.EntityStats stats = monitor.getEntityStats();
        int totalChunks = monitor.getTotalLoadedChunks();
        int worldsTotal = Bukkit.getWorlds().size();
        long uptime = ManagementFactory.getRuntimeMXBean().getUptime();

        World primaryWorld = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
        int viewDist = primaryWorld != null ? PaperCompatibility.getViewDistance(primaryWorld) : 8;
        int simDist = primaryWorld != null ? PaperCompatibility.getSimulationDistance(primaryWorld) : 6;

        sender.sendMessage(plugin.getMessages().get("status-header", "&b&m----------------&r &b&lСТАТУС СЕРВЕРА &b&m----------------"));
        
        sender.sendMessage(plugin.getMessages().get("status-tps", "&7TPS (1m, 5m, 15m): {tps_1m}&7, {tps_5m}&7, {tps_15m} &7| MSPT: {mspt}&7мс",
                "{tps_1m}", FormatUtils.formatTps(tps[0]),
                "{tps_5m}", FormatUtils.formatTps(tps[1]),
                "{tps_15m}", FormatUtils.formatTps(tps[2]),
                "{mspt}", FormatUtils.formatMspt(mspt)));

        sender.sendMessage(plugin.getMessages().get("status-ram", "&7RAM: {ram_bar} &e{ram_used}MB &7/ &a{ram_max}MB &7({ram_percent}%)",
                "{ram_bar}", ramBar,
                "{ram_used}", String.valueOf(usedRam),
                "{ram_max}", String.valueOf(maxRam),
                "{ram_percent}", String.valueOf(ramPercent)));

        sender.sendMessage(plugin.getMessages().get("status-entities", "&7Сущности: &f{entities_total} &7(Мобы: &e{mobs}&7, Предметы: &e{items}&7, Снаряды: &e{projectiles}&7)",
                "{entities_total}", String.valueOf(stats.total),
                "{mobs}", String.valueOf(stats.monsters + stats.animals),
                "{items}", String.valueOf(stats.droppedItems),
                "{projectiles}", String.valueOf(stats.projectiles)));

        sender.sendMessage(plugin.getMessages().get("status-chunks", "&7Загружено чанков: &e{chunks_total} &7| Миров: &e{worlds_total}",
                "{chunks_total}", String.valueOf(totalChunks),
                "{worlds_total}", String.valueOf(worldsTotal)));

        sender.sendMessage(plugin.getMessages().get("status-distance", "&7Дистанция прорисовки: &b{view_dist} &7| Дистанция симуляции: &b{sim_dist}",
                "{view_dist}", String.valueOf(viewDist),
                "{sim_dist}", String.valueOf(simDist)));

        sender.sendMessage(plugin.getMessages().get("status-uptime", "&7Аптайм сервера: &e{uptime}",
                "{uptime}", FormatUtils.formatUptime(uptime)));

        sender.sendMessage(plugin.getMessages().get("status-footer", "&b&m--------------------------------------------"));
    }

    private void sendCompactTps(CommandSender sender) {
        double[] tps = PaperCompatibility.getTPS();
        double mspt = PaperCompatibility.getMSPT();
        long maxRam = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        long totalRam = Runtime.getRuntime().totalMemory() / (1024 * 1024);
        long freeRam = Runtime.getRuntime().freeMemory() / (1024 * 1024);
        long usedRam = totalRam - freeRam;

        sender.sendMessage(FormatUtils.colorize(plugin.getMessages().getPrefix() +
                "&7TPS: " + FormatUtils.formatTps(tps[0]) +
                " &7| MSPT: " + FormatUtils.formatMspt(mspt) + "ms" +
                " &7| RAM: &e" + usedRam + "MB &7/ &a" + maxRam + "MB"));
    }

    private void handlePurge(CommandSender sender, String target) {
        long start = System.currentTimeMillis();
        plugin.getMessages().send(sender, "purge-start", "&7Выполняется принудительная очистка сущностей...");

        EntityOptimizerEngine.PurgeResult result = plugin.getEntityOptimizerEngine().purgeEntities(target);
        long timeMs = System.currentTimeMillis() - start;

        plugin.getMessages().send(sender, "purge-success", "&aОчистка завершена! Удалено &e{count} &aсущностей: &7(Предметов: &e{items}&7, Мобов: &e{mobs}&7, Снарядов: &e{projectiles}&7) за &e{ms} мс&a.",
                "{count}", String.valueOf(result.total),
                "{items}", String.valueOf(result.items),
                "{mobs}", String.valueOf(result.mobs),
                "{projectiles}", String.valueOf(result.projectiles),
                "{ms}", String.valueOf(timeMs));
    }

    private void handleUnload(CommandSender sender) {
        long start = System.currentTimeMillis();
        int chunks = plugin.getMemoryOptimizerEngine().unloadInactiveChunks();
        long timeMs = System.currentTimeMillis() - start;

        plugin.getMessages().send(sender, "unload-success", "&aВыгружено &e{chunks} &aнеактивных чанков в &e{worlds} &aмирах за &e{ms} мс&a!",
                "{chunks}", String.valueOf(chunks),
                "{worlds}", String.valueOf(Bukkit.getWorlds().size()),
                "{ms}", String.valueOf(timeMs));
    }

    private void handleGc(CommandSender sender) {
        plugin.getMessages().send(sender, "gc-start", "&7Запуск оптимизации оперативной памяти и сборщика мусора...");

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            MemoryOptimizerEngine.GcResult res = plugin.getMemoryOptimizerEngine().runManualGc();
            plugin.getMessages().send(sender, "gc-success", "&aОчистка памяти завершена! Освобождено: &e{freed} MB &7(Было: {before}MB -> Стало: {after}MB).",
                    "{freed}", String.valueOf(res.freedMb),
                    "{before}", String.valueOf(res.beforeMb),
                    "{after}", String.valueOf(res.afterMb));
        });
    }

    private void handleBenchmark(CommandSender sender) {
        plugin.getMessages().send(sender, "benchmark-start", "&eЗапущен экспресс-бенчмарк производительности сервера (5 секунд)...");

        final long startMs = System.currentTimeMillis();
        final int[] tickCount = {0};
        final double[] totalMspt = {0};

        int taskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, () -> {
            tickCount[0]++;
            totalMspt[0] += PaperCompatibility.getMSPT();
        }, 1L, 1L);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Bukkit.getScheduler().cancelTask(taskId);
            int ticks = tickCount[0];
            double avgMspt = ticks > 0 ? (totalMspt[0] / ticks) : PaperCompatibility.getMSPT();
            double avgTps = PaperCompatibility.getTPS()[0];

            long maxRam = Runtime.getRuntime().maxMemory() / (1024 * 1024);
            long usedRam = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024);
            int ramPercent = (int) Math.round(((double) usedRam / (double) Math.max(1, maxRam)) * 100.0);

            // Оценка стабильности тиков (чем ближе к 100 тикам за 5 секунд, тем выше стабильность)
            double stability = Math.min(100.0, ((double) ticks / 100.0) * 100.0);

            plugin.getMessages().send(sender, "benchmark-done",
                    "&aБенчмарк завершен! Средний TPS: {tps}, Средний MSPT: {mspt}мс, Нагрузка RAM: {ram}%, Стабильность тиков: {stability}%.",
                    "{tps}", FormatUtils.formatTps(avgTps),
                    "{mspt}", FormatUtils.formatMspt(avgMspt),
                    "{ram}", String.valueOf(ramPercent),
                    "{stability}", String.format("%.1f", stability));
        }, 100L); // 5 секунд = 100 тиков
    }

    private void handleRecommendations(CommandSender sender) {
        sender.sendMessage(FormatUtils.colorize("&b&m----------------&r &6&lРЕКОМЕНДАЦИИ ПО ОПТИМИЗАЦИИ &b&m----------------"));
        sender.sendMessage(FormatUtils.colorize("&e1. JVM Флаги (Aikar's Flags):"));
        sender.sendMessage(FormatUtils.colorize("&7   -XX:+UseG1GC -XX:+ParallelRefProcEnabled -XX:MaxGCPauseMillis=200"));
        sender.sendMessage(FormatUtils.colorize("&7   -XX:+UnlockExperimentalVMOptions -XX:+DisableExplicitGC"));
        sender.sendMessage(FormatUtils.colorize("&e2. paper-world-defaults.yml:"));
        sender.sendMessage(FormatUtils.colorize("&7   despawn-ranges: soft: 28, hard: 96"));
        sender.sendMessage(FormatUtils.colorize("&7   tick-rates.mob-spawner: 2"));
        sender.sendMessage(FormatUtils.colorize("&7   redstone-implementation: ALTERNATE_CURRENT"));
        sender.sendMessage(FormatUtils.colorize("&e3. spigot.yml:"));
        sender.sendMessage(FormatUtils.colorize("&7   entity-activation-range: animals: 16, monsters: 24, misc: 8"));
        sender.sendMessage(FormatUtils.colorize("&7   merge-radius: item: 4.0, exp: 6.0"));
        sender.sendMessage(FormatUtils.colorize("&e4. server.properties:"));
        sender.sendMessage(FormatUtils.colorize("&7   view-distance=7, simulation-distance=5, network-compression-threshold=256"));
        sender.sendMessage(FormatUtils.colorize("&b&m------------------------------------------------------------"));
    }

    private void handleToggle(CommandSender sender, String module) {
        ConfigManager cfg = plugin.getConfiguration();
        String name;
        boolean newState;

        switch (module.toLowerCase()) {
            case "distance", "dynamic-distance" -> {
                name = "Динамическая дистанция";
                newState = !cfg.isDynamicDistanceEnabled();
                cfg.setDynamicDistanceEnabled(newState);
            }
            case "memory", "ram" -> {
                name = "Оптимизация памяти (RAM)";
                newState = !cfg.isMemoryOptimizerEnabled();
                cfg.setMemoryOptimizerEnabled(newState);
            }
            case "entities", "mobs" -> {
                name = "Оптимизация сущностей";
                newState = !cfg.isEntityOptimizerEnabled();
                cfg.setEntityOptimizerEnabled(newState);
            }
            case "redstone" -> {
                name = "Оптимизация редстоуна";
                newState = !cfg.isRedstoneOptimizerEnabled();
                cfg.setRedstoneOptimizerEnabled(newState);
            }
            case "explosions", "tnt" -> {
                name = "Оптимизация взрывов";
                newState = !cfg.isExplosionsEnabled();
                cfg.setExplosionsEnabled(newState);
            }
            case "chunks" -> {
                name = "Оптимизация чанков";
                newState = !cfg.isChunksEnabled();
                cfg.setChunksEnabled(newState);
            }
            case "monitoring" -> {
                name = "Мониторинг";
                newState = !cfg.isMonitoringEnabled();
                cfg.setMonitoringEnabled(newState);
            }
            default -> {
                plugin.getMessages().send(sender, "module-not-found", "&cМодуль '{module}' не найден. Доступные: {modules}",
                        "{module}", module,
                        "{modules}", "distance, memory, entities, redstone, explosions, chunks, monitoring");
                return;
            }
        }

        String stateStr = newState ? plugin.getMessages().get("module-enabled", "&aВКЛЮЧЕН") : plugin.getMessages().get("module-disabled", "&cВЫКЛЮЧЕН");
        plugin.getMessages().send(sender, "module-toggled", "&7Модуль &b{module} &7теперь &r{state}&7.",
                "{module}", name,
                "{state}", stateStr);
    }

    private void handleReload(CommandSender sender) {
        long start = System.currentTimeMillis();
        plugin.reloadPlugin();
        long timeMs = System.currentTimeMillis() - start;

        plugin.getMessages().send(sender, "reload-success", "&aКонфигурация плагина успешно перезагружена за &e{ms} мс&a!",
                "{ms}", String.valueOf(timeMs));
    }

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage(FormatUtils.colorize("&b&m----------------&r &b&lКОМАНДЫ ОПТИМИЗАТОРА &b&m----------------"));
        sender.sendMessage(FormatUtils.colorize("&e/" + label + " status &7- Полная статистика TPS, RAM, чанков и сущностей"));
        sender.sendMessage(FormatUtils.colorize("&e/" + label + " tps &7- Быстрый просмотр TPS и памяти в чате"));
        sender.sendMessage(FormatUtils.colorize("&e/" + label + " purge [items|mobs|projectiles|all] &7- Принудительная очистка сущностей"));
        sender.sendMessage(FormatUtils.colorize("&e/" + label + " unload &7- Выгрузка неактивных чанков"));
        sender.sendMessage(FormatUtils.colorize("&e/" + label + " gc &7- Очистка оперативной памяти (Garbage Collection)"));
        sender.sendMessage(FormatUtils.colorize("&e/" + label + " benchmark &7- Экспресс-тест стабильности сервера (5 сек)"));
        sender.sendMessage(FormatUtils.colorize("&e/" + label + " recommend &7- Рекомендации по оптимизации конфигов и Java"));
        sender.sendMessage(FormatUtils.colorize("&e/" + label + " toggle <модуль> &7- Включение / выключение модулей на лету"));
        sender.sendMessage(FormatUtils.colorize("&e/" + label + " reload &7- Перезагрузка конфигурации плагина"));
        sender.sendMessage(FormatUtils.colorize("&b&m--------------------------------------------------------"));
    }
}

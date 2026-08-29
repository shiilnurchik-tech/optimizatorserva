package ru.optimizator.server;

import org.bukkit.Bukkit;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import ru.optimizator.server.commands.OptimizatorCommand;
import ru.optimizator.server.commands.OptimizatorTabCompleter;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.config.Messages;
import ru.optimizator.server.engines.*;
import ru.optimizator.server.listeners.ChunkListener;
import ru.optimizator.server.listeners.EntitySpawnListener;
import ru.optimizator.server.listeners.ExplosionListener;
import ru.optimizator.server.listeners.RedstoneListener;
import ru.optimizator.server.monitor.ServerMonitor;
import ru.optimizator.server.utils.PaperCompatibility;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Главный класс плагина OptimizatorServer.
 * Оптимизирует Paper/Purpur/Spigot сервера, стабилизирует TPS и освобождает RAM.
 */
public class OptimizatorPlugin extends JavaPlugin {

    private static OptimizatorPlugin instance;

    // Managers & Configurations
    private ConfigManager configManager;
    private Messages messages;

    // Monitors & Engines
    private ServerMonitor serverMonitor;
    private DynamicViewDistanceEngine dynamicViewDistanceEngine;
    private EntityOptimizerEngine entityOptimizerEngine;
    private MemoryOptimizerEngine memoryOptimizerEngine;
    private ChunkOptimizerEngine chunkOptimizerEngine;
    private RedstoneOptimizerEngine redstoneOptimizerEngine;
    private ExplosionOptimizerEngine explosionOptimizerEngine;

    // Scheduled Tasks
    private final List<BukkitTask> activeTasks = new ArrayList<>();

    public static OptimizatorPlugin getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        long startTime = System.currentTimeMillis();

        // Инициализация конфигов
        this.configManager = new ConfigManager(this);
        this.configManager.loadConfig();

        this.messages = new Messages(this);
        this.messages.loadMessages();

        // Инициализация монитора и движков
        this.serverMonitor = new ServerMonitor(this);
        this.dynamicViewDistanceEngine = new DynamicViewDistanceEngine(this);
        this.entityOptimizerEngine = new EntityOptimizerEngine(this);
        this.memoryOptimizerEngine = new MemoryOptimizerEngine(this);
        this.chunkOptimizerEngine = new ChunkOptimizerEngine(this);
        this.redstoneOptimizerEngine = new RedstoneOptimizerEngine(this);
        this.explosionOptimizerEngine = new ExplosionOptimizerEngine(this);

        // Регистрация слушателей событий
        registerListeners();

        // Регистрация команд
        registerCommands();

        // Запуск периодических задач оптимизации
        startScheduledTasks();

        long elapsed = System.currentTimeMillis() - startTime;
        logBanner(elapsed);
    }

    @Override
    public void onDisable() {
        cancelScheduledTasks();
        if (redstoneOptimizerEngine != null) {
            redstoneOptimizerEngine.cleanupOldTrackers();
        }
        getLogger().info("OptimizatorServer успешно выключен.");
        instance = null;
    }

    public void reloadPlugin() {
        cancelScheduledTasks();
        configManager.loadConfig();
        messages.loadMessages();
        if (redstoneOptimizerEngine != null) {
            redstoneOptimizerEngine.cleanupOldTrackers();
        }
        startScheduledTasks();
    }

    private void registerListeners() {
        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new EntitySpawnListener(this), this);
        pm.registerEvents(new RedstoneListener(this), this);
        pm.registerEvents(new ExplosionListener(this), this);
        pm.registerEvents(new ChunkListener(this), this);
    }

    private void registerCommands() {
        OptimizatorCommand cmd = new OptimizatorCommand(this);
        OptimizatorTabCompleter tab = new OptimizatorTabCompleter();

        if (getCommand("optimizator") != null) {
            Objects.requireNonNull(getCommand("optimizator")).setExecutor(cmd);
            Objects.requireNonNull(getCommand("optimizator")).setTabCompleter(tab);
        }
    }

    private void startScheduledTasks() {
        // 1. Задача мониторинга TPS и памяти
        int monitorIntervalTicks = Math.max(20, configManager.getCheckIntervalSeconds() * 20);
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> serverMonitor.tick(), 20L, monitorIntervalTicks));

        // 2. Задача динамической дистанции
        int distanceIntervalTicks = Math.max(20, configManager.getAdjustIntervalSeconds() * 20);
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> dynamicViewDistanceEngine.tick(), 40L, distanceIntervalTicks));

        // 3. Задача оптимизации сущностей (каждые 5 секунд)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> entityOptimizerEngine.tick(), 60L, 100L));

        // 4. Периодическая очистка памяти
        long memIntervalTicks = Math.max(1, configManager.getPeriodicCleanupMinutes()) * 60L * 20L;
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> memoryOptimizerEngine.runPeriodicCleanup(), memIntervalTicks, memIntervalTicks));

        // 5. Очистка трекеров редстоуна (каждые 5 секунд)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> redstoneOptimizerEngine.cleanupOldTrackers(), 100L, 100L));

        // 6. Выгрузка неактивных чанков
        int chunkIntervalTicks = Math.max(20, configManager.getChunkUnloadCheckIntervalSeconds() * 20);
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> chunkOptimizerEngine.tick(), 120L, chunkIntervalTicks));
    }

    private void cancelScheduledTasks() {
        for (BukkitTask task : activeTasks) {
            try {
                task.cancel();
            } catch (Exception ignored) {
            }
        }
        activeTasks.clear();
    }

    private void logBanner(long elapsedMs) {
        getLogger().info("=================================================");
        getLogger().info(" OptimizatorServer v" + getDescription().getVersion() + " запущен за " + elapsedMs + " мс!");
        getLogger().info(" Режим сервера: " + (PaperCompatibility.isPaperServer() ? "Paper/Purpur (Максимальная оптимизация)" : "Spigot/Bukkit"));
        getLogger().info(" Динамическая дистанция: " + (configManager.isDynamicDistanceEnabled() ? "ВКЛ" : "ВЫКЛ"));
        getLogger().info(" Оптимизация RAM: " + (configManager.isMemoryOptimizerEnabled() ? "ВКЛ" : "ВЫКЛ"));
        getLogger().info(" Оптимизация AI и мобов: " + (configManager.isEntityOptimizerEnabled() ? "ВКЛ" : "ВЫКЛ"));
        getLogger().info(" Защита от лаг-машин: " + (configManager.isRedstoneOptimizerEnabled() ? "ВКЛ" : "ВЫКЛ"));
        getLogger().info("=================================================");
    }

    // Getters
    public ConfigManager getConfiguration() { return configManager; }
    public Messages getMessages() { return messages; }
    public ServerMonitor getServerMonitor() { return serverMonitor; }
    public DynamicViewDistanceEngine getDynamicViewDistanceEngine() { return dynamicViewDistanceEngine; }
    public EntityOptimizerEngine getEntityOptimizerEngine() { return entityOptimizerEngine; }
    public MemoryOptimizerEngine getMemoryOptimizerEngine() { return memoryOptimizerEngine; }
    public ChunkOptimizerEngine getChunkOptimizerEngine() { return chunkOptimizerEngine; }
    public RedstoneOptimizerEngine getRedstoneOptimizerEngine() { return redstoneOptimizerEngine; }
    public ExplosionOptimizerEngine getExplosionOptimizerEngine() { return explosionOptimizerEngine; }
}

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
import ru.optimizator.server.gui.OptimizatorGui;
import ru.optimizator.server.listeners.*;
import ru.optimizator.server.monitor.ServerMonitor;
import ru.optimizator.server.utils.PaperCompatibility;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Главный класс плагина OptimizatorServer.
 * Оптимизирует Paper/Purpur/Spigot/Folia сервера, стабилизирует TPS и освобождает RAM.
 */
public class OptimizatorPlugin extends JavaPlugin {

    private static OptimizatorPlugin instance;

    // Managers & Configurations
    private ConfigManager configManager;
    private Messages messages;
    private OptimizatorGui optimizatorGui;

    // Monitors & Engines
    private ServerMonitor serverMonitor;
    private HudManager hudManager;
    private LagDetectorEngine lagDetectorEngine;
    private DynamicViewDistanceEngine dynamicViewDistanceEngine;
    private EntityOptimizerEngine entityOptimizerEngine;
    private MemoryOptimizerEngine memoryOptimizerEngine;
    private ChunkOptimizerEngine chunkOptimizerEngine;
    private RedstoneOptimizerEngine redstoneOptimizerEngine;
    private ExplosionOptimizerEngine explosionOptimizerEngine;
    private ElytraThrottlerEngine elytraThrottlerEngine;
    private HopperOptimizerEngine hopperOptimizerEngine;
    private AfkSaverEngine afkSaverEngine;
    private AutoTaskScheduler autoTaskScheduler;
    private VehicleProtectorEngine vehicleProtectorEngine;

    // New engines: Mob Lag Machine Protector
    private MobSpawnerOptimizerEngine mobSpawnerOptimizerEngine;
    private MobHotspotDetectorEngine mobHotspotDetectorEngine;
    private MobDespawnOptimizerEngine mobDespawnOptimizerEngine;

    // New engines: Anti-Cheat
    private ItemSpamAntiCheatEngine itemSpamAntiCheatEngine;
    private ProjectileSpamAntiCheatEngine projectileSpamAntiCheatEngine;
    private PlayerActionRateLimiterEngine playerActionRateLimiterEngine;

    // New engines: Chunk Protector
    private ChunkLoadThrottlerEngine chunkLoadThrottlerEngine;
    private ChunkPriorityLoaderEngine chunkPriorityLoaderEngine;
    private ChunkForceLoadProtectorEngine chunkForceLoadProtectorEngine;

    // New engines: Client Optimizer
    private PlayerLagDetectorEngine playerLagDetectorEngine;
    private ParticleDisablerEngine particleDisablerEngine;
    private ClientEffectOptimizerEngine clientEffectOptimizerEngine;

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

        // Инициализация GUI и HUD
        this.optimizatorGui = new OptimizatorGui(this);
        this.hudManager = new HudManager(this);
        this.hudManager.start();

        // Инициализация монитора и движков
        this.serverMonitor = new ServerMonitor(this);
        this.lagDetectorEngine = new LagDetectorEngine(this);
        this.dynamicViewDistanceEngine = new DynamicViewDistanceEngine(this);
        this.entityOptimizerEngine = new EntityOptimizerEngine(this);
        this.memoryOptimizerEngine = new MemoryOptimizerEngine(this);
        this.chunkOptimizerEngine = new ChunkOptimizerEngine(this);
        this.redstoneOptimizerEngine = new RedstoneOptimizerEngine(this);
        this.explosionOptimizerEngine = new ExplosionOptimizerEngine(this);
        this.elytraThrottlerEngine = new ElytraThrottlerEngine(this);
        this.hopperOptimizerEngine = new HopperOptimizerEngine(this);
        this.afkSaverEngine = new AfkSaverEngine(this);
        this.autoTaskScheduler = new AutoTaskScheduler(this);
        this.vehicleProtectorEngine = new VehicleProtectorEngine(this);

        // Инициализация новых движков: моб-лаг-машины
        this.mobSpawnerOptimizerEngine = new MobSpawnerOptimizerEngine(this);
        this.mobHotspotDetectorEngine = new MobHotspotDetectorEngine(this);
        this.mobDespawnOptimizerEngine = new MobDespawnOptimizerEngine(this);

        // Инициализация новых движков: античиты
        this.itemSpamAntiCheatEngine = new ItemSpamAntiCheatEngine(this);
        this.projectileSpamAntiCheatEngine = new ProjectileSpamAntiCheatEngine(this);
        this.playerActionRateLimiterEngine = new PlayerActionRateLimiterEngine(this);

        // Инициализация новых движков: анти-нагрузка чанков
        this.chunkLoadThrottlerEngine = new ChunkLoadThrottlerEngine(this);
        this.chunkPriorityLoaderEngine = new ChunkPriorityLoaderEngine(this);
        this.chunkForceLoadProtectorEngine = new ChunkForceLoadProtectorEngine(this);

        // Инициализация новых движков: клиентская оптимизация
        this.playerLagDetectorEngine = new PlayerLagDetectorEngine(this);
        this.particleDisablerEngine = new ParticleDisablerEngine(this);
        this.clientEffectOptimizerEngine = new ClientEffectOptimizerEngine(this);

        this.autoTaskScheduler.start();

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
        if (hudManager != null) {
            hudManager.stop();
        }
        if (autoTaskScheduler != null) {
            autoTaskScheduler.stop();
        }
        if (redstoneOptimizerEngine != null) {
            redstoneOptimizerEngine.cleanupOldTrackers();
        }
        if (hopperOptimizerEngine != null) {
            hopperOptimizerEngine.cleanupOldEntries();
        }
        getLogger().info("OptimizatorServer успешно выключен.");
        instance = null;
    }

    public void reloadPlugin() {
        cancelScheduledTasks();
        configManager.loadConfig();
        messages.loadMessages();
        if (hudManager != null) {
            hudManager.start();
        }
        if (autoTaskScheduler != null) {
            autoTaskScheduler.start();
        }
        if (redstoneOptimizerEngine != null) {
            redstoneOptimizerEngine.cleanupOldTrackers();
        }
        if (hopperOptimizerEngine != null) {
            hopperOptimizerEngine.cleanupOldEntries();
        }
        startScheduledTasks();
    }

    private void registerListeners() {
        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(optimizatorGui, this);
        pm.registerEvents(new EntitySpawnListener(this), this);
        pm.registerEvents(new RedstoneListener(this), this);
        pm.registerEvents(new ExplosionListener(this), this);
        pm.registerEvents(new ChunkListener(this), this);
        pm.registerEvents(new PlayerActivityListener(this), this);
        pm.registerEvents(new HopperListener(this), this);
        pm.registerEvents(new VehicleListener(this), this);
        pm.registerEvents(new AntiCheatListener(this), this);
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

        // 5. Очистка трекеров редстоуна и воронок (каждые 5 секунд)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> {
            redstoneOptimizerEngine.cleanupOldTrackers();
            hopperOptimizerEngine.cleanupOldEntries();
        }, 100L, 100L));

        // 6. Выгрузка неактивных чанков
        int chunkIntervalTicks = Math.max(20, configManager.getChunkUnloadCheckIntervalSeconds() * 20);
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> chunkOptimizerEngine.tick(), 120L, chunkIntervalTicks));

        // 7. Проверка AFK игроков (каждые 10 секунд)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> afkSaverEngine.tick(), 140L, 200L));

        // 8. Моб-лаг-машина: лимит спавнеров на чанк (каждые 10 секунд)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> mobSpawnerOptimizerEngine.tick(), 200L, 200L));

        // 9. Моб-лаг-машина: детекция горячих чанков (каждые 5 секунд)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> mobHotspotDetectorEngine.tick(), 100L, 100L));

        // 10. Моб-лаг-машина: агрессивный десант мобов вне радиуса (каждые 5 секунд)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> mobDespawnOptimizerEngine.tick(), 120L, 100L));

        // 11. Анти-нагрузка чанков: приоритетная/плавная загрузка (каждые 2 секунды)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> chunkPriorityLoaderEngine.tick(), 40L, 40L));

        // 12. Анти-нагрузка чанков: защита от фантомных force-load чанков (каждые 10 секунд)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> chunkForceLoadProtectorEngine.tick(), 200L, 200L));

        // 13. Анти-нагрузка чанков: нормализация троттла загрузки (каждые 5 секунд)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> chunkLoadThrottlerEngine.tick(), 100L, 100L));

        // 14. Клиентская оптимизация: детектор лага игрока (каждые 2 секунды)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> playerLagDetectorEngine.tick(), 40L, 40L));

        // 15. Клиентская оптимизация: отключение частиц для лагающих (каждые 2 секунды)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> particleDisablerEngine.tick(), 45L, 40L));

        // 16. Клиентская оптимизация: снижение эффектов для лагающих (каждые 2 секунды)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> clientEffectOptimizerEngine.tick(), 50L, 40L));

        // 17. Очистка истории античитов (каждые 5 секунд)
        activeTasks.add(Bukkit.getScheduler().runTaskTimer(this, () -> {
            itemSpamAntiCheatEngine.cleanup();
            projectileSpamAntiCheatEngine.cleanup();
            playerActionRateLimiterEngine.cleanup();
        }, 110L, 100L));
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
        getLogger().info(" Ограничение скорости полёта: " + (configManager.isElytraThrottlerEnabled() ? "ВКЛ" : "ВЫКЛ"));
        getLogger().info(" Оптимизация воронок: " + (configManager.isHopperOptimizerEnabled() ? "ВКЛ" : "ВЫКЛ"));
        getLogger().info(" AFK Saver: " + (configManager.isAfkSaverEnabled() ? "ВКЛ" : "ВЫКЛ"));
        getLogger().info(" Автоматические задачи: " + (configManager.isAutoTasksEnabled() ? "ВКЛ" : "ВЫКЛ"));
        getLogger().info(" Защита от моб-лаг-машин: " + (configManager.isMobLagMachineEnabled() ? "ВКЛ" : "ВЫКЛ"));
        getLogger().info(" Античит-защита: " + (configManager.isAntiCheatEnabled() ? "ВКЛ" : "ВЫКЛ"));
        getLogger().info(" Анти-нагрузка чанков: " + (configManager.isChunkProtectorEnabled() ? "ВКЛ" : "ВЫКЛ"));
        getLogger().info(" Клиентская оптимизация (частицы/эффекты): " + (configManager.isClientOptimizerEnabled() ? "ВКЛ" : "ВЫКЛ"));
        getLogger().info("=================================================");
    }

    // Getters
    public ConfigManager getConfiguration() { return configManager; }
    public Messages getMessages() { return messages; }
    public OptimizatorGui getOptimizatorGui() { return optimizatorGui; }
    public ServerMonitor getServerMonitor() { return serverMonitor; }
    public HudManager getHudManager() { return hudManager; }
    public LagDetectorEngine getLagDetectorEngine() { return lagDetectorEngine; }
    public DynamicViewDistanceEngine getDynamicViewDistanceEngine() { return dynamicViewDistanceEngine; }
    public EntityOptimizerEngine getEntityOptimizerEngine() { return entityOptimizerEngine; }
    public MemoryOptimizerEngine getMemoryOptimizerEngine() { return memoryOptimizerEngine; }
    public ChunkOptimizerEngine getChunkOptimizerEngine() { return chunkOptimizerEngine; }
    public RedstoneOptimizerEngine getRedstoneOptimizerEngine() { return redstoneOptimizerEngine; }
    public ExplosionOptimizerEngine getExplosionOptimizerEngine() { return explosionOptimizerEngine; }
    public ElytraThrottlerEngine getElytraThrottlerEngine() { return elytraThrottlerEngine; }
    public HopperOptimizerEngine getHopperOptimizerEngine() { return hopperOptimizerEngine; }
    public AfkSaverEngine getAfkSaverEngine() { return afkSaverEngine; }
    public AutoTaskScheduler getAutoTaskScheduler() { return autoTaskScheduler; }
    public VehicleProtectorEngine getVehicleProtectorEngine() { return vehicleProtectorEngine; }

    // Getters — Mob Lag Machine Protector
    public MobSpawnerOptimizerEngine getMobSpawnerOptimizerEngine() { return mobSpawnerOptimizerEngine; }
    public MobHotspotDetectorEngine getMobHotspotDetectorEngine() { return mobHotspotDetectorEngine; }
    public MobDespawnOptimizerEngine getMobDespawnOptimizerEngine() { return mobDespawnOptimizerEngine; }

    // Getters — Anti-Cheat
    public ItemSpamAntiCheatEngine getItemSpamAntiCheatEngine() { return itemSpamAntiCheatEngine; }
    public ProjectileSpamAntiCheatEngine getProjectileSpamAntiCheatEngine() { return projectileSpamAntiCheatEngine; }
    public PlayerActionRateLimiterEngine getPlayerActionRateLimiterEngine() { return playerActionRateLimiterEngine; }

    // Getters — Chunk Protector
    public ChunkLoadThrottlerEngine getChunkLoadThrottlerEngine() { return chunkLoadThrottlerEngine; }
    public ChunkPriorityLoaderEngine getChunkPriorityLoaderEngine() { return chunkPriorityLoaderEngine; }
    public ChunkForceLoadProtectorEngine getChunkForceLoadProtectorEngine() { return chunkForceLoadProtectorEngine; }

    // Getters — Client Optimizer
    public PlayerLagDetectorEngine getPlayerLagDetectorEngine() { return playerLagDetectorEngine; }
    public ParticleDisablerEngine getParticleDisablerEngine() { return particleDisablerEngine; }
    public ClientEffectOptimizerEngine getClientEffectOptimizerEngine() { return clientEffectOptimizerEngine; }
}

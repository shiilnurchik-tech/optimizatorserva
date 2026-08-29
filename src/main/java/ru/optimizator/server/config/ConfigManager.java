package ru.optimizator.server.config;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import ru.optimizator.server.OptimizatorPlugin;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Менеджер конфигурации плагина. Предоставляет типизированный доступ ко всем параметрам.
 */
public class ConfigManager {

    private final OptimizatorPlugin plugin;

    // General
    private String prefix;
    private boolean debug;
    private String language;
    private int checkIntervalSeconds;

    // Monitoring
    private boolean monitoringEnabled;
    private double lowTpsThreshold;
    private double criticalTpsThreshold;
    private double highRamThresholdPercent;
    private double highMsptThreshold;
    private boolean notifyAdmins;
    private boolean notifyConsole;
    private int notificationCooldownSeconds;

    // Dynamic Distance
    private boolean dynamicDistanceEnabled;
    private int adjustIntervalSeconds;
    private double targetTps;
    private int minViewDistance;
    private int maxViewDistance;
    private int defaultViewDistance;
    private int minSimDistance;
    private int maxSimDistance;
    private int defaultSimDistance;

    // Memory Optimizer
    private boolean memoryOptimizerEnabled;
    private int periodicCleanupMinutes;
    private boolean unloadUnusedChunks;
    private boolean clearEntityCaches;
    private boolean emergencyGcEnabled;
    private double emergencyGcRamTriggerPercent;
    private int emergencyGcMinIntervalSeconds;

    // Entity Optimizer
    private boolean entityOptimizerEnabled;
    private boolean chunkLimitsEnabled;
    private int limitMonsters;
    private int limitAnimals;
    private int limitWaterMobs;
    private int limitAmbient;
    private int limitVillagers;
    private int limitProjectiles;
    private int limitDroppedItems;
    private int limitArmorStands;
    private int limitVehicles;
    private boolean removeExcessOnSpawn;

    private boolean aiThrottlerEnabled;
    private double disableAiDistance;
    private boolean disableAiInHoles;
    private boolean bypassNamedMobs;
    private boolean bypassLeashedOrVehicles;

    private boolean disableArmorStandTicking;
    private int limitItemFramesPerChunk;

    private boolean itemMergerEnabled;
    private double mergeRadius;
    private boolean fastDespawnEnabled;
    private int fastDespawnSeconds;
    private final Set<Material> fastDespawnItems = new HashSet<>();

    private int removeStuckArrowsTicks;
    private boolean cleanIdleTridents;

    // Redstone Optimizer
    private boolean redstoneOptimizerEnabled;
    private boolean fastClockDetectorEnabled;
    private int maxPulsesPer2Seconds;
    private String fastClockAction;
    private boolean notifyAdminsOnClock;
    private boolean throttleRapidLiquidUpdates;
    private int maxLiquidSpreadPerChunkPerSec;

    // Explosions
    private boolean explosionsEnabled;
    private int maxPrimedTntPerChunk;
    private boolean limitParticles;
    private boolean optimizeBlockDamage;

    // Chunks
    private boolean chunksEnabled;
    private boolean unloadUninhabitedChunks;
    private int chunkUnloadCheckIntervalSeconds;

    // Elytra & Speed Throttler
    private boolean elytraThrottlerEnabled;
    private double elytraThrottlerTpsThreshold;
    private double maxElytraSpeed;

    // Hopper Optimizer
    private boolean hopperOptimizerEnabled;
    private int hopperTransferCooldownMs;

    // AFK Saver
    private boolean afkSaverEnabled;
    private int afkTimeoutSeconds;

    // Auto Tasks
    private boolean autoTasksEnabled;
    private int autoCleanupIntervalMinutes;
    private boolean autoCleanupAnnounce;

    // Vehicle Protector
    private boolean vehicleProtectorEnabled;
    private int maxVehiclesPerBlock;

    public ConfigManager(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadConfig() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        // General
        prefix = config.getString("general.prefix", "&8[&b&lOptimizator&8] &r");
        debug = config.getBoolean("general.debug", false);
        language = config.getString("general.language", "ru");
        checkIntervalSeconds = Math.max(1, config.getInt("general.check-interval-seconds", 5));

        // Monitoring
        monitoringEnabled = config.getBoolean("monitoring.enabled", true);
        lowTpsThreshold = config.getDouble("monitoring.low-tps-threshold", 16.5);
        criticalTpsThreshold = config.getDouble("monitoring.critical-tps-threshold", 14.0);
        highRamThresholdPercent = config.getDouble("monitoring.high-ram-threshold-percent", 88.0);
        highMsptThreshold = config.getDouble("monitoring.high-mspt-threshold", 48.0);
        notifyAdmins = config.getBoolean("monitoring.notify-admins", true);
        notifyConsole = config.getBoolean("monitoring.notify-console", true);
        notificationCooldownSeconds = Math.max(1, config.getInt("monitoring.notification-cooldown-seconds", 60));

        // Dynamic Distance
        dynamicDistanceEnabled = config.getBoolean("dynamic-distance.enabled", true);
        adjustIntervalSeconds = Math.max(2, config.getInt("dynamic-distance.adjust-interval-seconds", 10));
        targetTps = config.getDouble("dynamic-distance.target-tps", 19.5);
        minViewDistance = Math.max(2, config.getInt("dynamic-distance.view-distance.min", 4));
        maxViewDistance = Math.max(minViewDistance, config.getInt("dynamic-distance.view-distance.max", 10));
        defaultViewDistance = config.getInt("dynamic-distance.view-distance.default", 8);
        minSimDistance = Math.max(2, config.getInt("dynamic-distance.simulation-distance.min", 3));
        maxSimDistance = Math.max(minSimDistance, config.getInt("dynamic-distance.simulation-distance.max", 8));
        defaultSimDistance = config.getInt("dynamic-distance.simulation-distance.default", 6);

        // Memory
        memoryOptimizerEnabled = config.getBoolean("memory-optimizer.enabled", true);
        periodicCleanupMinutes = Math.max(1, config.getInt("memory-optimizer.periodic-cleanup-minutes", 5));
        unloadUnusedChunks = config.getBoolean("memory-optimizer.unload-unused-chunks", true);
        clearEntityCaches = config.getBoolean("memory-optimizer.clear-entity-caches", true);
        emergencyGcEnabled = config.getBoolean("memory-optimizer.emergency-gc.enabled", true);
        emergencyGcRamTriggerPercent = config.getDouble("memory-optimizer.emergency-gc.ram-trigger-percent", 92.0);
        emergencyGcMinIntervalSeconds = Math.max(10, config.getInt("memory-optimizer.emergency-gc.min-interval-seconds", 300));

        // Entity
        entityOptimizerEnabled = config.getBoolean("entity-optimizer.enabled", true);
        chunkLimitsEnabled = config.getBoolean("entity-optimizer.chunk-limits.enabled", true);
        limitMonsters = Math.max(1, config.getInt("entity-optimizer.chunk-limits.monsters", 15));
        limitAnimals = Math.max(1, config.getInt("entity-optimizer.chunk-limits.animals", 12));
        limitWaterMobs = Math.max(1, config.getInt("entity-optimizer.chunk-limits.water-mobs", 5));
        limitAmbient = Math.max(1, config.getInt("entity-optimizer.chunk-limits.ambient", 3));
        limitVillagers = Math.max(1, config.getInt("entity-optimizer.chunk-limits.villagers", 10));
        limitProjectiles = Math.max(1, config.getInt("entity-optimizer.chunk-limits.projectiles", 20));
        limitDroppedItems = Math.max(1, config.getInt("entity-optimizer.chunk-limits.dropped-items", 25));
        limitArmorStands = Math.max(1, config.getInt("entity-optimizer.chunk-limits.armor-stands", 10));
        limitVehicles = Math.max(1, config.getInt("entity-optimizer.chunk-limits.boats-and-minecarts", 6));
        removeExcessOnSpawn = config.getBoolean("entity-optimizer.chunk-limits.remove-excess-on-spawn", true);

        aiThrottlerEnabled = config.getBoolean("entity-optimizer.ai-throttler.enabled", true);
        disableAiDistance = Math.max(4.0, config.getDouble("entity-optimizer.ai-throttler.disable-ai-distance", 28.0));
        disableAiInHoles = config.getBoolean("entity-optimizer.ai-throttler.disable-ai-in-holes", true);
        bypassNamedMobs = config.getBoolean("entity-optimizer.ai-throttler.bypass-named-mobs", true);
        bypassLeashedOrVehicles = config.getBoolean("entity-optimizer.ai-throttler.bypass-leashed-or-vehicles", true);

        disableArmorStandTicking = config.getBoolean("entity-optimizer.static-entities.disable-armor-stand-ticking", true);
        limitItemFramesPerChunk = Math.max(1, config.getInt("entity-optimizer.static-entities.limit-item-frames-per-chunk", 32));

        itemMergerEnabled = config.getBoolean("entity-optimizer.item-merger.enabled", true);
        mergeRadius = Math.max(0.5, config.getDouble("entity-optimizer.item-merger.merge-radius", 4.5));
        fastDespawnEnabled = config.getBoolean("entity-optimizer.item-merger.fast-despawn.enabled", true);
        fastDespawnSeconds = Math.max(1, config.getInt("entity-optimizer.item-merger.fast-despawn.despawn-seconds", 30));

        fastDespawnItems.clear();
        List<String> itemList = config.getStringList("entity-optimizer.item-merger.fast-despawn.items");
        for (String itemStr : itemList) {
            String clean = itemStr.trim().toUpperCase();
            try {
                Material mat = Material.valueOf(clean);
                fastDespawnItems.add(mat);
            } catch (IllegalArgumentException e) {
                if (clean.equals("SHORT_GRASS")) {
                    try { fastDespawnItems.add(Material.valueOf("GRASS")); } catch (Exception ignored) {}
                } else if (clean.equals("GRASS")) {
                    try { fastDespawnItems.add(Material.valueOf("SHORT_GRASS")); } catch (Exception ignored) {}
                }
            }
        }

        removeStuckArrowsTicks = config.getInt("entity-optimizer.projectiles.remove-stuck-arrows-ticks", 100);
        cleanIdleTridents = config.getBoolean("entity-optimizer.projectiles.clean-idle-tridents", true);

        // Redstone
        redstoneOptimizerEnabled = config.getBoolean("redstone-optimizer.enabled", true);
        fastClockDetectorEnabled = config.getBoolean("redstone-optimizer.fast-clock-detector.enabled", true);
        maxPulsesPer2Seconds = Math.max(2, config.getInt("redstone-optimizer.fast-clock-detector.max-pulses-per-2-seconds", 14));
        fastClockAction = config.getString("redstone-optimizer.fast-clock-detector.action", "CANCEL").toUpperCase();
        notifyAdminsOnClock = config.getBoolean("redstone-optimizer.fast-clock-detector.notify-admins", true);
        throttleRapidLiquidUpdates = config.getBoolean("redstone-optimizer.liquid-physics.throttle-rapid-updates", true);
        maxLiquidSpreadPerChunkPerSec = Math.max(10, config.getInt("redstone-optimizer.liquid-physics.max-liquid-spread-per-chunk-per-sec", 120));

        // Explosions
        explosionsEnabled = config.getBoolean("explosions.enabled", true);
        maxPrimedTntPerChunk = Math.max(1, config.getInt("explosions.max-primed-tnt-per-chunk", 16));
        limitParticles = config.getBoolean("explosions.limit-particles", true);
        optimizeBlockDamage = config.getBoolean("explosions.optimize-block-damage", true);

        // Chunks
        chunksEnabled = config.getBoolean("chunks.enabled", true);
        unloadUninhabitedChunks = config.getBoolean("chunks.unload-uninhabited-chunks", true);
        chunkUnloadCheckIntervalSeconds = Math.max(5, config.getInt("chunks.unload-check-interval-seconds", 60));

        // Elytra Throttler
        elytraThrottlerEnabled = config.getBoolean("elytra-throttler.enabled", true);
        elytraThrottlerTpsThreshold = config.getDouble("elytra-throttler.tps-threshold", 17.5);
        maxElytraSpeed = config.getDouble("elytra-throttler.max-speed", 1.25);

        // Hopper Optimizer
        hopperOptimizerEnabled = config.getBoolean("hopper-optimizer.enabled", true);
        hopperTransferCooldownMs = Math.max(50, config.getInt("hopper-optimizer.transfer-cooldown-ms", 250));

        // AFK Saver
        afkSaverEnabled = config.getBoolean("afk-saver.enabled", true);
        afkTimeoutSeconds = Math.max(30, config.getInt("afk-saver.afk-timeout-seconds", 180));

        // Auto Tasks
        autoTasksEnabled = config.getBoolean("auto-tasks.enabled", true);
        autoCleanupIntervalMinutes = Math.max(1, config.getInt("auto-tasks.cleanup-interval-minutes", 15));
        autoCleanupAnnounce = config.getBoolean("auto-tasks.announce-warnings", true);

        // Vehicle Protector
        vehicleProtectorEnabled = config.getBoolean("vehicle-protector.enabled", true);
        maxVehiclesPerBlock = Math.max(1, config.getInt("vehicle-protector.max-vehicles-per-block", 3));
    }

    // Getters and dynamic setters for toggling
    public String getPrefix() { return prefix; }
    public boolean isDebug() { return debug; }
    public String getLanguage() { return language; }
    public int getCheckIntervalSeconds() { return checkIntervalSeconds; }

    public boolean isMonitoringEnabled() { return monitoringEnabled; }
    public void setMonitoringEnabled(boolean v) { this.monitoringEnabled = v; }
    public double getLowTpsThreshold() { return lowTpsThreshold; }
    public double getCriticalTpsThreshold() { return criticalTpsThreshold; }
    public double getHighRamThresholdPercent() { return highRamThresholdPercent; }
    public double getHighMsptThreshold() { return highMsptThreshold; }
    public boolean isNotifyAdmins() { return notifyAdmins; }
    public boolean isNotifyConsole() { return notifyConsole; }
    public int getNotificationCooldownSeconds() { return notificationCooldownSeconds; }

    public boolean isDynamicDistanceEnabled() { return dynamicDistanceEnabled; }
    public void setDynamicDistanceEnabled(boolean v) { this.dynamicDistanceEnabled = v; }
    public int getAdjustIntervalSeconds() { return adjustIntervalSeconds; }
    public double getTargetTps() { return targetTps; }
    public int getMinViewDistance() { return minViewDistance; }
    public int getMaxViewDistance() { return maxViewDistance; }
    public int getDefaultViewDistance() { return defaultViewDistance; }
    public int getMinSimDistance() { return minSimDistance; }
    public int getMaxSimDistance() { return maxSimDistance; }
    public int getDefaultSimDistance() { return defaultSimDistance; }

    public boolean isMemoryOptimizerEnabled() { return memoryOptimizerEnabled; }
    public void setMemoryOptimizerEnabled(boolean v) { this.memoryOptimizerEnabled = v; }
    public int getPeriodicCleanupMinutes() { return periodicCleanupMinutes; }
    public boolean isUnloadUnusedChunks() { return unloadUnusedChunks; }
    public boolean isClearEntityCaches() { return clearEntityCaches; }
    public boolean isEmergencyGcEnabled() { return emergencyGcEnabled; }
    public double getEmergencyGcRamTriggerPercent() { return emergencyGcRamTriggerPercent; }
    public int getEmergencyGcMinIntervalSeconds() { return emergencyGcMinIntervalSeconds; }

    public boolean isEntityOptimizerEnabled() { return entityOptimizerEnabled; }
    public void setEntityOptimizerEnabled(boolean v) { this.entityOptimizerEnabled = v; }
    public boolean isChunkLimitsEnabled() { return chunkLimitsEnabled; }
    public int getLimitMonsters() { return limitMonsters; }
    public int getLimitAnimals() { return limitAnimals; }
    public int getLimitWaterMobs() { return limitWaterMobs; }
    public int getLimitAmbient() { return limitAmbient; }
    public int getLimitVillagers() { return limitVillagers; }
    public int getLimitProjectiles() { return limitProjectiles; }
    public int getLimitDroppedItems() { return limitDroppedItems; }
    public int getLimitArmorStands() { return limitArmorStands; }
    public int getLimitVehicles() { return limitVehicles; }
    public boolean isRemoveExcessOnSpawn() { return removeExcessOnSpawn; }

    public boolean isAiThrottlerEnabled() { return aiThrottlerEnabled; }
    public double getDisableAiDistance() { return disableAiDistance; }
    public boolean isDisableAiInHoles() { return disableAiInHoles; }
    public boolean isBypassNamedMobs() { return bypassNamedMobs; }
    public boolean isBypassLeashedOrVehicles() { return bypassLeashedOrVehicles; }

    public boolean isDisableArmorStandTicking() { return disableArmorStandTicking; }
    public int getLimitItemFramesPerChunk() { return limitItemFramesPerChunk; }

    public boolean isItemMergerEnabled() { return itemMergerEnabled; }
    public double getMergeRadius() { return mergeRadius; }
    public boolean isFastDespawnEnabled() { return fastDespawnEnabled; }
    public int getFastDespawnSeconds() { return fastDespawnSeconds; }
    public Set<Material> getFastDespawnItems() { return fastDespawnItems; }

    public int getRemoveStuckArrowsTicks() { return removeStuckArrowsTicks; }
    public boolean isCleanIdleTridents() { return cleanIdleTridents; }

    public boolean isRedstoneOptimizerEnabled() { return redstoneOptimizerEnabled; }
    public void setRedstoneOptimizerEnabled(boolean v) { this.redstoneOptimizerEnabled = v; }
    public boolean isFastClockDetectorEnabled() { return fastClockDetectorEnabled; }
    public int getMaxPulsesPer2Seconds() { return maxPulsesPer2Seconds; }
    public String getFastClockAction() { return fastClockAction; }
    public boolean isNotifyAdminsOnClock() { return notifyAdminsOnClock; }
    public boolean isThrottleRapidLiquidUpdates() { return throttleRapidLiquidUpdates; }
    public int getMaxLiquidSpreadPerChunkPerSec() { return maxLiquidSpreadPerChunkPerSec; }

    public boolean isExplosionsEnabled() { return explosionsEnabled; }
    public void setExplosionsEnabled(boolean v) { this.explosionsEnabled = v; }
    public int getMaxPrimedTntPerChunk() { return maxPrimedTntPerChunk; }
    public boolean isLimitParticles() { return limitParticles; }
    public boolean isOptimizeBlockDamage() { return optimizeBlockDamage; }

    public boolean isChunksEnabled() { return chunksEnabled; }
    public void setChunksEnabled(boolean v) { this.chunksEnabled = v; }
    public boolean isUnloadUninhabitedChunks() { return unloadUninhabitedChunks; }
    public int getChunkUnloadCheckIntervalSeconds() { return chunkUnloadCheckIntervalSeconds; }

    public boolean isElytraThrottlerEnabled() { return elytraThrottlerEnabled; }
    public void setElytraThrottlerEnabled(boolean v) { this.elytraThrottlerEnabled = v; }
    public double getElytraThrottlerTpsThreshold() { return elytraThrottlerTpsThreshold; }
    public double getMaxElytraSpeed() { return maxElytraSpeed; }

    public boolean isHopperOptimizerEnabled() { return hopperOptimizerEnabled; }
    public void setHopperOptimizerEnabled(boolean v) { this.hopperOptimizerEnabled = v; }
    public int getHopperTransferCooldownMs() { return hopperTransferCooldownMs; }

    public boolean isAfkSaverEnabled() { return afkSaverEnabled; }
    public void setAfkSaverEnabled(boolean v) { this.afkSaverEnabled = v; }
    public int getAfkTimeoutSeconds() { return afkTimeoutSeconds; }

    public boolean isAutoTasksEnabled() { return autoTasksEnabled; }
    public void setAutoTasksEnabled(boolean v) { this.autoTasksEnabled = v; }
    public int getAutoCleanupIntervalMinutes() { return autoCleanupIntervalMinutes; }
    public boolean isAutoCleanupAnnounce() { return autoCleanupAnnounce; }

    public boolean isVehicleProtectorEnabled() { return vehicleProtectorEnabled; }
    public void setVehicleProtectorEnabled(boolean v) { this.vehicleProtectorEnabled = v; }
    public int getMaxVehiclesPerBlock() { return maxVehiclesPerBlock; }
}

package ru.optimizator.server.monitor;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.*;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.utils.PaperCompatibility;

/**
 * Главный монитор производительности сервера (TPS, MSPT, RAM, Сущности, Чанки).
 */
public class ServerMonitor {

    private final OptimizatorPlugin plugin;
    private long lastAlertTime = 0;
    private long lastRamAlertTime = 0;

    public ServerMonitor(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Запускает периодическую проверку метрик
     */
    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isMonitoringEnabled()) {
            return;
        }

        double[] tps = PaperCompatibility.getTPS();
        double currentTps = tps[0];
        double mspt = PaperCompatibility.getMSPT();
        long now = System.currentTimeMillis();
        long cooldownMs = cfg.getNotificationCooldownSeconds() * 1000L;

        // Проверка TPS
        if (currentTps < cfg.getLowTpsThreshold() && (now - lastAlertTime > cooldownMs)) {
            lastAlertTime = now;
            String msgKey = "alert-low-tps";
            String fallback = "&c&lВНИМАНИЕ! &7Обнаружена просадка TPS: &e{tps} &7(MSPT: &e{mspt}мс&7).";
            String formatted = plugin.getMessages().get(msgKey, fallback,
                    "{tps}", String.format("%.2f", currentTps),
                    "{mspt}", String.format("%.1f", mspt));

            if (cfg.isNotifyConsole()) {
                plugin.getLogger().warning(formatted.replaceAll("§[0-9a-fk-orx]", ""));
            }
            if (cfg.isNotifyAdmins()) {
                Bukkit.broadcast(plugin.getMessages().getPrefix() + formatted, "optimizator.notify");
            }
        }

        // Проверка RAM
        long maxRam = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        long totalRam = Runtime.getRuntime().totalMemory() / (1024 * 1024);
        long freeRam = Runtime.getRuntime().freeMemory() / (1024 * 1024);
        long usedRam = totalRam - freeRam;
        double ramPercent = ((double) usedRam / (double) Math.max(1, maxRam)) * 100.0;

        if (ramPercent >= cfg.getHighRamThresholdPercent() && (now - lastRamAlertTime > cooldownMs)) {
            lastRamAlertTime = now;
            String msgKey = "alert-high-ram";
            String fallback = "&c&lВНИМАНИЕ! &7Высокое потребление RAM: &e{used}MB / {max}MB &c({percent}%)&7.";
            String formatted = plugin.getMessages().get(msgKey, fallback,
                    "{used}", String.valueOf(usedRam),
                    "{max}", String.valueOf(maxRam),
                    "{percent}", String.format("%.1f", ramPercent));

            if (cfg.isNotifyConsole()) {
                plugin.getLogger().warning(formatted.replaceAll("§[0-9a-fk-orx]", ""));
            }
            if (cfg.isNotifyAdmins()) {
                Bukkit.broadcast(plugin.getMessages().getPrefix() + formatted, "optimizator.notify");
            }

            // Экстренная реакция на переполнение RAM
            if (cfg.isMemoryOptimizerEnabled()) {
                plugin.getMemoryOptimizerEngine().runEmergencyCleanup();
            }
        }
    }

    /**
     * Снимок текущего состояния сущностей
     */
    public EntityStats getEntityStats() {
        int monsters = 0;
        int animals = 0;
        int villagers = 0;
        int droppedItems = 0;
        int projectiles = 0;
        int armorStands = 0;
        int vehicles = 0;
        int other = 0;

        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof Monster) {
                    monsters++;
                } else if (entity instanceof Animals) {
                    animals++;
                } else if (entity instanceof Villager) {
                    villagers++;
                } else if (entity instanceof Item) {
                    droppedItems++;
                } else if (entity instanceof Projectile) {
                    projectiles++;
                } else if (entity instanceof ArmorStand) {
                    armorStands++;
                } else if (entity instanceof Vehicle) {
                    vehicles++;
                } else if (!(entity instanceof Player)) {
                    other++;
                }
            }
        }

        int total = monsters + animals + villagers + droppedItems + projectiles + armorStands + vehicles + other;
        return new EntityStats(total, monsters, animals, villagers, droppedItems, projectiles, armorStands, vehicles, other);
    }

    /**
     * Общее количество загруженных чанков
     */
    public int getTotalLoadedChunks() {
        int chunks = 0;
        for (World world : Bukkit.getWorlds()) {
            chunks += world.getLoadedChunks().length;
        }
        return chunks;
    }

    public static class EntityStats {
        public final int total;
        public final int monsters;
        public final int animals;
        public final int villagers;
        public final int droppedItems;
        public final int projectiles;
        public final int armorStands;
        public final int vehicles;
        public final int other;

        public EntityStats(int total, int monsters, int animals, int villagers, int droppedItems, int projectiles, int armorStands, int vehicles, int other) {
            this.total = total;
            this.monsters = monsters;
            this.animals = animals;
            this.villagers = villagers;
            this.droppedItems = droppedItems;
            this.projectiles = projectiles;
            this.armorStands = armorStands;
            this.vehicles = vehicles;
            this.other = other;
        }
    }
}

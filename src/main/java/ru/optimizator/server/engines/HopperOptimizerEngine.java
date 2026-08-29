package ru.optimizator.server.engines;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.Hopper;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Движок оптимизации воронок и контейнеров (Hopper & Container Optimizer).
 * Снижает частоту проверок инвентарей пустыми воронками на масштабных автосортировках.
 */
public class HopperOptimizerEngine {

    private final OptimizatorPlugin plugin;
    private final Map<Long, Long> hopperCheckCooldowns = new ConcurrentHashMap<>();

    public HopperOptimizerEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Обработка перемещения предметов между воронками и контейнерами
     */
    public boolean processInventoryMove(InventoryMoveItemEvent event) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isHopperOptimizerEnabled()) {
            return false;
        }

        // Если источник или приёмник — воронка, оптимизируем частоту передачи
        if (event.getInitiator().getHolder() instanceof Hopper hopper) {
            Location loc = hopper.getLocation();
            long key = (((long) loc.getBlockX()) << 32) ^ loc.getBlockZ();
            long now = System.currentTimeMillis();

            Long last = hopperCheckCooldowns.get(key);
            if (last != null && now - last < cfg.getHopperTransferCooldownMs()) {
                return true; // Отменяем избыточно частое перемещение
            }
            hopperCheckCooldowns.put(key, now);
        }

        return false;
    }

    /**
     * Обработка подбора предметов воронкой с земли
     */
    public boolean processPickupItem(InventoryPickupItemEvent event) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isHopperOptimizerEnabled()) {
            return false;
        }

        if (event.getInventory().getHolder() instanceof Hopper hopper) {
            Location loc = hopper.getLocation();
            long key = (((long) loc.getBlockX()) << 32) ^ loc.getBlockZ();
            long now = System.currentTimeMillis();

            Long last = hopperCheckCooldowns.get(key);
            if (last != null && now - last < 200) { // Ограничение в 200мс между подборами
                return true;
            }
            hopperCheckCooldowns.put(key, now);
        }

        return false;
    }

    public void cleanupOldEntries() {
        long now = System.currentTimeMillis();
        hopperCheckCooldowns.entrySet().removeIf(entry -> now - entry.getValue() > 10000);
    }
}

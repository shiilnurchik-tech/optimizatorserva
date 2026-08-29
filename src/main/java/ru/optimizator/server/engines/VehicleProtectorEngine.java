package ru.optimizator.server.engines;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Vehicle;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.utils.FormatUtils;

/**
 * Движок защиты от спама лодками и вагонетками (Vehicle Crash & Spam Protector).
 * Защищает сервер от краш-машин и лаг-дробилок на основе массового спавна лодок в одном блоке.
 */
public class VehicleProtectorEngine {

    private final OptimizatorPlugin plugin;

    public VehicleProtectorEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Проверяет спавн или установку транспорта. Возвращает true, если нужно заблокировать спавн.
     */
    public boolean checkVehiclePlacement(Location loc, Player player) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isVehicleProtectorEnabled() || loc == null || loc.getWorld() == null) {
            return false;
        }

        int count = 0;
        int maxInBlock = cfg.getMaxVehiclesPerBlock();

        for (Entity entity : loc.getWorld().getNearbyEntities(loc, 1.5, 1.5, 1.5)) {
            if (entity instanceof Vehicle) {
                count++;
                if (count >= maxInBlock) {
                    if (player != null) {
                        String msg = plugin.getMessages().get("alert-vehicle-limit",
                                "&c[Защита] &7Превышен лимит лодок/вагонеток в одном блоке (максимум: &e{max}&7)!",
                                "{max}", String.valueOf(maxInBlock));
                        player.sendMessage(FormatUtils.colorize(plugin.getMessages().getPrefix() + msg));
                    }
                    return true;
                }
            }
        }

        return false;
    }
}

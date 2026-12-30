package ru.optimizator.server.utils;

import org.bukkit.Location;
import org.bukkit.World;

/**
 * Утилита проверки принадлежности локации к региону WorldGuard через рефлексию.
 * WorldGuard добавляется как внешняя зависимость сервера, поэтому классы
 * WorldGuard API доступны только при его загрузке — обращение к ним осуществляется
 * рефлексией, чтобы плагин не зависел от WorldGuard на этапе компиляции.
 */
public final class WorldGuardUtils {

    private WorldGuardUtils() {
    }

    /**
     * Проверяет, находится ли локация внутри указанного региона WorldGuard.
     * Возвращает false, если WorldGuard не установлен, регион не найден
     * или произошла ошибка.
     */
    public static boolean isInRegion(Location location, String regionName) {
        if (location == null || location.getWorld() == null || regionName == null || regionName.isEmpty()) {
            return false;
        }

        try {
            Class<?> worldGuardClass = Class.forName("com.sk89q.worldguard.WorldGuard");
            Object worldGuard = worldGuardClass.getMethod("getInstance").invoke(null);
            if (worldGuard == null) {
                return false;
            }

            World world = location.getWorld();
            Class<?> regionManagerClass = Class.forName("com.sk89q.worldguard.protection.RegionManager");
            Object regionManager = worldGuardClass
                    .getMethod("getRegionManager", World.class)
                    .invoke(worldGuard, world);
            if (regionManager == null) {
                return false;
            }

            Object region = regionManagerClass
                    .getMethod("getRegion", String.class)
                    .invoke(regionManager, regionName);
            if (region == null) {
                return false;
            }

            Object contains = region.getClass()
                    .getMethod("contains", Location.class)
                    .invoke(region, location);
            return Boolean.TRUE.equals(contains);
        } catch (ClassNotFoundException e) {
            // WorldGuard не установлен
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}

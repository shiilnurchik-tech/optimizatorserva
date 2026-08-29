package ru.optimizator.server.utils;

import org.bukkit.Bukkit;
import org.bukkit.World;

import java.lang.reflect.Method;

/**
 * Обеспечивает обратную совместимость и безопасный вызов Paper / Purpur / Spigot API методов.
 */
public final class PaperCompatibility {

    private static boolean isPaper = false;
    private static Method getTPSMethod = null;
    private static Method getAverageTickTimeMethod = null;

    static {
        try {
            Class.forName("com.destroystokyo.paper.PaperConfig");
            isPaper = true;
        } catch (ClassNotFoundException e) {
            try {
                Class.forName("io.papermc.paper.configuration.Configuration");
                isPaper = true;
            } catch (ClassNotFoundException ex) {
                isPaper = false;
            }
        }

        try {
            getTPSMethod = Bukkit.getServer().getClass().getMethod("getTPS");
        } catch (Exception ignored) {
        }

        try {
            getAverageTickTimeMethod = Bukkit.getServer().getClass().getMethod("getAverageTickTime");
        } catch (Exception ignored) {
        }
    }

    private PaperCompatibility() {
    }

    public static boolean isPaperServer() {
        return isPaper;
    }

    /**
     * Возвращает TPS сервера [1m, 5m, 15m]
     */
    public static double[] getTPS() {
        if (getTPSMethod != null) {
            try {
                return (double[]) getTPSMethod.invoke(Bukkit.getServer());
            } catch (Exception ignored) {
            }
        }
        return new double[]{20.0, 20.0, 20.0};
    }

    /**
     * Возвращает средний MSPT (миллисекунды на один тик)
     */
    public static double getMSPT() {
        if (getAverageTickTimeMethod != null) {
            try {
                Object result = getAverageTickTimeMethod.invoke(Bukkit.getServer());
                if (result instanceof Double) {
                    return (Double) result;
                } else if (result instanceof Float) {
                    return ((Float) result).doubleValue();
                }
            } catch (Exception ignored) {
            }
        }
        // Если метод недоступен, рассчитываем из текущего 1m TPS
        double[] tps = getTPS();
        double currentTps = Math.max(1.0, Math.min(20.0, tps[0]));
        return 1000.0 / currentTps;
    }

    /**
     * Получает дистанцию симуляции для мира (Paper 1.18+) с безопасным фолбэком
     */
    public static int getSimulationDistance(World world) {
        try {
            Method m = world.getClass().getMethod("getSimulationDistance");
            return (int) m.invoke(world);
        } catch (Exception e) {
            return world.getViewDistance();
        }
    }

    /**
     * Устанавливает дистанцию симуляции для мира (Paper 1.18+) с безопасным фолбэком
     */
    public static void setSimulationDistance(World world, int distance) {
        try {
            Method m = world.getClass().getMethod("setSimulationDistance", int.class);
            m.invoke(world, distance);
        } catch (Exception ignored) {
            // Фолбэк на старых версиях
        }
    }

    /**
     * Получает дистанцию прорисовки мира
     */
    public static int getViewDistance(World world) {
        try {
            Method m = world.getClass().getMethod("getViewDistance");
            return (int) m.invoke(world);
        } catch (Exception e) {
            return Bukkit.getViewDistance();
        }
    }

    /**
     * Устанавливает дистанцию прорисовки мира
     */
    public static void setViewDistance(World world, int distance) {
        try {
            Method m = world.getClass().getMethod("setViewDistance", int.class);
            m.invoke(world, distance);
        } catch (Exception ignored) {
        }
    }
}

package ru.optimizator.server.utils;

import org.bukkit.Bukkit;
import org.bukkit.World;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Обеспечивает обратную совместимость и безопасный вызов методов Paper, Purpur и Spigot API.
 */
public final class PaperCompatibility {

    private static boolean isPaper = false;
    private static Method getTPSMethod = null;
    private static Method getAverageTickTimeMethod = null;
    private static Object minecraftServerInstance = null;
    private static Field recentTpsField = null;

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

        // Попытка получить доступ к MinecraftServer на чистом Spigot
        try {
            Method getServerMethod = Bukkit.getServer().getClass().getMethod("getServer");
            minecraftServerInstance = getServerMethod.invoke(Bukkit.getServer());
            if (minecraftServerInstance != null) {
                for (Field field : minecraftServerInstance.getClass().getFields()) {
                    if (field.getName().equalsIgnoreCase("recentTps") && field.getType() == double[].class) {
                        recentTpsField = field;
                        break;
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private PaperCompatibility() {
    }

    public static boolean isPaperServer() {
        return isPaper;
    }

    /**
     * Возвращает TPS сервера [1m, 5m, 15m] с поддержкой Paper и Spigot reflection
     */
    public static double[] getTPS() {
        if (getTPSMethod != null) {
            try {
                double[] tps = (double[]) getTPSMethod.invoke(Bukkit.getServer());
                if (tps != null && tps.length >= 3) {
                    return tps;
                }
            } catch (Exception ignored) {
            }
        }

        if (recentTpsField != null && minecraftServerInstance != null) {
            try {
                double[] tps = (double[]) recentTpsField.get(minecraftServerInstance);
                if (tps != null && tps.length >= 3) {
                    return tps;
                }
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
                if (result instanceof Number num) {
                    double val = num.doubleValue();
                    if (!Double.isNaN(val) && val > 0) {
                        return val;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        // Фолбэк: вычисляем приблизительный MSPT из текущего 1m TPS
        double[] tps = getTPS();
        double currentTps = Math.max(1.0, Math.min(20.0, tps[0]));
        return Math.round((1000.0 / currentTps) * 10.0) / 10.0;
    }

    /**
     * Получает дистанцию симуляции для мира (Paper 1.18+) с безопасным фолбэком
     */
    public static int getSimulationDistance(World world) {
        if (world == null) return 6;
        try {
            Method m = world.getClass().getMethod("getSimulationDistance");
            Object res = m.invoke(world);
            if (res instanceof Integer i) {
                return i;
            }
        } catch (Exception ignored) {
        }
        return getViewDistance(world);
    }

    /**
     * Устанавливает дистанцию симуляции для мира (Paper 1.18+) с безопасным фолбэком
     */
    public static void setSimulationDistance(World world, int distance) {
        if (world == null) return;
        int clamped = Math.max(2, Math.min(32, distance));
        try {
            Method m = world.getClass().getMethod("setSimulationDistance", int.class);
            m.invoke(world, clamped);
        } catch (Exception ignored) {
        }
    }

    /**
     * Получает дистанцию прорисовки мира
     */
    public static int getViewDistance(World world) {
        if (world == null) return Bukkit.getViewDistance();
        try {
            Method m = world.getClass().getMethod("getViewDistance");
            Object res = m.invoke(world);
            if (res instanceof Integer i) {
                return i;
            }
        } catch (Exception ignored) {
        }
        return Bukkit.getViewDistance();
    }

    /**
     * Устанавливает дистанцию прорисовки мира
     */
    public static void setViewDistance(World world, int distance) {
        if (world == null) return;
        int clamped = Math.max(2, Math.min(32, distance));
        try {
            Method m = world.getClass().getMethod("setViewDistance", int.class);
            m.invoke(world, clamped);
        } catch (Exception ignored) {
        }
    }
}

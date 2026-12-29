package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.utils.PaperCompatibility;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Движок определения лага у конкретного игрока (Player Lag Detector).
 * Определяет лагающий клиент по отражённому пингу (latency) и просадке TPS, и предоставляет
 * данные для клиентской оптимизации (отключение частиц, снижение эффектов).
 */
public class PlayerLagDetectorEngine {

    private final OptimizatorPlugin plugin;
    private final Map<UUID, Integer> latencyMap = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> laggingMap = new ConcurrentHashMap<>();
    private final Map<Class<?>, Field> latencyFieldCache = new ConcurrentHashMap<>();

    public PlayerLagDetectorEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isClientOptimizerEnabled()) {
            return;
        }

        double[] tps = PaperCompatibility.getTPS();
        double currentTps = tps[0];
        boolean tpsLag = cfg.isUseTpsFallback() && currentTps < cfg.getLatencyTpsThreshold();

        for (Player player : Bukkit.getOnlinePlayers()) {
            int latency = getLatency(player);
            latencyMap.put(player.getUniqueId(), latency);

            boolean lagging = (latency > 0 && latency >= cfg.getLatencyThresholdMs()) || tpsLag;
            laggingMap.put(player.getUniqueId(), lagging);
        }
    }

    /**
     * Возвращает отражённый пинг игрока (в мс). Вернёт -1, если пинг недоступен.
     */
    public int getLatency(Player player) {
        try {
            Field f = latencyFieldCache.computeIfAbsent(player.getClass(), this::findLatencyField);
            if (f == null) {
                return -1;
            }
            Object handle = player.getClass().getMethod("getHandle").invoke(player);
            if (handle == null) {
                return -1;
            }
            Object val = f.get(handle);
            if (val instanceof Integer i) {
                return i;
            }
            return -1;
        } catch (Exception ignored) {
            return -1;
        }
    }

    private Field findLatencyField(Class<?> cls) {
        // Прямой поиск публичного поля
        try {
            return cls.getField("latency");
        } catch (Exception ignored) {
        }
        // Обход по суперклассам для private поля
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField("latency");
                f.setAccessible(true);
                return f;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    public boolean isLagging(Player player) {
        return laggingMap.getOrDefault(player.getUniqueId(), false);
    }

    public int getLatency(Player player, int def) {
        Integer v = latencyMap.get(player.getUniqueId());
        return v != null ? v : def;
    }

    public void removePlayer(Player player) {
        latencyMap.remove(player.getUniqueId());
        laggingMap.remove(player.getUniqueId());
    }
}

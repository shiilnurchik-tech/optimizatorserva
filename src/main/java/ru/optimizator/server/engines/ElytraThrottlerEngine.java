package ru.optimizator.server.engines;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.utils.FormatUtils;
import ru.optimizator.server.utils.PaperCompatibility;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Движок защиты от перегрузки генерации чанков быстрыми полётами (Elytra & Speed Throttler).
 * Защищает сервер от лагов при скоростном исследовании мира на элитрах или лодках по льду при низком TPS.
 */
public class ElytraThrottlerEngine {

    private final OptimizatorPlugin plugin;
    private final Map<UUID, Long> lastWarningTime = new ConcurrentHashMap<>();

    public ElytraThrottlerEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Проверяет и при необходимости ограничивает скорость игрока
     */
    public void processPlayerMove(Player player) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isElytraThrottlerEnabled()) {
            return;
        }

        double[] tps = PaperCompatibility.getTPS();
        double currentTps = tps[0];

        // Ограничение применяется только при просадке TPS ниже заданного порога
        if (currentTps >= cfg.getElytraThrottlerTpsThreshold()) {
            return;
        }

        boolean isGliding = player.isGliding();
        boolean isFastVehicle = player.isInsideVehicle() && player.getVehicle() instanceof Boat;

        if (!isGliding && !isFastVehicle) {
            return;
        }

        Vector velocity = player.getVelocity();
        double horizontalSpeedSq = velocity.getX() * velocity.getX() + velocity.getZ() * velocity.getZ();
        double maxSpeed = cfg.getMaxElytraSpeed();
        double maxSpeedSq = maxSpeed * maxSpeed;

        if (horizontalSpeedSq > maxSpeedSq) {
            double currentSpeed = Math.sqrt(horizontalSpeedSq);
            double scale = maxSpeed / currentSpeed;

            Vector clamped = new Vector(velocity.getX() * scale, velocity.getY(), velocity.getZ() * scale);
            player.setVelocity(clamped);

            notifyPlayer(player);
        }
    }

    private void notifyPlayer(Player player) {
        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long last = lastWarningTime.get(id);

        if (last == null || now - last > 10000) {
            lastWarningTime.put(id, now);
            String msg = plugin.getMessages().get("alert-speed-throttled", "&6[Оптимизация] &7Скорость полёта временно ограничена из-за просадки TPS сервера.");
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(FormatUtils.colorize(msg)));
        }
    }
}

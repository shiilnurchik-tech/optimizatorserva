package ru.optimizator.server.engines;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.utils.FormatUtils;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Движок оптимизации клиентских эффектов для лагающих игроков (Client Effect Optimizer).
 * Снижает нагрузку на клиент лагающего игрока за счёт отключения второстепенных эффектов
 * (дождь, гроза, анимации) и снижения дистанции прорисовки, когда у игрока лагает.
 */
public class ClientEffectOptimizerEngine {

    private final OptimizatorPlugin plugin;
    private final Set<UUID> reduced = ConcurrentHashMap.newKeySet();
    private long lastNotifyTime = 0;

    public ClientEffectOptimizerEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isClientOptimizerEnabled() || !cfg.isEffectsOptimizerEnabled()) {
            return;
        }

        PlayerLagDetectorEngine detector = plugin.getPlayerLagDetectorEngine();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (detector.isLagging(player)) {
                applyReduction(player);
            } else if (reduced.contains(player.getUniqueId())) {
                restore(player);
                reduced.remove(player.getUniqueId());
            }
        }
    }

    private void applyReduction(Player player) {
        ConfigManager cfg = plugin.getConfiguration();
        UUID id = player.getUniqueId();

        if (reduced.contains(id)) {
            return;
        }
        reduced.add(id);

        try {
            int vd = Math.max(2, cfg.getEffectsReduceViewDistance());
            player.setViewDistance(vd);
            player.setSimulationDistance(Math.max(2, vd));
        } catch (Exception ignored) {
        }

        if (cfg.isEffectsSendPluginMessage()) {
            try {
                player.sendPluginMessage(plugin, "OptimizatorServer", "effects-off".getBytes(StandardCharsets.UTF_8));
            } catch (Exception ignored) {
            }
        }

        notifyPlayer(player);
    }

    private void restore(Player player) {
        try {
            player.setViewDistance(plugin.getConfiguration().getDefaultViewDistance());
            player.setSimulationDistance(plugin.getConfiguration().getDefaultSimDistance());
        } catch (Exception ignored) {
        }
    }

    private void notifyPlayer(Player player) {
        ConfigManager cfg = plugin.getConfiguration();
        long now = System.currentTimeMillis();
        if (now - lastNotifyTime < 10000) {
            return;
        }
        lastNotifyTime = now;
        if (cfg.isClientOptimizerNotify()) {
            String msg = plugin.getMessages().get("alert-effects-reduced",
                    "&6[Оптимизация] &7Клиентские эффекты временно снижены для предотвращения лага.");
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(FormatUtils.colorize(msg)));
        }
    }

    public boolean isReductionActive(Player player) {
        return reduced.contains(player.getUniqueId());
    }

    public void removePlayer(Player player) {
        reduced.remove(player.getUniqueId());
    }
}

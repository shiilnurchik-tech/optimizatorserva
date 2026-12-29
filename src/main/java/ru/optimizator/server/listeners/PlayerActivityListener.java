package ru.optimizator.server.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.*;
import ru.optimizator.server.OptimizatorPlugin;

/**
 * Слушатель активности игроков для AFK-оптимизатора, HUD и ограничения скорости полёта.
 */
public class PlayerActivityListener implements Listener {

    private final OptimizatorPlugin plugin;

    public PlayerActivityListener(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();

        // Проверяем реальное перемещение (не просто поворот головы)
        if (event.getFrom().getBlockX() != event.getTo().getBlockX() ||
            event.getFrom().getBlockY() != event.getTo().getBlockY() ||
            event.getFrom().getBlockZ() != event.getTo().getBlockZ()) {

            plugin.getAfkSaverEngine().recordActivity(player);
            plugin.getElytraThrottlerEngine().processPlayerMove(player);

            // Анти-нагрузка чанков: отслеживаем переход границы чанка (без вызова загрузки чанка)
            int fromCx = event.getFrom().getBlockX() >> 4;
            int fromCz = event.getFrom().getBlockZ() >> 4;
            int toCx = event.getTo().getBlockX() >> 4;
            int toCz = event.getTo().getBlockZ() >> 4;
            if (fromCx != toCx || fromCz != toCz) {
                plugin.getChunkLoadThrottlerEngine().trackChunkCrossing(player);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        plugin.getAfkSaverEngine().recordActivity(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        plugin.getAfkSaverEngine().recordActivity(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        plugin.getAfkSaverEngine().recordActivity(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        plugin.getAfkSaverEngine().recordActivity(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getAfkSaverEngine().removePlayer(event.getPlayer());
        plugin.getHudManager().removePlayer(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        plugin.getAfkSaverEngine().recordActivity(event.getPlayer());
    }
}

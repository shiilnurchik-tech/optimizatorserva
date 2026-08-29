package ru.optimizator.server.engines;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.monitor.ServerMonitor;
import ru.optimizator.server.utils.FormatUtils;
import ru.optimizator.server.utils.PaperCompatibility;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Менеджер живого HUD мониторинга в ActionBar / BossBar для администраторов.
 */
public class HudManager {

    private final OptimizatorPlugin plugin;
    private final Set<UUID> activeHudPlayers = ConcurrentHashMap.newKeySet();
    private BukkitTask updateTask = null;

    public HudManager(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (updateTask != null) {
            updateTask.cancel();
        }

        updateTask = Bukkit.getScheduler().runTaskTimer(plugin, this::updateHud, 20L, 20L); // Обновление каждую секунду
    }

    public void stop() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        activeHudPlayers.clear();
    }

    public boolean toggleHud(Player player) {
        UUID id = player.getUniqueId();
        if (activeHudPlayers.contains(id)) {
            activeHudPlayers.remove(id);
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(""));
            return false;
        } else {
            activeHudPlayers.add(id);
            sendHud(player);
            return true;
        }
    }

    public boolean isEnabledFor(Player player) {
        return activeHudPlayers.contains(player.getUniqueId());
    }

    public void removePlayer(Player player) {
        activeHudPlayers.remove(player.getUniqueId());
    }

    private void updateHud() {
        if (activeHudPlayers.isEmpty()) {
            return;
        }

        double[] tps = PaperCompatibility.getTPS();
        double mspt = PaperCompatibility.getMSPT();
        long maxRam = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        long totalRam = Runtime.getRuntime().totalMemory() / (1024 * 1024);
        long freeRam = Runtime.getRuntime().freeMemory() / (1024 * 1024);
        long usedRam = totalRam - freeRam;
        int ramPercent = (int) Math.round(((double) usedRam / (double) Math.max(1, maxRam)) * 100.0);

        int chunks = plugin.getServerMonitor().getTotalLoadedChunks();
        ServerMonitor.EntityStats stats = plugin.getServerMonitor().getEntityStats();

        String hudMessage = FormatUtils.colorize(String.format(
                "&bTPS: %s &7| &bMSPT: %s &7| &bRAM: &e%dMB&7/&a%dMB &7(&e%d%%&7) | &bЧанки: &f%d &7| &bСущности: &f%d",
                FormatUtils.formatTps(tps[0]),
                FormatUtils.formatMspt(mspt),
                usedRam,
                maxRam,
                ramPercent,
                chunks,
                stats.total
        ));

        TextComponent component = new TextComponent(hudMessage);

        for (UUID uuid : activeHudPlayers) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.isOnline()) {
                p.spigot().sendMessage(ChatMessageType.ACTION_BAR, component);
            } else {
                activeHudPlayers.remove(uuid);
            }
        }
    }

    private void sendHud(Player player) {
        double[] tps = PaperCompatibility.getTPS();
        double mspt = PaperCompatibility.getMSPT();
        long maxRam = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        long usedRam = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024);
        int chunks = plugin.getServerMonitor().getTotalLoadedChunks();

        String msg = FormatUtils.colorize(String.format(
                "&bTPS: %s &7| &bMSPT: %s &7| &bRAM: &e%dMB&7/&a%dMB &7| &bЧанки: &f%d",
                FormatUtils.formatTps(tps[0]),
                FormatUtils.formatMspt(mspt),
                usedRam,
                maxRam,
                chunks
        ));

        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(msg));
    }
}

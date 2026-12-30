package ru.optimizator.server.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;
import ru.optimizator.server.monitor.ServerMonitor;
import ru.optimizator.server.utils.FormatUtils;
import ru.optimizator.server.utils.PaperCompatibility;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Интерактивное визуальное GUI меню управления оптимизатором (/opti menu, /opti gui).
 */
public class OptimizatorGui implements Listener {

    private static final String GUI_TITLE = FormatUtils.colorize("&8[&b&lOptimizator&8] &0Панель управления");
    private final OptimizatorPlugin plugin;

    public OptimizatorGui(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(null, 45, GUI_TITLE);

        // Заполнение стеклом фона
        ItemStack bgGlass = createItem(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int i = 0; i < 45; i++) {
            inv.setItem(i, bgGlass);
        }

        // 1. Статус сервера (Слот 4)
        inv.setItem(4, createStatsItem());

        // 2. Переключатели модулей (Слоты 19 - 25)
        ConfigManager cfg = plugin.getConfiguration();
        inv.setItem(19, createModuleItem(Material.COMPASS, "&bДинамическая дистанция", cfg.isDynamicDistanceEnabled(), "Авто-подстройка View/Sim Distance при просадках TPS"));
        inv.setItem(20, createModuleItem(Material.CAULDRON, "&bОптимизация памяти (RAM)", cfg.isMemoryOptimizerEnabled(), "Очистка кэшей и экстренный сборщик мусора"));
        inv.setItem(21, createModuleItem(Material.DIAMOND_SWORD, "&bОптимизация AI и мобов", cfg.isEntityOptimizerEnabled(), "Троттлинг AI, слияние предметов, лимиты на чанк"));
        inv.setItem(22, createModuleItem(Material.REDSTONE, "&bЗащита от редстоун лагов", cfg.isRedstoneOptimizerEnabled(), "Глушение быстрых генераторов и лаг-машин"));
        inv.setItem(23, createModuleItem(Material.TNT, "&bОптимизация взрывов", cfg.isExplosionsEnabled(), "Лимит TNT на чанк и сглаживание разрушений"));
        inv.setItem(24, createModuleItem(Material.ELYTRA, "&bОграничение скорости полёта", cfg.isElytraThrottlerEnabled(), "Защита от перегрузки генерации чанков элитрами"));
        inv.setItem(25, createModuleItem(Material.HOPPER, "&bОптимизация воронок", cfg.isHopperOptimizerEnabled(), "Снижение проверок пустых воронок и контейнеров"));

        // 2b. Дополнительные переключатели модулей (Слоты 28, 34, 35, 36)
        inv.setItem(28, createModuleItem(Material.SPAWNER, "&bЗащита от моб-лаг-машин", cfg.isMobLagMachineEnabled(), "Лимит спавнеров, разборка горячих чанков, десант мобов"));
        inv.setItem(34, createModuleItem(Material.SHIELD, "&bАнтичит-защита", cfg.isAntiCheatEnabled(), "Защита от спама предметов, снарядов и действий"));
        inv.setItem(35, createModuleItem(Material.CHEST, "&bАнти-нагрузка чанков", cfg.isChunkProtectorEnabled(), "Троттл загрузки, приоритетная загрузка, force-load защита"));
        inv.setItem(36, createModuleItem(Material.CAMPFIRE, "&bКлиентская оптимизация", cfg.isClientOptimizerEnabled(), "Отключение частиц и эффектов для лагающих игроков"));

        // 3. Быстрые действия (Слоты 29 - 33)
        inv.setItem(29, createItem(Material.LAVA_BUCKET, "&6Очистить выброшенные предметы", Arrays.asList("&7Удаляет мусорные предметы на земле", "", "&e▶ Нажмите для запуска")));
        inv.setItem(30, createItem(Material.IRON_SWORD, "&6Очистить враждебных мобов", Arrays.asList("&7Удаляет лишних монстров во всех мирах", "", "&e▶ Нажмите для запуска")));
        inv.setItem(31, createItem(Material.ENDER_PEARL, "&aВыгрузить неактивные чанки", Arrays.asList("&7Освобождает неиспользуемые чанки из RAM", "", "&e▶ Нажмите для запуска")));
        inv.setItem(32, createItem(Material.BREWING_STAND, "&dОчистка RAM и вызов GC", Arrays.asList("&7Глубокая очистка Java Heap памяти", "", "&e▶ Нажмите для запуска")));
        inv.setItem(33, createItem(Material.BEACON, "&eТоп лагающих чанков", Arrays.asList("&7Показывает чанки с максимумом мобов и воронок", "", "&e▶ Нажмите для вывода в чат")));

        // 4. Нижняя панель (HUD, Перезагрузка, Закрыть)
        boolean hudActive = plugin.getHudManager().isEnabledFor(player);
        inv.setItem(38, createItem(Material.CLOCK, "&bActionBar HUD Монитор", Arrays.asList("&7Отображает живую статистику на экране", "&7Статус: " + (hudActive ? "&aВКЛЮЧЕН" : "&cВЫКЛЮЧЕН"), "", "&e▶ Нажмите для переключения")));
        inv.setItem(40, createItem(Material.NETHER_STAR, "&aПерезагрузить плагин", Arrays.asList("&7Перезагружает config.yml и messages.yml", "", "&e▶ Нажмите для перезагрузки")));
        inv.setItem(42, createItem(Material.BARRIER, "&cЗакрыть меню", null));

        player.openInventory(inv);
        playSafeSound(player, Sound.BLOCK_CHEST_OPEN, 1.0f, 1.0f);
    }

    private ItemStack createStatsItem() {
        double[] tps = PaperCompatibility.getTPS();
        double mspt = PaperCompatibility.getMSPT();
        long maxRam = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        long totalRam = Runtime.getRuntime().totalMemory() / (1024 * 1024);
        long freeRam = Runtime.getRuntime().freeMemory() / (1024 * 1024);
        long usedRam = totalRam - freeRam;
        int ramPercent = (int) Math.round(((double) usedRam / (double) Math.max(1, maxRam)) * 100.0);
        String ramBar = FormatUtils.createRamBar(usedRam, maxRam, 12);

        int chunks = plugin.getServerMonitor().getTotalLoadedChunks();
        ServerMonitor.EntityStats stats = plugin.getServerMonitor().getEntityStats();
        long uptime = ManagementFactory.getRuntimeMXBean().getUptime();

        List<String> lore = Arrays.asList(
                FormatUtils.colorize("&7TPS: " + FormatUtils.formatTps(tps[0]) + " &7| MSPT: " + FormatUtils.formatMspt(mspt) + "ms"),
                FormatUtils.colorize("&7RAM: " + ramBar + " &e" + usedRam + "MB &7/ &a" + maxRam + "MB &7(" + ramPercent + "%)"),
                FormatUtils.colorize("&7Сущности: &f" + stats.total + " &7(Мобы: &e" + (stats.monsters + stats.animals) + "&7, Предметы: &e" + stats.droppedItems + "&7)"),
                FormatUtils.colorize("&7Загружено чанков: &e" + chunks + " &7в &e" + Bukkit.getWorlds().size() + " &7мирах"),
                FormatUtils.colorize("&7Аптайм сервера: &e" + FormatUtils.formatUptime(uptime)),
                "",
                FormatUtils.colorize("&e▶ Нажмите, чтобы обновить показатели")
        );

        return createItem(Material.NETHER_STAR, "&b&lСтатус сервера", lore);
    }

    private ItemStack createModuleItem(Material mat, String name, boolean enabled, String description) {
        List<String> lore = new ArrayList<>();
        lore.add(FormatUtils.colorize("&7" + description));
        lore.add("");
        lore.add(FormatUtils.colorize("&7Состояние: " + (enabled ? "&a&l● ВКЛЮЧЕН" : "&c&l○ ВЫКЛЮЧЕН")));
        lore.add("");
        lore.add(FormatUtils.colorize("&e▶ Нажмите для переключения"));

        return createItem(mat, name, lore);
    }

    private ItemStack createItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(FormatUtils.colorize(name));
            if (lore != null) {
                List<String> colored = new ArrayList<>();
                for (String l : lore) {
                    colored.add(FormatUtils.colorize(l));
                }
                meta.setLore(colored);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(GUI_TITLE)) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int slot = event.getRawSlot();
        ConfigManager cfg = plugin.getConfiguration();

        switch (slot) {
            case 4 -> { // Обновить
                open(player);
                playSafeSound(player, Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            }
            case 19 -> { // Dynamic Distance
                cfg.setDynamicDistanceEnabled(!cfg.isDynamicDistanceEnabled());
                open(player);
                playSafeSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
            case 20 -> { // Memory
                cfg.setMemoryOptimizerEnabled(!cfg.isMemoryOptimizerEnabled());
                open(player);
                playSafeSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
            case 21 -> { // Entities
                cfg.setEntityOptimizerEnabled(!cfg.isEntityOptimizerEnabled());
                open(player);
                playSafeSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
            case 22 -> { // Redstone
                cfg.setRedstoneOptimizerEnabled(!cfg.isRedstoneOptimizerEnabled());
                open(player);
                playSafeSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
            case 23 -> { // Explosions
                cfg.setExplosionsEnabled(!cfg.isExplosionsEnabled());
                open(player);
                playSafeSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
            case 24 -> { // Elytra
                cfg.setElytraThrottlerEnabled(!cfg.isElytraThrottlerEnabled());
                open(player);
                playSafeSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
            case 25 -> { // Hopper
                cfg.setHopperOptimizerEnabled(!cfg.isHopperOptimizerEnabled());
                open(player);
                playSafeSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
            case 28 -> { // Mob Lag Machine
                cfg.setMobLagMachineEnabled(!cfg.isMobLagMachineEnabled());
                open(player);
                playSafeSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
            case 34 -> { // Anti-Cheat
                cfg.setAntiCheatEnabled(!cfg.isAntiCheatEnabled());
                open(player);
                playSafeSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
            case 35 -> { // Chunk Protector
                cfg.setChunkProtectorEnabled(!cfg.isChunkProtectorEnabled());
                open(player);
                playSafeSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
            case 36 -> { // Client Optimizer
                cfg.setClientOptimizerEnabled(!cfg.isClientOptimizerEnabled());
                open(player);
                playSafeSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
            case 29 -> { // Purge Items
                player.closeInventory();
                plugin.getEntityOptimizerEngine().purgeEntities("items");
                plugin.getMessages().send(player, "purge-success", "&aОчистка предметов завершена!");
                playSafeSound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
            }
            case 30 -> { // Purge Mobs
                player.closeInventory();
                plugin.getEntityOptimizerEngine().purgeEntities("mobs");
                plugin.getMessages().send(player, "purge-success", "&aОчистка мобов завершена!");
                playSafeSound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
            }
            case 31 -> { // Unload Chunks
                int count = plugin.getMemoryOptimizerEngine().unloadInactiveChunks();
                plugin.getMessages().send(player, "unload-success", "&aВыгружено &e{chunks} &aнеактивных чанков!", "{chunks}", String.valueOf(count), "{worlds}", String.valueOf(Bukkit.getWorlds().size()), "{ms}", "1");
                open(player);
                playSafeSound(player, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
            }
            case 32 -> { // GC
                player.closeInventory();
                plugin.getMemoryOptimizerEngine().runManualGc();
                plugin.getMessages().send(player, "gc-success", "&aПамять успешно оптимизирована!");
                playSafeSound(player, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
            }
            case 33 -> { // Top Lag Chunks
                player.closeInventory();
                player.performCommand("opti top mobs");
                playSafeSound(player, Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case 38 -> { // HUD
                boolean active = plugin.getHudManager().toggleHud(player);
                open(player);
                plugin.getMessages().send(player, "module-toggled", "&7ActionBar HUD теперь {state}&7.", "{module}", "HUD", "{state}", active ? "&aВКЛЮЧЕН" : "&cВЫКЛЮЧЕН");
                playSafeSound(player, Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case 40 -> { // Reload
                plugin.reloadPlugin();
                open(player);
                plugin.getMessages().send(player, "reload-success", "&aПлагин успешно перезагружен!", "{ms}", "1");
                playSafeSound(player, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
            }
            case 42 -> { // Close
                player.closeInventory();
                playSafeSound(player, Sound.BLOCK_CHEST_CLOSE, 1.0f, 1.0f);
            }
        }
    }

    private void playSafeSound(Player player, Sound sound, float vol, float pitch) {
        try {
            player.playSound(player.getLocation(), sound, vol, pitch);
        } catch (Exception ignored) {
        }
    }
}

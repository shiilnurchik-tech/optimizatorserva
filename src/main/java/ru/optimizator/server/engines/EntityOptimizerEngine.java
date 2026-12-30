package ru.optimizator.server.engines;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.config.ConfigManager;

import java.util.*;

/**
 * Продвинутый движок оптимизации сущностей (AI троттлинг, слияние предметов, очистка мусора, лимиты на чанк).
 */
public class EntityOptimizerEngine {

    private final OptimizatorPlugin plugin;

    public EntityOptimizerEngine(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Выполняет периодическую фоновую оптимизацию сущностей во всех загруженных мирах
     */
    public void tick() {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isEntityOptimizerEnabled()) {
            return;
        }

        for (World world : Bukkit.getWorlds()) {
            processWorld(world, cfg);
        }
    }

    private void processWorld(World world, ConfigManager cfg) {
        List<Player> players = world.getPlayers();
        boolean hasPlayers = !players.isEmpty();
        double disableDistanceSq = cfg.getDisableAiDistance() * cfg.getDisableAiDistance();

        // 1. Оптимизация предметов и снарядов
        if (cfg.isItemMergerEnabled() || cfg.getRemoveStuckArrowsTicks() > 0 || cfg.isCleanIdleTridents()) {
            mergeAndCleanItems(world, cfg);
        }

        // 2. AI Троттлинг
        if (cfg.isAiThrottlerEnabled()) {
            for (LivingEntity living : world.getLivingEntities()) {
                if (living instanceof Player) continue;
                if (living instanceof ArmorStand stand) {
                    if (cfg.isDisableArmorStandTicking() && stand.hasGravity()) {
                        stand.setGravity(false);
                    }
                    continue;
                }

                // Пропуск именных мобов
                if (cfg.isBypassNamedMobs() && (living.getCustomName() != null || living.isCustomNameVisible())) {
                    continue;
                }
                // Пропуск мобов на поводке или в лодках/вагонетках
                if (cfg.isBypassLeashedOrVehicles() && (living.isLeashed() || living.isInsideVehicle())) {
                    continue;
                }
                // Пропуск прирученных животных (собаки, кошки и т.д.)
                if (living instanceof Tameable tameable && tameable.isTamed()) {
                    continue;
                }

                if (!hasPlayers) {
                    if (living.hasAI()) living.setAI(false);
                    continue;
                }

                Location loc = living.getLocation();
                boolean playerNear = false;
                for (Player player : players) {
                    Location pLoc = player.getLocation();
                    if (loc.getWorld() == pLoc.getWorld() && pLoc.distanceSquared(loc) <= disableDistanceSq) {
                        playerNear = true;
                        break;
                    }
                }

                if (!playerNear) {
                    if (living.hasAI()) {
                        living.setAI(false);
                    }
                } else {
                    // Проверка на застревание в яме 1x1 (мобофермы)
                    if (cfg.isDisableAiInHoles() && isInHole(loc)) {
                        if (living.hasAI()) {
                            living.setAI(false);
                        }
                    } else {
                        if (!living.hasAI()) {
                            living.setAI(true);
                        }
                    }
                }
            }
        }
    }

    /**
     * Проверяет, находится ли моб в замкнутом блоке/яме 1x1 (мобоферма)
     */
    private boolean isInHole(Location loc) {
        World w = loc.getWorld();
        if (w == null) return false;

        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();

        int minY = w.getMinHeight();
        int maxY = w.getMaxHeight();
        if (y <= minY || y >= maxY) return false;

        return w.getBlockAt(x + 1, y, z).getType().isSolid() &&
               w.getBlockAt(x - 1, y, z).getType().isSolid() &&
               w.getBlockAt(x, y, z + 1).getType().isSolid() &&
               w.getBlockAt(x, y, z - 1).getType().isSolid();
    }

    /**
     * Слияние одинаковых предметов на земле и удаление мусора
     */
    private void mergeAndCleanItems(World world, ConfigManager cfg) {
        double mergeRadiusSq = cfg.getMergeRadius() * cfg.getMergeRadius();
        int fastDespawnTicks = cfg.getFastDespawnSeconds() * 20;

        List<Item> items = new ArrayList<>();
        for (Entity entity : world.getEntities()) {
            if (entity instanceof Item item) {
                if (!item.isValid() || item.isDead()) continue;

                // Проверка быстрого исчезновения мусора
                if (cfg.isFastDespawnEnabled() && cfg.getFastDespawnItems().contains(item.getItemStack().getType())) {
                    if (item.getTicksLived() > fastDespawnTicks) {
                        item.remove();
                        continue;
                    }
                }
                items.add(item);
            } else if (entity instanceof AbstractArrow arrow) {
                if (cfg.getRemoveStuckArrowsTicks() > 0 && arrow.isInBlock() && arrow.getTicksLived() > cfg.getRemoveStuckArrowsTicks()) {
                    arrow.remove();
                }
            } else if (entity instanceof Trident trident) {
                if (cfg.isCleanIdleTridents() && trident.isInBlock() && trident.getTicksLived() > 200) {
                    trident.remove();
                }
            }
        }

        if (!cfg.isItemMergerEnabled() || items.size() <= 1) {
            return;
        }

        // Слияние предметов
        for (int i = 0; i < items.size(); i++) {
            Item item1 = items.get(i);
            if (!item1.isValid() || item1.isDead()) continue;

            ItemStack stack1 = item1.getItemStack();
            int maxStack = stack1.getMaxStackSize();
            if (stack1.getAmount() >= maxStack) continue;

            Location loc1 = item1.getLocation();

            for (int j = i + 1; j < items.size(); j++) {
                Item item2 = items.get(j);
                if (!item2.isValid() || item2.isDead()) continue;

                ItemStack stack2 = item2.getItemStack();
                if (stack1.isSimilar(stack2)) {
                    Location loc2 = item2.getLocation();
                    if (loc1.getWorld() == loc2.getWorld() && loc1.distanceSquared(loc2) <= mergeRadiusSq) {
                        int total = stack1.getAmount() + stack2.getAmount();
                        if (total <= maxStack) {
                            stack1.setAmount(total);
                            item1.setItemStack(stack1);
                            item2.remove();
                        } else {
                            stack1.setAmount(maxStack);
                            item1.setItemStack(stack1);
                            stack2.setAmount(total - maxStack);
                            item2.setItemStack(stack2);
                            break;
                        }
                    }
                }
            }
        }
    }

    /**
     * Проверяет лимиты сущностей в чанке при спавне или тике
     */
    public boolean checkAndLimitChunkEntities(Chunk chunk, Entity newEntity) {
        ConfigManager cfg = plugin.getConfiguration();
        if (!cfg.isEntityOptimizerEnabled() || !cfg.isChunkLimitsEnabled()) {
            return false;
        }

        Entity[] entities = chunk.getEntities();
        int monsters = 0;
        int animals = 0;
        int water = 0;
        int ambient = 0;
        int villagers = 0;
        int projectiles = 0;
        int items = 0;
        int stands = 0;
        int vehicles = 0;

        for (Entity e : entities) {
            if (!e.isValid() || e.isDead()) continue;
            if (e instanceof Monster) monsters++;
            else if (e instanceof Animals) animals++;
            else if (e instanceof WaterMob) water++;
            else if (e instanceof Ambient) ambient++;
            else if (e instanceof Villager) villagers++;
            else if (e instanceof Projectile) projectiles++;
            else if (e instanceof Item) items++;
            else if (e instanceof ArmorStand) stands++;
            else if (e instanceof Vehicle) vehicles++;
        }

        if (newEntity instanceof Monster && monsters >= cfg.getLimitMonsters()) return true;
        if (newEntity instanceof Animals && animals >= cfg.getLimitAnimals()) return true;
        if (newEntity instanceof WaterMob && water >= cfg.getLimitWaterMobs()) return true;
        if (newEntity instanceof Ambient && ambient >= cfg.getLimitAmbient()) return true;
        if (newEntity instanceof Villager && villagers >= cfg.getLimitVillagers()) return true;
        if (newEntity instanceof Projectile && projectiles >= cfg.getLimitProjectiles()) return true;
        if (newEntity instanceof Item && items >= cfg.getLimitDroppedItems()) return true;
        if (newEntity instanceof ArmorStand && stands >= cfg.getLimitArmorStands()) return true;
        if (newEntity instanceof Vehicle && vehicles >= cfg.getLimitVehicles()) return true;

        return false;
    }

    /**
     * Ручная очистка сущностей (/opti purge [items|mobs|monsters|animals|projectiles|all])
     */
    public PurgeResult purgeEntities(String target) {
        int itemsRemoved = 0;
        int mobsRemoved = 0;
        int projectilesRemoved = 0;
        String t = target.toLowerCase();

        boolean purgeAll = t.equals("all");
        boolean purgeItems = purgeAll || t.equals("items") || t.equals("item");
        boolean purgeMonsters = purgeAll || t.equals("monsters") || t.equals("monster") || t.equals("mobs") || t.equals("mob");
        boolean purgeAnimals = purgeAll || t.equals("animals") || t.equals("animal") || t.equals("mobs") || t.equals("mob");
        boolean purgeProjectiles = purgeAll || t.equals("projectiles") || t.equals("projectile") || t.equals("arrows") || t.equals("arrow");

        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof Player) continue;
                if (entity.getCustomName() != null || entity.isCustomNameVisible()) continue; // Защита именных
                if (entity instanceof Tameable tameable && tameable.isTamed()) continue; // Защита питомцев

                if (purgeItems && entity instanceof Item) {
                    entity.remove();
                    itemsRemoved++;
                } else if (purgeMonsters && entity instanceof Monster) {
                    entity.remove();
                    mobsRemoved++;
                } else if (purgeAnimals && entity instanceof Animals) {
                    entity.remove();
                    mobsRemoved++;
                } else if (purgeAll && entity instanceof Mob) {
                    entity.remove();
                    mobsRemoved++;
                } else if (purgeProjectiles && entity instanceof Projectile) {
                    entity.remove();
                    projectilesRemoved++;
                }
            }
        }

        return new PurgeResult(itemsRemoved + mobsRemoved + projectilesRemoved, itemsRemoved, mobsRemoved, projectilesRemoved);
    }

    /**
     * Очистка мобов (только Mob: мобы и животные, без NPC и голограмм).
     * Мобов удаляются только в регионе WorldGuard с указанным именем (по умолчанию "global").
     * Голограмммы (ArmorStand) и NPC с именами не удаляются.
     */
    public PurgeResult purgeMobs(String worldGuardRegion) {
        int mobsRemoved = 0;

        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                // Защита: игроки, NPC с именами, голограмммы (ArmorStand) не удаляются
                if (entity instanceof Player) continue;
                if (entity instanceof ArmorStand) continue; // Голограмммы
                if (entity.getCustomName() != null || entity.isCustomNameVisible()) continue; // NPC/именованные
                if (entity instanceof Tameable tameable && tameable.isTamed()) continue; // Питомцы

                // Только настоящие моб (Monster/Animals/Mob), не предметы и не снаряды
                if (!(entity instanceof Mob)) continue;

                // Проверяем принадлежность к региону WorldGuard
                if (!ru.optimizator.server.utils.WorldGuardUtils.isInRegion(entity.getLocation(), worldGuardRegion)) {
                    continue;
                }

                entity.remove();
                mobsRemoved++;
            }
        }

        return new PurgeResult(mobsRemoved, 0, mobsRemoved, 0);
    }

    public static class PurgeResult {
        public final int total;
        public final int items;
        public final int mobs;
        public final int projectiles;

        public PurgeResult(int total, int items, int mobs, int projectiles) {
            this.total = total;
            this.items = items;
            this.mobs = mobs;
            this.projectiles = projectiles;
        }
    }
}

package ru.optimizator.server.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Автодополнение аргументов во всех командах оптимизатора.
 */
public class OptimizatorTabCompleter implements TabCompleter {

    private static final List<String> MAIN_COMMANDS = Arrays.asList(
            "menu", "gui", "hud", "actionbar", "top", "lag", "tpchunk",
            "status", "tps", "purge", "unload", "gc", "ram", "benchmark", "recommend", "toggle", "reload", "help"
    );

    private static final List<String> PURGE_TARGETS = Arrays.asList(
            "all", "items", "mobs", "monsters", "animals", "projectiles"
    );

    private static final List<String> TOP_TARGETS = Arrays.asList(
            "mobs", "tiles", "entities"
    );

    private static final List<String> MODULES = Arrays.asList(
            "distance", "memory", "entities", "redstone", "explosions", "chunks",
            "elytra", "hopper", "afk", "tasks", "vehicle", "moblag", "anticheat",
            "chunkprot", "client", "monitoring"
    );

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("optimizator.admin")) {
            return Collections.emptyList();
        }

        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            StringUtil.copyPartialMatches(args[0], MAIN_COMMANDS, completions);
            Collections.sort(completions);
            return completions;
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (sub.equals("purge")) {
                StringUtil.copyPartialMatches(args[1], PURGE_TARGETS, completions);
                Collections.sort(completions);
                return completions;
            } else if (sub.equals("top") || sub.equals("lag")) {
                StringUtil.copyPartialMatches(args[1], TOP_TARGETS, completions);
                Collections.sort(completions);
                return completions;
            } else if (sub.equals("toggle")) {
                StringUtil.copyPartialMatches(args[1], MODULES, completions);
                Collections.sort(completions);
                return completions;
            }
        }

        return Collections.emptyList();
    }
}

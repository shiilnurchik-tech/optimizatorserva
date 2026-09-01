package ru.optimizator.server.config;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.optimizator.server.OptimizatorPlugin;
import ru.optimizator.server.utils.FormatUtils;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Менеджер сообщений плагина с поддержкой локализации (RU/EN), плейсхолдеров и цветов.
 */
public class Messages {

    private final OptimizatorPlugin plugin;
    private final Map<String, String> cachedMessages = new HashMap<>();
    private String prefix = "";

    public Messages(OptimizatorPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadMessages() {
        cachedMessages.clear();
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        
        // Попытка объединить с внутренними дефолтными значениями
        InputStream defStream = plugin.getResource("messages.yml");
        if (defStream != null) {
            YamlConfiguration defConfig = YamlConfiguration.loadConfiguration(new InputStreamReader(defStream, StandardCharsets.UTF_8));
            config.setDefaults(defConfig);
        }

        String lang = plugin.getConfiguration().getLanguage().toLowerCase();
        if (!lang.equals("ru") && !lang.equals("en")) {
            lang = "ru";
        }

        String section = lang;
        if (config.isConfigurationSection(section)) {
            for (String key : config.getConfigurationSection(section).getKeys(false)) {
                String val = config.getString(section + "." + key);
                if (val != null) {
                    cachedMessages.put(key, val);
                }
            }
        }

        this.prefix = get("prefix", "&8[&b&lOptimizator&8] &r");
    }

    public String getRaw(String key, String def) {
        return cachedMessages.getOrDefault(key, def);
    }

    public String get(String key, String def, String... replacements) {
        String msg = cachedMessages.getOrDefault(key, def);
        if (replacements != null && replacements.length >= 2) {
            for (int i = 0; i < replacements.length; i += 2) {
                if (i + 1 < replacements.length) {
                    msg = msg.replace(replacements[i], replacements[i + 1]);
                }
            }
        }
        return FormatUtils.colorize(msg);
    }

    public String getWithPrefix(String key, String def, String... replacements) {
        return prefix + get(key, def, replacements);
    }

    public void send(CommandSender sender, String key, String def, String... replacements) {
        sender.sendMessage(getWithPrefix(key, def, replacements));
    }

    public void sendRaw(CommandSender sender, String message) {
        sender.sendMessage(FormatUtils.colorize(message));
    }

    public String getPrefix() {
        return prefix;
    }
}

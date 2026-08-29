package ru.optimizator.server.utils;

import org.bukkit.ChatColor;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Утилиты для форматирования текста, цветов, чисел, памяти и шкал прогресса.
 */
public final class FormatUtils {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private FormatUtils() {
    }

    /**
     * Преобразует цветовые коды (&a, &c и &#RRGGBB) в форматированный текст Bukkit.
     */
    public static String colorize(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        // Поддержка HEX цветов &#RRGGBB
        Matcher matcher = HEX_PATTERN.matcher(text);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String hexCode = matcher.group(1);
            StringBuilder replacement = new StringBuilder("§x");
            for (char c : hexCode.toCharArray()) {
                replacement.append('§').append(c);
            }
            matcher.appendReplacement(buffer, replacement.toString());
        }
        matcher.appendTail(buffer);

        return ChatColor.translateAlternateColorCodes('&', buffer.toString());
    }

    /**
     * Форматирует TPS в цветную строку.
     */
    public static String formatTps(double tps) {
        if (tps >= 19.5) {
            return String.format("§a%.2f", Math.min(20.0, tps));
        } else if (tps >= 17.0) {
            return String.format("§e%.2f", tps);
        } else if (tps >= 14.0) {
            return String.format("§6%.2f", tps);
        } else {
            return String.format("§c%.2f", tps);
        }
    }

    /**
     * Форматирует MSPT (миллисекунды на тик) в цветную строку.
     */
    public static String formatMspt(double mspt) {
        if (mspt <= 35.0) {
            return String.format("§a%.1f", mspt);
        } else if (mspt <= 45.0) {
            return String.format("§e%.1f", mspt);
        } else if (mspt <= 50.0) {
            return String.format("§6%.1f", mspt);
        } else {
            return String.format("§c%.1f", mspt);
        }
    }

    /**
     * Создает красивую цветную шкалу заполнения (прогресс-бар).
     */
    public static String createProgressBar(double current, double max, int totalBars, char symbol, String completedColor, String notCompletedColor) {
        if (max <= 0) max = 1;
        float percent = (float) (current / max);
        if (percent > 1.0f) percent = 1.0f;
        if (percent < 0.0f) percent = 0.0f;

        int progressBars = (int) (totalBars * percent);
        StringBuilder sb = new StringBuilder();
        sb.append(completedColor);
        for (int i = 0; i < progressBars; i++) {
            sb.append(symbol);
        }
        sb.append(notCompletedColor);
        for (int i = 0; i < totalBars - progressBars; i++) {
            sb.append(symbol);
        }
        return sb.toString();
    }

    /**
     * Создает шкалу для RAM с автоматическим цветом.
     */
    public static String createRamBar(long usedMb, long maxMb, int totalBars) {
        double percent = (double) usedMb / (double) Math.max(1, maxMb);
        String filledColor;
        if (percent < 0.65) {
            filledColor = "§a";
        } else if (percent < 0.85) {
            filledColor = "§e";
        } else {
            filledColor = "§c";
        }
        return createProgressBar(usedMb, maxMb, totalBars, '|', filledColor, "§8");
    }

    /**
     * Форматирует миллисекунды аптайма в понятную строку (Xд Yч Zм).
     */
    public static String formatUptime(long uptimeMs) {
        long seconds = uptimeMs / 1000;
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("д ");
        if (hours > 0 || days > 0) sb.append(hours).append("ч ");
        if (minutes > 0 || hours > 0 || days > 0) sb.append(minutes).append("м ");
        sb.append(secs).append("с");
        return sb.toString().trim();
    }
}

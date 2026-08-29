package ru.optimizator.server.utils;

import org.bukkit.ChatColor;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Утилиты для форматирования текста, цветов, чисел, памяти и шкал прогресса.
 */
public final class FormatUtils {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Pattern BRACKET_HEX_PATTERN = Pattern.compile("\\{#([A-Fa-f0-9]{6})}");

    private FormatUtils() {
    }

    /**
     * Преобразует цветовые коды (&a, &c, &#RRGGBB и {#RRGGBB}) в форматированный текст Bukkit.
     */
    public static String colorize(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        // Поддержка HEX {#RRGGBB}
        Matcher bracketMatcher = BRACKET_HEX_PATTERN.matcher(text);
        StringBuffer buffer = new StringBuffer();
        while (bracketMatcher.find()) {
            String hexCode = bracketMatcher.group(1);
            StringBuilder replacement = new StringBuilder("§x");
            for (char c : hexCode.toCharArray()) {
                replacement.append('§').append(c);
            }
            bracketMatcher.appendReplacement(buffer, replacement.toString());
        }
        bracketMatcher.appendTail(buffer);

        // Поддержка HEX &#RRGGBB
        Matcher hexMatcher = HEX_PATTERN.matcher(buffer.toString());
        StringBuffer hexBuffer = new StringBuffer();
        while (hexMatcher.find()) {
            String hexCode = hexMatcher.group(1);
            StringBuilder replacement = new StringBuilder("§x");
            for (char c : hexCode.toCharArray()) {
                replacement.append('§').append(c);
            }
            hexMatcher.appendReplacement(hexBuffer, replacement.toString());
        }
        hexMatcher.appendTail(hexBuffer);

        return ChatColor.translateAlternateColorCodes('&', hexBuffer.toString());
    }

    /**
     * Форматирует TPS в цветную строку.
     */
    public static String formatTps(double tps) {
        if (Double.isNaN(tps) || Double.isInfinite(tps)) {
            return "§a20.00";
        }
        if (tps >= 19.5) {
            return String.format("§a%.2f", Math.min(20.0, tps));
        } else if (tps >= 17.0) {
            return String.format("§e%.2f", tps);
        } else if (tps >= 14.0) {
            return String.format("§6%.2f", tps);
        } else {
            return String.format("§c%.2f", Math.max(0.0, tps));
        }
    }

    /**
     * Форматирует MSPT (миллисекунды на тик) в цветную строку.
     */
    public static String formatMspt(double mspt) {
        if (Double.isNaN(mspt) || Double.isInfinite(mspt)) {
            return "§a20.0";
        }
        if (mspt <= 35.0) {
            return String.format("§a%.1f", Math.max(0.0, mspt));
        } else if (mspt <= 45.0) {
            return String.format("§e%.1f", mspt);
        } else if (mspt <= 50.0) {
            return String.format("§6%.1f", mspt);
        } else {
            return String.format("§c%.1f", mspt);
        }
    }

    /**
     * Создает цветную шкалу заполнения (прогресс-бар).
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
     * Создает шкалу для RAM с автоматическим выбором цвета.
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
     * Форматирует миллисекунды аптайма в строку (Xд Yч Zм Zс).
     */
    public static String formatUptime(long uptimeMs) {
        long seconds = Math.max(0, uptimeMs / 1000);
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

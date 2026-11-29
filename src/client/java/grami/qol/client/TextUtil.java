package grami.qol.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.Optional;
import java.util.function.UnaryOperator;

final class TextUtil {
    private TextUtil() {}

    /** Removes the § colour codes. */
    static String strip(String s) {
        return s == null ? "" : s.replaceAll("(?i)\u00a7[0-9A-FK-OR]", "");
    }

    static int parseRgb(String hex, int def) {
        try {
            String h = hex.trim();
            if (h.startsWith("#")) h = h.substring(1);
            return Integer.parseInt(h, 16) & 0xFFFFFF;
        } catch (Exception e) {
            return def;
        }
    }

    static int argb(String hex, int opacityPct) {
        int a = Math.round(Math.max(0, Math.min(100, opacityPct)) * 255 / 100f);
        return (a << 24) | parseRgb(hex, 0xFFFFFF);
    }

    static String formatDuration(long totalSeconds) {
        long d = totalSeconds / 86400;
        long h = (totalSeconds % 86400) / 3600;
        long m = (totalSeconds % 3600) / 60;
        long s = totalSeconds % 60;
        return d + "d " + h + "h " + m + "m " + s + "s";
    }

    /** Applies a function to the text of every part of a Component, keeping styles, clicks and hovers. */
    static Component map(Component in, UnaryOperator<String> f) {
        MutableComponent out = Component.empty();
        in.visit((style, text) -> {
            out.append(Component.literal(f.apply(text)).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }
}

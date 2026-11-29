package grami.qol.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * Visual presets for the scoreboard, tab list and hotbar. Every style has its own details:
 * Aurora = moving light ribbons, Gemini = sparkle plus a sliding shine, Teal = double border,
 * Amethyst = crystal facets, Sunset = horizon glow, Pill = bubble slots, Glass = specular highlight.
 */
public final class HudStyle {
    private HudStyle() {}

    public static final String[] PRESETS = {
            "Vanilla", "Glass", "Clear", "Minimal", "Aurora", "Gemini", "Teal", "Amethyst", "Pill", "Sunset",
            "PS2 Blue", "Memory Card", "XMB", "Synthwave", "Matrix", "Lava", "Ocean", "Carbon", "Rose", "Island"
    };

    private interface Frac { int at(float f); }

    private record St(int fillTop, int fillBot, Frac border, int radius, boolean shadow, boolean sparkle, int accent) {}

    private static int[] sbHeader = null;
    private static float selX = Float.NaN;
    private static long selNs = 0;

    private static boolean vanilla(String p) { return p == null || p.equals("Vanilla"); }

    private static float time() { return (System.nanoTime() % 1_000_000_000_000L) / 1e9f; }

    private static float wave(float f, float t, float speed) {
        return (float) (Math.sin((f * 1.4f + t * speed) * Math.PI) * 0.5 + 0.5);
    }

    private static int gemini(float x) {
        x = x - (float) Math.floor(x);
        int c1 = 0x4285F4, c2 = 0x9B72CB, c3 = 0xD96570;
        if (x < 1f / 3f) return UiKit.lerp(c1, c2, x * 3f);
        if (x < 2f / 3f) return UiKit.lerp(c2, c3, (x - 1f / 3f) * 3f);
        return UiKit.lerp(c3, c1, (x - 2f / 3f) * 3f);
    }

    private static St style(String p, float a, int h) {
        float t = time();
        switch (p) {
            case "Glass":
                return new St(UiKit.argb(0xFFFFFF, 0.26f * a), UiKit.argb(0xAFC4FF, 0.08f * a),
                        f -> UiKit.argb(0xFFFFFF, (0.60f - 0.42f * f) * a), 3, false, false, 0xFFFFFF);
            case "Clear":
                return new St(UiKit.argb(0x000000, 0.30f * a), UiKit.argb(0x000000, 0.30f * a), null, 0, false, false, 0xFFFFFF);
            case "Minimal":
                return new St(UiKit.argb(0x000000, 0.14f * a), UiKit.argb(0x000000, 0.14f * a), null, 0, false, false, 0xFFFFFF);
            case "Aurora":
                return new St(UiKit.argb(0x0E1020, 0.78f * a), UiKit.argb(0x090A14, 0.78f * a),
                        f -> UiKit.argb(UiKit.lerp(0x7B2FF7, 0x14B8FF, wave(f, t, 0.5f)), a), 4, true, false, 0x14B8FF);
            case "Gemini":
                return new St(UiKit.argb(0x0F1017, 0.82f * a), UiKit.argb(0x0A0B10, 0.82f * a),
                        f -> UiKit.argb(gemini(f * 0.8f + t * 0.12f), a), 5, true, true, 0x9B72CB);
            case "Teal":
                return new St(UiKit.argb(0x0E2A2E, 0.70f * a), UiKit.argb(0x081A1D, 0.70f * a),
                        f -> UiKit.argb(UiKit.lerp(0x4FD1C5, 0x2C7A7B, f), 0.9f * a), 4, true, false, 0x4FD1C5);
            case "Amethyst":
                return new St(UiKit.argb(0x160C26, 0.78f * a), UiKit.argb(0x0E0818, 0.78f * a),
                        f -> UiKit.argb(UiKit.lerp(0x9F7AEA, 0x6B46C1, f), 0.95f * a), 4, true, false, 0x9F7AEA);
            case "Pill":
                return new St(UiKit.argb(0x0B0B12, 0.72f * a), UiKit.argb(0x0B0B12, 0.72f * a),
                        f -> UiKit.argb(0xFFFFFF, 0.13f * a), Math.max(2, Math.min(10, h / 2)), true, false, 0xFFFFFF);
            case "Sunset":
                return new St(UiKit.argb(0x1A0F14, 0.78f * a), UiKit.argb(0x110A0E, 0.78f * a),
                        f -> UiKit.argb(UiKit.lerp(0xFF9A3C, 0xFF4F81, wave(f, t, 0.4f)), a), 4, true, false, 0xFF9A3C);
            case "PS2 Blue":
                return new St(UiKit.argb(0x1A33C0, 0.82f * a), UiKit.argb(0x0A1670, 0.82f * a),
                        f -> UiKit.argb(UiKit.lerp(0xFFFFFF, 0x6F8CFF, f), (0.55f - 0.2f * f) * a), 2, true, false, 0x7B9CFF);
            case "Memory Card":
                return new St(UiKit.argb(0x6B6B72, 0.80f * a), UiKit.argb(0x2F2F34, 0.80f * a),
                        f -> UiKit.argb(0xFFFFFF, (0.40f - 0.20f * f) * a), 3, true, false, 0xFFE24A);
            case "XMB":
                return new St(UiKit.argb(0x05060F, 0.58f * a), UiKit.argb(0x0A1030, 0.58f * a),
                        f -> UiKit.argb(0xFFFFFF, 0.16f * a), 0, false, false, 0xB8C8FF);
            case "Synthwave":
                return new St(UiKit.argb(0x1B0B3A, 0.84f * a), UiKit.argb(0x0E0522, 0.84f * a),
                        f -> UiKit.argb(UiKit.lerp(0x00E5FF, 0xFF2BD6, f), 0.95f * a), 3, true, false, 0xFF2BD6);
            case "Matrix":
                return new St(UiKit.argb(0x021208, 0.82f * a), UiKit.argb(0x010A05, 0.82f * a),
                        f -> UiKit.argb(0x00FF66, (0.75f - 0.35f * f) * a), 0, true, false, 0x00FF66);
            case "Lava":
                return new St(UiKit.argb(0x1F0A06, 0.84f * a), UiKit.argb(0x120503, 0.84f * a),
                        f -> UiKit.argb(UiKit.lerp(0xFF8A1F, 0xFF2A1F, wave(f, t, 0.6f)), a), 3, true, false, 0xFF5A1F);
            case "Ocean":
                return new St(UiKit.argb(0x06233F, 0.80f * a), UiKit.argb(0x031325, 0.80f * a),
                        f -> UiKit.argb(UiKit.lerp(0x3BC9FF, 0x1E6BFF, wave(f, t, 0.35f)), 0.95f * a), 4, true, false, 0x3BC9FF);
            case "Carbon":
                return new St(UiKit.argb(0x131316, 0.92f * a), UiKit.argb(0x0B0B0D, 0.92f * a),
                        f -> UiKit.argb(UiKit.lerp(0xFF8A00, 0x5A3300, f), 0.9f * a), 1, true, false, 0xFF8A00);
            case "Rose":
                return new St(UiKit.argb(0x2A101C, 0.82f * a), UiKit.argb(0x1A0A12, 0.82f * a),
                        f -> UiKit.argb(UiKit.lerp(0xFFB6C9, 0xE07A9B, f), 0.95f * a), 5, true, false, 0xFF9DB8);
            case "Island": {
                IslandTheme.Pal ip = IslandTheme.pal();
                return new St(UiKit.argb(ip.dark(), 0.82f * a), UiKit.argb(ip.darker(), 0.82f * a),
                        f -> UiKit.argb(UiKit.lerp(ip.primary(), ip.light(), wave(f, t, 0.4f)), 0.95f * a), 4, true, false, ip.primary());
            }
            default:
                return null;
        }
    }

    private static final java.util.Map<String, Boolean> KNOWN = new java.util.HashMap<>();
    private static final java.util.Map<String, Integer> ACCENTS = new java.util.HashMap<>();

    private static boolean known(String p) {
        if (vanilla(p)) return false;
        return KNOWN.computeIfAbsent(p, k -> style(k, 1f, 10) != null);
    }

    private static void sparkle(GuiGraphicsExtractor g, int cx, int cy, float a, float t) {
        int c = gemini(t * 0.2f);
        float pulse = 0.65f + 0.35f * (float) Math.sin(t * 2.2f);
        int col = UiKit.argb(c, a * pulse);
        g.fill(cx, cy - 3, cx + 1, cy + 4, col);
        g.fill(cx - 3, cy, cx + 4, cy + 1, col);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, UiKit.argb(0xFFFFFF, 0.9f * a * pulse));
    }

    /** The special details of each style, drawn over the background. */
    private static void decorate(GuiGraphicsExtractor g, String p, int x0, int y0, int x1, int y1, float a, float t, int r) {
        int w = x1 - x0, h = y1 - y0;
        if (w < 8 || h < 6) return;
        switch (p) {
            case "Glass" -> g.fillGradient(x0 + 3, y0 + 1, x1 - 3, y0 + 1 + Math.max(2, h / 3), UiKit.argb(0xFFFFFF, 0.14f * a), UiKit.argb(0xFFFFFF, 0f));
            case "Aurora" -> {
                for (int k = 0; k < 2; k++) {              // swaying light ribbons
                    int by = y0 + Math.round(h * (0.20f + 0.40f * k + 0.10f * (float) Math.sin(t * 0.7f + k * 2.1f)));
                    int bh = Math.max(3, h / 4);
                    int col = k == 0 ? 0x7B2FF7 : 0x14B8FF;
                    g.fillGradient(x0 + 3, by, x1 - 3, by + bh / 2, UiKit.argb(col, 0f), UiKit.argb(col, 0.13f * a));
                    g.fillGradient(x0 + 3, by + bh / 2, x1 - 3, by + bh, UiKit.argb(col, 0.13f * a), UiKit.argb(col, 0f));
                }
                for (int i = 0; i < 5; i++) {              // polvere luminosa
                    float fx = (i * 37 + t * (5 + i)) % w, fy = (i * 17 + t * (3 + i * 0.7f)) % h;
                    g.fill(x0 + (int) fx, y0 + (int) fy, x0 + (int) fx + 1, y0 + (int) fy + 1, UiKit.argb(0xFFFFFF, 0.35f * a));
                }
            }
            case "Gemini" -> {
                int sx = x0 + 4 + (int) ((t * 28f) % (w + 24)) - 12;     // shine sliding along the top edge
                for (int i = 0; i < 6; i++) {
                    int px = sx + i;
                    if (px > x0 + 3 && px < x1 - 3) g.fill(px, y0, px + 1, y0 + 1, UiKit.argb(0xFFFFFF, (0.55f - i * 0.08f) * a));
                }
            }
            case "Teal" -> {
                UiDraw.ring(g, x0 + 2, y0 + 2, x1 - 2, y1 - 2, Math.max(0, r - 1), 1, UiKit.argb(0x4FD1C5, 0.28f * a));
                int d = UiKit.argb(0x4FD1C5, 0.9f * a);
                g.fill(x0 + 3, y0 + 3, x0 + 5, y0 + 5, d);
                g.fill(x1 - 5, y0 + 3, x1 - 3, y0 + 5, d);
                g.fill(x0 + 3, y1 - 5, x0 + 5, y1 - 3, d);
                g.fill(x1 - 5, y1 - 5, x1 - 3, y1 - 3, d);
            }
            case "Amethyst" -> {
                int n = Math.min(10, h / 2);
                for (int i = 0; i < n; i++) {              // sfaccettature triangolari
                    g.fill(x0 + 3, y0 + 3 + i, x0 + 3 + (n - i), y0 + 4 + i, UiKit.argb(0xB794F4, 0.10f * a));
                    g.fill(x1 - 3 - (n - i), y1 - 4 - i, x1 - 3, y1 - 3 - i, UiKit.argb(0x6B46C1, 0.22f * a));
                }
            }
            case "Sunset" -> g.fillGradient(x0 + 2, y1 - Math.max(4, h / 3), x1 - 2, y1 - 1, UiKit.argb(0xFF9A3C, 0f), UiKit.argb(0xFF9A3C, 0.26f * a));
            case "Island" -> IslandTheme.decorate(g, IslandTheme.pal(), x0, y0, x1, y1, a, t);
            case "PS2 Blue" -> {
                g.fillGradient(x0 + 2, y0 + 1, x1 - 2, y0 + 1 + Math.max(3, h / 3), UiKit.argb(0xFFFFFF, 0.20f * a), UiKit.argb(0xFFFFFF, 0f));
                g.enableScissor(x0 + 1, y0 + 1, x1 - 1, y1 - 1);
                for (int i = 0; i < 3; i++) {                 // dark bubbles like in the demo disc menu
                    int rr = 4 + i * 3;
                    int bxp = x0 + (int) ((i * 53 + t * (4 + i * 2)) % Math.max(1, w));
                    int byp = y0 + (int) ((i * 29 + t * 3) % Math.max(1, h));
                    UiDraw.rrect(g, bxp - rr, byp - rr, bxp + rr, byp + rr, rr, UiKit.argb(0x040A40, 0.22f * a));
                }
                g.disableScissor();
            }
            case "Memory Card" -> {
                int sx = x0 + w * 3 / 4, sy = y0 + h / 3;      // spotlight like in the memory card browser
                g.enableScissor(x0 + 1, y0 + 1, x1 - 1, y1 - 1);
                for (int k = 4; k >= 1; k--) {
                    int rr = Math.max(6, Math.min(w, h) / 2) * k / 3;
                    UiDraw.rrect(g, sx - rr, sy - rr, sx + rr, sy + rr, rr, UiKit.argb(0xFFFFFF, 0.05f * a));
                }
                g.disableScissor();
            }
            case "XMB" -> {
                int step = Math.max(2, w / 40);
                for (int k = 0; k < 3; k++) {                  // thin flowing waves, XMB style
                    for (int x = x0 + 3; x < x1 - 3; x += step) {
                        float f = (x - x0) / (float) w;
                        int yy = y0 + (int) (h * (0.35f + 0.15f * k + 0.10f * Math.sin(f * 6.0 + t * (0.8 + k * 0.3) + k)));
                        g.fill(x, yy, x + step, yy + 1, UiKit.argb(0xFFFFFF, (0.14f - k * 0.03f) * a));
                    }
                }
            }
            case "Synthwave" -> {
                g.fillGradient(x0 + 2, y0 + 2, x1 - 2, y0 + Math.max(4, h / 4), UiKit.argb(0x00E5FF, 0.14f * a), UiKit.argb(0x00E5FF, 0f));
                for (int k = 1; k <= 3; k++) {                 // griglia dell'orizzonte
                    int yy = y1 - 2 - k * k * Math.max(1, h / 24);
                    if (yy > y0 + 2) g.fill(x0 + 2, yy, x1 - 2, yy + 1, UiKit.argb(0xFF2BD6, 0.20f * a));
                }
            }
            case "Matrix" -> {
                int cs = Math.max(6, w / 30);
                for (int x = x0 + 4; x < x1 - 4; x += cs) {     // falling characters
                    int col = (x - x0) / cs;
                    int yy = y0 + (int) ((col * 13 + t * (14 + col % 5 * 3)) % Math.max(1, h));
                    g.fill(x, yy, x + 1, Math.min(y1 - 1, yy + 3), UiKit.argb(0x00FF66, 0.40f * a));
                }
            }
            case "Lava" -> {
                g.fillGradient(x0 + 2, y1 - Math.max(5, h / 3), x1 - 2, y1 - 1, UiKit.argb(0xFF4500, 0f), UiKit.argb(0xFF4500, 0.30f * a));
                for (int i = 0; i < 4; i++) {                  // rising sparks
                    int bxp = x0 + 5 + (i * 41) % Math.max(1, w - 10);
                    int byp = y1 - 3 - (int) ((t * (6 + i * 2) + i * 17) % Math.max(1, h));
                    g.fill(bxp, byp, bxp + 2, byp + 2, UiKit.argb(0xFFB347, 0.5f * a));
                }
            }
            case "Ocean" -> {
                g.fillGradient(x0 + 2, y0 + 1, x1 - 2, y0 + Math.max(4, h / 3), UiKit.argb(0x7FDBFF, 0.14f * a), UiKit.argb(0x7FDBFF, 0f));
                int ws = Math.max(2, w / 40);
                for (int x = x0 + 3; x < x1 - 3; x += ws) {      // wave along the top edge
                    int yy = y0 + 4 + (int) (2.0 * Math.sin((x - x0) * 0.25 + t * 2.0));
                    g.fill(x, yy, x + ws, yy + 1, UiKit.argb(0x7FDBFF, 0.35f * a));
                }
            }
            case "Carbon" -> {
                for (int x = x0 + 3; x < x1 - 3; x += Math.max(3, w / 30)) g.fill(x, y0 + 2, x + 1, y1 - 2, UiKit.argb(0xFFFFFF, 0.04f * a));
                g.fill(x0 + 3, y0 + 2, x1 - 3, y0 + 3, UiKit.argb(0xFF8A00, 0.8f * a));
            }
            case "Rose" -> {
                g.fillGradient(x0 + 2, y0 + 1, x1 - 2, y0 + Math.max(4, h / 2), UiKit.argb(0xFFB6C9, 0.14f * a), UiKit.argb(0xFFB6C9, 0f));
                for (int i = 0; i < 3; i++) {
                    int px = x0 + 4 + (int) ((i * 47 + t * 3) % Math.max(1, w - 8));
                    int py = y0 + 4 + (i * 23) % Math.max(1, h - 8);
                    g.fill(px, py, px + 1, py + 1, UiKit.argb(0xFFD6E0, 0.55f * a));
                }
            }
            default -> { }
        }
    }

    private static void panel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, String preset, int opacity, int vanillaColor) {
        float a = Math.max(0, Math.min(100, opacity)) / 100f;
        int h = y1 - y0;
        St s = vanilla(preset) ? null : style(preset, a, h);
        if (s == null) {
            g.fill(x0, y0, x1, y1, vanillaColor);
            return;
        }
        float t = time();
        if (s.shadow) UiDraw.shadow(g, x0, y0, x1, y1, s.radius, a);
        UiDraw.rrectGradient(g, x0, y0, x1, y1, s.radius, s.fillTop, s.fillBot);
        decorate(g, preset, x0, y0, x1, y1, a, t, s.radius);
        if (s.border != null) {
            final int fy0 = y0, fh = Math.max(1, h - 1);
            UiDraw.ring(g, x0, y0, x1, y1, s.radius, 1, y -> s.border.at((y - fy0) / (float) fh));
        }
        if (s.sparkle) sparkle(g, x1 - 8, y0 + 6, a, t);
    }

    private static int accentOf(String p) {
        if ("Island".equals(p)) return IslandTheme.pal().primary();     // changes with the area, so it must not be cached
        return ACCENTS.computeIfAbsent(p, k -> {
            St s = style(k, 1f, 22);
            return s == null ? 0xFFFFFF : s.accent;
        });
    }

    // scoreboard
    public static void scoreboard(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color, boolean header) {
        SbConfig c = SbConfig.INSTANCE;
        if (!known(c.sbPreset)) {
            g.fill(x0, y0, x1, y1, color);
            return;
        }
        if (header) {
            sbHeader = new int[]{x0, y0, x1, y1};
            return;
        }
        int ux0 = x0, uy0 = y0, ux1 = x1;
        if (sbHeader != null) {
            ux0 = Math.min(x0, sbHeader[0]);
            uy0 = Math.min(y0, sbHeader[1]);
            ux1 = Math.max(x1, sbHeader[2]);
        }
        sbHeader = null;
        panel(g, ux0, uy0, ux1, y1, c.sbPreset, c.sbOpacity, color);
    }

    // tab list
    public static void tab(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
        SbConfig c = SbConfig.INSTANCE;
        String p = c.tabPreset;
        if (!known(p)) {
            g.fill(x0, y0, x1, y1, color);
            return;
        }
        boolean row = (y1 - y0) == 8 && color != Integer.MIN_VALUE;
        if (!row) {
            panel(g, x0, y0, x1, y1, p, c.tabOpacity, color);
            return;
        }
        float a = Math.max(0, Math.min(100, c.tabOpacity)) / 100f;
        switch (p) {
            case "Glass" -> g.fill(x0, y0, x1, y1, UiKit.argb(0xFFFFFF, 0.07f * a));
            case "Clear" -> g.fill(x0, y0, x1, y1, UiKit.argb(0x000000, 0.10f * a));
            case "Minimal" -> { }
            case "Pill" -> g.fill(x0, y0, x1, y1, UiKit.argb(0xFFFFFF, 0.06f * a));
            default -> g.fill(x0, y0, x1, y1, UiKit.argb(accentOf(p), 0.09f * a));
        }
    }

    // hotbar
    public static void hotbarBackground(GuiGraphicsExtractor g, RenderPipeline pipe, Identifier id, int x, int y, int w, int h) {
        SbConfig c = SbConfig.INSTANCE;
        if (!known(c.hotbarPreset)) {
            g.blitSprite(pipe, id, x, y, w, h);
            return;
        }
        panel(g, x, y, x + w, y + h, c.hotbarPreset, c.hotbarOpacity, 0);
        float a = Math.max(0, Math.min(100, c.hotbarOpacity)) / 100f;
        if (w == 182 && c.hotbarPreset.equals("Pill")) {            // every slot is a bubble
            for (int i = 0; i < 9; i++) {
                int cx = x + 11 + i * 20, cy = y + h / 2;
                UiDraw.rrect(g, cx - 8, cy - 8, cx + 8, cy + 8, 8, UiKit.argb(0xFFFFFF, 0.07f * a));
            }
        }
        if (w == 182 && c.hotbarNumbers) {
            var font = Minecraft.getInstance().font;
            int col = UiKit.argb(0xFFFFFF, 0.55f);
            for (int i = 0; i < 9; i++) g.text(font, String.valueOf(i + 1), x + 6 + i * 20, y - 9, col, true);
        }
    }

    public static void hotbarSelection(GuiGraphicsExtractor g, RenderPipeline pipe, Identifier id, int x, int y, int w, int h) {
        SbConfig c = SbConfig.INSTANCE;
        String p = c.hotbarPreset;
        if (!known(p)) {
            g.blitSprite(pipe, id, x, y, w, h);
            return;
        }
        long now = System.nanoTime();
        float dt = selNs == 0 ? 0.016f : Math.min(0.1f, (now - selNs) / 1e9f);
        selNs = now;
        if (c.hotbarSlide) {                                         // the selection slides from one slot to the next
            if (Float.isNaN(selX) || Math.abs(x - selX) > 120f) selX = x;
            else selX += (x - selX) * (1f - (float) Math.exp(-dt * 16f));
            x = Math.round(selX);
        } else {
            selX = x;
        }
        float a = Math.max(0, Math.min(100, c.hotbarOpacity)) / 100f;
        float t = time();
        int ac = accentOf(p);
        if (p.equals("Pill")) {                                      // circular ring with a glow
            int cx = x + w / 2, cy = y + h / 2;
            UiDraw.rrect(g, cx - 12, cy - 12, cx + 12, cy + 12, 12, UiKit.argb(0xFFFFFF, 0.08f * a));
            UiDraw.rrect(g, cx - 9, cy - 9, cx + 9, cy + 9, 9, UiKit.argb(0xFFFFFF, 0.20f * a));
            UiDraw.ring(g, cx - 10, cy - 10, cx + 10, cy + 10, 10, 1, UiKit.argb(0xFFFFFF, 0.85f * a));
            return;
        }
        if (p.equals("Gemini")) {
            ac = gemini(t * 0.25f);
        }
        boolean pale = p.equals("Glass") || p.equals("Clear") || p.equals("Minimal");
        if (pale) {
            UiDraw.rrect(g, x + 2, y + 2, x + w - 2, y + h - 2, 4, UiKit.argb(0xFFFFFF, 0.22f * a));
            UiDraw.ring(g, x + 1, y + 1, x + w - 1, y + h - 1, 5, 1, UiKit.argb(0xFFFFFF, 0.75f * a));
        } else {
            for (int k = 3; k >= 1; k--) {                           // alone morbido
                UiDraw.rrect(g, x + 1 - k, y + 1 - k, x + w - 1 + k, y + h - 1 + k, 5 + k, UiKit.argb(ac, 0.07f * a * (4 - k)));
            }
            UiDraw.rrect(g, x + 1, y + 1, x + w - 1, y + h - 1, 5, UiKit.argb(UiKit.lerp(ac, 0x000000, 0.25f), 0.88f * a));
            UiDraw.ring(g, x + 1, y + 1, x + w - 1, y + h - 1, 5, 1, UiKit.argb(UiKit.lerp(ac, 0xFFFFFF, 0.45f), a));
        }
    }

    public static void hotbarOffhand(GuiGraphicsExtractor g, RenderPipeline pipe, Identifier id, int x, int y, int w, int h) {
        SbConfig c = SbConfig.INSTANCE;
        if (!known(c.hotbarPreset)) {
            g.blitSprite(pipe, id, x, y, w, h);
            return;
        }
        panel(g, x, y, x + w, y + h, c.hotbarPreset, c.hotbarOpacity, 0);
    }
}

package grami.qol.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class CrosshairRenderer {
    public static final String[] SHAPES = {"CROSS", "T", "DOT", "CIRCLE", "X", "SQUARE"};

    public static void register() {
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (graphics, deltaTracker) -> {
            if (!SbConfig.INSTANCE.crosshairEnabled) {
                original.extractRenderState(graphics, deltaTracker);
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.gui.hud.isHidden()) return;
            drawAt(graphics, mc.getWindow().getGuiScaledWidth() / 2, mc.getWindow().getGuiScaledHeight() / 2, 1);
        });
    }

    private static void rect(boolean[][] m, int ext, int x1, int y1, int x2, int y2) {
        for (int y = y1; y <= y2; y++) {
            for (int x = x1; x <= x2; x++) {
                int ix = x + ext, iy = y + ext;
                if (ix >= 0 && iy >= 0 && iy < m.length && ix < m.length) m[iy][ix] = true;
            }
        }
    }

    /**
     * Draws the crosshair at (cx, cy). A scale above 1 is used for the enlarged preview.
     * The crosshair is first built as a grid of cells and then drawn once per cell,
     * so with opacity below 100% there are no darker overlaps (the "dot" in the middle).
     */
    public static void drawAt(GuiGraphicsExtractor g, int cx, int cy, int scale) {
        SbConfig c = SbConfig.INSTANCE;
        int s = Math.max(1, scale);
        int size = Math.max(1, c.crosshairSize);
        int gap = Math.max(0, c.crosshairGap);
        int t = Math.max(1, c.crosshairThickness);
        int ow = Math.max(1, c.crosshairOutlineWidth);
        int lo = t / 2;
        int hi = t - lo - 1;                 // cell 0 is included in [-lo, hi]
        int ext = size + gap + t + ow + 3;
        int dim = ext * 2 + 1;
        boolean[][] fill = new boolean[dim][dim];

        String shape = c.crosshairShape == null ? "CROSS" : c.crosshairShape;
        switch (shape) {
            case "DOT" -> {
                int d = Math.max(1, size / 2);
                rect(fill, ext, -d / 2, -d / 2, -d / 2 + d - 1, -d / 2 + d - 1);
            }
            case "CIRCLE" -> {
                int rad = size + gap;
                for (int deg = 0; deg < 360; deg += 2) {
                    double a = Math.toRadians(deg);
                    int px = (int) Math.round(Math.cos(a) * rad);
                    int py = (int) Math.round(Math.sin(a) * rad);
                    rect(fill, ext, px - lo, py - lo, px + hi, py + hi);
                }
            }
            case "T" -> {
                rect(fill, ext, -(gap + size), -lo, -(gap + 1), hi);   // sinistra
                rect(fill, ext, gap + 1, -lo, gap + size, hi);         // destra
                rect(fill, ext, -lo, gap + 1, hi, gap + size);         // giu'
            }
            case "X" -> {
                for (int i = gap + 1; i <= gap + size; i++) {
                    rect(fill, ext, i - lo, i - lo, i + hi, i + hi);
                    rect(fill, ext, -i - lo, i - lo, -i + hi, i + hi);
                    rect(fill, ext, i - lo, -i - lo, i + hi, -i + hi);
                    rect(fill, ext, -i - lo, -i - lo, -i + hi, -i + hi);
                }
            }
            case "SQUARE" -> {
                int half = size + gap;
                rect(fill, ext, -half, -half, half, -half + t - 1);
                rect(fill, ext, -half, half - t + 1, half, half);
                rect(fill, ext, -half, -half, -half + t - 1, half);
                rect(fill, ext, half - t + 1, -half, half, half);
            }
            default -> { // CROSS
                rect(fill, ext, -(gap + size), -lo, -(gap + 1), hi);
                rect(fill, ext, gap + 1, -lo, gap + size, hi);
                rect(fill, ext, -lo, -(gap + size), hi, -(gap + 1));
                rect(fill, ext, -lo, gap + 1, hi, gap + size);
            }
        }
        if (c.crosshairCenterDot) rect(fill, ext, -lo, -lo, hi, hi);

        // contorno: celle vicine a quelle piene (mai sovrapposto al riempimento)
        boolean[][] outline = new boolean[dim][dim];
        if (c.crosshairOutline) {
            for (int y = 0; y < dim; y++) {
                for (int x = 0; x < dim; x++) {
                    if (!fill[y][x]) continue;
                    for (int dy = -ow; dy <= ow; dy++) {
                        for (int dx = -ow; dx <= ow; dx++) {
                            int ny = y + dy, nx = x + dx;
                            if (ny < 0 || nx < 0 || ny >= dim || nx >= dim || fill[ny][nx]) continue;
                            int rx = nx - ext, ry = ny - ext;
                            // no outline in the empty centre (that is what looked like a dot)
                            if (!c.crosshairCenterDot && Math.abs(rx) <= gap && Math.abs(ry) <= gap) continue;
                            outline[ny][nx] = true;
                        }
                    }
                }
            }
        }

        int color = TextUtil.argb(c.crosshairColor, c.crosshairOpacity);
        int black = color & 0xFF000000;
        for (int y = 0; y < dim; y++) {
            int x = 0;
            while (x < dim) {
                int type = fill[y][x] ? 2 : (outline[y][x] ? 1 : 0);
                if (type == 0) { x++; continue; }
                int x2 = x;
                while (x2 + 1 < dim && (fill[y][x2 + 1] ? 2 : (outline[y][x2 + 1] ? 1 : 0)) == type) x2++;
                int px1 = cx + (x - ext) * s;
                int px2 = cx + (x2 - ext + 1) * s;
                int py1 = cy + (y - ext) * s;
                g.fill(px1, py1, px2, py1 + s, type == 2 ? color : black);
                x = x2 + 1;
            }
        }
    }
}

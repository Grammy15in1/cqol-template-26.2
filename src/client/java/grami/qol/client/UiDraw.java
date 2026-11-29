package grami.qol.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.function.IntUnaryOperator;

/** Rounded shapes, gradients, borders and soft shadows, all built from fill() calls. */
final class UiDraw {
    private UiDraw() {}

    static int lerpArgb(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = Math.round(((a >>> 24) & 0xFF) * (1 - t) + ((b >>> 24) & 0xFF) * t);
        int rr = Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int gg = Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bb = Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return (aa << 24) | (rr << 16) | (gg << 8) | bb;
    }

    private static int inset(int r, int i) {
        double d = r - i - 0.5;
        return (int) Math.round(r - Math.sqrt(Math.max(0, (double) r * r - d * d)));
    }

    private static int rowInset(int r, int i, int h) {
        if (r <= 0) return 0;
        if (i < r) return inset(r, i);
        if (i >= h - r) return inset(r, h - 1 - i);
        return 0;
    }

    static void rrect(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int r, int argb) {
        if ((argb >>> 24) == 0 || x1 <= x0 || y1 <= y0) return;
        int w = x1 - x0, h = y1 - y0;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) {
            g.fill(x0, y0, x1, y1, argb);
            return;
        }
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            g.fill(x0 + in, y0 + i, x1 - in, y0 + i + 1, argb);
            g.fill(x0 + in, y1 - 1 - i, x1 - in, y1 - i, argb);
        }
        if (y1 - r > y0 + r) g.fill(x0, y0 + r, x1, y1 - r, argb);
    }

    static void rrectGradient(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int r, int top, int bottom) {
        if (x1 <= x0 || y1 <= y0) return;
        if (top == bottom) {
            rrect(g, x0, y0, x1, y1, r, top);
            return;
        }
        int h = y1 - y0;
        r = Math.max(0, Math.min(r, Math.min(x1 - x0, h) / 2));
        float hm = Math.max(1, h - 1);
        for (int i = 0; i < r; i++) {                       // only the corners are drawn row by row
            int in = inset(r, i);
            g.fill(x0 + in, y0 + i, x1 - in, y0 + i + 1, lerpArgb(top, bottom, i / hm));
            int j = h - 1 - i;
            g.fill(x0 + in, y0 + j, x1 - in, y0 + j + 1, lerpArgb(top, bottom, j / hm));
        }
        if (h - 2 * r > 0) {                                // the middle part is a single call
            g.fillGradient(x0, y0 + r, x1, y1 - r, lerpArgb(top, bottom, r / hm), lerpArgb(top, bottom, (h - r) / hm));
        }
    }

    /** Rounded border; the colour may change along the height (gradients, animations). Uses few calls. */
    static void ring(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int r, int thick, IntUnaryOperator colorAtRow) {
        if (x1 <= x0 || y1 <= y0) return;
        int h = y1 - y0;
        r = Math.max(0, Math.min(r, Math.min(x1 - x0, h) / 2));
        int ri = Math.max(0, r - thick);
        int edge = Math.min(Math.max(r, thick), h / 2);
        for (int i = 0; i < edge; i++) {
            ringRow(g, x0, x1, y0 + i, i, h, r, ri, thick, colorAtRow.applyAsInt(y0 + i));
            int j = h - 1 - i;
            ringRow(g, x0, x1, y0 + j, j, h, r, ri, thick, colorAtRow.applyAsInt(y0 + j));
        }
        int ya = y0 + edge, yb = y1 - edge;
        if (yb > ya) {                                      // lati dritti: due barre sfumate
            int ca = colorAtRow.applyAsInt(ya), cb = colorAtRow.applyAsInt(yb - 1);
            g.fillGradient(x0, ya, x0 + thick, yb, ca, cb);
            g.fillGradient(x1 - thick, ya, x1, yb, ca, cb);
        }
    }

    private static void ringRow(GuiGraphicsExtractor g, int x0, int x1, int y, int i, int h, int r, int ri, int thick, int col) {
        if ((col >>> 24) == 0) return;
        int oi = rowInset(r, i, h);
        if (i < thick || i >= h - thick) {
            g.fill(x0 + oi, y, x1 - oi, y + 1, col);
            return;
        }
        int ii = rowInset(ri, i - thick, h - 2 * thick);
        int lx1 = x0 + thick + ii, rx0 = x1 - thick - ii;
        if (lx1 > x0 + oi) g.fill(x0 + oi, y, lx1, y + 1, col);
        if (x1 - oi > rx0) g.fill(rx0, y, x1 - oi, y + 1, col);
    }

    static void ring(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int r, int thick, int argb) {
        ring(g, x0, y0, x1, y1, r, thick, y -> argb);
    }

    /** Filled circle drawn in bands: about 12 calls instead of hundreds. */
    static void disc(GuiGraphicsExtractor g, int cx, int cy, int r, int argb) {
        if ((argb >>> 24) == 0 || r <= 0) return;
        int band = Math.max(1, r / 6);
        for (int dy = -r; dy < r; dy += band) {
            double yc = dy + band / 2.0;
            int half = (int) Math.round(Math.sqrt(Math.max(0, (double) r * r - yc * yc)));
            g.fill(cx - half, cy + dy, cx + half, cy + Math.min(dy + band, r), argb);
        }
    }

    /** Ombra morbida dietro un pannello. */
    static void shadow(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int r, float strength) {
        for (int k = 4; k >= 1; k--) {
            rrect(g, x0 - k, y0 - k + 2, x1 + k, y1 + k + 2, r + k, UiKit.argb(0x000000, strength * 0.055f * (5 - k)));
        }
    }
}

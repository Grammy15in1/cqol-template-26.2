package grami.qol.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Pezzi grafici in stile PS2 condivisi dalle schermate secondarie (editor mirino, view model, prompt, ecc.). */
final class Ps2Ui {
    private Ps2Ui() {}

    private static String fName = "?";
    private static FontDescription fDesc = null;

    static Component styled(String s) {
        String name = SbConfig.INSTANCE.menuFont;
        if (!java.util.Objects.equals(name, fName)) {
            fName = name;
            fDesc = FontSwap.descFor(name);
        }
        MutableComponent c = Component.literal(s);
        return fDesc == null ? c : c.withStyle(Style.EMPTY.withFont(fDesc));
    }

    static int width(Font font, String s) { return font.width(styled(s)); }

    static void text(GuiGraphicsExtractor g, Font font, String s, int x, int y, int argb, boolean shadow) {
        g.text(font, styled(s), x, y, argb, shadow);
    }

    static int titleRgb() { return switch (Theme.id()) { case 0 -> 0x06506E; case 1 -> 0xFFFFFF; default -> 0x7FD8FF; }; }

    /** Full-screen background (kept light: few draw calls). */
    static void backdrop(GuiGraphicsExtractor g, int W, int H, float t, float open) {
        int id = Theme.id();
        if (id == 0) {
            g.fillGradient(0, 0, W, H * 55 / 100, UiKit.argb(0x3FDDF6, open), UiKit.argb(0x16B0E2, open));
            g.fillGradient(0, H * 55 / 100, W, H, UiKit.argb(0x16B0E2, open), UiKit.argb(0x0A5CA8, open));
            for (int i = 0; i < 10; i++) {
                float x = (i * 97) % W + (float) Math.sin(t * 0.8 + i) * 12f;
                float y = H - ((t * (18 + i % 5 * 6) + i * 61) % (H + 40));
                int r = 3 + i % 4 * 2;
                UiDraw.disc(g, (int) x, (int) y, r, UiKit.argb(0xFFFFFF, 0.28f * open));
            }
        } else if (id == 1) {
            g.fillGradient(0, 0, W, H / 2, UiKit.argb(0x0C1A8E, open), UiKit.argb(0x1B3FD0, open));
            g.fillGradient(0, H / 2, W, H, UiKit.argb(0x1B3FD0, open), UiKit.argb(0x0A1570, open));
            for (int i = 0; i < 5; i++) {
                int x = (int) ((i * 211 + t * (4 + i)) % (W + 120)) - 60;
                int y = (i * 137) % Math.max(1, H);
                UiDraw.disc(g, x, y, 30 + i * 9, UiKit.argb(0x040A40, 0.28f * open));
            }
        } else {
            g.fillGradient(0, 0, W, H, UiKit.argb(0x04050C, open), UiKit.argb(0x0B0E1E, open));
        }
    }

    /** Pannello principale: vetro lucido (Aqua Aero), blu (Demo Disc) o scuro (BIOS). */
    static void panel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        int id = Theme.id();
        int r = Theme.cardR();
        UiDraw.shadow(g, x0, y0, x1, y1, r, Theme.shadow());
        if (id == 0) {
            UiDraw.rrectGradient(g, x0, y0, x1, y1, r, UiKit.argb(0xFFFFFF, 0.93f), UiKit.argb(0xCFF3FF, 0.90f));
            UiDraw.ring(g, x0, y0, x1, y1, r, 1, UiKit.argb(0xFFFFFF, 0.95f));
            g.fillGradient(x0 + 3, y0 + 1, x1 - 3, y0 + Math.max(4, (y1 - y0) / 8), UiKit.argb(0xFFFFFF, 0.55f), UiKit.argb(0xFFFFFF, 0f));
        } else if (id == 1) {
            UiDraw.rrectGradient(g, x0, y0, x1, y1, r, UiKit.argb(0x2438B8, 0.92f), UiKit.argb(0x0F1C78, 0.92f));
            UiDraw.ring(g, x0, y0, x1, y1, r, 1, UiKit.argb(0xFFFFFF, 0.5f));
        } else {
            UiDraw.rrectGradient(g, x0, y0, x1, y1, r, UiKit.argb(0x10131E, 0.93f), UiKit.argb(0x080A12, 0.93f));
            UiDraw.ring(g, x0, y0, x1, y1, r, 1, UiKit.argb(0x7FD8FF, 0.5f));
        }
    }

    /** Pill-shaped title bar, inside (or above) a panel. */
    static void titleBar(GuiGraphicsExtractor g, Font font, int x0, int y0, int x1, int h, String title, float open) {
        int id = Theme.id();
        if (id == 0) {
            UiDraw.rrectGradient(g, x0 + 3, y0 + 3, x1 - 3, y0 + h, h / 2, UiKit.argb(0xC8F8FF, open), UiKit.argb(0x2AB4E6, open));
            g.fillGradient(x0 + 8, y0 + 4, x1 - 8, y0 + 3 + h / 2, UiKit.argb(0xFFFFFF, 0.5f * open), UiKit.argb(0xFFFFFF, 0.05f * open));
        } else if (id == 1) {
            UiKit.gradientH(g, x0 + 3, y0 + 3, x1 - x0 - 6, h - 3, 0x2630C8, 0xE0182C, open);
        } else {
            UiDraw.rrectGradient(g, x0 + 3, y0 + 3, x1 - 3, y0 + h, h / 2, UiKit.argb(0x1A2238, open), UiKit.argb(0x0E1424, open));
        }
        int w = width(font, title);
        text(g, font, title, x0 + (x1 - x0 - w) / 2, y0 + 3 + (h - 9) / 2, UiKit.argb(titleRgb(), open), id != 0);
    }

    /** Bottone a pillola cliccabile. */
    static void button(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, boolean hover) {
        int id = Theme.id();
        if (id == 0) {
            UiDraw.rrectGradient(g, x, y, x + w, y + h, h / 2,
                    UiKit.argb(hover ? 0xFFF9B0 : 0xFFFFFF, 0.95f), UiKit.argb(hover ? 0xFFD21F : 0x7FE3FF, 0.9f));
            UiDraw.ring(g, x, y, x + w, y + h, h / 2, 1, UiKit.argb(0xFFFFFF, 0.95f));
        } else if (id == 1) {
            UiDraw.rrectGradient(g, x, y, x + w, y + h, h / 2,
                    UiKit.argb(hover ? 0x7088FF : 0x4A63E8, 0.95f), UiKit.argb(hover ? 0x3048D0 : 0x1F34B0, 0.95f));
            UiDraw.ring(g, x, y, x + w, y + h, h / 2, 1, UiKit.argb(0xFFFFFF, 0.6f));
        } else {
            UiDraw.rrectGradient(g, x, y, x + w, y + h, h / 2, UiKit.argb(hover ? 0x24324F : 0x141B2C, 0.95f), UiKit.argb(0x0A0E18, 0.95f));
            UiDraw.ring(g, x, y, x + w, y + h, h / 2, 1, UiKit.argb(0x7FD8FF, hover ? 0.9f : 0.5f));
        }
        int tw = width(font, label);
        text(g, font, label, x + (w - tw) / 2, y + (h - 9) / 2, UiKit.argb(id == 0 ? 0x053B55 : 0xFFFFFF, 1f), id != 0);
    }
}

package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Big slider editor: animated, draggable, with -10 / -1 / Reset / +1 / +10 / Type buttons. */
final class SliderPopup {
    private SliderPopup() {}

    private static final int PW = 300, PH = 118, BW = 40, BG = 6;
    private static final String[] LABELS = {"-10", "-1", "Reset", "+1", "+10", "Type"};

    private static Setting target = null;
    private static float anim = 0f;
    private static boolean closing = false, dragging = false, lastShift = false;
    private static double dragStartX = 0;
    private static int dragStartVal = 0;
    private static int px, py, tx1, tx2, ty, bx0, by;

    static boolean isOpen() { return target != null; }

    static void open(Setting s) {
        target = s;
        anim = 0f;
        closing = false;
        dragging = false;
        UiSounds.expand(true);
    }

    static void close() {
        if (target != null && !closing) {
            closing = true;
            dragging = false;
            UiSounds.expand(false);
        }
    }

    private static void layout(int sw, int sh, float e) {
        px = (sw - PW) / 2;
        py = (sh - PH) / 2 + Math.round((1f - e) * 26f);
        tx1 = px + 20;
        tx2 = px + PW - 20;
        ty = py + 50;
        by = py + PH - 26;
        bx0 = px + (PW - (6 * BW + 5 * BG)) / 2;
    }

    private static void setFromMouse(double mx) {
        double f = Math.max(0, Math.min(1, (mx - tx1) / (double) (tx2 - tx1)));
        SettingUi.setClamped(target, target.min + (int) Math.round(f * (target.max - target.min)));
    }

    private static void drag(double mx) {
        boolean shift = UiKit.shiftDown();
        int cur = target.getI.getAsInt();
        if (shift != lastShift) {
            lastShift = shift;
            dragStartX = mx;
            dragStartVal = cur;
        }
        if (shift) {
            double range = target.max - target.min;
            SettingUi.setClamped(target, (int) Math.round(dragStartVal + (mx - dragStartX) / (double) (tx2 - tx1) * range * 0.1));
        } else {
            setFromMouse(mx);
        }
    }

    static void draw(GuiGraphicsExtractor g, Font font, int sw, int sh, int mx, int my, float dt, int accent, boolean leftDown) {
        if (target == null) return;
        anim += ((closing ? 0f : 1f) - anim) * Math.min(1f, dt * 14f);
        if (closing && anim < 0.03f) {
            target = null;
            return;
        }
        float e = UiKit.ease(anim);
        layout(sw, sh, e);
        if (dragging && !closing) {
            if (leftDown) drag(mx);
            else dragging = false;
        }

        g.fill(0, 0, sw, sh, UiKit.argb(Theme.light() ? 0xFFFFFF : 0x000000, 0.45f * e));
        UiDraw.shadow(g, px, py, px + PW, py + PH, 6, e * Theme.shadow());
        UiDraw.rrect(g, px - 1, py - 1, px + PW + 1, py + PH + 1, 7, UiKit.argb(accent, e));
        UiDraw.rrect(g, px, py, px + PW, py + PH, 6, UiKit.argb(Theme.bg(), 0.98f * e));

        int v = target.getI.getAsInt();
        float f = (v - target.min) / (float) Math.max(1, target.max - target.min);
        Ps2Ui.text(g, font, target.name.trim(), px + 14, py + 11, UiKit.argb(Theme.text(), e), false);
        String val = String.valueOf(v);
        int vw = Ps2Ui.width(font, val) + 16;
        UiDraw.rrect(g, px + PW - 14 - vw, py + 6, px + PW - 14, py + 22, 6, UiKit.argb(accent, 0.9f * e));
        Ps2Ui.text(g, font, val, px + PW - 14 - vw + 8, py + 10, UiKit.argb(0xFFFFFF, e), false);

        boolean overTrack = mx >= tx1 - 8 && mx <= tx2 + 8 && my >= ty - 14 && my <= ty + 26;
        int th = (dragging || overTrack) ? 10 : 8;
        UiDraw.rrect(g, tx1, ty, tx2, ty + th, th / 2, UiKit.argb(Theme.track(), e));
        int kx = tx1 + Math.round((tx2 - tx1) * f);
        if (kx - tx1 > 1) UiDraw.rrect(g, tx1, ty, kx, ty + th, th / 2, UiKit.argb(accent, e));
        for (int i = 0; i <= 10; i++) {
            int x = tx1 + (tx2 - tx1) * i / 10;
            g.fill(x, ty + th + 3, x + 1, ty + th + (i % 5 == 0 ? 9 : 6), UiKit.argb(Theme.dim(), 0.5f * e));
        }
        int ks = dragging ? 16 : 13;
        UiDraw.rrect(g, kx - ks / 2 - 1, ty + th / 2 - ks / 2 - 1, kx + ks / 2 + 2, ty + th / 2 + ks / 2 + 2, ks / 2 + 1, UiKit.argb(0x000000, 0.25f * e));
        UiDraw.rrect(g, kx - ks / 2, ty + th / 2 - ks / 2, kx + ks / 2 + 1, ty + th / 2 + ks / 2 + 1, ks / 2, UiKit.argb(0xFFFFFF, e));
        Ps2Ui.text(g, font, String.valueOf(target.min), tx1, ty + th + 12, UiKit.argb(Theme.dim(), e), false);
        String mxs = String.valueOf(target.max);
        Ps2Ui.text(g, font, mxs, tx2 - Ps2Ui.width(font, mxs), ty + th + 12, UiKit.argb(Theme.dim(), e), false);

        for (int i = 0; i < LABELS.length; i++) {
            int x = bx0 + i * (BW + BG);
            boolean hov = mx >= x && mx < x + BW && my >= by && my < by + 16;
            UiDraw.rrect(g, x, by, x + BW, by + 16, 5, UiKit.argb(hov ? UiKit.lerp(Theme.track(), accent, 0.5f) : Theme.track(), e));
            Ps2Ui.text(g, font, LABELS[i], x + (BW - Ps2Ui.width(font, LABELS[i])) / 2, by + 4,
                    UiKit.argb(hov && !Theme.light() ? 0xFFFFFF : Theme.text(), e), false);
        }
    }

    static boolean mouseClicked(double mx, double my, int btn) {
        if (target == null) return false;
        if (closing) return true;
        boolean inside = mx >= px && mx < px + PW && my >= py && my < py + PH;
        if (!inside) {
            close();
            return true;
        }
        if (btn != 0) return true;
        int cur = target.getI.getAsInt();
        for (int i = 0; i < LABELS.length; i++) {
            int x = bx0 + i * (BW + BG);
            if (mx >= x && mx < x + BW && my >= by && my < by + 16) {
                switch (i) {
                    case 0 -> SettingUi.setClamped(target, cur - 10);
                    case 1 -> SettingUi.setClamped(target, cur - 1);
                    case 2 -> {
                        target.reset();
                        UiSounds.click(false);
                    }
                    case 3 -> SettingUi.setClamped(target, cur + 1);
                    case 4 -> SettingUi.setClamped(target, cur + 10);
                    default -> {
                        Minecraft mc = Minecraft.getInstance();
                        Setting s = target;
                        target = null;
                        mc.gui.setScreen(new TextPromptScreen(mc.gui.screen(), s.name.trim() + " (" + s.min + " - " + s.max + ")",
                                String.valueOf(s.getI.getAsInt()), t -> {
                                    try {
                                        SettingUi.setClamped(s, Integer.parseInt(t.trim()));
                                    } catch (NumberFormatException ignored) {
                                    }
                                }));
                    }
                }
                return true;
            }
        }
        if (my >= ty - 14 && my <= ty + 26 && mx >= tx1 - 8 && mx <= tx2 + 8) {
            dragging = true;
            lastShift = UiKit.shiftDown();
            dragStartX = mx;
            dragStartVal = cur;
            if (!lastShift) setFromMouse(mx);
        }
        return true;
    }

    static void scroll(double dy) {
        if (target == null) return;
        int step = UiKit.shiftDown() ? 10 : 1;
        SettingUi.setClamped(target, target.getI.getAsInt() + (dy > 0 ? step : -step));
    }
}

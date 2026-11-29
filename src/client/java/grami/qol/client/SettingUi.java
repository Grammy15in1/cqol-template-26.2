package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Drawing and input shared by every settings row (main menu and the editors). */
final class SettingUi {
    private SettingUi() {}

    static int height(Setting s) {
        return s.type == Setting.Type.SLIDER ? 14 + Math.round(10 * UiKit.ease(s.hover)) : 14;
    }

    static void update(Setting s, boolean hovered, float dt) {
        float target = (hovered || s.dragging) ? 1f : 0f;
        s.hover += (target - s.hover) * Math.min(1f, dt * 14f);
        if (s.type == Setting.Type.TOGGLE) {
            float t = s.getB.getAsBoolean() ? 1f : 0f;
            if (s.toggleAnim < 0f) s.toggleAnim = t;
            else s.toggleAnim += (t - s.toggleAnim) * Math.min(1f, dt * 16f);
        }
    }

    static void draw(GuiGraphicsExtractor g, Font font, Setting s, int x, int y, int w, int h, float alpha, int accent) {
        float hv = UiKit.ease(s.hover);
        g.fill(x, y, x + w, y + h, UiKit.argb(UiKit.lerp(Theme.settingBg(), Theme.settingHover(), hv), 0.92f * alpha));
        int textCol = UiKit.argb(UiKit.lerp(Theme.dim(), Theme.text(), hv), alpha);

        switch (s.type) {
            case TOGGLE -> {
                Ps2Ui.text(g, font, s.name, x + 6, y + 3, textCol, false);
                int pw = 20, ph = 10;
                int px = x + w - pw - 6, py = y + (h - ph) / 2;
                float a = Math.max(0f, s.toggleAnim);
                UiDraw.rrect(g, px, py, px + pw, py + ph, 5, UiKit.argb(UiKit.lerp(Theme.track(), accent, a), alpha));
                int kx = px + 1 + Math.round((pw - 2 - 8) * a);
                UiDraw.rrect(g, kx, py + 1, kx + 8, py + 9, 4, UiKit.argb(0xFFFFFF, alpha));
            }
            case SLIDER -> {
                int v = s.getI.getAsInt();
                float f = (v - s.min) / (float) Math.max(1, s.max - s.min);
                int fw = Math.round((w - 4) * f);
                if (fw > 1) UiDraw.rrect(g, x + 2, y + 1, x + 2 + fw, y + h - 1, 2, UiKit.argb(accent, 0.26f * (1f - hv) * alpha));
                Ps2Ui.text(g, font, s.name, x + 6, y + 3, textCol, false);
                String val = String.valueOf(v);
                Ps2Ui.text(g, font, val, x + w - 6 - Ps2Ui.width(font, val), y + 3,
                        UiKit.argb(s.dragging ? accent : Theme.text(), alpha), false);
                if (hv > 0.04f) {
                    int tx1 = x + 6, tx2 = x + w - 6;
                    int th = 3 + Math.round(2 * hv);
                    int ty = y + h - 8;
                    UiDraw.rrect(g, tx1, ty, tx2, ty + th, th / 2, UiKit.argb(Theme.track(), alpha * hv));
                    int kx = tx1 + Math.round((tx2 - tx1) * f);
                    if (kx - tx1 > 1) UiDraw.rrect(g, tx1, ty, kx, ty + th, th / 2, UiKit.argb(accent, alpha * hv));
                    int ks = 6 + Math.round(4 * hv);
                    int ky = ty + th / 2 - ks / 2;
                    UiDraw.rrect(g, kx - ks / 2 - 1, ky - 1, kx - ks / 2 + ks + 1, ky + ks + 1, ks / 2 + 1, UiKit.argb(0x000000, 0.25f * alpha * hv));
                    UiDraw.rrect(g, kx - ks / 2, ky, kx - ks / 2 + ks, ky + ks, ks / 2, UiKit.argb(0xFFFFFF, alpha * hv));
                }
            }
            case TEXT, CYCLE -> {
                Ps2Ui.text(g, font, s.name, x + 6, y + 3, textCol, false);
                String val = s.type == Setting.Type.TEXT ? UiKit.trunc(s.getS.get(), 10) : s.getS.get();
                int vw = Ps2Ui.width(font, val) + 8;
                int vx = x + w - 5 - vw;
                UiDraw.rrect(g, vx, y + 2, vx + vw, y + h - 2, Theme.rowR(),
                        UiKit.argb(s.type == Setting.Type.CYCLE ? UiKit.lerp(Theme.track(), accent, 0.35f) : Theme.track(), alpha));
                Ps2Ui.text(g, font, val, vx + 4, y + 3, UiKit.argb(s.type == Setting.Type.CYCLE ? Theme.text() : Theme.dim(), alpha), false);
            }
            case COLOR -> {
                Ps2Ui.text(g, font, s.name, x + 6, y + 3, textCol, false);
                int rgb = TextUtil.parseRgb(s.getS.get(), 0xFFFFFF);
                UiDraw.rrect(g, x + w - 40, y + 2, x + w - 6, y + h - 2, 4, UiKit.argb(0x000000, 0.35f * alpha));
                UiDraw.rrect(g, x + w - 39, y + 3, x + w - 7, y + h - 3, 3, UiKit.argb(rgb, alpha));
            }
            case ACTION -> {
                UiDraw.rrect(g, x + 4, y + 1, x + w - 4, y + h - 1, Theme.rowR(), UiKit.argb(accent, (0.14f + 0.30f * hv) * alpha));
                String label = s.name;
                Ps2Ui.text(g, font, label, x + (w - Ps2Ui.width(font, label)) / 2, y + 3,
                        UiKit.argb(Theme.light() ? Theme.text() : UiKit.lerp(accent, 0xFFFFFF, 0.5f + 0.5f * hv), alpha), false);
            }
        }
    }

    // input
    static void click(Setting s, int x, int y, int w, int h, double mx, double my, int button, Screen parent) {
        Minecraft mc = Minecraft.getInstance();
        if (s.type != Setting.Type.ACTION && (button == 2 || (button == 0 && UiKit.ctrlDown()))) {
            s.reset();
            UiSounds.click(false);
            return;
        }
        switch (s.type) {
            case TOGGLE -> {
                boolean n = !s.getB.getAsBoolean();
                s.setB.accept(n);
                UiSounds.click(n);
            }
            case SLIDER -> {
                if (button == 1) {
                    SliderPopup.open(s);
                } else {
                    s.dragging = true;
                    s.lastShift = UiKit.shiftDown();
                    s.dragStartX = mx;
                    s.dragStartVal = s.getI.getAsInt();
                    if (!s.lastShift) setFromMouse(s, x, w, mx);
                }
            }
            case TEXT -> {
                UiSounds.click(true);
                mc.gui.setScreen(new TextPromptScreen(parent, s.name, s.getS.get(), s.setS));
            }
            case COLOR -> {
                UiSounds.click(true);
                mc.gui.setScreen(new TextPromptScreen(parent, s.name + " (#RRGGBB)", s.getS.get(), v -> {
                    int rgb = TextUtil.parseRgb(v, -1);
                    if (rgb >= 0) s.setS.accept(String.format("#%06X", rgb));
                }));
            }
            case CYCLE -> {
                String cur = s.getS.get();
                int i = 0;
                for (int k = 0; k < s.options.length; k++) if (s.options[k].equals(cur)) i = k;
                int dir = button == 1 ? -1 : 1;          // click destro = opzione precedente
                s.setS.accept(s.options[(i + dir + s.options.length) % s.options.length]);
                UiSounds.click(true);
            }
            case ACTION -> {
                UiSounds.click(true);
                s.action.run();
            }
        }
    }

    static void dragUpdate(Setting s, int x, int w, double mx) {
        boolean shift = UiKit.shiftDown();
        if (shift != s.lastShift) {
            s.lastShift = shift;
            s.dragStartX = mx;
            s.dragStartVal = s.getI.getAsInt();
        }
        if (shift) {
            double range = s.max - s.min;
            int nv = (int) Math.round(s.dragStartVal + (mx - s.dragStartX) / (double) Math.max(1, w - 12) * range * 0.1);
            setClamped(s, nv);
        } else {
            setFromMouse(s, x, w, mx);
        }
    }

    static void scroll(Setting s, double dy) {
        int step = UiKit.shiftDown() ? 10 : 1;
        setClamped(s, s.getI.getAsInt() + (dy > 0 ? step : -step));
    }

    private static void setFromMouse(Setting s, int x, int w, double mx) {
        double f = Math.max(0, Math.min(1, (mx - (x + 6)) / (double) Math.max(1, w - 12)));
        setClamped(s, s.min + (int) Math.round(f * (s.max - s.min)));
    }

    static void setClamped(Setting s, int nv) {
        nv = Math.max(s.min, Math.min(s.max, nv));
        int cur = s.getI.getAsInt();
        if (nv == cur) return;
        s.setI.accept(nv);
        long now = System.currentTimeMillis();
        if (now - s.lastTickSound > 35) {
            s.lastTickSound = now;
            UiSounds.tick((nv - s.min) / (float) Math.max(1, s.max - s.min));
        }
    }
}

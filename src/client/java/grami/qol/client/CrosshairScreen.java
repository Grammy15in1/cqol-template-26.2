package grami.qol.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Crosshair editor with a live preview. */
public class CrosshairScreen extends Screen {
    private final Screen parent;
    private final List<Setting> settings = new ArrayList<>();
    private record Row(int x, int y, int w, int h, Setting s) {}
    private final List<Row> rows = new ArrayList<>();
    private long startNanos, lastNanos;

    public CrosshairScreen(Screen parent) {
        super(Component.literal("Crosshair editor"));
        this.parent = parent;
        SbConfig c = SbConfig.INSTANCE;
        settings.add(Setting.toggle("Enabled", () -> SbConfig.INSTANCE.crosshairEnabled, v -> SbConfig.INSTANCE.crosshairEnabled = v));
        settings.add(Setting.cycle("Shape", CrosshairRenderer.SHAPES, () -> SbConfig.INSTANCE.crosshairShape, v -> SbConfig.INSTANCE.crosshairShape = v));
        settings.add(Setting.slider("Size", 1, 20, () -> SbConfig.INSTANCE.crosshairSize, v -> SbConfig.INSTANCE.crosshairSize = v));
        settings.add(Setting.slider("Gap", 0, 12, () -> SbConfig.INSTANCE.crosshairGap, v -> SbConfig.INSTANCE.crosshairGap = v));
        settings.add(Setting.slider("Thickness", 1, 6, () -> SbConfig.INSTANCE.crosshairThickness, v -> SbConfig.INSTANCE.crosshairThickness = v));
        settings.add(Setting.slider("Opacity", 5, 100, () -> SbConfig.INSTANCE.crosshairOpacity, v -> SbConfig.INSTANCE.crosshairOpacity = v));
        settings.add(Setting.toggle("Outline", () -> SbConfig.INSTANCE.crosshairOutline, v -> SbConfig.INSTANCE.crosshairOutline = v));
        settings.add(Setting.slider("Outline width", 1, 3, () -> SbConfig.INSTANCE.crosshairOutlineWidth, v -> SbConfig.INSTANCE.crosshairOutlineWidth = v));
        settings.add(Setting.toggle("Center dot", () -> SbConfig.INSTANCE.crosshairCenterDot, v -> SbConfig.INSTANCE.crosshairCenterDot = v));
        Setting.addColor(settings, "Color", () -> SbConfig.INSTANCE.crosshairColor, v -> SbConfig.INSTANCE.crosshairColor = v);
        settings.add(Setting.action("Preset: Classic", () -> preset("CROSS", 5, 2, 1, 85, true, "#FFFFFF")));
        settings.add(Setting.action("Preset: Dot", () -> preset("DOT", 4, 0, 1, 90, true, "#FFFFFF")));
        settings.add(Setting.action("Preset: Ring", () -> preset("CIRCLE", 4, 2, 1, 90, true, "#14B8FF")));
        settings.add(Setting.action("Preset: Thin green", () -> preset("CROSS", 6, 3, 1, 95, false, "#39FF14")));
        settings.add(Setting.action("Done", this::onClose));
    }

    private static void preset(String shape, int size, int gap, int thick, int op, boolean outline, String color) {
        SbConfig c = SbConfig.INSTANCE;
        c.crosshairShape = shape; c.crosshairSize = size; c.crosshairGap = gap; c.crosshairThickness = thick;
        c.crosshairOpacity = op; c.crosshairOutline = outline; c.crosshairColor = color; c.crosshairEnabled = true;
    }

    @Override
    protected void init() {
        startNanos = lastNanos = System.nanoTime();
        UiSounds.open();
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        float t = (now - startNanos) / 1e9f;
        int accA = Theme.accent(), accB = accA;
        float open = SbConfig.INSTANCE.uiAnimations ? UiKit.ease(t / 0.3f) : 1f;

        Ps2Ui.backdrop(g, this.width, this.height, t, open);

        int w = 150;
        int x0 = this.width / 2 - 250;
        int y0 = 24;
        int totalH = 0;
        for (Setting s0 : settings) totalH += SettingUi.height(s0);
        Ps2Ui.panel(g, x0 - 4, y0 - 21, x0 + w + 4, y0 + totalH + 6);
        Ps2Ui.titleBar(g, this.font, x0 - 4, y0 - 21, x0 + w + 4, 18, "Crosshair", open);

        boolean leftDown = UiKit.leftDown();
        rows.clear();
        int y = y0;
        for (Setting s : settings) {
            int h = SettingUi.height(s);
            SettingUi.update(s, in(mouseX, mouseY, x0, y, w, h), dt);
            if (s.dragging) {
                if (leftDown) SettingUi.dragUpdate(s, x0, w, mouseX);
                else s.dragging = false;
            }
            SettingUi.draw(g, this.font, s, x0, y, w, h, open, accA);
            rows.add(new Row(x0, y, w, h, s));
            y += h;
        }
        g.fill(x0, y, x0 + w, y + 1, UiKit.argb(accB, open));

        // anteprima
        int px = x0 + w + 16, py = y0 - 17, pw = 300, ph = 220;
        Ps2Ui.panel(g, px - 4, py - 4, px + pw + 4, py + ph + 4);
        g.fill(px, py, px + pw, py + ph, UiKit.argb(0x0A0A12, 0.9f * open));
        for (int cx = 0; cx < pw; cx += 20) {
            for (int cy = 0; cy < ph; cy += 20) {
                if (((cx / 20) + (cy / 20)) % 2 == 0) g.fill(px + cx, py + cy, px + cx + 20, py + cy + 20, UiKit.argb(0x161622, 0.9f * open));
            }
        }
        UiKit.gradientH(g, px, py, pw, 2, accA, accB, open);
        CrosshairRenderer.drawAt(g, px + pw / 2, py + ph / 2 - 14, 5);
        String lbl1 = "Preview x5";
        g.text(this.font, lbl1, px + 6, py + 6, UiKit.argb(0x9A9AB0, open), true);
        // dimensione reale
        g.fill(px + pw - 54, py + ph - 54, px + pw - 6, py + ph - 6, UiKit.argb(0x000000, 0.5f * open));
        CrosshairRenderer.drawAt(g, px + pw - 30, py + ph - 30, 1);
        g.text(this.font, "Real size", px + pw - 52, py + ph - 66, UiKit.argb(0x9A9AB0, open), true);
        String hint = "Right-click slider = big editor | Shift = precise | Ctrl/middle click = reset";
        g.text(this.font, hint, px + 6, py + ph + 6, UiKit.argb(0x8A8AA0, open), true);
        SliderPopup.draw(g, this.font, this.width, this.height, mouseX, mouseY, dt, accA, UiKit.leftDown());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (SliderPopup.mouseClicked(event.x(), event.y(), event.button())) return true;
        for (Row r : rows) {
            if (in(event.x(), event.y(), r.x, r.y, r.w, r.h)) {
                SettingUi.click(r.s, r.x, r.y, r.w, r.h, event.x(), event.y(), event.button(), this);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (SliderPopup.isOpen()) {
            SliderPopup.scroll(scrollY);
            return true;
        }
        for (Row r : rows) {
            if (r.s.type == Setting.Type.SLIDER && in(mouseX, mouseY, r.x, r.y, r.w, r.h)) {
                SettingUi.scroll(r.s, scrollY);
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        if (SliderPopup.isOpen()) {
            SliderPopup.close();
            return;
        }
        SbConfig.save();
        this.minecraft.gui.setScreen(parent);
    }
}

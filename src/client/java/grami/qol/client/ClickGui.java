package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * PS2-style menu: animated background, a title bar, a list that fades towards its edges,
 * an "Option" bar at the bottom and PlayStation button hints. Three themes: Aqua Aero, Demo Disc and BIOS.
 * Keyboard: arrows or WASD move / change a value (Shift = x10), Enter selects, Esc/Backspace goes back, R resets.
 * Mouse: hover to select, click to activate, right click goes back, drag the slider bars.
 */
public class ClickGui extends Screen {
    private static final int PW = 132;
    private static final int PAD = 3;

    private static final Map<String, List<MenuModule>> PANELS = MenuModules.build();

    // menu stile PS2 demo disc
    private enum Kind { CAT, MOD, ENABLE, SETTING, RESET }

    private record Row(Kind kind, String label, String value, int valueRgb, Setting setting, MenuModule module) {}

    private final List<String> cats = new ArrayList<>(PANELS.keySet());
    private int level = 0;                         // 0 categorie, 1 moduli, 2 opzioni
    private final int[] sel = new int[3];
    private final float[] scroll = new float[3];
    private float levelAnim = 1f;
    private long startNanos, lastNanos;
    private boolean opened = false;
    private Setting dragging = null;
    private int dragX0, dragX1;
    private int lastMx = -1, lastMy = -1;
    private int curRowH = 24;
    private final int[] viewStart = new int[3];
    private int visibleRows = 6;
    private float[] bx, by, br, bvx, bvy;
    private final List<int[]> hit = new ArrayList<>();    // x0, y0, x1, y1, indice, valX0, valX1
    private final List<int[]> hints = new ArrayList<>();  // x0, y0, x1, y1, azione (0 select, 1 back, 2 reset, 3 su, 4 giu)
    private final List<int[]> bars = new ArrayList<>();   // x0, x1, y, indice (barre slider)

    public ClickGui() {
        super(Component.literal("CQOL"));
    }

    @Override
    protected void init() {
        if (opened) return;
        opened = true;
        startNanos = lastNanos = System.nanoTime();
        Random r = new Random();
        int n = 12;
        bx = new float[n]; by = new float[n]; br = new float[n]; bvx = new float[n]; bvy = new float[n];
        for (int i = 0; i < n; i++) {
            bx[i] = r.nextFloat() * this.width;
            by[i] = r.nextFloat() * this.height;
            br[i] = 22f + r.nextFloat() * 50f;
            bvx[i] = (r.nextFloat() - 0.5f) * 10f;
            bvy[i] = (r.nextFloat() - 0.5f) * 8f;
        }
        UiSounds.open();
    }

    // dati
    private MenuModule currentModule() { return PANELS.get(cats.get(sel[0])).get(sel[1]); }

    private static String valueOf(Setting s) {
        return switch (s.type) {
            case TOGGLE -> s.getB.getAsBoolean() ? "On" : "Off";
            case SLIDER -> String.valueOf(s.getI.getAsInt());
            case TEXT -> UiKit.trunc(s.getS.get(), 16);
            case COLOR, CYCLE -> s.getS.get();
            case ACTION -> "Run";
        };
    }

    private static int valueRgb(Setting s) {
        if (s.type == Setting.Type.TOGGLE) return s.getB.getAsBoolean() ? 0x6CFF9A : 0xFF7A7A;
        if (s.type == Setting.Type.ACTION) return 0xFFE27A;
        return 0xC9D6FF;
    }

    private List<Row> rows() {
        List<Row> out = new ArrayList<>();
        if (level == 0) {
            for (String c : cats) out.add(new Row(Kind.CAT, c, PANELS.get(c).size() + " items", 0x9DB4FF, null, null));
        } else if (level == 1) {
            for (MenuModule m : PANELS.get(cats.get(sel[0]))) {
                if (m.enabled != null) {
                    boolean on = m.enabled.getAsBoolean();
                    out.add(new Row(Kind.MOD, m.name, on ? "On" : "Off", on ? 0x6CFF9A : 0xFF7A7A, null, m));
                } else {
                    out.add(new Row(Kind.MOD, m.name, m.settings.size() + " options", 0x9DB4FF, null, m));
                }
            }
        } else {
            MenuModule m = currentModule();
            if (m.enabled != null) {
                boolean on = m.enabled.getAsBoolean();
                out.add(new Row(Kind.ENABLE, "Enabled", on ? "On" : "Off", on ? 0x6CFF9A : 0xFF7A7A, null, m));
            }
            for (Setting s : m.settings) out.add(new Row(Kind.SETTING, s.name.trim(), valueOf(s), valueRgb(s), s, m));
            out.add(new Row(Kind.RESET, "Reset to defaults", "", 0xFFE27A, null, m));
        }
        return out;
    }

    // azioni
    private void go(int newLevel) {
        level = newLevel;
        levelAnim = 0f;
        if (newLevel > 0) {
            sel[newLevel] = 0;
            scroll[newLevel] = 0;
            viewStart[newLevel] = 0;
        }
    }

    private void back() {
        if (level > 0) {
            go(level - 1);
            UiSounds.expand(false);
        }
    }

    private void toggleModule(MenuModule m, boolean value) {
        if (m.enabled == null) return;
        m.setEnabled.accept(value);
        UiSounds.click(value);
    }

    private void activate(Row r) {
        switch (r.kind) {
            case CAT -> {
                go(1);
                UiSounds.expand(true);
            }
            case MOD -> {
                if (r.module.settings.isEmpty() && r.module.enabled != null) {
                    toggleModule(r.module, !r.module.enabled.getAsBoolean());
                } else {
                    sel[1] = rows().indexOf(r);
                    go(2);
                    UiSounds.expand(true);
                }
            }
            case ENABLE -> toggleModule(r.module, !r.module.enabled.getAsBoolean());
            case RESET -> {
                r.module.resetAll();
                UiSounds.click(false);
            }
            case SETTING -> activateSetting(r.setting);
        }
    }

    private void activateSetting(Setting s) {
        Minecraft mc = Minecraft.getInstance();
        switch (s.type) {
            case TOGGLE -> {
                boolean n = !s.getB.getAsBoolean();
                s.setB.accept(n);
                UiSounds.click(n);
            }
            case SLIDER -> mc.gui.setScreen(new TextPromptScreen(this, s.name.trim() + " (" + s.min + " - " + s.max + ")",
                    String.valueOf(s.getI.getAsInt()), t -> {
                        try {
                            SettingUi.setClamped(s, Integer.parseInt(t.trim()));
                        } catch (NumberFormatException ignored) {
                        }
                    }));
            case TEXT -> mc.gui.setScreen(new TextPromptScreen(this, s.name.trim(), s.getS.get(), s.setS));
            case COLOR -> mc.gui.setScreen(new TextPromptScreen(this, s.name.trim() + " (#RRGGBB)", s.getS.get(), v -> {
                int rgb = TextUtil.parseRgb(v, -1);
                if (rgb >= 0) s.setS.accept(String.format("#%06X", rgb));
            }));
            case CYCLE -> cycle(s, 1);
            case ACTION -> {
                UiSounds.click(true);
                s.action.run();
            }
        }
    }

    private static void cycle(Setting s, int dir) {
        String cur = s.getS.get();
        int i = 0;
        for (int k = 0; k < s.options.length; k++) if (s.options[k].equals(cur)) i = k;
        s.setS.accept(s.options[(i + dir + s.options.length) % s.options.length]);
        UiSounds.click(true);
    }

    private void adjust(Row r, int dir, boolean shift) {
        if (r.kind == Kind.MOD || r.kind == Kind.ENABLE) {
            toggleModule(r.module, dir > 0);
        } else if (r.kind == Kind.SETTING) {
            Setting s = r.setting;
            switch (s.type) {
                case TOGGLE -> {
                    s.setB.accept(dir > 0);
                    UiSounds.click(dir > 0);
                }
                case SLIDER -> SettingUi.setClamped(s, s.getI.getAsInt() + dir * (shift ? 10 : 1));
                case CYCLE -> cycle(s, dir);
                default -> { }
            }
        }
    }

    private void ensureVisible() {
        int vis = Math.max(1, visibleRows);
        if (sel[level] < viewStart[level]) viewStart[level] = sel[level];
        else if (sel[level] > viewStart[level] + vis - 1) viewStart[level] = sel[level] - vis + 1;
    }

    private void move(int d, int n) {
        int ns = Math.max(0, Math.min(n - 1, sel[level] + d));
        if (ns != sel[level]) {
            sel[level] = ns;
            ensureVisible();
            UiSounds.tick(0.5f);
        }
    }

    // Menu font and theme
    private String menuFontName = "?";
    private FontDescription menuFontDesc = null;

    private Component styled(String s) {
        String name = SbConfig.INSTANCE.menuFont;
        if (!java.util.Objects.equals(name, menuFontName)) {
            menuFontName = name;
            menuFontDesc = FontSwap.descFor(name);
        }
        MutableComponent c = Component.literal(s);
        return menuFontDesc == null ? c : c.withStyle(Style.EMPTY.withFont(menuFontDesc));
    }

    private float tw(String s) { return this.font.width(styled(s)); }

    private int themeId() {
        String t = SbConfig.INSTANCE.menuTheme;
        return "Demo Disc".equals(t) ? 1 : ("BIOS".equals(t) ? 2 : 0);
    }

    private void txtS(GuiGraphicsExtractor g, String s, float x, float y, float sc, int argb, int align, boolean shadow) {
        float w = tw(s) * sc;
        float x0 = align == 1 ? x - w : (align == 2 ? x - w / 2f : x);
        g.pose().pushMatrix();
        g.pose().translate(x0, y - 4.5f * sc);
        g.pose().scale(sc, sc);
        g.text(this.font, styled(s), 0, 0, argb, shadow);
        g.pose().popMatrix();
    }

    private void txt(GuiGraphicsExtractor g, String s, float x, float y, float sc, int argb, int align) {
        txtS(g, s, x, y, sc, argb, align, true);
    }

    private static void symbol(GuiGraphicsExtractor g, int kind, int cx, int cy, int r) {
        int[] cols = {0x6B8CFF, 0xFF5A5A, 0x57D68D, 0xE59CF0};   // croce, cerchio, triangolo, quadrato
        int col = UiKit.argb(cols[kind], 1f);
        // even diameter (2r): the centre falls between pixels, so every glyph stays perfectly centred
        UiDraw.rrect(g, cx - r - 1, cy - r - 1, cx + r + 1, cy + r + 1, r + 1, UiKit.argb(0x000000, 0.45f));
        UiDraw.rrect(g, cx - r, cy - r, cx + r, cy + r, r, UiKit.argb(0x141C3C, 0.96f));
        UiDraw.ring(g, cx - r, cy - r, cx + r, cy + r, r, 1, UiKit.argb(0xE8F0FF, 0.95f));
        int k = Math.max(2, Math.round(r * 0.48f));
        switch (kind) {
            case 0 -> {
                for (int i = -k; i <= k; i++) {
                    g.fill(cx + i - 1, cy + i - 1, cx + i + 1, cy + i + 1, col);
                    g.fill(cx + i - 1, cy - i - 1, cx + i + 1, cy - i + 1, col);
                }
            }
            case 1 -> UiDraw.ring(g, cx - k, cy - k, cx + k, cy + k, k, 2, col);
            case 2 -> {
                int top = cy - k - 1, bottom = cy + k - 1;
                for (int y = top; y <= bottom; y++) {
                    int half = Math.round((y - top) * (k + 1f) / Math.max(1, bottom - top));
                    g.fill(cx - half - 1, y, cx - half + 1, y + 1, col);
                    g.fill(cx + half - 1, y, cx + half + 1, y + 1, col);
                }
                g.fill(cx - k - 1, bottom, cx + k + 1, bottom + 2, col);
            }
            default -> UiDraw.ring(g, cx - k, cy - k, cx + k, cy + k, 0, 2, col);
        }
    }

    private static void tri(GuiGraphicsExtractor g, int cx, int cy, int size, boolean up, int argb) {
        for (int i = 0; i < size; i++) {
            int half = up ? i : size - 1 - i;
            g.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, argb);
        }
    }

    /** Draws a button symbol plus its label, right-aligned on xRight. Returns the left edge it used. */
    private int hintSymbol(GuiGraphicsExtractor g, int kind, String label, int xRight, int cy, float sc, int textArgb, boolean shadow, int action) {
        int r = Math.max(7, Math.round(7 * sc));
        int gap = Math.max(5, Math.round(6 * sc));
        float w = tw(label) * sc;
        int cx = Math.round(xRight - w - gap - r);
        txtS(g, label, xRight, cy, sc, textArgb, 1, shadow);
        symbol(g, kind, cx, cy, r);
        int left = cx - r;
        hints.add(new int[]{left - 3, cy - r - 4, xRight + 3, cy + r + 4, action});
        return left;
    }

    private String hintFor(Row r) {
        return switch (r.kind) {
            case CAT -> "Open " + r.label;
            case MOD -> r.module.settings.isEmpty() ? "Switch on / off" : "Open options";
            case ENABLE -> "Switch module on / off";
            case RESET -> "Restore the default values of this module";
            case SETTING -> switch (r.setting.type) {
                case TOGGLE -> "Click, A / D or Enter: on / off";
                case SLIDER -> "Drag the bar, A / D to change (Shift = x10), Enter to type";
                case CYCLE -> "Click < or > , or A / D: previous / next";
                case TEXT -> "Enter: edit text";
                case COLOR -> "Enter: edit colour (#RRGGBB)";
                case ACTION -> "Enter: run";
            };
        };
    }

    // sfondi
    private void moveBlobs(float dt, int W, int H) {
        for (int i = 0; i < bx.length; i++) {
            bx[i] += bvx[i] * dt;
            by[i] += bvy[i] * dt;
            if (bx[i] < -80) bx[i] = W + 80;
            if (bx[i] > W + 80) bx[i] = -80;
            if (by[i] < -80) by[i] = H + 80;
            if (by[i] > H + 80) by[i] = -80;
        }
    }

    private void shark(GuiGraphicsExtractor g, int x, int y, int u, int argb) {
        for (int r = 0; r < 9; r++) {                       // corpo
            float k = (r - 4f) / 4.5f;
            int half = (int) (15 * Math.sqrt(Math.max(0, 1 - k * k)));
            g.fill(x + (15 - half) * u, y + r * u, x + (15 + half) * u, y + (r + 1) * u, argb);
        }
        for (int i = 0; i < 5; i++) {                       // pinna dorsale
            g.fill(x + (16 - i) * u, y - (4 - i) * u, x + 18 * u, y - (3 - i) * u, argb);
        }
        for (int i = 0; i < 4; i++) {                       // pinna pettorale
            g.fill(x + (13 - i) * u, y + (8 + i) * u, x + (16 - i) * u, y + (9 + i) * u, argb);
        }
        for (int i = 0; i < 6; i++) {                       // coda a due lobi
            g.fill(x - i * u, y + (3 - i) * u, x - i * u + 2 * u, y + (4 - i) * u, argb);
            g.fill(x - i * u, y + (5 + i) * u, x - i * u + 2 * u, y + (6 + i) * u, argb);
        }
    }

    private void fish(GuiGraphicsExtractor g, int x, int y, int u, boolean right, int argb) {
        int bw = 6 * u, bh = 3 * u;
        UiDraw.rrect(g, x, y, x + bw, y + bh, bh / 2, argb);
        for (int i = 0; i < 3; i++) {
            int tx = right ? x - (i + 1) * u : x + bw + i * u;
            int th = (i + 1) * u;
            g.fill(tx, y + bh / 2 - th / 2, tx + u, y + bh / 2 + th / 2, argb);
        }
    }

    private int quality() {
        String q = SbConfig.INSTANCE.menuQuality;
        return "High".equals(q) ? 2 : ("Low".equals(q) ? 0 : 1);
    }

    private void bgAqua(GuiGraphicsExtractor g, int W, int H, float t, float dt, float oe) {
        int q = quality();
        g.fillGradient(0, 0, W, (int) (H * 0.55f), UiKit.argb(0x3FDDF6, 1f), UiKit.argb(0x16B0E2, 1f));
        g.fillGradient(0, (int) (H * 0.55f), W, H, UiKit.argb(0x16B0E2, 1f), UiKit.argb(0x0A5CA8, 1f));
        int beams = q == 2 ? 3 : (q == 1 ? 2 : 0);
        for (int b = 0; b < beams; b++) {                   // light rays
            float sx = W * (0.15f + 0.3f * b) + (float) Math.sin(t * 0.3 + b) * 24f;
            int bw = 26 + b * 10;
            for (int y = 0; y < H; y += 8) g.fill((int) (sx + y * 0.32f), y, (int) (sx + y * 0.32f) + bw, y + 8, UiKit.argb(0xFFFFFF, 0.05f * oe));
        }
        if (SbConfig.INSTANCE.uiParticles && q > 0) {       // soft light patches
            moveBlobs(dt, W, H);
            int nb = q == 2 ? 8 : 4;
            for (int i = 0; i < nb; i++) UiDraw.disc(g, (int) bx[i], (int) by[i], (int) br[i], UiKit.argb(0xFFFFFF, 0.06f * oe));
        }
        int u = Math.max(3, H / 110);
        if (q > 0) {
            float sp = (t * 24f) % (W + 600) - 300;            // a shark cruising by
            shark(g, (int) sp, (int) (H * 0.60f + Math.sin(t * 0.5) * 8), u, UiKit.argb(0x06405F, 0.28f * oe));
        }
        if (q == 2) {
            float sp2 = W + 300 - (t * 14f + 200) % (W + 600);
            shark(g, (int) sp2, (int) (H * 0.30f), Math.max(2, u - 1), UiKit.argb(0x06405F, 0.15f * oe));
        }
        int nf = q == 2 ? 8 : (q == 1 ? 5 : 0);
        for (int i = 0; i < nf; i++) {                      // school of fish
            boolean right = i % 2 == 0;
            float fx = right ? ((t * (38 + i * 4) + i * 140) % (W + 120)) - 60 : W + 60 - ((t * (30 + i * 4) + i * 90) % (W + 120));
            int fy = (int) (H * 0.22f + (i * 37) % (int) (H * 0.4f) + Math.sin(t + i) * 6);
            fish(g, (int) fx, fy, Math.max(2, u - 1), right, UiKit.argb(0x0B4F73, 0.30f * oe));
        }
        int ns = q == 2 ? 9 : (q == 1 ? 6 : 0), seg = q == 2 ? 12 : 8;
        for (int i = 0; i < ns; i++) {                      // seaweed
            int base = (int) (W * (i + 0.5f) / ns) + (i % 2) * 12;
            for (int k = 0; k < seg; k++) {
                int sway = (int) (Math.sin(t * 1.2 + i + k * 0.35) * k * 0.9);
                g.fill(base + sway, H - k * 8 - 8, base + sway + 4, H - k * 8, UiKit.argb(0x0B8F5B, 0.55f * oe));
            }
        }
        int nbub = q == 2 ? 14 : (q == 1 ? 9 : 5);
        for (int i = 0; i < nbub; i++) {                    // bolle
            float x = (i * 97) % W + (float) Math.sin(t * 0.8 + i) * 12f;
            float y = H - ((t * (18 + i % 5 * 6) + i * 61) % (H + 40));
            int r = 3 + i % 4 * 2;
            UiDraw.disc(g, (int) x, (int) y, r, UiKit.argb(0xFFFFFF, 0.28f * oe));
            g.fill((int) x - r / 2, (int) y - r / 2, (int) x - r / 2 + 2, (int) y - r / 2 + 2, UiKit.argb(0xFFFFFF, 0.8f * oe));
        }
    }

    private void bgDemo(GuiGraphicsExtractor g, int W, int H, float dt, float oe) {
        int q = quality();
        g.fillGradient(0, 0, W, H / 2, UiKit.argb(0x0C1A8E, 1f), UiKit.argb(0x1B3FD0, 1f));
        g.fillGradient(0, H / 2, W, H, UiKit.argb(0x1B3FD0, 1f), UiKit.argb(0x0A1570, 1f));
        if (SbConfig.INSTANCE.uiParticles && q > 0) {
            moveBlobs(dt, W, H);
            int nb = q == 2 ? 10 : 5;
            for (int i = 0; i < nb; i++) UiDraw.disc(g, (int) bx[i], (int) by[i], (int) br[i], UiKit.argb(0x040A40, 0.30f * oe));
        }
    }

    private void bgBios(GuiGraphicsExtractor g, int W, int H, float t, float oe) {
        g.fillGradient(0, 0, W, H, UiKit.argb(0x04050C, 1f), UiKit.argb(0x0B0E1E, 1f));
        int cx = (int) (W * 0.27f), cy = (int) (H * 0.47f), R = (int) (H * 0.15f);
        for (int i = 0; i < 9; i++) {                       // rotating ring of blue dots
            double ang = t * 0.9 + i * (Math.PI * 2 / 9);
            int px = cx + (int) (Math.cos(ang) * R), py = cy + (int) (Math.sin(ang) * R * 0.9);
            float br2 = 0.35f + 0.65f * i / 8f;
            UiDraw.disc(g, px, py, 9, UiKit.argb(0x5AB4FF, 0.12f * br2 * oe));
            UiDraw.disc(g, px, py, 3, UiKit.argb(0xCFE8FF, br2 * oe));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        float t = (now - startNanos) / 1e9f;
        SbConfig c = SbConfig.INSTANCE;
        int W = this.width, H = this.height;
        float open = c.uiAnimations ? UiKit.clamp01(t / 0.4f) : 1f;
        float oe = UiKit.ease(open);
        int th = themeId();                                   // 0 Aqua Aero, 1 Demo Disc, 2 BIOS

        if (th == 0) bgAqua(g, W, H, t, dt, oe);
        else if (th == 1) bgDemo(g, W, H, dt, oe);
        else bgBios(g, W, H, t, oe);

        List<Row> rs = rows();
        int n = rs.size();
        sel[level] = Math.max(0, Math.min(n - 1, sel[level]));

        // Title bar
        int hh = th == 2 ? 30 : Math.max(34, H / 8);
        String title = level == 0 ? "CQOL" : (level == 1 ? cats.get(sel[0]) : currentModule().name);
        float tsc = Math.max(1.5f, hh / 17f);
        if (th == 0) {
            UiDraw.rrectGradient(g, -12, -12, W + 12, hh, 12, UiKit.argb(0xC8F8FF, 0.95f * oe), UiKit.argb(0x2AB4E6, 0.95f * oe));
            g.fillGradient(0, 0, W, hh / 2, UiKit.argb(0xFFFFFF, 0.45f * oe), UiKit.argb(0xFFFFFF, 0.05f * oe));
            g.fill(0, hh - 1, W, hh, UiKit.argb(0xFFFFFF, 0.85f * oe));
            txt(g, title, 16, hh / 2f, tsc, UiKit.argb(0x06506E, oe), 0);
            // "Depth": a Feeding Frenzy style bar showing where you are in the list
            int bw = Math.max(90, (int) (W * 0.18f)), bxp = W - 18 - bw, byp = hh / 2 - 4;
            txtS(g, "Depth", bxp - 8, hh / 2f, 1.0f, UiKit.argb(0x06506E, oe), 1, false);
            UiDraw.rrect(g, bxp, byp, bxp + bw, byp + 8, 4, UiKit.argb(0x06506E, 0.55f * oe));
            float pf = n <= 1 ? 1f : sel[level] / (float) (n - 1);
            UiDraw.rrect(g, bxp, byp, bxp + Math.max(8, (int) (bw * pf)), byp + 8, 4, UiKit.argb(0xFFE23A, oe));
        } else if (th == 1) {
            UiKit.gradientH(g, 0, 0, W, hh, 0x2630C8, 0xE0182C, oe);
            g.fillGradient(0, hh, W, hh + 6, UiKit.argb(0x000000, 0.35f * oe), UiKit.argb(0x000000, 0f));
            g.fill(0, hh - 1, W, hh, UiKit.argb(0xFFFFFF, 0.35f * oe));
            txt(g, title, 14, hh / 2f, tsc, UiKit.argb(0xFFFFFF, oe), 0);
        } else {
            txt(g, title, 20, hh / 2f, 1.3f, UiKit.argb(0x7FD8FF, oe), 0);
        }

        // "Option" bar at the bottom
        int bh = Math.max(46, H / 7);
        int barY = H - bh + 8, barH = Math.max(20, bh / 2 - 2);
        int barX1 = (int) (W * 0.74f);
        int hintTxt = th == 0 ? UiKit.argb(0x053B55, oe) : UiKit.argb(0xFFFFFF, oe);
        if (th == 0) {
            UiDraw.rrectGradient(g, 12, barY, barX1, barY + barH, barH / 2, UiKit.argb(0xFFFFFF, 0.70f * oe), UiKit.argb(0x7FE3FF, 0.55f * oe));
            UiDraw.ring(g, 12, barY, barX1, barY + barH, barH / 2, 1, UiKit.argb(0xFFFFFF, 0.9f * oe));
        } else if (th == 1) {
            g.fillGradient(0, H - bh, W, H, UiKit.argb(0x000020, 0f), UiKit.argb(0x000018, 0.80f * oe));
            UiDraw.rrectGradient(g, 0, barY, barX1, barY + barH, 0, UiKit.argb(0x2C46C8, 0.85f * oe), UiKit.argb(0x0B1A78, 0.85f * oe));
            g.fill(0, barY, barX1, barY + 1, UiKit.argb(0xFFFFFF, 0.45f * oe));
            txt(g, "Option", 10, barY - 8, 0.8f, UiKit.argb(0xC8D4FF, 0.9f * oe), 0);
        } else {
            g.fill(20, barY - 2, W - 20, barY - 1, UiKit.argb(0xFFFFFF, 0.25f * oe));
        }

        // List (rows stay put, so they never move under the mouse)
        int top = th == 2 ? hh + 6 : hh + 10;
        int bot = H - bh;
        int rowH = Math.max(22, H / 12);
        curRowH = rowH;
        visibleRows = Math.max(3, (bot - top - 6) / rowH);
        int maxStart = Math.max(0, n - visibleRows);
        viewStart[level] = Math.max(0, Math.min(maxStart, viewStart[level]));
        scroll[level] += (viewStart[level] - scroll[level]) * (1f - (float) Math.exp(-dt * 16f));
        levelAnim += (1f - levelAnim) * (1f - (float) Math.exp(-dt * 11f));
        float le = UiKit.ease(Math.min(1f, levelAnim));
        float base = Math.max(1.2f, rowH / 18f);
        int xc = th == 2 ? (int) (W * 0.64f) : (th == 1 ? (int) (W * 0.52f) : W / 2);
        float gap = 14f * base;
        int listH = Math.min(n, visibleRows) * rowH;
        int topPad = (int) ((bot - top - listH) / 2f);
        hit.clear();
        bars.clear();
        hints.clear();

        for (int i = 0; i < n; i++) {
            float y = top + topPad + (i - scroll[level]) * rowH + rowH / 2f;
            if (y < top - rowH * 0.2f || y > bot + rowH * 0.2f) continue;
            Row r = rs.get(i);
            boolean selRow = i == sel[level];
            float edge = Math.min(UiKit.clamp01((y - top) / (rowH * 0.7f) + 0.2f), UiKit.clamp01((bot - y) / (rowH * 0.7f) + 0.2f));
            float a = edge * le * oe;
            float en = selRow ? 1f : 0f;
            float sc = base * (selRow ? 1.12f : 1f);
            float xo = (1f - le) * 60f;

            if (selRow) {
                int gy0 = (int) (y - rowH * 0.5f);
                if (th == 0) {
                    int px0 = (int) (W * 0.14f), px1 = (int) (W * 0.86f);
                    UiDraw.rrectGradient(g, px0, gy0 + 2, px1, gy0 + rowH - 2, (rowH - 4) / 2,
                            UiKit.argb(0xFFFFFF, 0.55f * a), UiKit.argb(0x1B9BD6, 0.35f * a));
                    UiDraw.ring(g, px0, gy0 + 2, px1, gy0 + rowH - 2, (rowH - 4) / 2, 1, UiKit.argb(0xFFFFFF, 0.85f * a));
                } else if (th == 1) {
                    g.fillGradient(0, gy0, W, gy0 + rowH / 2, UiKit.argb(0xFFFFFF, 0f), UiKit.argb(0xFFFFFF, 0.10f * a));
                    g.fillGradient(0, gy0 + rowH / 2, W, gy0 + rowH, UiKit.argb(0xFFFFFF, 0.10f * a), UiKit.argb(0xFFFFFF, 0f));
                } else {
                    g.fill((int) (W * 0.42f), gy0 + rowH - 3, (int) (W * 0.92f), gy0 + rowH - 2, UiKit.argb(0x7FD8FF, 0.5f * a));
                }
            }
            int selRgb = th == 0 ? 0xFFF14A : (th == 1 ? 0xFFFFFF : 0x7FD8FF);
            int idleRgb = th == 0 ? 0xFFFFFF : (th == 1 ? 0x9DB0F5 : 0x8A8A9C);
            int rgb = selRow ? selRgb : idleRgb;
            txt(g, r.label, xc - gap + xo, y, sc, UiKit.argb(rgb, a), 1);

            int vx0 = xc, vx1 = xc;
            if (!r.value.isEmpty()) {
                float vx = xc + gap + xo;
                int vrgb = r.valueRgb;
                if (th == 0) {
                    if (vrgb == 0x6CFF9A) vrgb = 0x0E9B45;
                    else if (vrgb == 0xFF7A7A) vrgb = 0xE02B3A;
                    else if (vrgb == 0x9DB4FF || vrgb == 0xC9D6FF) vrgb = 0xE6FAFF;
                } else if (!selRow) {
                    vrgb = UiKit.lerp(vrgb, 0x6F86E8, 0.45f);
                }
                String vs = r.value;
                if (r.kind == Kind.SETTING && r.setting.type == Setting.Type.CYCLE) vs = "<  " + vs + "  >";
                if (r.kind == Kind.SETTING && r.setting.type == Setting.Type.COLOR) {
                    int sw = (int) (10 * sc);
                    UiDraw.rrect(g, (int) vx, (int) (y - sw / 2f), (int) vx + sw, (int) (y + sw / 2f), 2,
                            UiKit.argb(TextUtil.parseRgb(r.setting.getS.get(), 0xFFFFFF), a));
                    vx += sw + 6;
                }
                vx0 = (int) vx;
                txt(g, vs, vx, y, sc, UiKit.argb(vrgb, a), 0);
                vx1 = (int) (vx + tw(vs) * sc);
                if (r.kind == Kind.SETTING && r.setting.type == Setting.Type.SLIDER) {
                    Setting s = r.setting;
                    int bxx = vx1 + 14, bw = Math.max(110, (int) (W * 0.14f)), bhh = Math.max(5, (int) (5 * sc));
                    int byy = (int) (y - bhh / 2f);
                    float f = (s.getI.getAsInt() - s.min) / (float) Math.max(1, s.max - s.min);
                    int trackRgb = th == 0 ? 0x0A6FA0 : (th == 1 ? 0x040A40 : 0x20263A);
                    int fillRgb = th == 0 ? 0xFFE23A : (th == 1 ? 0x9CC0FF : 0x7FD8FF);
                    UiDraw.rrect(g, bxx, byy, bxx + bw, byy + bhh, bhh / 2, UiKit.argb(trackRgb, 0.65f * a));
                    if (f > 0.01f) UiDraw.rrect(g, bxx, byy, bxx + Math.max(bhh, (int) (bw * f)), byy + bhh, bhh / 2, UiKit.argb(fillRgb, a));
                    int kx = bxx + (int) (bw * f);
                    UiDraw.rrect(g, kx - bhh, byy - 2, kx + bhh, byy + bhh + 2, bhh, UiKit.argb(0xFFFFFF, a));
                    bars.add(new int[]{bxx, bxx + bw, (int) y, i});
                }
            }
            if (y > top + rowH * 0.3f && y < bot - rowH * 0.3f) {
                hit.add(new int[]{0, (int) (y - rowH / 2f), W, (int) (y + rowH / 2f), i, vx0, vx1});
            }
        }

        // scroll arrows (clickable)
        int triRgb = th == 0 ? 0xFFFFFF : 0x7BA2FF;
        if (viewStart[level] > 0) {
            tri(g, xc, top + 8, 7, true, UiKit.argb(triRgb, 0.95f * oe));
            hints.add(new int[]{xc - 24, top - 2, xc + 24, top + 20, 3});
        }
        if (viewStart[level] < maxStart) {
            tri(g, xc, bot - 8, 7, false, UiKit.argb(triRgb, 0.95f * oe));
            hints.add(new int[]{xc - 24, bot - 22, xc + 24, bot + 2, 4});
        }

        // Hint text and button symbols (clickable)
        if (n > 0) {
            Row cur = rs.get(sel[level]);
            txtS(g, hintFor(cur), th == 0 ? 30 : 16, barY + barH / 2f, Math.max(1f, rowH / 24f), hintTxt, 0, th != 0);
        }
        float hs = Math.max(1f, rowH / 26f);
        int hy = H - bh / 2 + 10;
        int hint2 = th == 0 ? UiKit.argb(0xFFFFFF, 0.95f * oe) : UiKit.argb(0xFFFFFF, 0.95f * oe);
        int spacing = Math.round(22 * hs);
        int hx = hintSymbol(g, 0, "Select", W - 16, hy, hs, hint2, true, 0) - spacing;
        hx = hintSymbol(g, 2, "Back", hx, hy, hs, hint2, true, 1) - spacing;
        hintSymbol(g, 3, "Reset", hx, hy, hs, hint2, true, 2);

        // mouse: selezione al passaggio e trascinamento slider
        boolean leftDown = UiKit.leftDown();
        if (dragging != null) {
            if (leftDown && dragX1 > dragX0) {
                double f = Math.max(0, Math.min(1, (mouseX - dragX0) / (double) (dragX1 - dragX0)));
                SettingUi.setClamped(dragging, dragging.min + (int) Math.round(f * (dragging.max - dragging.min)));
            } else {
                dragging = null;
            }
        } else if (mouseX != lastMx || mouseY != lastMy) {
            for (int[] h : hit) {
                if (mouseY >= h[1] && mouseY < h[3] && sel[level] != h[4]) {
                    sel[level] = h[4];
                    UiSounds.tick(0.5f);
                    break;
                }
            }
        }
        lastMx = mouseX;
        lastMy = mouseY;
    }

    // input
    private static boolean adjustable(Row r) {
        if (r.kind == Kind.MOD) return r.module.enabled != null && !r.module.settings.isEmpty() || r.module.enabled != null;
        if (r.kind == Kind.ENABLE) return true;
        return r.kind == Kind.SETTING && (r.setting.type == Setting.Type.TOGGLE
                || r.setting.type == Setting.Type.SLIDER || r.setting.type == Setting.Type.CYCLE);
    }

    private void resetCurrent(Row cur) {
        if (cur.kind == Kind.SETTING) cur.setting.reset();
        else if (cur.module != null) cur.module.resetAll();
        UiSounds.click(false);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        List<Row> rs = rows();
        int n = rs.size();
        if (n == 0) return super.keyPressed(event);
        Row cur = rs.get(Math.max(0, Math.min(n - 1, sel[level])));
        boolean shift = UiKit.shiftDown();
        switch (event.key()) {
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> move(1, n);
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> move(-1, n);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> {
                if (adjustable(cur)) adjust(cur, 1, shift);
                else activate(cur);
            }
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> {
                if (adjustable(cur)) adjust(cur, -1, shift);
                else back();
            }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_E -> activate(cur);
            case GLFW.GLFW_KEY_BACKSPACE, GLFW.GLFW_KEY_Q -> back();
            case GLFW.GLFW_KEY_ESCAPE -> {
                if (level > 0) back();
                else onClose();
            }
            case GLFW.GLFW_KEY_R -> resetCurrent(cur);
            default -> {
                return super.keyPressed(event);
            }
        }
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int btn = event.button();
        if (btn == 1) {
            if (level > 0) back();
            return true;
        }
        if (btn != 0) return super.mouseClicked(event, doubleClick);
        List<Row> rs = rows();
        int n = rs.size();
        Row cur = n == 0 ? null : rs.get(Math.max(0, Math.min(n - 1, sel[level])));

        for (int[] h : hints) {                              // bottom buttons and scroll arrows
            if (mx >= h[0] && mx <= h[2] && my >= h[1] && my <= h[3]) {
                switch (h[4]) {
                    case 0 -> { if (cur != null) activate(cur); }
                    case 1 -> back();
                    case 2 -> { if (cur != null) resetCurrent(cur); }
                    case 3 -> viewStart[level] = Math.max(0, viewStart[level] - 3);
                    default -> viewStart[level] = Math.min(Math.max(0, n - visibleRows), viewStart[level] + 3);
                }
                lastMx = -1;
                return true;
            }
        }
        for (int[] b : bars) {                               // sliders: click or drag the bar
            if (mx >= b[0] - 6 && mx <= b[1] + 6 && Math.abs(my - b[2]) < curRowH / 2.0 && b[3] < n) {
                Row r = rs.get(b[3]);
                if (r.kind == Kind.SETTING && r.setting.type == Setting.Type.SLIDER) {
                    sel[level] = b[3];
                    dragging = r.setting;
                    dragX0 = b[0];
                    dragX1 = b[1];
                    double f = Math.max(0, Math.min(1, (mx - b[0]) / (double) (b[1] - b[0])));
                    SettingUi.setClamped(dragging, dragging.min + (int) Math.round(f * (dragging.max - dragging.min)));
                    return true;
                }
            }
        }
        for (int[] h : hit) {
            if (my >= h[1] && my < h[3] && h[4] < n) {
                Row r = rs.get(h[4]);
                sel[level] = h[4];
                if (r.kind == Kind.SETTING && r.setting.type == Setting.Type.CYCLE && mx >= h[5] - 6 && mx <= h[6] + 6) {
                    cycle(r.setting, mx < (h[5] + h[6]) / 2.0 ? -1 : 1);    // < a sinistra, > a destra
                } else {
                    activate(r);
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int n = rows().size();
        int max = Math.max(0, n - visibleRows);
        viewStart[level] = Math.max(0, Math.min(max, viewStart[level] + (scrollY > 0 ? -1 : 1)));
        lastMx = -1;                                          // the selection follows the mouse again after scrolling
        return true;
    }

    @Override
    public void removed() {
        SbConfig.save();
    }
}

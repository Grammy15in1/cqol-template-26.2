package grami.qol.client;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** A single menu setting (toggle, slider, text, button, cycle or colour). */
final class Setting {
    enum Type { TOGGLE, SLIDER, TEXT, ACTION, CYCLE, COLOR }

    final Type type;
    final String name;
    BooleanSupplier getB;
    Consumer<Boolean> setB;
    IntSupplier getI;
    IntConsumer setI;
    int min, max;
    Supplier<String> getS;
    Consumer<String> setS;
    Runnable action;
    String[] options;

    // animation state
    float hover = 0f;
    float toggleAnim = -1f;
    boolean dragging = false;
    boolean lastShift = false;
    double dragStartX = 0;
    int dragStartVal = 0;
    long lastTickSound = 0;

    // default values (read from a fresh config), used by reset
    boolean defB;
    int defI;
    String defS = "";

    private static final SbConfig DEFAULTS = new SbConfig();

    /** Evaluates a getter against the default config instead of the current one. */
    static <T> T atDefaults(Supplier<T> s) {
        SbConfig saved = SbConfig.INSTANCE;
        SbConfig.INSTANCE = DEFAULTS;
        try {
            return s.get();
        } catch (Exception e) {
            return null;
        } finally {
            SbConfig.INSTANCE = saved;
        }
    }

    void reset() {
        switch (type) {
            case TOGGLE -> setB.accept(defB);
            case SLIDER -> setI.accept(defI);
            case TEXT, CYCLE, COLOR -> setS.accept(defS);
            default -> { }
        }
    }

    private Setting(Type t, String n) { this.type = t; this.name = n; }

    static Setting toggle(String n, BooleanSupplier g, Consumer<Boolean> s) {
        Setting x = new Setting(Type.TOGGLE, n); x.getB = g; x.setB = s;
        Boolean d = atDefaults(g::getAsBoolean); x.defB = d != null && d; return x;
    }

    static Setting slider(String n, int min, int max, IntSupplier g, IntConsumer s) {
        Setting x = new Setting(Type.SLIDER, n); x.min = min; x.max = max; x.getI = g; x.setI = s;
        Integer d = atDefaults(g::getAsInt); x.defI = d != null ? d : g.getAsInt(); return x;
    }

    static Setting text(String n, Supplier<String> g, Consumer<String> s) {
        Setting x = new Setting(Type.TEXT, n); x.getS = g; x.setS = s;
        String d = atDefaults(g::get); x.defS = d != null ? d : ""; return x;
    }

    static Setting action(String n, Runnable r) {
        Setting x = new Setting(Type.ACTION, n); x.action = r; return x;
    }

    static Setting cycle(String n, String[] opts, Supplier<String> g, Consumer<String> s) {
        Setting x = new Setting(Type.CYCLE, n); x.options = opts; x.getS = g; x.setS = s;
        String d = atDefaults(g::get); x.defS = d != null ? d : ""; return x;
    }

    static Setting color(String n, Supplier<String> g, Consumer<String> s) {
        Setting x = new Setting(Type.COLOR, n); x.getS = g; x.setS = s;
        String d = atDefaults(g::get); x.defS = d != null ? d : ""; return x;
    }

    /** Colour = a clickable hex preview plus 3 R/G/B sliders. */
    static void addColor(List<Setting> out, String label, Supplier<String> get, Consumer<String> set) {
        out.add(color(label, get, set));
        String[] ch = {"R", "G", "B"};
        for (int i = 0; i < 3; i++) {
            final int shift = 16 - 8 * i;
            out.add(slider("  " + ch[i], 0, 255,
                    () -> (TextUtil.parseRgb(get.get(), 0xFFFFFF) >> shift) & 0xFF,
                    v -> {
                        int rgb = TextUtil.parseRgb(get.get(), 0xFFFFFF);
                        rgb = (rgb & ~(0xFF << shift)) | (v << shift);
                        set.accept(String.format("#%06X", rgb));
                    }));
        }
    }
}

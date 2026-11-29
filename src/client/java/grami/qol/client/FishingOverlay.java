package grami.qol.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Fishing overlay with fade in/out and a few styles: Fill, Pulse, Edges (a frame) and Flash. */
public final class FishingOverlay {
    private FishingOverlay() {}

    public static final String[] STYLES = {"Fill", "Pulse", "Edges", "Flash"};

    private static float level = 0f;
    private static long lastNs = 0;

    public static void register() {
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("gqol", "fishing_overlay"),
                FishingOverlay::extract);
    }

    private static void extract(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
        long now = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f : Math.min(0.1f, (now - lastNs) / 1e9f);
        lastNs = now;
        boolean active = FishingAlert.isActive();
        level += ((active ? 1f : 0f) - level) * (1f - (float) Math.exp(-dt * (active ? 16f : 7f)));
        if (level < 0.01f) return;

        SbConfig c = SbConfig.INSTANCE;
        int rgb = TextUtil.parseRgb(c.fishingColor, 0x00FF00);
        float a = Math.max(0, Math.min(100, c.fishingOpacity)) / 100f * level;
        if (a <= 0.001f) return;
        float t = (now % 1_000_000_000_000L) / 1e9f;
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        String style = c.fishingStyle == null ? "Fill" : c.fishingStyle;
        switch (style) {
            case "Pulse" -> g.fill(0, 0, w, h, UiKit.argb(rgb, a * (0.65f + 0.35f * (float) Math.sin(t * 11f))));
            case "Edges" -> {
                int th = Math.max(20, Math.min(w, h) / 4);
                int edge = UiKit.argb(rgb, Math.min(1f, a * 1.6f));
                int none = UiKit.argb(rgb, 0f);
                g.fillGradient(0, 0, w, th, edge, none);
                g.fillGradient(0, h - th, w, h, none, edge);
                // lati: strisce verticali sottili a gradino
                for (int i = 0; i < th; i += 2) {
                    float k = 1f - i / (float) th;
                    int col = UiKit.argb(rgb, Math.min(1f, a * 1.6f) * k * k);
                    g.fill(i, th, i + 2, h - th, col);
                    g.fill(w - i - 2, th, w - i, h - th, col);
                }
            }
            case "Flash" -> g.fill(0, 0, w, h, UiKit.argb(rgb, a * (Math.sin(t * 18f) > 0 ? 1f : 0.3f)));
            default -> g.fill(0, 0, w, h, UiKit.argb(rgb, a));
        }
    }
}

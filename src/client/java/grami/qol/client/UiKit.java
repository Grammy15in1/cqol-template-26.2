package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.lwjgl.glfw.GLFW;

/** Small helpers for colours, easing and menu drawing. */
final class UiKit {
    private UiKit() {}

    private static long windowHandle() {
        var win = Minecraft.getInstance().getWindow();
        return win != null ? win.handle() : 0L;
    }

    static float clamp01(float v) { return v < 0f ? 0f : Math.min(v, 1f); }

    static float ease(float t) {
        t = clamp01(t);
        return t * t * (3f - 2f * t);
    }

    /** rgb (0xRRGGBB) + alpha 0..1 -> ARGB */
    static int argb(int rgb, float alpha) {
        int a = Math.round(clamp01(alpha) * 255f);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    static int lerp(int c1, int c2, float t) {
        t = clamp01(t);
        int r = Math.round(((c1 >> 16) & 0xFF) * (1 - t) + ((c2 >> 16) & 0xFF) * t);
        int g = Math.round(((c1 >> 8) & 0xFF) * (1 - t) + ((c2 >> 8) & 0xFF) * t);
        int b = Math.round((c1 & 0xFF) * (1 - t) + (c2 & 0xFF) * t);
        return (r << 16) | (g << 8) | b;
    }

    /** Two accent colours that slowly swing between purple and cyan. */
    static int accentA(float t) {
        return lerp(0x7B2FF7, 0x14B8FF, (float) (Math.sin(t * 0.9) * 0.5 + 0.5));
    }

    static int accentB(float t) {
        return lerp(0xD02BD8, 0x7B2FF7, (float) (Math.sin(t * 0.9 + 1.5) * 0.5 + 0.5));
    }

    static boolean shiftDown() {
        long w = windowHandle();
        if (w == 0L) return false;
        return GLFW.glfwGetKey(w, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(w, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    static boolean leftDown() {
        long w = windowHandle();
        if (w == 0L) return false;
        return GLFW.glfwGetMouseButton(w, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
    }

    static boolean ctrlDown() {
        long w = windowHandle();
        if (w == 0L) return false;
        return GLFW.glfwGetKey(w, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(w, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
    }

    static String trunc(String s, int n) {
        if (s == null) return "";
        return s.length() <= n ? s : s.substring(0, n) + "..";
    }

    static void gradientH(GuiGraphicsExtractor g, int x, int y, int w, int h, int c1, int c2, float alpha) {
        for (int i = 0; i < w; i += 2) {
            int col = lerp(c1, c2, i / (float) Math.max(1, w));
            g.fill(x + i, y, Math.min(x + i + 2, x + w), y + h, argb(col, alpha));
        }
    }
}

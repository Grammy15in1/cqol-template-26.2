package grami.qol.client;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;

/**
 * CS:GO-style "stretched" aspect ratio: the world is drawn as if the window were 4:3 (or whatever you pick)
 * and then stretched over the whole screen. Only works with a ratio narrower than your window.
 * (altrimenti i bordi verrebbero tagliati dal culling).
 */
public final class AspectRatio {
    private AspectRatio() {}

    public static float factor() {
        SbConfig c = SbConfig.INSTANCE;
        if (!c.aspectEnabled) return 1f;
        Window w = Minecraft.getInstance().getWindow();
        float actual = w.getWidth() / (float) Math.max(1, w.getHeight());
        float target = c.aspectNum / (float) Math.max(1, c.aspectDen);
        return Math.max(1f, actual / target);
    }

    public static void apply(Matrix4f projection) {
        float k = factor();
        if (k > 1.0001f) projection.scaleLocal(k, 1f, 1f);
    }
}

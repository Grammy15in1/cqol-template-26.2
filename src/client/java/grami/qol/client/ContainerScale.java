package grami.qol.client;

import com.mojang.blaze3d.platform.Window;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * A different GUI scale (say 3x or 4x) only for inventories, chests, enderchests, backpacks... while they are open.
 * The window scale is raised for the screen, while the HUD (chat, hotbar, scoreboard...) is
 * ridisegnato alla scala originale (vedi GameRendererMixin -> renderHud).
 */
public final class ContainerScale {
    private ContainerScale() {}

    private static Object scaledScreen = null;
    private static int previous = -1;
    private static boolean active = false;

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            int target = SbConfig.INSTANCE.containerScale;
            if (target <= 0 || !(screen instanceof AbstractContainerScreen<?>)) return;
            if (scaledScreen == screen) return;
            Window win = client.getWindow();
            int max = Math.max(1, Math.min(win.getWidth() / 320, win.getHeight() / 240));
            int use = Math.min(target, max);
            if (use == (int) win.getGuiScale()) return;
            previous = (int) win.getGuiScale();
            scaledScreen = screen;
            active = true;
            win.setGuiScale(use);
            screen.resize(win.getGuiScaledWidth(), win.getGuiScaledHeight());
            ScreenEvents.remove(screen).register(s -> restore());
        });
    }

    private static void restore() {
        if (previous > 0) {
            Minecraft.getInstance().getWindow().setGuiScale(previous);
        }
        previous = -1;
        scaledScreen = null;
        active = false;
    }

    /** Draws the HUD at its original scale while a container is enlarged. */
    public static void renderHud(Runnable vanilla, GuiGraphicsExtractor g) {
        if (!active || previous <= 0) {
            vanilla.run();
            return;
        }
        Window win = Minecraft.getInstance().getWindow();
        int cur = (int) win.getGuiScale();
        if (cur == previous) {
            vanilla.run();
            return;
        }
        float r = previous / (float) cur;
        win.setGuiScale(previous);           // the HUD works out its positions with the original scale...
        g.pose().pushMatrix();
        g.pose().scale(r, r);                // ...and is then brought back to the right size with the current scale
        try {
            vanilla.run();
        } finally {
            g.pose().popMatrix();
            win.setGuiScale(cur);
        }
    }
}

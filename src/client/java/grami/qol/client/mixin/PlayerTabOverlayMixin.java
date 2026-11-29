package grami.qol.client.mixin;

import grami.qol.client.HudStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Visual presets for the tab list: panel background, header, footer and player rows. */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    @Redirect(method = "extractRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void gqol$tabFill(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
        HudStyle.tab(g, x0, y0, x1, y1, color);
    }
}

package grami.qol.client.mixin;

import grami.qol.client.ContainerScale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Container GUI scale: keeps the HUD at the original scale while a container screen is enlarged. */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Redirect(method = "extractRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void gqol$hud(Hud hud, GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
        ContainerScale.renderHud(() -> hud.extractRenderState(g, deltaTracker), g);
    }
}

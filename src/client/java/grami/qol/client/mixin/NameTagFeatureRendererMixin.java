package grami.qol.client.mixin;

import grami.qol.client.NameTagStyle;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Nametags: nick and replace words on the text, plus a customisable background (colour, shape, padding). */
@Mixin(NameTagFeatureRenderer.class)
public abstract class NameTagFeatureRendererMixin {
    @Redirect(method = "buildGroup",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/NameTagFeatureRenderer;prepareText(Lnet/minecraft/client/gui/Font;Lnet/minecraft/client/renderer/feature/NameTagFeatureRenderer$Submit;)Lnet/minecraft/client/gui/Font$PreparedText;"))
    private Font.PreparedText gqol$nameTag(Font font, NameTagFeatureRenderer.Submit submit) {
        return NameTagStyle.prepare(font, submit);
    }
}
package grami.qol.client.mixin;

import grami.qol.client.FontSwap;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FontDescription;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Font selector: swaps the default font (even if a resource pack has its own) for the chosen one. */
@Mixin(Font.class)
public abstract class FontMixin {
    @ModifyVariable(method = "getGlyphSource", at = @At("HEAD"), argsOnly = true)
    private FontDescription gqol$swap(FontDescription description) {
        return FontSwap.map(description);
    }
}

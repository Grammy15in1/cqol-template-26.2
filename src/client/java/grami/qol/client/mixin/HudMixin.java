package grami.qol.client.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import grami.qol.client.HudStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Visual presets for the scoreboard and the hotbar. */
@Mixin(Hud.class)
public abstract class HudMixin {

    // scoreboard: title background (0) and body background (1)
    @Redirect(method = "displayScoreboardSidebar",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 0))
    private void gqol$sbHeader(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
        HudStyle.scoreboard(g, x0, y0, x1, y1, color, true);
    }

    @Redirect(method = "displayScoreboardSidebar",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 1))
    private void gqol$sbBody(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
        HudStyle.scoreboard(g, x0, y0, x1, y1, color, false);
    }

    // hotbar: background (0), selection (1), left offhand (2) and right offhand (3)
    @Redirect(method = "extractItemHotbar",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 0))
    private void gqol$hotbarBg(GuiGraphicsExtractor g, RenderPipeline p, Identifier id, int x, int y, int w, int h) {
        HudStyle.hotbarBackground(g, p, id, x, y, w, h);
    }

    @Redirect(method = "extractItemHotbar",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 1))
    private void gqol$hotbarSel(GuiGraphicsExtractor g, RenderPipeline p, Identifier id, int x, int y, int w, int h) {
        HudStyle.hotbarSelection(g, p, id, x, y, w, h);
    }

    @Redirect(method = "extractItemHotbar",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 2))
    private void gqol$hotbarOffL(GuiGraphicsExtractor g, RenderPipeline p, Identifier id, int x, int y, int w, int h) {
        HudStyle.hotbarOffhand(g, p, id, x, y, w, h);
    }

    @Redirect(method = "extractItemHotbar",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 3))
    private void gqol$hotbarOffR(GuiGraphicsExtractor g, RenderPipeline p, Identifier id, int x, int y, int w, int h) {
        HudStyle.hotbarOffhand(g, p, id, x, y, w, h);
    }
}

package grami.qol.client;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import grami.qol.client.mixin.FontAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import net.minecraft.network.chat.Component;

/**
 * Nametag drawing: applies nicks and replace words to the text and, when enabled, swaps the vanilla background for a custom
 * shape (rectangle, rounded, pill, none) built from the font's "effect" rectangles.
 */
public final class NameTagStyle {
    private NameTagStyle() {}

    public static final String[] SHAPES = {"Rect", "Rounded", "Pill", "None"};

    public static Font.PreparedText prepare(Font font, NameTagFeatureRenderer.Submit submit) {
        SbConfig c = SbConfig.INSTANCE;
        Component text = submit.text();
        Component t = Replacer.apply(text);
        int oldW = font.width(text);
        int newW = font.width(t);
        float nx = submit.x() + (oldW - newW) / 2f; // re-centre the text if its width changed
        float y = submit.y();
        int bg = submit.backgroundColor();

        boolean custom = c.ntEnabled && (bg >>> 24) != 0;
        if (!custom) {
            return font.prepareText(t.getVisualOrderText(), nx, y, submit.color(), false, false, bg);
        }

        Font.PreparedText textPrepared = font.prepareText(t.getVisualOrderText(), nx, y, submit.color(), false, false, 0);
        return new Font.PreparedText() {
            @Override
            public void visit(Font.GlyphVisitor visitor) {
                if (!"None".equals(c.ntShape)) {
                    float x0 = nx - 1 - c.ntPadX, y0 = y - 1 - c.ntPadY;
                    float x1 = nx + newW + c.ntPadX, y1 = y + 9 + c.ntPadY;
                    int argb = TextUtil.argb(c.ntColor, c.ntOpacity);
                    drawShape(font, visitor, x0, y0, x1, y1, argb, c);
                    if (c.ntAccent) {
                        int acc = TextUtil.argb(c.ntAccentColor, 100);
                        rect(font, visitor, x0, y1 - 1, x1, y1, acc, -0.02f);
                    }
                }
                textPrepared.visit(visitor);
            }

            @Override
            public ScreenRectangle bounds() {
                return textPrepared.bounds();
            }
        };
    }

    private static void rect(Font font, Font.GlyphVisitor visitor,
                             float x0, float y0, float x1, float y1, int argb, float depth) {
        if ((argb >>> 24) == 0 || x1 <= x0 || y1 <= y0) return;
        EffectGlyph effects = ((FontAccessor) font).gqol$provider().effect();
        TextRenderable e = effects.createEffect(x0, y0, x1, y1, depth, argb, 0, 0.0F);
        visitor.acceptEffect(e);
    }

    private static void drawShape(Font font, Font.GlyphVisitor visitor,
                                  float x0, float y0, float x1, float y1, int argb, SbConfig c) {
        String shape = c.ntShape == null ? "Rect" : c.ntShape;
        float h = y1 - y0;
        int r = switch (shape) {
            case "Rounded" -> Math.max(1, c.ntRadius);
            case "Pill" -> Math.max(1, (int) (h / 2f));
            default -> 0;
        };
        r = Math.min(r, (int) (h / 2f));
        if (r <= 0) {
            rect(font, visitor, x0, y0, x1, y1, argb, -0.01f);
            return;
        }
        // rows at the top and bottom with a growing inset, solid middle (rectangles that never overlap)
        float prevInset = -1;
        float segStart = y0;
        for (int i = 0; i < r; i++) {
            float dy = r - i - 0.5f;
            float inset = r - (float) Math.sqrt(Math.max(0, r * r - dy * dy));
            inset = Math.round(inset);
            if (prevInset >= 0 && inset != prevInset) {
                rect(font, visitor, x0 + prevInset, segStart, x1 - prevInset, y0 + i, argb, -0.01f);
                segStart = y0 + i;
            }
            prevInset = inset;
        }
        rect(font, visitor, x0 + prevInset, segStart, x1 - prevInset, y0 + r, argb, -0.01f);
        rect(font, visitor, x0, y0 + r, x1, y1 - r, argb, -0.01f);
        // parte bassa, speculare
        prevInset = -1;
        segStart = y1 - r;
        float[] insets = new float[r];
        for (int i = 0; i < r; i++) {
            float dy = i + 0.5f;
            float inset = r - (float) Math.sqrt(Math.max(0, r * r - dy * dy));
            insets[i] = Math.round(inset);
        }
        for (int i = 0; i < r; i++) {
            if (prevInset >= 0 && insets[i] != prevInset) {
                rect(font, visitor, x0 + prevInset, segStart, x1 - prevInset, y1 - r + i, argb, -0.01f);
                segStart = y1 - r + i;
            }
            prevInset = insets[i];
        }
        rect(font, visitor, x0 + prevInset, segStart, x1 - prevInset, y1, argb, -0.01f);
    }
}
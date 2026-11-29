package grami.qol.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Fake ban / disconnected screen with an opaque menu-style background.
 * Purely local: it does not touch the connection and sends nothing to the server.
 */
public class FakeScreen extends Screen {
    public record Seg(String text, int rgb) {}

    private static final int TILE = 8;

    private final Supplier<List<List<Seg>>> lines;
    private final String[] buttons;
    private final long closeAt;
    private int[] noise = new int[0];
    private int noiseCols = 0, noiseRows = 0;

    public FakeScreen(String title, Supplier<List<List<Seg>>> lines, String[] buttons, int autoCloseSeconds) {
        super(Component.literal(title));
        this.lines = lines;
        this.buttons = buttons;
        this.closeAt = autoCloseSeconds > 0 ? System.currentTimeMillis() + autoCloseSeconds * 1000L : Long.MAX_VALUE;
    }

    @Override
    protected void init() {
        noiseCols = this.width / TILE + 1;
        noiseRows = this.height / TILE + 1;
        noise = new int[noiseCols * noiseRows];
        Random r = new Random(1234);
        for (int i = 0; i < noise.length; i++) {
            float k = 0.70f + r.nextFloat() * 0.45f;
            int rr = Math.min(255, Math.round(0x2E * k));
            int gg = Math.min(255, Math.round(0x22 * k));
            int bb = Math.min(255, Math.round(0x18 * k));
            noise[i] = 0xFF000000 | (rr << 16) | (gg << 8) | bb;
        }
    }

    @Override
    public void tick() {
        if (System.currentTimeMillis() > closeAt) this.minecraft.gui.setScreen(null);
    }

    private int btnX() { return this.width / 2 - 100; }

    private int btnY(int i) { return this.height / 2 - 40 + 12 * lines.get().size() + 14 + i * 24; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // opaque dark tiled background (like the options menu)
        for (int ry = 0; ry < noiseRows; ry++) {
            for (int cx = 0; cx < noiseCols; cx++) {
                g.fill(cx * TILE, ry * TILE, cx * TILE + TILE, ry * TILE + TILE, noise[ry * noiseCols + cx]);
            }
        }

        int y = this.height / 2 - 40;
        for (List<Seg> line : lines.get()) {
            int total = 0;
            for (Seg s : line) total += this.font.width(s.text());
            int x = (this.width - total) / 2;
            for (Seg s : line) {
                g.text(this.font, s.text(), x, y, 0xFF000000 | s.rgb(), true);
                x += this.font.width(s.text());
            }
            y += 12;
        }

        for (int i = 0; i < buttons.length; i++) {
            int bx = btnX(), by = btnY(i);
            boolean hover = mouseX >= bx && mouseX < bx + 200 && mouseY >= by && mouseY < by + 20;
            g.fill(bx - 1, by - 1, bx + 201, by + 21, 0xFF000000);
            g.fill(bx, by, bx + 200, by + 20, hover ? 0xFF7A7A8C : 0xFF6C6C6C);
            g.fill(bx, by, bx + 200, by + 1, 0xFFB0B0B0);
            g.fill(bx, by + 19, bx + 200, by + 20, 0xFF3A3A3A);
            String label = buttons[i];
            g.text(this.font, label, bx + (200 - this.font.width(label)) / 2, by + 6, hover ? 0xFFFFFFA0 : 0xFFFFFFFF, true);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (int i = 0; i < buttons.length; i++) {
            int bx = btnX(), by = btnY(i);
            if (event.x() >= bx && event.x() < bx + 200 && event.y() >= by && event.y() < by + 20) {
                this.minecraft.gui.setScreen(null);
                return true;
            }
        }
        return true;
    }
}

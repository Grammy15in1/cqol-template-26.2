package grami.qol.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;

/** Small screen to type a text (nick, file path...) in the mod's PS2 style. */
public class TextPromptScreen extends Screen {
    private final Screen parent;
    private final String label;
    private final String initial;
    private final Consumer<String> onDone;
    private EditBox box;
    private long startNanos;
    private int bx, by, bw = 120, bh = 20;

    public TextPromptScreen(Screen parent, String label, String initial, Consumer<String> onDone) {
        super(Component.literal(label));
        this.parent = parent;
        this.label = label;
        this.initial = initial == null ? "" : initial;
        this.onDone = onDone;
    }

    @Override
    protected void init() {
        if (startNanos == 0) startNanos = System.nanoTime();
        box = new EditBox(this.font, this.width / 2 - 150, this.height / 2 - 8, 300, 20, Component.literal(label));
        box.setMaxLength(512);
        box.setValue(initial);
        addRenderableWidget(box);
        setInitialFocus(box);
        bx = this.width / 2 - bw / 2;
        by = this.height / 2 + 24;
    }

    private void done() {
        onDone.accept(box.getValue());
        SbConfig.save();
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        float t = (System.nanoTime() - startNanos) / 1e9f;
        Ps2Ui.backdrop(g, this.width, this.height, t, 1f);
        int x0 = this.width / 2 - 170, x1 = this.width / 2 + 170, y0 = this.height / 2 - 52, y1 = this.height / 2 + 56;
        Ps2Ui.panel(g, x0, y0, x1, y1);
        Ps2Ui.titleBar(g, this.font, x0, y0, x1, 18, label, 1f);
        box.extractRenderState(g, mouseX, mouseY, delta);
        boolean hov = mouseX >= bx && mouseX < bx + bw && mouseY >= by && mouseY < by + bh;
        Ps2Ui.button(g, this.font, bx, by, bw, bh, "Done", hov);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && event.x() >= bx && event.x() < bx + bw && event.y() >= by && event.y() < by + bh) {
            UiSounds.click(true);
            done();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            done();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}

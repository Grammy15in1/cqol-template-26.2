package grami.qol.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Editor for the ReplaceWords rules, in the mod's PS2 style. At most 10 rules. */
public class ReplaceEditorScreen extends Screen {
    private record Btn(int x, int y, int w, int h, String label, Runnable action) {}

    private final Screen parent;
    private final List<Btn> buttons = new ArrayList<>();
    private final List<EditBox> boxes = new ArrayList<>();
    private long startNanos;
    private int panelX0, panelX1, panelY0, panelY1;

    public ReplaceEditorScreen(Screen parent) {
        super(Component.literal("Replace words"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (startNanos == 0) startNanos = System.nanoTime();
        buttons.clear();
        boxes.clear();
        List<SbConfig.ReplaceRule> rules = SbConfig.INSTANCE.replaceRules;
        int left = this.width / 2 - 160;
        for (int i = 0; i < rules.size(); i++) {
            SbConfig.ReplaceRule r = rules.get(i);
            int y = 52 + i * 24;
            EditBox from = new EditBox(this.font, left, y, 130, 20, Component.literal("from"));
            from.setMaxLength(64);
            from.setValue(r.from);
            from.setResponder(s -> r.from = s);
            EditBox to = new EditBox(this.font, left + 140, y, 130, 20, Component.literal("to"));
            to.setMaxLength(64);
            to.setValue(r.to);
            to.setResponder(s -> r.to = s);
            addRenderableWidget(from);
            addRenderableWidget(to);
            boxes.add(from);
            boxes.add(to);
            final int idx = i;
            buttons.add(new Btn(left + 280, y, 20, 20, "X", () -> {
                rules.remove(idx);
                rebuildWidgets();
            }));
        }
        int by = 52 + rules.size() * 24 + 8;
        if (rules.size() < 10) {
            buttons.add(new Btn(left, by, 120, 20, "+ Add rule", () -> {
                rules.add(new SbConfig.ReplaceRule());
                rebuildWidgets();
            }));
        }
        buttons.add(new Btn(left + 180, by, 120, 20, "Done", this::onClose));
        panelX0 = left - 16;
        panelX1 = left + 316;
        panelY0 = 14;
        panelY1 = by + 20 + 14;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        float t = (System.nanoTime() - startNanos) / 1e9f;
        Ps2Ui.backdrop(g, this.width, this.height, t, 1f);
        Ps2Ui.panel(g, panelX0, panelY0, panelX1, panelY1);
        Ps2Ui.titleBar(g, this.font, panelX0, panelY0, panelX1, 18, "Replace words", 1f);
        int left = this.width / 2 - 160;
        Ps2Ui.text(g, this.font, "Replace", left, 40, UiKit.argb(Theme.dim(), 1f), false);
        Ps2Ui.text(g, this.font, "With", left + 140, 40, UiKit.argb(Theme.dim(), 1f), false);
        for (EditBox b : boxes) b.extractRenderState(g, mouseX, mouseY, delta);
        for (Btn b : buttons) {
            boolean hov = mouseX >= b.x && mouseX < b.x + b.w && mouseY >= b.y && mouseY < b.y + b.h;
            Ps2Ui.button(g, this.font, b.x, b.y, b.w, b.h, b.label, hov);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Btn b : buttons) {
                if (event.x() >= b.x && event.x() < b.x + b.w && event.y() >= b.y && event.y() < b.y + b.h) {
                    UiSounds.click(true);
                    b.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        SbConfig.save();
        this.minecraft.gui.setScreen(parent);
    }
}

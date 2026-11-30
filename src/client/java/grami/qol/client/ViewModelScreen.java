package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;

import java.util.ArrayList;
import java.util.List;

/**
 * Live view model editor: the screen stays clear so you can see your hand and item while you edit.
 * Left drag moves (X/Y), right drag rotates, the wheel changes depth (Z),
 * Ctrl + wheel scales and Shift + wheel rolls (Z rotation). The sliders on the right are for exact values.
 */
public class ViewModelScreen extends Screen {
    private static final int PW = 168;

    private final Screen parent;
    private final List<Setting> settings = new ArrayList<>();
    private final Setting posX, posY, posZ, rotX, rotY, rotZ, scX, scY, scZ;
    private float accX, accY, accRX, accRY;
    private int scroll = 0;
    private long lastNanos, startNanos;
    private boolean dragMove = false, dragRot = false;
    private double lastMx, lastMy;

    public ViewModelScreen(Screen parent) {
        super(Component.literal("View model editor"));
        this.parent = parent;
        SbConfig c = SbConfig.INSTANCE;
        c.vmEnabled = true;
        posX = Setting.slider("Pos X", -150, 150, () -> SbConfig.INSTANCE.vmX, v -> SbConfig.INSTANCE.vmX = v);
        posY = Setting.slider("Pos Y", -150, 150, () -> SbConfig.INSTANCE.vmY, v -> SbConfig.INSTANCE.vmY = v);
        posZ = Setting.slider("Pos Z", -150, 150, () -> SbConfig.INSTANCE.vmZ, v -> SbConfig.INSTANCE.vmZ = v);
        rotX = Setting.slider("Rot X", -180, 180, () -> SbConfig.INSTANCE.vmRotX, v -> SbConfig.INSTANCE.vmRotX = v);
        rotY = Setting.slider("Rot Y", -180, 180, () -> SbConfig.INSTANCE.vmRotY, v -> SbConfig.INSTANCE.vmRotY = v);
        rotZ = Setting.slider("Rot Z", -180, 180, () -> SbConfig.INSTANCE.vmRotZ, v -> SbConfig.INSTANCE.vmRotZ = v);
        scX = Setting.slider("Scale X %", 10, 300, () -> SbConfig.INSTANCE.vmScaleX, v -> SbConfig.INSTANCE.vmScaleX = v);
        scY = Setting.slider("Scale Y %", 10, 300, () -> SbConfig.INSTANCE.vmScaleY, v -> SbConfig.INSTANCE.vmScaleY = v);
        scZ = Setting.slider("Scale Z %", 10, 300, () -> SbConfig.INSTANCE.vmScaleZ, v -> SbConfig.INSTANCE.vmScaleZ = v);
        settings.add(posX); settings.add(posY); settings.add(posZ);
        settings.add(rotX); settings.add(rotY); settings.add(rotZ);
        settings.add(scX); settings.add(scY); settings.add(scZ);
        settings.add(Setting.toggle("Apply to hand", () -> SbConfig.INSTANCE.vmAffectHand, v -> SbConfig.INSTANCE.vmAffectHand = v));
        settings.add(Setting.toggle("Apply to offhand", () -> SbConfig.INSTANCE.vmAffectOffhand, v -> SbConfig.INSTANCE.vmAffectOffhand = v));
        settings.add(Setting.cycle("Equip style", ViewModel.EQUIP_STYLES, () -> SbConfig.INSTANCE.vmEquipStyle, v -> SbConfig.INSTANCE.vmEquipStyle = v));
        settings.add(Setting.slider("Equip anim %", 0, 200, () -> SbConfig.INSTANCE.vmEquip, v -> SbConfig.INSTANCE.vmEquip = v));
        settings.add(Setting.cycle("Swing style", ViewModel.SWING_STYLES, () -> SbConfig.INSTANCE.vmSwingStyle, v -> SbConfig.INSTANCE.vmSwingStyle = v));
        settings.add(Setting.action("Inspect now", ViewModel::triggerInspect));
        settings.add(Setting.action("Reset all (vanilla)", ViewModel::reset));
        settings.add(Setting.action("Done", this::onClose));
    }

    @Override
    protected void init() {
        if (startNanos == 0) startNanos = lastNanos = System.nanoTime();
    }

    @Override
    public boolean isPauseScreen() {
        return false;                   // the game keeps running so you see the swing and the item in real time
    }

    private static boolean rightDown() {
        var win = net.minecraft.client.Minecraft.getInstance().getWindow();
        long w = win != null ? win.handle() : 0L;
        return w != 0L && org.lwjgl.glfw.GLFW.glfwGetMouseButton(w,
                org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
    }

    private int totalHeight() {
        int h = 0;
        for (Setting s : settings) h += SettingUi.height(s);
        return h;
    }

    private int panelX() { return this.width - PW - 8; }

    private boolean overPanel(double mx) { return mx >= panelX() - 4; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        float t = (now - startNanos) / 1e9f;
        int accA = Theme.accent(), accB = accA;
        boolean leftDown = UiKit.leftDown();

        int px = panelX();
        int viewTop = 30;
        int viewH = this.height - viewTop - 12;
        int total = totalHeight();
        scroll = Math.max(0, Math.min(Math.max(0, total - viewH), scroll));

        // panel on the right (the rest of the screen stays free so you can see the item)
        Ps2Ui.panel(g, px, 8, px + PW, this.height - 8);
        Ps2Ui.titleBar(g, this.font, px, 8, px + PW, 20, "View model", 1f);

        g.enableScissor(px, viewTop, px + PW, viewTop + viewH);
        int y = viewTop - scroll;
        for (Setting s : settings) {
            int h = SettingUi.height(s);
            boolean hov = !SliderPopup.isOpen() && mouseX >= px + 3 && mouseX < px + PW - 3 && mouseY >= y && mouseY < y + h
                    && mouseY >= viewTop && mouseY < viewTop + viewH;
            SettingUi.update(s, hov, dt);
            if (s.dragging) {
                if (leftDown) SettingUi.dragUpdate(s, px + 3, PW - 6, mouseX);
                else s.dragging = false;
            }
            if (y + h > viewTop && y < viewTop + viewH) SettingUi.draw(g, this.font, s, px + 3, y, PW - 6, h, 1f, accA);
            y += h;
        }
        g.disableScissor();

        // aiuto in basso a sinistra
        String help = "Drag: move  |  Right-drag: rotate  |  Wheel: depth  |  Ctrl+Wheel: scale  |  Shift+Wheel: roll  |  Esc: done";
        int hw = this.font.width(help);
        UiDraw.rrect(g, 8, this.height - 22, 16 + hw, this.height - 8, 7, UiKit.argb(0x000000, 0.55f));
        g.text(this.font, help, 12, this.height - 19, UiKit.argb(0xFFFFFF, 0.95f), false);

        // trascinamento nell'area libera
        if (!leftDown) dragMove = false;
        if (!rightDown()) dragRot = false;
        if (dragMove || dragRot) {
            double dx = mouseX - lastMx, dy = mouseY - lastMy;
            Minecraft mc = Minecraft.getInstance();
            int inv = (mc.player != null && mc.player.getMainArm() == HumanoidArm.LEFT) ? -1 : 1;
            if (dragMove) {
                accX += (float) dx * 0.5f * inv;
                accY -= (float) dy * 0.5f;
                int ix = (int) accX, iy = (int) accY;
                accX -= ix;
                accY -= iy;
                if (ix != 0) SettingUi.setClamped(posX, posX.getI.getAsInt() + ix);
                if (iy != 0) SettingUi.setClamped(posY, posY.getI.getAsInt() + iy);
            } else {
                accRY += (float) dx * 0.6f;
                accRX += (float) dy * 0.6f;
                int ix = (int) accRX, iy = (int) accRY;
                accRX -= ix;
                accRY -= iy;
                if (ix != 0) SettingUi.setClamped(rotX, rotX.getI.getAsInt() + ix);
                if (iy != 0) SettingUi.setClamped(rotY, rotY.getI.getAsInt() + iy);
            }
        }
        lastMx = mouseX;
        lastMy = mouseY;

        SliderPopup.draw(g, this.font, this.width, this.height, mouseX, mouseY, dt, accA, leftDown);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int btn = event.button();
        if (SliderPopup.mouseClicked(mx, my, btn)) return true;
        if (overPanel(mx)) {
            int px = panelX();
            int y = 30 - scroll;
            for (Setting s : settings) {
                int h = SettingUi.height(s);
                if (my >= y && my < y + h && my >= 30 && mx >= px + 3 && mx < px + PW - 3) {
                    SettingUi.click(s, px + 3, y, PW - 6, h, mx, my, btn, this);
                    return true;
                }
                y += h;
            }
            return true;
        }
        lastMx = mx;
        lastMy = my;
        if (btn == 0) dragMove = true;
        else if (btn == 1) dragRot = true;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (SliderPopup.isOpen()) {
            SliderPopup.scroll(scrollY);
            return true;
        }
        if (overPanel(mouseX)) {
            scroll = Math.max(0, scroll - (int) (scrollY * 18));
            return true;
        }
        int d = scrollY > 0 ? 1 : -1;
        if (UiKit.ctrlDown()) {
            for (Setting s : new Setting[]{scX, scY, scZ}) SettingUi.setClamped(s, s.getI.getAsInt() + d * 3);
        } else if (UiKit.shiftDown()) {
            SettingUi.setClamped(rotZ, rotZ.getI.getAsInt() + d * 3);
        } else {
            SettingUi.setClamped(posZ, posZ.getI.getAsInt() + d * 3);
        }
        return true;
    }

    @Override
    public void onClose() {
        if (SliderPopup.isOpen()) {
            SliderPopup.close();
            return;
        }
        SbConfig.save();
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override
    public void removed() {
        SbConfig.save();
    }
}

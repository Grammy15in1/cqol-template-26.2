package grami.qol.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Black screen shown when the daily limit is reached. "Disconnect" does exactly what the pause menu does:
 * it closes the connection without sending any special packet to the server.
 */
public class BlackScreen extends Screen {
    private final long disconnectAt;
    private boolean done = false;

    public BlackScreen(int graceSeconds) {
        super(Component.literal("Playtime limit"));
        this.disconnectAt = System.currentTimeMillis() + Math.max(3, graceSeconds) * 1000L;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void tick() {
        if (!done && SbConfig.INSTANCE.limitAutoDisconnect && System.currentTimeMillis() >= disconnectAt) {
            done = true;
            PlaytimeLimit.disconnect(this.minecraft);
        }
    }

    private int bx() { return this.width / 2 - 80; }
    private int by() { return this.height / 2 + 30; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, this.width, this.height, 0xFF000000);
        String l1 = "Daily playtime limit reached";
        String l2 = "You set this limit yourself. Time for a break!";
        String l3;
        if (SbConfig.INSTANCE.limitAutoDisconnect) {
            long left = Math.max(0, (disconnectAt - System.currentTimeMillis()) / 1000);
            l3 = "Disconnecting in " + left + "s";
        } else {
            l3 = "Use the button below to leave the server";
        }
        g.text(this.font, l1, (this.width - this.font.width(l1)) / 2, this.height / 2 - 20, 0xFFFFFFFF, true);
        g.text(this.font, l2, (this.width - this.font.width(l2)) / 2, this.height / 2 - 6, 0xFFAAAAAA, true);
        g.text(this.font, l3, (this.width - this.font.width(l3)) / 2, this.height / 2 + 8, 0xFFAAAAAA, true);
        boolean hover = mouseX >= bx() && mouseX < bx() + 160 && mouseY >= by() && mouseY < by() + 20;
        g.fill(bx(), by(), bx() + 160, by() + 20, hover ? 0xFF444444 : 0xFF222222);
        String label = "Disconnect now";
        g.text(this.font, label, bx() + (160 - this.font.width(label)) / 2, by() + 6, 0xFFFFFFFF, true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.x() >= bx() && event.x() < bx() + 160 && event.y() >= by() && event.y() < by() + 20) {
            done = true;
            PlaytimeLimit.disconnect(this.minecraft);
        }
        return true;
    }
}

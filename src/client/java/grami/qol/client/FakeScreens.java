package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static grami.qol.client.FakeScreen.Seg;

public final class FakeScreens {
    private FakeScreens() {}

    private static final int GRAY = 0xAAAAAA, WHITE = 0xFFFFFF, RED = 0xFF5555, AQUA = 0x55FFFF;

    private static List<Seg> line(Seg... segs) {
        return new ArrayList<>(List.of(segs));
    }

    public static void openBan() {
        SbConfig c = SbConfig.INSTANCE;
        long end = System.currentTimeMillis() + c.fakeBanHours * 3_600_000L;
        String banId = "#" + Long.toHexString(new Random().nextLong() & 0xFFFFFFFFFFL).toUpperCase();
        Minecraft.getInstance().gui.setScreen(new FakeScreen("Failed to connect", () -> {
            long rem = Math.max(0, (end - System.currentTimeMillis()) / 1000);
            List<List<Seg>> l = new ArrayList<>();
            l.add(line(new Seg("Failed to connect to the server", GRAY)));
            l.add(line());
            l.add(line(new Seg("You are temporarily banned for ", RED),
                    new Seg(TextUtil.formatDuration(rem), WHITE),
                    new Seg(" from this server!", RED)));
            l.add(line());
            l.add(line(new Seg("Reason: ", GRAY), new Seg(c.fakeBanReason, WHITE)));
            l.add(line(new Seg("Find out more: ", GRAY), new Seg("https://www.hypixel.net/watchdog", AQUA)));
            l.add(line());
            l.add(line(new Seg("Ban ID: ", GRAY), new Seg(banId, WHITE)));
            l.add(line(new Seg("Sharing your Ban ID may affect the processing of your appeal!", GRAY)));
            return l;
        }, new String[]{"Back to server list", "Reconnect"}, c.fakeBanAutoCloseSeconds));
    }

    public static void openDisconnect() {
        Minecraft.getInstance().gui.setScreen(new FakeScreen("Disconnected", () -> {
            List<List<Seg>> l = new ArrayList<>();
            l.add(line(new Seg("Disconnected", WHITE)));
            l.add(line());
            l.add(line(new Seg("Timed out", WHITE)));
            return l;
        }, new String[]{"Back to server list"}, 0));
    }

    /**
     * Fake drop: the message goes through the same handler as real server messages,
     * so other mods and trackers see it too. It all stays local: nothing is sent to the server.
     */
    public static void fakeDrop() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        SbConfig c = SbConfig.INSTANCE;
        String raw = c.fakeDropTemplate
                .replace("{item}", c.fakeDropItem)
                .replace("{mf}", String.valueOf(c.fakeDropMagicFind));
        Component msg = LegacyText.parse(raw);
        ClientPacketListener conn = mc.getConnection();
        if (conn != null) conn.handleSystemChat(new ClientboundSystemChatPacket(msg, false));
        else mc.player.sendSystemMessage(msg);
    }
}

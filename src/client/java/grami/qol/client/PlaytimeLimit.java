package grami.qol.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;

import java.time.LocalDate;

/** Daily playtime limit: when it runs out the screen goes black and the only option is to leave the server. */
public final class PlaytimeLimit {
    private PlaytimeLimit() {}

    private static long lastMs = 0;
    private static long lastSave = 0;
    private static boolean warned10 = false;
    private static boolean warned1 = false;

    private static boolean tracking(Minecraft mc, SbConfig c) {
        ServerData sd = mc.getCurrentServer();
        if (mc.level == null || sd == null) return false;
        return !c.limitOnlyHypixel || sd.ip.toLowerCase().contains("hypixel.net");
    }

    public static long remainingMs() {
        SbConfig c = SbConfig.INSTANCE;
        return c.limitMinutes * 60_000L - c.limitUsedMs;
    }

    public static void resetToday() {
        SbConfig.INSTANCE.limitUsedMs = 0;
        warned10 = false;
        warned1 = false;
        SbConfig.save();
    }

    public static void tick(Minecraft mc) {
        SbConfig c = SbConfig.INSTANCE;
        long now = System.currentTimeMillis();
        long delta = lastMs == 0 ? 0 : Math.min(now - lastMs, 2000);
        lastMs = now;

        long day = LocalDate.now().toEpochDay();
        if (c.limitDay != day) {
            c.limitDay = day;
            c.limitUsedMs = 0;
            warned10 = false;
            warned1 = false;
            SbConfig.save();
        }
        if (!c.limitEnabled) return;

        boolean tracking = tracking(mc, c);
        if (tracking) c.limitUsedMs += delta;
        if (now - lastSave > 30_000) {
            lastSave = now;
            SbConfig.save();
        }

        long rem = remainingMs();
        if (tracking && mc.player != null) {
            if (rem <= 600_000 && rem > 0 && !warned10 && c.limitMinutes > 12) {
                warned10 = true;
                mc.player.sendSystemMessage(Component.literal("Playtime limit: 10 minutes left today.").withStyle(ChatFormatting.YELLOW));
            }
            if (rem <= 60_000 && rem > 0 && !warned1) {
                warned1 = true;
                mc.player.sendSystemMessage(Component.literal("Playtime limit: 1 minute left!").withStyle(ChatFormatting.RED));
            }
        }
        if (rem <= 0 && tracking && !(mc.gui.screen() instanceof BlackScreen)) {
            mc.gui.setScreen(new BlackScreen(c.limitGraceSeconds));
        }
    }

    static void disconnect(Minecraft mc) {
        if (mc.getConnection() != null) {
            mc.getConnection().getConnection().disconnect(Component.literal("Daily playtime limit reached"));
        }
    }
}

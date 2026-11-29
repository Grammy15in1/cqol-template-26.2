package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.AABB;

public final class FishingAlert {
    private static boolean biting = false;
    private static boolean wasBiting = false;
    private static long forcedUntil = 0;

    public static boolean isActive() {
        return biting || System.currentTimeMillis() < forcedUntil;
    }

    public static void forceFor(long millis) {
        forcedUntil = System.currentTimeMillis() + millis;
    }

    /** Anteprima: overlay + suono (se attivo). */
    public static void test() {
        forceFor(2500);
        playSound();
    }

    private static void playSound() {
        SbConfig c = SbConfig.INSTANCE;
        if (c.fishingSoundEnabled) SoundPlayer.playChoice(c.fishingSoundPreset, c.fishingSoundPath, c.fishingSoundVolume);
    }

    public static void tick(Minecraft mc) {
        wasBiting = biting;
        biting = detect(mc);
        if (biting && !wasBiting) playSound();
    }

    private static boolean detect(Minecraft mc) {
        if (!SbConfig.INSTANCE.fishingEnabled) return false;
        if (mc.player == null || mc.level == null) return false;
        FishingHook hook = mc.player.fishing; // your own bobber
        if (hook == null) return false;
        AABB area = hook.getBoundingBox().inflate(3.0);
        for (Entity e : mc.level.getEntities(hook, area)) {
            Component name = e.getCustomName();
            if (name != null && name.getString().contains("!!!")) return true;
        }
        return false;
    }
}

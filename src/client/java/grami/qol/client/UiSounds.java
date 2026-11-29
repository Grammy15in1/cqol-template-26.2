package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Menu sounds. They are local only (nothing goes to the server). */
final class UiSounds {
    private UiSounds() {}

    private static void play(SoundInstance s) {
        if (!SbConfig.INSTANCE.uiSounds) return;
        Minecraft.getInstance().getSoundManager().play(s);
    }

    static void click(boolean on) {
        play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, on ? 1.25f : 0.85f));
    }

    static void open() {
        play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.3f));
    }

    static void expand(boolean open) {
        play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, open ? 1.6f : 1.0f));
    }

    /** A satisfying tick while dragging a slider; the pitch rises with the value. */
    static void tick(float frac) {
        play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT, 0.6f + UiKit.clamp01(frac) * 1.4f));
    }
}

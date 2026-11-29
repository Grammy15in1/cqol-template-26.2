package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Short sounds bundled with the mod (assets/gqol/presets/*.wav) so nobody has to hunt for a .wav file. */
public final class SoundPresets {
    private SoundPresets() {}

    public static final String CUSTOM = "Custom file";
    public static final String VANILLA = "Vanilla";

    private static final String[] BUILT_IN = {"Ding", "Bell", "Chime", "Coin", "Pling", "Marimba", "Sonar", "Bubble", "Alarm", "Splash"};
    private static final Map<String, byte[]> CACHE = new HashMap<>();

    /** Options for sounds that must always play something (the fishing alert). */
    public static String[] forAlert() {
        String[] out = new String[BUILT_IN.length + 1];
        out[0] = CUSTOM;
        System.arraycopy(BUILT_IN, 0, out, 1, BUILT_IN.length);
        return out;
    }

    /** Options for hit and kill sounds, which can also stay vanilla. */
    public static String[] forHits() {
        String[] out = new String[BUILT_IN.length + 2];
        out[0] = VANILLA;
        out[1] = CUSTOM;
        System.arraycopy(BUILT_IN, 0, out, 2, BUILT_IN.length);
        return out;
    }

    /** Raw wav bytes of a built-in preset, or null if the name is not one. */
    static byte[] load(String name) {
        byte[] cached = CACHE.get(name);
        if (cached != null) return cached;
        try {
            Identifier id = Identifier.fromNamespaceAndPath("gqol", "presets/" + name.toLowerCase(Locale.ROOT) + ".wav");
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(id);
            if (res.isEmpty()) return null;
            try (InputStream in = res.get().open()) {
                byte[] data = in.readAllBytes();
                CACHE.put(name, data);
                return data;
            }
        } catch (Exception e) {
            SbConfig.LOGGER.warn("Could not load sound preset '{}': {}", name, e.toString());
            return null;
        }
    }
}

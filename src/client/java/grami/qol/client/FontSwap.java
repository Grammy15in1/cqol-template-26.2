package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Font selector. Fonts are defined in assets/gqol/font/<id>.json (a ttf plus the vanilla font as a fallback for symbols).
 * The selector lists every font; the ones without a .ttf file are marked "(no file)" and change nothing.
 */
public final class FontSwap {
    private FontSwap() {}

    static final String MISSING = " (no file)";

    /** {display name, file id}. */
    static final String[][] FONTS = {
            {"Poppins Bold", "poppinsbold"}, {"Outfit Bold", "outfitbold"},
            {"Liberation Sans Bold", "liberationsansbold"}, {"Jura", "jura"},
            {"Roboto", "roboto"}, {"Open Sans", "opensans"}, {"Lato", "lato"}, {"Montserrat", "montserrat"},
            {"Inter", "inter"}, {"Poppins", "poppins"}, {"Nunito", "nunito"}, {"Noto Sans", "notosans"},
            {"Fira Sans", "firasans"}, {"Source Sans", "sourcesans"}, {"Arimo (Arial-like)", "arimo"},
            {"JetBrains Mono", "jetbrainsmono"},
            {"Arial", "arial"}, {"Segoe UI", "segoeui"}, {"Verdana", "verdana"}, {"Tahoma", "tahoma"},
            {"Calibri", "calibri"}, {"Consolas", "consolas"}
    };

    private static String cachedName = null;
    private static FontDescription cachedDesc = null;

    private static boolean exists(String id) {
        try {
            return Minecraft.getInstance().getResourceManager()
                    .getResource(Identifier.fromNamespaceAndPath("gqol", "font/" + id + ".ttf")).isPresent();
        } catch (Exception e) {
            return false;
        }
    }

    /** Every option of the selector (the ones without a file get a suffix). */
    public static String[] options() {
        List<String> out = new ArrayList<>();
        out.add("Default");
        for (String[] f : FONTS) out.add(exists(f[1]) ? f[0] : f[0] + MISSING);
        return out.toArray(new String[0]);
    }

    /** Font used for the menu texts (null = vanilla font). */
    public static FontDescription descFor(String name) {
        if (name == null || name.equals("Default")) return null;
        String base = name.endsWith(MISSING) ? name.substring(0, name.length() - MISSING.length()) : name;
        for (String[] f : FONTS) {
            if (f[0].equals(base) && exists(f[1])) return new FontDescription.Resource(Identifier.fromNamespaceAndPath("gqol", f[1]));
        }
        return null;
    }

    public static List<String> report() {
        List<String> out = new ArrayList<>();
        out.add("Put .ttf files in src/main/resources/assets/gqol/font/ (lowercase names), then restart the game.");
        for (String[] f : FONTS) out.add(f[0] + ": " + (exists(f[1]) ? "OK" : "missing " + f[1] + ".ttf"));
        return out;
    }

    /** Called for every glyph lookup, so it has to be very fast when the font is "Default". */
    public static FontDescription map(FontDescription d) {
        String name = SbConfig.INSTANCE.fontName;
        if (name == null || name.equals("Default") || name.endsWith(MISSING)) return d;
        if (!d.equals(FontDescription.DEFAULT)) return d;
        if (!name.equals(cachedName)) {
            cachedName = name;
            cachedDesc = null;
            for (String[] f : FONTS) {
                if (f[0].equals(name)) cachedDesc = new FontDescription.Resource(Identifier.fromNamespaceAndPath("gqol", f[1]));
            }
        }
        return cachedDesc == null ? d : cachedDesc;
    }
}

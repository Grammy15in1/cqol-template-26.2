package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * A theme that follows the Skyblock island or area you are in. The area is read from the "Area: ..." line of the tab list.
 * Pick the "Island" preset for the scoreboard, tab list and hotbar to use it. "Preview island" lets you try any area by hand.
 */
public final class IslandTheme {
    private IslandTheme() {}

    public enum Fx { NONE, SNOW, EMBERS, STARS, BUBBLES, DUST, LEAVES, SPARKS, WEBS }

    public record Pal(String name, int primary, int light, int dark, int darker, Fx fx) {}

    private static final Pal DEFAULT = new Pal("Default", 0x3BC9FF, 0xBFEFFF, 0x06233F, 0x031325, Fx.BUBBLES);

    private static final Pal[] ALL = {
            new Pal("Hub", 0x55D66B, 0xC9FFD2, 0x0C2A18, 0x07170D, Fx.LEAVES),
            new Pal("Private Island", 0x7CE05A, 0xE4FFC9, 0x13301A, 0x0A1B0F, Fx.LEAVES),
            new Pal("Garden", 0xFF9DC4, 0xFFE0EE, 0x2E1424, 0x1A0B14, Fx.LEAVES),
            new Pal("Park / Woods", 0x3FAE4F, 0xBFEFC5, 0x0B2412, 0x06130A, Fx.LEAVES),
            new Pal("Farming Islands", 0xFFD23F, 0xFFF0B0, 0x2E2608, 0x1A1504, Fx.DUST),
            new Pal("Mushroom Desert", 0xFF6B6B, 0xFFE0E0, 0x2E1010, 0x1A0808, Fx.DUST),
            new Pal("Gold Mine / Deep Caverns", 0x6EC8E0, 0xD2F3FF, 0x10242C, 0x08141A, Fx.SPARKS),
            new Pal("Dwarven Mines", 0x40C4FF, 0xC9F0FF, 0x0A2230, 0x05121A, Fx.SPARKS),
            new Pal("Crystal Hollows", 0xC77DFF, 0xF0D9FF, 0x1F0F33, 0x10081C, Fx.STARS),
            new Pal("Spider's Den", 0xE0467C, 0xFFC2D6, 0x2A0F1D, 0x16080F, Fx.WEBS),
            new Pal("The End", 0xAA66FF, 0xE3D0FF, 0x140A24, 0x090412, Fx.STARS),
            new Pal("Crimson Isle", 0xFF5A1F, 0xFFD2B8, 0x2A0E06, 0x160703, Fx.EMBERS),
            new Pal("Jerry's Workshop", 0xBFE9FF, 0xFFFFFF, 0x10202E, 0x08111A, Fx.SNOW),
            new Pal("Backwater Bayou", 0x7BC96F, 0xD6FFCF, 0x0E2418, 0x07130C, Fx.BUBBLES),
            new Pal("Galatea", 0x2DD4A0, 0xC2FFEA, 0x082A22, 0x04160F, Fx.LEAVES),
            new Pal("Dungeons", 0xFF5252, 0xFFCFCF, 0x161616, 0x0B0B0B, Fx.NONE),
            new Pal("The Rift", 0xD36BFF, 0xF4D6FF, 0x240F33, 0x12081B, Fx.SPARKS),
    };

    private static String detected = "";
    private static long lastScan = 0;

    /** Called every client tick: re-reads the area about every 2 seconds. */
    public static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (now - lastScan < 2000) return;
        lastScan = now;
        ClientPacketListener conn = mc.getConnection();
        if (conn == null) {
            detected = "";
            return;
        }
        for (PlayerInfo info : conn.getOnlinePlayers()) {
            Component dn = info.getTabListDisplayName();
            if (dn == null) continue;
            String s = TextUtil.strip(dn.getString()).trim();
            if (s.startsWith("Area:")) {
                detected = s.substring(5).trim();
                return;
            }
            if (s.startsWith("Dungeon:")) {
                detected = "Dungeon";
                return;
            }
        }
    }

    public static String areaName() { return detected.isEmpty() ? "(not detected)" : detected; }

    public static String[] previewOptions() {
        String[] out = new String[ALL.length + 1];
        out[0] = "Auto";
        for (int i = 0; i < ALL.length; i++) out[i + 1] = ALL[i].name;
        return out;
    }

    private static boolean has(String s, String... keys) {
        for (String k : keys) if (s.contains(k)) return true;
        return false;
    }

    private static Pal byName(String n) {
        for (Pal p : ALL) if (p.name.equals(n)) return p;
        return DEFAULT;
    }

    /** The palette for the name of a Skyblock area. */
    private static Pal forArea(String area) {
        String s = area.toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return DEFAULT;
        if (has(s, "dungeon", "catacombs")) return byName("Dungeons");
        if (has(s, "jerry", "winter", "glacial cave")) return byName("Jerry's Workshop");
        if (has(s, "bayou", "backwater")) return byName("Backwater Bayou");
        if (has(s, "galatea", "verdant", "murkwater")) return byName("Galatea");
        if (has(s, "rift", "wyld", "mirrorverse", "dreadfarm", "stillgore", "enigma", "colosseum", "black lagoon")) return byName("The Rift");
        if (has(s, "crimson", "blazing", "dragontail", "scarleton", "smoldering", "burning desert", "kuudra", "magma chamber", "dojo", "cathedral", "stronghold", "mystic marsh")) return byName("Crimson Isle");
        if (has(s, "the end", "dragon's nest", "void ")) return byName("The End");
        if (has(s, "spider", "arachne", "gravel mines", "top of nest")) return byName("Spider's Den");
        if (has(s, "crystal", "nucleus", "goblin", "precursor", "magma fields", "fairy grotto", "jungle", "mithril")) return byName("Crystal Hollows");
        if (has(s, "dwarven", "forge", "glacite", "royal palace", "ice wall", "aristocrat", "cliffside", "rampart", "palace bridge", "barracks", "hanging court", "far reserve", "great ice")) return byName("Dwarven Mines");
        if (has(s, "gold mine", "deep caverns", "gunpowder", "lapis", "pigmen", "slimehill", "diamond reserve", "obsidian sanctuary")) return byName("Gold Mine / Deep Caverns");
        if (has(s, "mushroom", "glowing mushroom")) return byName("Mushroom Desert");
        if (has(s, "farm", "barn", "desert", "oasis", "jake", "trapper")) return byName("Farming Islands");
        if (has(s, "garden")) return byName("Garden");
        if (has(s, "private", "your island")) return byName("Private Island");
        if (has(s, "park", "woods", "thicket", "savanna", "howling")) return byName("Park / Woods");
        if (has(s, "hub", "village", "auction", "bazaar", "wizard", "ruins", "graveyard", "coal mine", "mountain", "fisherman", "farm")) return byName("Hub");
        return DEFAULT;
    }

    /** The current palette: the one for your area, or the one picked in "Preview island". */
    public static Pal pal() {
        String prev = SbConfig.INSTANCE.islandPreview;
        if (prev != null && !prev.equals("Auto")) return byName(prev);
        return forArea(detected);
    }

    /** Animated effect inside the panels (very few draw calls: about 9 dots at most). */
    public static void decorate(GuiGraphicsExtractor g, Pal p, int x0, int y0, int x1, int y1, float a, float t) {
        int w = x1 - x0, h = y1 - y0;
        if (w < 10 || h < 8) return;
        g.fillGradient(x0 + 2, y0 + 1, x1 - 2, y0 + 1 + Math.max(3, h / 4), UiKit.argb(p.light, 0.14f * a), UiKit.argb(p.light, 0f));
        int n = Math.max(3, Math.min(9, w * h / 1500));
        switch (p.fx) {
            case SNOW -> {
                for (int i = 0; i < n; i++) {
                    int x = x0 + 2 + (int) ((i * 37 + Math.sin(t + i) * 4 + w) % Math.max(1, w - 4));
                    int y = y0 + (int) ((t * (8 + i % 3 * 3) + i * 19) % Math.max(1, h));
                    g.fill(x, y, x + 2, y + 2, UiKit.argb(0xFFFFFF, 0.65f * a));
                }
            }
            case EMBERS -> {
                g.fillGradient(x0 + 2, y1 - Math.max(4, h / 3), x1 - 2, y1 - 1, UiKit.argb(p.primary, 0f), UiKit.argb(p.primary, 0.26f * a));
                for (int i = 0; i < n; i++) {
                    int x = x0 + 3 + (i * 41) % Math.max(1, w - 6);
                    int y = y1 - 2 - (int) ((t * (7 + i % 4 * 2) + i * 17) % Math.max(1, h));
                    g.fill(x, y, x + 2, y + 2, UiKit.argb(0xFFB347, 0.55f * a));
                }
            }
            case STARS -> {
                for (int i = 0; i < n; i++) {
                    int x = x0 + 3 + (i * 53) % Math.max(1, w - 6), y = y0 + 3 + (i * 29) % Math.max(1, h - 6);
                    float tw = 0.35f + 0.65f * (float) (Math.sin(t * 2.0 + i * 1.7) * 0.5 + 0.5);
                    g.fill(x, y, x + 1, y + 1, UiKit.argb(0xFFFFFF, tw * a));
                    if (i % 3 == 0) {
                        g.fill(x - 1, y, x + 2, y + 1, UiKit.argb(p.light, 0.4f * tw * a));
                        g.fill(x, y - 1, x + 1, y + 2, UiKit.argb(p.light, 0.4f * tw * a));
                    }
                }
            }
            case BUBBLES -> {
                for (int i = 0; i < n; i++) {
                    int x = x0 + 4 + (int) ((i * 47 + Math.sin(t * 0.9 + i) * 3 + w) % Math.max(1, w - 8));
                    int y = y1 - 3 - (int) ((t * (8 + i % 4 * 3) + i * 23) % Math.max(1, h - 4));
                    UiDraw.disc(g, x, y, 2 + i % 2, UiKit.argb(p.light, 0.35f * a));
                }
            }
            case DUST -> {
                for (int i = 0; i < n; i++) {
                    int x = x0 + (int) ((t * (6 + i % 3 * 2) + i * 31) % Math.max(1, w));
                    int y = y0 + 3 + (i * 19) % Math.max(1, h - 6);
                    g.fill(x, y, x + 1, y + 1, UiKit.argb(p.primary, 0.5f * a));
                }
            }
            case LEAVES -> {
                for (int i = 0; i < n; i++) {
                    int x = x0 + (int) ((i * 43 + t * 3 + w) % Math.max(1, w));
                    int y = y0 + (int) ((t * (5 + i % 3 * 2) + i * 13) % Math.max(1, h));
                    g.fill(x, y, x + 2, y + 1, UiKit.argb(p.primary, 0.55f * a));
                }
            }
            case SPARKS -> {
                for (int i = 0; i < n; i++) {
                    float fl = (float) (Math.sin(t * 3.0 + i * 2.3) * 0.5 + 0.5);
                    int x = x0 + 3 + (i * 59) % Math.max(1, w - 6), y = y0 + 3 + (i * 31) % Math.max(1, h - 8);
                    g.fill(x, y, x + 1, y + 3, UiKit.argb(p.primary, 0.6f * fl * a));
                }
            }
            case WEBS -> {
                int step = Math.max(8, w / 8);
                for (int k = 0; k * step < w; k++) {
                    g.fill(x0 + k * step, y0 + 2, x0 + k * step + 1, y0 + Math.max(4, h / 3), UiKit.argb(0xFFFFFF, 0.10f * a));
                }
                g.fill(x0 + 2, y0 + Math.max(4, h / 6), x1 - 2, y0 + Math.max(5, h / 6) + 1, UiKit.argb(0xFFFFFF, 0.08f * a));
            }
            default -> { }
        }
    }
}

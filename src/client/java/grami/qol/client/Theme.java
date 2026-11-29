package grami.qol.client;

/** Colours shared by every screen of the mod; they follow the menu theme (Aqua Aero, Demo Disc, BIOS). */
final class Theme {
    private Theme() {}

    static int id() {
        String t = SbConfig.INSTANCE.menuTheme;
        return "Demo Disc".equals(t) ? 1 : ("BIOS".equals(t) ? 2 : 0);
    }

    static boolean light() { return id() == 0; }
    static int cardR() { return 8; }
    static int rowR() { return 6; }

    static int accent() { return switch (id()) { case 0 -> 0x0E9BD6; case 1 -> 0x7AA2FF; default -> 0x7FD8FF; }; }
    static int bg() { return switch (id()) { case 0 -> 0xEAFBFF; case 1 -> 0x101E86; default -> 0x07080F; }; }
    static float bgAlpha() { return id() == 0 ? 0.94f : 0.92f; }
    static int rowBg() { return switch (id()) { case 0 -> 0xFFFFFF; case 1 -> 0x1A2FA8; default -> 0x12141F; }; }
    static int rowHover() { return switch (id()) { case 0 -> 0xCDF1FF; case 1 -> 0x2C46C8; default -> 0x1E2233; }; }
    static int rowOn() { return switch (id()) { case 0 -> 0xBFEBFF; case 1 -> 0x2A44C8; default -> 0x1A2A40; }; }
    static int text() { return switch (id()) { case 0 -> 0x063B55; case 1 -> 0xFFFFFF; default -> 0xE8F4FF; }; }
    static int dim() { return switch (id()) { case 0 -> 0x3F7C96; case 1 -> 0xA8B8FF; default -> 0x8A93A8; }; }
    static int settingBg() { return switch (id()) { case 0 -> 0xF3FDFF; case 1 -> 0x0C1868; default -> 0x0B0D16; }; }
    static int settingHover() { return switch (id()) { case 0 -> 0xD9F6FF; case 1 -> 0x16288C; default -> 0x161A28; }; }
    static int track() { return switch (id()) { case 0 -> 0xA9DDEE; case 1 -> 0x0A1450; default -> 0x20263A; }; }
    static int overlay() { return switch (id()) { case 0 -> 0x0A5CA8; case 1 -> 0x040A40; default -> 0x000000; }; }
    static float overlayAlpha() { return id() == 0 ? 0.35f : 0.5f; }
    static float shadow() { return id() == 0 ? 0.6f : 1.0f; }
}

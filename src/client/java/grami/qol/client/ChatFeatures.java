package grami.qol.client;

/** Legge i messaggi in arrivo: morte (finta schermata ban). */
public final class ChatFeatures {
    private ChatFeatures() {}

    private static long lastDeath = 0;

    public static void onIncoming(String raw) {
        SbConfig c = SbConfig.INSTANCE;
        String s = TextUtil.strip(raw).trim();

        if (c.fakeBanOnDeath && s.contains("\u2620 You")) {
            long now = System.currentTimeMillis();
            if (now - lastDeath > 5000) {
                lastDeath = now;
                GqolClient.later(FakeScreens::openBan);
            }
        }
    }
}

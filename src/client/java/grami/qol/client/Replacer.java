package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** ReplaceWords and the nick changer: text replacement in chat and tooltips. */
public final class Replacer {
    private Replacer() {}

    private static long sessionSeed = new Random().nextLong();

    // regole compilate
    private static String rulesKey = null;
    private static final List<Pattern> patterns = new ArrayList<>();
    private static final List<String> targets = new ArrayList<>();
    private static final List<Boolean> ignoreCase = new ArrayList<>();

    // nomi lobby
    private static long lobbyRefresh = 0;
    private static Pattern lobbyPattern = null;
    private static final Map<String, String> lobbyMap = new HashMap<>();

    public static void reroll() {
        sessionSeed = new Random().nextLong();
        lobbyRefresh = 0;
    }

    public static Component apply(Component in) {
        SbConfig c = SbConfig.INSTANCE;
        boolean rules = c.replaceEnabled && !c.replaceRules.isEmpty();
        boolean own = c.ownNickEnabled && !c.ownNick.isBlank();
        if (!rules && !own && !c.lobbyNickEnabled) return in;
        return TextUtil.map(in, Replacer::applyString);
    }

    private static String applyString(String s) {
        SbConfig c = SbConfig.INSTANCE;
        Minecraft mc = Minecraft.getInstance();

        if (c.lobbyNickEnabled) s = replaceLobbyNames(mc, c, s);

        if (c.ownNickEnabled && !c.ownNick.isBlank()) {
            String me = mc.getUser().getName();
            if (me != null && !me.isEmpty() && s.contains(me)) s = s.replace(me, c.ownNick);
        }

        if (c.replaceEnabled && !c.replaceRules.isEmpty()) {
            compileRules(c);
            for (int i = 0; i < patterns.size(); i++) {
                final String to = targets.get(i);
                final boolean ic = ignoreCase.get(i);
                Matcher m = patterns.get(i).matcher(s);
                s = m.replaceAll(mr -> Matcher.quoteReplacement(ic ? matchCase(mr.group(), to) : to));
            }
        }
        return s;
    }

    private static void compileRules(SbConfig c) {
        StringBuilder key = new StringBuilder();
        for (SbConfig.ReplaceRule r : c.replaceRules) {
            key.append(r.from).append('\u0001').append(r.to).append('\u0001').append(r.ignoreCase).append('\u0002');
        }
        String k = key.toString();
        if (k.equals(rulesKey)) return;
        rulesKey = k;
        patterns.clear();
        targets.clear();
        ignoreCase.clear();
        for (SbConfig.ReplaceRule r : c.replaceRules) {
            if (r.from == null || r.from.isEmpty()) continue;
            int flags = r.ignoreCase ? (Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE) : 0;
            patterns.add(Pattern.compile(Pattern.quote(r.from), flags));
            targets.add(r.to == null ? "" : r.to);
            ignoreCase.add(r.ignoreCase);
        }
    }

    /** sword -> dagger: "Sword" diventa "Dagger", "SWORD" diventa "DAGGER". */
    private static String matchCase(String matched, String to) {
        if (to.isEmpty() || matched.isEmpty()) return to;
        if (matched.length() > 1 && matched.equals(matched.toUpperCase(Locale.ROOT)) && !matched.equals(matched.toLowerCase(Locale.ROOT))) {
            return to.toUpperCase(Locale.ROOT);
        }
        if (Character.isUpperCase(matched.charAt(0))) {
            return Character.toUpperCase(to.charAt(0)) + to.substring(1);
        }
        return to;
    }

    // lobby names
    private static String replaceLobbyNames(Minecraft mc, SbConfig c, String s) {
        refreshLobby(mc, c);
        if (lobbyPattern == null) return s;
        return lobbyPattern.matcher(s).replaceAll(mr -> {
            String fake = lobbyMap.get(mr.group());
            return Matcher.quoteReplacement(fake == null ? mr.group() : fake);
        });
    }

    private static void refreshLobby(Minecraft mc, SbConfig c) {
        long now = System.currentTimeMillis();
        if (now - lobbyRefresh < 3000) return;
        lobbyRefresh = now;
        lobbyMap.clear();
        lobbyPattern = null;
        ClientPacketListener conn = mc.getConnection();
        if (conn == null) return;
        String me = mc.getUser().getName();
        List<String> names = new ArrayList<>();
        for (PlayerInfo info : conn.getOnlinePlayers()) {
            String n = info.getProfile().name(); // if this does not compile, try getName()
            if (n == null || n.isEmpty() || n.equals(me)) continue;
            names.add(n);
            lobbyMap.put(n, fakeName(n, c.lobbyNickBase));
        }
        if (names.isEmpty()) return;
        names.sort(Comparator.comparingInt(String::length).reversed());
        StringBuilder sb = new StringBuilder("(?<![A-Za-z0-9_])(?:");
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) sb.append('|');
            sb.append(Pattern.quote(names.get(i)));
        }
        sb.append(")(?![A-Za-z0-9_])");
        lobbyPattern = Pattern.compile(sb.toString());
    }

    /** The same player always gets the same fake name for the whole session. The suffix is digits and underscores only. */
    private static String fakeName(String realName, String base) {
        Random rnd = new Random(realName.hashCode() * 31L + sessionSeed);
        int maxSuffix = Math.max(1, Math.min(6, 16 - base.length()));
        int len = 1 + rnd.nextInt(maxSuffix);
        String chars = "0123456789_";
        StringBuilder sb = new StringBuilder(base);
        for (int i = 0; i < len; i++) sb.append(chars.charAt(rnd.nextInt(chars.length())));
        return sb.toString();
    }
}

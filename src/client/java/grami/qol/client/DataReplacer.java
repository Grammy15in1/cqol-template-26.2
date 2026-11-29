package grami.qol.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Applies ReplaceWords and nicks to the tab list, the scoreboard (team prefixes and suffixes) and the sidebar title.
 * Only touches local rendering data: nothing is sent to the server and items are never modified.
 * Nametags above players are handled separately by NameTagStyle.
 */
public final class DataReplacer {
    private DataReplacer() {}

    private static final class Entry {
        Component original;
        Component applied;
    }

    private static final Map<UUID, Entry> TAB = new HashMap<>();
    private static final Map<String, Entry> PREFIX = new HashMap<>();
    private static final Map<String, Entry> SUFFIX = new HashMap<>();
    private static final Entry TITLE = new Entry();

    public static void tick(Minecraft mc) {
        SbConfig c = SbConfig.INSTANCE;
        if (mc.level == null || mc.getConnection() == null) return;
        // when the feature is off, just restore the originals (once)
        boolean active = c.replaceTabScoreboard
                && ((c.replaceEnabled && !c.replaceRules.isEmpty()) || c.ownNickEnabled || c.lobbyNickEnabled);
        if (!active && TAB.isEmpty() && PREFIX.isEmpty() && SUFFIX.isEmpty() && TITLE.applied == null) return;

        tickTab(mc, active);
        tickScoreboard(mc, active);
    }

    private static Component transform(Component base, boolean active) {
        return active ? Replacer.apply(base) : base;
    }

    // tab list
    private static void tickTab(Minecraft mc, boolean active) {
        ClientPacketListener conn = mc.getConnection();
        if (TAB.size() > 2000) TAB.clear();
        for (PlayerInfo info : conn.getOnlinePlayers()) {
            UUID id = info.getProfile().id();
            Entry e = TAB.computeIfAbsent(id, k -> new Entry());
            Component cur = info.getTabListDisplayName();
            if (cur != e.applied) e.original = cur;   // the server set a new value (or this is the first pass)
            Component base = e.original != null
                    ? e.original
                    : PlayerTeam.formatNameForTeam(info.getTeam(), Component.literal(info.getProfile().name()));
            Component out = transform(base, active);
            boolean changed = !out.getString().equals(base.getString());
            if (changed) {
                if (out != cur) info.setTabListDisplayName(out);
                e.applied = out;
            } else if (e.applied != null) {
                info.setTabListDisplayName(e.original);   // null = aspetto vanilla
                e.applied = null;
            }
        }
    }

    // scoreboard
    private static void tickScoreboard(Minecraft mc, boolean active) {
        Scoreboard sb = mc.level.getScoreboard();
        if (PREFIX.size() > 2000) PREFIX.clear();
        if (SUFFIX.size() > 2000) SUFFIX.clear();
        for (PlayerTeam t : sb.getPlayerTeams()) {
            sync(PREFIX.computeIfAbsent(t.getName(), k -> new Entry()), t.getPlayerPrefix(), t::setPlayerPrefix, active);
            sync(SUFFIX.computeIfAbsent(t.getName(), k -> new Entry()), t.getPlayerSuffix(), t::setPlayerSuffix, active);
        }
        Objective obj = sb.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (obj != null) sync(TITLE, obj.getDisplayName(), obj::setDisplayName, active);
    }

    private static void sync(Entry e, Component cur, Consumer<Component> setter, boolean active) {
        if (cur != e.applied) e.original = cur;
        Component base = e.original;
        if (base == null) return;
        Component out = transform(base, active);
        boolean changed = !out.getString().equals(base.getString());
        if (changed) {
            if (out != cur) setter.accept(out);
            e.applied = out;
        } else if (e.applied != null) {
            setter.accept(base);
            e.applied = null;
        }
    }
}

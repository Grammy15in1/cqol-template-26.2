package grami.qol.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hitmarker and sounds for melee AND non-melee damage (magic, bows, whips...), with animations:
 * the dashes open outwards, a crit gets an expanding ring and a kill gets a burst of particles.
 * Only local graphics and sounds: the real attack is never touched.
 */
public final class HitFeedback {
    private HitFeedback() {}

    private static final Pattern NUM = Pattern.compile("^[^A-Za-z0-9]*([0-9][0-9,]*(?:\\.[0-9]+)?)([kKmMbB]?)[^A-Za-z0-9]*$");
    private static final Random RND = new Random();

    private static long hitAt = 0, killAt = 0, lastKill = 0, targetAt = 0, ignoreUntil = 0;
    private static int streak = 0;
    private static boolean lastCrit = false;
    private static LivingEntity target = null;
    private static ClientLevel lastLevel = null;
    private static final Set<Integer> seen = new HashSet<>();

    // kill particles
    private static final int NP = 18;
    private static final float[] pAng = new float[NP], pSpd = new float[NP];
    private static long burstAt = 0;

    public static void register() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            onAttack(entity);
            return InteractionResult.PASS;
        });
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CROSSHAIR,
                Identifier.fromNamespaceAndPath("gqol", "hit_feedback"),
                HitFeedback::extract);
    }

    // eventi
    private static void onAttack(Entity e) {
        SbConfig c = SbConfig.INSTANCE;
        if (!c.hitEnabled || !c.hitMelee || !(e instanceof LivingEntity le)) return;
        if (e.getClass().getSimpleName().equals("ArmorStand")) return;
        target = le;
        targetAt = System.currentTimeMillis();
        registerHit(false, 0);
    }

    private static void registerHit(boolean crit, double value) {
        SbConfig c = SbConfig.INSTANCE;
        long now = System.currentTimeMillis();
        if (now - hitAt < 90) {
            lastCrit = lastCrit || crit;
            return;
        }
        hitAt = now;
        lastCrit = crit;
        if (c.hitSoundEnabled) playHit(value);
    }

    public static void tick(Minecraft mc) {
        SbConfig c = SbConfig.INSTANCE;
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            seen.clear();
            ignoreUntil = System.currentTimeMillis() + 1500;
        }
        if (c.hitEnabled && c.hitUseTags && mc.player != null && mc.level != null) scanTags(mc);

        if (target == null) return;
        long now = System.currentTimeMillis();
        if (target.isDeadOrDying() || target.isRemoved()) {
            target = null;
            onKill(now);
        } else if (now - targetAt > 5000) {
            target = null;
        }
    }

    private static void scanTags(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (seen.size() > 4000) seen.clear();
        for (Entity e : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(40))) {
            Component name = e.getCustomName();
            if (name == null) continue;
            if (!seen.add(e.getId())) continue;
            if (now < ignoreUntil) continue;
            String raw = TextUtil.strip(name.getString()).trim();
            Matcher m = NUM.matcher(raw);
            if (!m.matches()) continue;
            double value;
            try {
                value = Double.parseDouble(m.group(1).replace(",", "")) * mult(m.group(2));
            } catch (NumberFormatException ex) {
                continue;
            }
            LivingEntity near = nearestMob(mc, e);
            if (near != null) {
                target = near;
                targetAt = now;
            }
            registerHit(raw.indexOf('\u2727') >= 0, value);
        }
    }

    private static LivingEntity nearestMob(Minecraft mc, Entity tag) {
        LivingEntity best = null;
        double bd = 12.0;
        for (Entity o : mc.level.getEntities(tag, tag.getBoundingBox().inflate(3.0))) {
            if (!(o instanceof LivingEntity le) || o instanceof Player || !le.isAlive()) continue;
            if (o.getClass().getSimpleName().equals("ArmorStand")) continue;
            double d = o.distanceToSqr(tag);
            if (d < bd) {
                bd = d;
                best = le;
            }
        }
        return best;
    }

    private static double mult(String suffix) {
        return switch (suffix.toLowerCase()) {
            case "k" -> 1_000d;
            case "m" -> 1_000_000d;
            case "b" -> 1_000_000_000d;
            default -> 1d;
        };
    }

    private static void onKill(long now) {
        SbConfig c = SbConfig.INSTANCE;
        if (!c.hitEnabled) return;
        streak = (now - lastKill < 4000) ? streak + 1 : 1;
        lastKill = now;
        killAt = now;
        burstAt = now;
        for (int i = 0; i < NP; i++) {
            pAng[i] = (float) (RND.nextFloat() * Math.PI * 2);
            pSpd[i] = 40f + RND.nextFloat() * 70f;
        }
        if (c.hitSoundEnabled) playKill();
    }

    // suoni
    private static void playHit(double value) {
        SbConfig c = SbConfig.INSTANCE;
        if (SoundPresets.VANILLA.equals(c.hitSoundPreset)) {
            // a bigger hit gives a lower pitch
            float pitch = value > 1 ? (float) Math.max(0.8, Math.min(1.7, 1.75 - 0.1 * Math.log10(value))) : 1.3f;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, pitch));
        } else {
            SoundPlayer.playChoice(c.hitSoundPreset, c.hitSoundPath, c.hitVolume);
        }
    }

    private static void playKill() {
        SbConfig c = SbConfig.INSTANCE;
        if (SoundPresets.VANILLA.equals(c.killSoundPreset)) {
            float pitch = 0.8f + Math.min(streak, 8) * 0.1f;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ARROW_HIT_PLAYER, pitch));
        } else {
            SoundPlayer.playChoice(c.killSoundPreset, c.killSoundPath, c.hitVolume);
        }
    }

    public static void test() {
        long now = System.currentTimeMillis();
        hitAt = 0;
        registerHit(true, 50_000);
        new Thread(() -> {
            try {
                Thread.sleep(300);
            } catch (InterruptedException ignored) {
            }
            Minecraft.getInstance().execute(() -> onKill(System.currentTimeMillis()));
        }, "cqol-hit-test").start();
    }

    // grafica
    private static void extract(GuiGraphicsExtractor g, DeltaTracker dt) {
        SbConfig c = SbConfig.INSTANCE;
        if (!c.hitEnabled) return;
        Minecraft mc = Minecraft.getInstance();
        int cx = mc.getWindow().getGuiScaledWidth() / 2;
        int cy = mc.getWindow().getGuiScaledHeight() / 2;
        long now = System.currentTimeMillis();

        // hit: i trattini si aprono verso l'esterno mentre sfumano
        float hp = (now - hitAt) / 240f;
        if (c.hitMarkerEnabled && hp >= 0f && hp < 1f) {
            float eased = 1f - (1f - hp) * (1f - hp);
            String col = lastCrit ? c.hitCritColor : c.hitMarkerColor;
            int rgb = TextUtil.parseRgb(col, 0xFFFFFF);
            int len = c.hitMarkerSize + (lastCrit ? 3 : 0);
            int gap = 3 + Math.round(eased * 5f);
            drawMarker(g, cx, cy, len, gap, rgb, 1f - hp);
            if (lastCrit) {                                    // expanding ring
                int r = 6 + Math.round(eased * 16f);
                UiDraw.ring(g, cx - r, cy - r, cx + r, cy + r, r, 1, UiKit.argb(rgb, 0.7f * (1f - hp)));
            }
        }

        // kill: marker + particelle + contatore
        float kp = (now - killAt) / 700f;
        if (c.killMarkerEnabled && killAt <= now && kp >= 0f && kp < 1f) {
            float ke = 1f - (1f - kp) * (1f - kp);
            int rgb = TextUtil.parseRgb(c.killMarkerColor, 0xFF3030);
            int sz = c.hitMarkerSize + 4;
            drawMarker(g, cx, cy, sz, 2 + Math.round(ke * 4f), rgb, 1f - kp);
            float bt = (now - burstAt) / 1000f;
            for (int i = 0; i < NP; i++) {
                float d = pSpd[i] * bt;
                float px = cx + (float) Math.cos(pAng[i]) * d / 2f;
                float py = cy + (float) Math.sin(pAng[i]) * d / 2f + 30f * bt * bt;   // a bit of gravity
                int s = (i % 3 == 0) ? 2 : 1;
                g.fill((int) px, (int) py, (int) px + s, (int) py + s, UiKit.argb(rgb, Math.max(0f, 1f - bt * 1.5f)));
            }
            if (c.killStreak && streak > 1) {
                String txt = "x" + streak;
                float bounce = (float) Math.abs(Math.sin(kp * Math.PI * 2.5)) * (1f - kp) * 6f;
                int col = UiKit.argb(rgb, 1f - kp);
                g.text(mc.font, txt, cx - mc.font.width(txt) / 2, cy - sz - 22 - Math.round(kp * 6f + bounce), col, true);
            }
        }
    }

    private static void drawMarker(GuiGraphicsExtractor g, int cx, int cy, int len, int gap, int rgb, float alpha) {
        int col = UiKit.argb(rgb, alpha);
        int black = UiKit.argb(0x000000, alpha * 0.6f);
        int[][] d = {{1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        for (int i = gap; i < gap + len; i++) {
            for (int[] v : d) {
                int x = cx + v[0] * i, y = cy + v[1] * i;
                g.fill(x - 1, y - 1, x + 2, y + 2, black);
            }
        }
        for (int i = gap; i < gap + len; i++) {
            for (int[] v : d) {
                int x = cx + v[0] * i, y = cy + v[1] * i;
                g.fill(x, y, x + 1, y + 1, col);
            }
        }
    }
}

package grami.qol.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.Random;

/**
 * View model client-side: posizione/rotazione/scala, equip animation (vanilla o stili), swing (vanilla o stili,
 * duration, mode, ignore haste), 1.7 sword block and block-hit, and inspect with several styles.
 * Purely visual: nothing is sent to the server. Called from the mixins.
 */
public final class ViewModel {
    private ViewModel() {}

    public static final String[] EQUIP_STYLES = {"Vanilla", "Rise & Spin", "Swoosh", "Drop In", "Pop", "Flip", "Spiral", "Slam"};
    public static final String[] SWING_STYLES = {"Vanilla", "Slash", "Stab", "Overhead", "Barrel", "Whip", "Katana", "Smash"};

    private static final Random RND = new Random();
    private static final float PI = (float) Math.PI;

    private static boolean armPushed = false;
    private static boolean itemPushed = false;

    private static float blockAnim = 0f;
    private static long lastNs = 0;

    private static boolean inspecting = false;
    private static long inspectStart = 0;
    private static String currentStyle = "Flip";

    // karambit: tieni premuto inspect e l'item continua a girare in modo naturale
    private static boolean kHeldReq = false;
    private static long kDemoUntil = 0;
    private static float kAngle = 0f, kOmega = 0f, kBlend = 0f;
    private static long kNs = 0;

    /** Called every tick: true while the inspect key is held down. */
    public static void setInspectHeld(boolean held) {
        SbConfig c = SbConfig.INSTANCE;
        kHeldReq = held && c.vmEnabled && "Karambit".equals(c.vmInspectStyle);
    }

    /** Key press: does nothing with the Karambit style (holding the key is what counts). */
    public static void triggerInspectKey() {
        if ("Karambit".equals(SbConfig.INSTANCE.vmInspectStyle)) return;
        triggerInspect();
    }

    private static void karambitStep(float dt, boolean hold) {
        if (hold) {
            kBlend += (1f - kBlend) * (1f - (float) Math.exp(-dt * 5f));
            kOmega += (560f - kOmega) * (1f - (float) Math.exp(-dt * 2.0f));   // speeds up gently
            kAngle += kOmega * dt;
            if (kAngle > 3600f) kAngle -= 3600f;                                // multiple of 360, so there is no jump
            return;
        }
        if (kAngle > 0.01f || kOmega > 1f) {
            float next = (float) Math.ceil(kAngle / 360f) * 360f;
            float rem = next - kAngle;
            float target = Math.max(45f, Math.min(kOmega, rem * 3.2f));        // slows down to stop upright
            kOmega += (target - kOmega) * (1f - (float) Math.exp(-dt * 9f));
            kAngle += Math.max(30f, kOmega) * dt;
            if (kAngle >= next - 0.6f) {                                        // fermo esattamente a un giro intero
                kAngle = 0f;
                kOmega = 0f;
            }
        } else {
            kBlend += (0f - kBlend) * (1f - (float) Math.exp(-dt * 7f));
            if (kBlend < 0.002f) kBlend = 0f;
        }
    }

    private static void karambitPose(PoseStack ps, int inv) {
        float kb = smooth(kBlend);
        float ts = (System.nanoTime() % 1_000_000_000_000L) / 1e9f;
        // the item rises towards the camera and sways slowly, as if held by a finger
        ps.translate(inv * (-0.11f + 0.012f * Mth.sin((double) (ts * 3.1f))) * kb,
                (0.07f + 0.010f * Mth.sin((double) (ts * 4.3f))) * kb, 0.26f * kb);
        ps.translate(0f, -0.10f, 0f);                    // pivot: where the finger goes through the ring
        ps.mulPose(Axis.XP.rotationDegrees(-kAngle));
        ps.mulPose(Axis.ZP.rotationDegrees(inv * (-8f + 5f * Mth.sin((double) (ts * 2.6f))) * kb));
        ps.translate(0f, 0.10f, 0f);
    }

    private static final float[] lastVanilla = new float[2];
    private static final long[] swingStart = new long[2];
    private static final boolean[] swingActive = new boolean[2];
    private static final boolean[] swingPending = new boolean[2];

    public static void reset() {
        SbConfig c = SbConfig.INSTANCE;
        c.vmX = 0; c.vmY = 0; c.vmZ = 0;
        c.vmRotX = 0; c.vmRotY = 0; c.vmRotZ = 0;
        c.vmScaleX = 100; c.vmScaleY = 100; c.vmScaleZ = 100;
        c.vmAffectHand = true; c.vmAffectOffhand = true;
        c.vmEquip = 100; c.vmEquipStyle = "Vanilla";
        c.vmSwingMs = 0; c.vmIgnoreHaste = false; c.vmSwingMode = "Restart"; c.vmSwingStyle = "Vanilla";
        c.vmSwingMove = 100; c.vmSwingRot = 100;
        c.vmBlock = false; c.vmBlockHit = true;
        c.vmInspectStyle = "Flip"; c.vmInspectMs = 2200;
    }

    public static void triggerInspect() {
        SbConfig c = SbConfig.INSTANCE;
        if (!c.vmEnabled) return;
        String st = c.vmInspectStyle == null ? "Flip" : c.vmInspectStyle;
        if (st.equals("Random")) {
            String[] o = {"Flip", "Spin", "Roll", "Showcase", "Twirl"};
            st = o[RND.nextInt(o.length)];
        }
        if (st.equals("Karambit")) {                 // from the menu: a 3 second demo
            kDemoUntil = System.currentTimeMillis() + 3000;
            return;
        }
        currentStyle = st;
        inspecting = true;
        inspectStart = System.nanoTime();
    }

    private static float smooth(float t) {
        t = t < 0f ? 0f : Math.min(t, 1f);
        return t * t * (3f - 2f * t);
    }

    private static void update(Minecraft mc, SbConfig c) {
        long now = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f : Math.min(0.1f, (now - lastNs) / 1e9f);
        lastNs = now;
        boolean target = c.vmBlock && mc.gui.screen() == null && mc.player != null
                && mc.options.keyUse.isDown() && mc.player.getMainHandItem().is(ItemTags.SWORDS);
        blockAnim += ((target ? 1f : 0f) - blockAnim) * (1f - (float) Math.exp(-dt * 16f));
        if (!target && blockAnim < 0.002f) blockAnim = 0f;
    }

    // wraps the rendering of one hand
    public static void begin(AbstractClientPlayer player, InteractionHand hand, float attack, ItemStack stack, PoseStack ps) {
        armPushed = false;
        SbConfig c = SbConfig.INSTANCE;
        float k = AspectRatio.factor();
        boolean vm = c.vmEnabled
                && !(stack.isEmpty() && !c.vmAffectHand)
                && (hand == InteractionHand.MAIN_HAND || c.vmAffectOffhand);
        if (k <= 1.0001f && !vm) return;

        ps.pushPose();
        armPushed = true;
        if (k > 1.0001f) ps.scale(k, 1f, 1f);
        if (!vm) return;

        update(Minecraft.getInstance(), c);
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int invert = arm == HumanoidArm.RIGHT ? 1 : -1;

        float px = invert * 0.56f, py = -0.52f, pz = -0.72f;
        ps.translate(invert * c.vmX / 100f, c.vmY / 100f, c.vmZ / 100f);
        ps.translate(px, py, pz);
        ps.mulPose(Axis.XP.rotationDegrees(c.vmRotX));
        ps.mulPose(Axis.YP.rotationDegrees(invert * c.vmRotY));
        ps.mulPose(Axis.ZP.rotationDegrees(invert * c.vmRotZ));
        ps.scale(c.vmScaleX / 100f, c.vmScaleY / 100f, c.vmScaleZ / 100f);

        if (hand == InteractionHand.MAIN_HAND && !stack.isEmpty()) {
            long nowNs = System.nanoTime();
            float kdt = kNs == 0 ? 0.016f : Math.min(0.1f, (nowNs - kNs) / 1e9f);
            kNs = nowNs;
            boolean hold = (kHeldReq || System.currentTimeMillis() < kDemoUntil) && attack <= 0f;
            if (attack > 0f) kDemoUntil = 0;         // un attacco interrompe
            if (hold || kBlend > 0f || kAngle > 0f) {
                karambitStep(kdt, hold);
                if (kBlend > 0f) karambitPose(ps, invert);
            }
        }

        if (inspecting && hand == InteractionHand.MAIN_HAND && !stack.isEmpty()) {
            if (attack > 0f) {
                inspecting = false;
            } else {
                float p = (System.nanoTime() - inspectStart) / (Math.max(300, c.vmInspectMs) * 1_000_000f);
                if (p >= 1f) inspecting = false;
                else applyInspect(ps, invert, p);
            }
        }
        ps.translate(-px, -py, -pz);
    }

    private static void applyInspect(PoseStack ps, int inv, float p) {
        float s = smooth(p);
        float b = Mth.sin((double) (p * PI));
        switch (currentStyle) {
            case "Spin" -> {
                ps.translate(inv * -0.06f * b, 0.06f * b, 0.20f * b);
                ps.mulPose(Axis.YP.rotationDegrees(inv * 720f * s));
                ps.mulPose(Axis.ZP.rotationDegrees(inv * -10f * b));
            }
            case "Roll" -> {
                ps.translate(0f, 0.08f * b, 0.25f * b);
                ps.mulPose(Axis.ZP.rotationDegrees(inv * 360f * s));
                ps.mulPose(Axis.XP.rotationDegrees(20f * b));
            }
            case "Showcase" -> {
                float h = smooth(p / 0.2f) * (1f - smooth((p - 0.8f) / 0.2f));
                ps.translate(inv * -0.18f * h, 0.06f * h, 0.35f * h);
                ps.mulPose(Axis.XP.rotationDegrees(35f * h));
                ps.mulPose(Axis.ZP.rotationDegrees(inv * -25f * h));
                ps.mulPose(Axis.YP.rotationDegrees(inv * (40f * Mth.sin((double) (p * 2f * PI)) + 25f * h)));
            }
            case "Twirl" -> {
                ps.translate(inv * -0.08f * b, 0.12f * b, 0.30f * b);
                ps.mulPose(Axis.XP.rotationDegrees(-720f * s));           // due capriole complete
                ps.mulPose(Axis.YP.rotationDegrees(inv * 50f * Mth.sin((double) (p * 2f * PI))));   // torna a 0
            }
            default -> {
                ps.translate(inv * -0.10f * b, 0.10f * b, 0.28f * b);
                ps.mulPose(Axis.ZP.rotationDegrees(inv * -15f * b));
                ps.mulPose(Axis.YP.rotationDegrees(inv * 360f * s));
                ps.mulPose(Axis.XP.rotationDegrees(30f * Mth.sin((double) (p * 2f * PI))));
            }
        }
    }

    public static void end(PoseStack ps) {
        if (armPushed) {
            ps.popPose();
            armPushed = false;
        }
    }

    // sword block / block-hit
    public static void itemBegin(LivingEntity mob, ItemStack stack, ItemDisplayContext type, PoseStack ps) {
        itemPushed = false;
        SbConfig c = SbConfig.INSTANCE;
        if (!c.vmEnabled || !c.vmBlock || blockAnim < 0.002f) return;
        boolean right = type == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        boolean left = type == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        if (!right && !left) return;
        if (!stack.is(ItemTags.SWORDS)) return;
        int invert = right ? 1 : -1;
        float t = smooth(blockAnim);
        ps.pushPose();
        itemPushed = true;
        ps.translate(invert * -0.14142136F * t, 0.08F * t, 0.14142136F * t);
        ps.mulPose(Axis.XP.rotationDegrees(-102.25F * t));
        ps.mulPose(Axis.YP.rotationDegrees(invert * 13.365F * t));
        ps.mulPose(Axis.ZP.rotationDegrees(invert * 78.05F * t));
    }

    public static void itemEnd(PoseStack ps) {
        if (itemPushed) {
            ps.popPose();
            itemPushed = false;
        }
    }

    // equip animation
    public static float equip(float vanilla) {
        SbConfig c = SbConfig.INSTANCE;
        if (!c.vmEnabled || c.vmEquip == 100) return vanilla;
        return Math.max(0f, Math.min(1.5f, vanilla * c.vmEquip / 100f));
    }

    /**
     * Replaces applyItemArmTransform when an equip style other than Vanilla is picked.
     * e = 1 when the item is lowered (start of the equip), 0 when it is in place.
     */
    public static boolean customEquip(PoseStack ps, HumanoidArm arm, float e) {
        SbConfig c = SbConfig.INSTANCE;
        String style = c.vmEquipStyle;
        if (!c.vmEnabled || style == null || style.equals("Vanilla")) return false;
        int inv = arm == HumanoidArm.RIGHT ? 1 : -1;
        ps.translate(inv * 0.56F, -0.52F, -0.72F);
        switch (style) {
            case "Rise & Spin" -> {
                ps.translate(0f, -0.9f * e, 0f);
                ps.mulPose(Axis.YP.rotationDegrees(inv * 540f * e));
            }
            case "Swoosh" -> {
                ps.translate(inv * 0.9f * e, -0.15f * e, 0f);
                ps.mulPose(Axis.ZP.rotationDegrees(inv * -80f * e));
                ps.mulPose(Axis.YP.rotationDegrees(inv * 40f * e));
            }
            case "Drop In" -> {
                ps.translate(0f, 1.1f * e, 0f);
                ps.mulPose(Axis.XP.rotationDegrees(60f * e));
            }
            case "Pop" -> {
                float s = Math.max(0.01f, 1f - e);
                ps.scale(s, s, s);
                ps.mulPose(Axis.ZP.rotationDegrees(inv * 25f * e));
            }
            case "Flip" -> {
                ps.translate(0f, -0.6f * e, 0f);
                ps.mulPose(Axis.XP.rotationDegrees(-360f * e));
            }
            case "Spiral" -> {
                ps.translate(inv * 0.5f * Mth.cos((double) (e * 9f)) * e, -0.7f * e, 0.3f * Mth.sin((double) (e * 9f)) * e);
                ps.mulPose(Axis.ZP.rotationDegrees(inv * 720f * e));
                ps.mulPose(Axis.YP.rotationDegrees(360f * e));
            }
            case "Slam" -> {
                ps.translate(0f, 0.5f * e, -1.0f * e);
                ps.mulPose(Axis.XP.rotationDegrees(-70f * e));
            }
            default -> { }
        }
        return true;
    }

    // swing: durata e modalita'
    /**
     * hand: 0 = main hand, 1 = off hand. Returns the swing progress from 0 to 1.
     * Modes: Restart = like vanilla, Queue = wait for the end and then start the next one, Ignore = ignore the clicks.
     * "Ignore haste" uses a fixed duration (Swing ms, 300 by default).
     */
    public static float swing(int hand, float vanilla) {
        SbConfig c = SbConfig.INSTANCE;
        if (!c.vmEnabled) return vanilla;
        if (c.vmBlock && !c.vmBlockHit && blockAnim > 0.5f) {
            lastVanilla[hand] = vanilla;
            return 0f;
        }
        String mode = c.vmSwingMode == null ? "Restart" : c.vmSwingMode;
        boolean custom = c.vmSwingMs > 0 || c.vmIgnoreHaste || !mode.equals("Restart");
        if (!custom) {
            lastVanilla[hand] = vanilla;
            swingActive[hand] = false;
            swingPending[hand] = false;
            return vanilla;
        }
        float ms = c.vmSwingMs > 0 ? c.vmSwingMs : 300f;
        long now = System.nanoTime();
        float lv = lastVanilla[hand];
        boolean newSwing = vanilla > 0f && (lv == 0f || vanilla < lv - 0.25f);
        lastVanilla[hand] = vanilla;
        if (newSwing) {
            if (!swingActive[hand]) {
                swingStart[hand] = now;
                swingActive[hand] = true;
            } else if (mode.equals("Queue")) {
                swingPending[hand] = true;
            } else if (mode.equals("Restart")) {
                swingStart[hand] = now;
            }
        }
        if (!swingActive[hand]) return 0f;
        float p = (now - swingStart[hand]) / (ms * 1_000_000f);
        if (p >= 1f) {
            if (swingPending[hand]) {
                swingPending[hand] = false;
                swingStart[hand] = now;
                p = 0f;
            } else {
                swingActive[hand] = false;
                return 0f;
            }
        }
        return p;
    }

    // swing: ampiezza e stili
    private static float katana(float p) {
        if (p < 0.3f) return -smooth(p / 0.3f);
        if (p < 0.7f) return -1f + 2f * smooth((p - 0.3f) / 0.4f);
        return 1f - smooth((p - 0.7f) / 0.3f);
    }

    public static boolean customSwing(float attack, PoseStack ps, int invert) {
        SbConfig c = SbConfig.INSTANCE;
        if (!c.vmEnabled) return false;
        String style = c.vmSwingStyle == null ? "Vanilla" : c.vmSwingStyle;
        boolean modded = !style.equals("Vanilla");
        if (!modded && c.vmSwingMove == 100 && c.vmSwingRot == 100) return false;
        float mv = c.vmSwingMove / 100f;
        float rot = c.vmSwingRot / 100f;
        float p = attack;
        float s = Mth.sin((double) (p * PI));

        if (!modded) {
            float sq = Mth.sqrt(attack);
            float xs = -0.4F * Mth.sin((double) (sq * PI)) * mv;
            float ys = 0.2F * Mth.sin((double) (sq * (PI * 2F))) * mv;
            float zs = -0.2F * Mth.sin((double) (attack * PI)) * mv;
            ps.translate(invert * xs, ys, zs);
            float ySw = Mth.sin((double) (attack * attack * PI));
            ps.mulPose(Axis.YP.rotationDegrees(invert * (45.0F + ySw * -20.0F * rot)));
            float xz = Mth.sin((double) (sq * PI));
            ps.mulPose(Axis.ZP.rotationDegrees(invert * xz * -20.0F * rot));
            ps.mulPose(Axis.XP.rotationDegrees(xz * -80.0F * rot));
            ps.mulPose(Axis.YP.rotationDegrees(invert * -45.0F));
            return true;
        }

        ps.mulPose(Axis.YP.rotationDegrees(invert * 45f));          // same base as vanilla
        switch (style) {
            case "Slash" -> {                                       // taglio diagonale ampio
                float sweep = (p - 0.5f) * 2f;
                ps.translate(invert * (0.15f * sweep - 0.4f * s) * mv, 0.25f * s * mv, -0.3f * s * mv);
                ps.mulPose(Axis.YP.rotationDegrees(invert * -sweep * 60f * rot));
                ps.mulPose(Axis.ZP.rotationDegrees(invert * (-20f - 50f * s) * rot));
                ps.mulPose(Axis.XP.rotationDegrees(-35f * s * rot));
            }
            case "Stab" -> {                                        // affondo in avanti
                float k = (float) Math.pow(s, 0.6);
                ps.translate(0f, 0.04f * k * mv, -0.9f * k * mv);
                ps.mulPose(Axis.XP.rotationDegrees(-10f * k * rot));
                ps.mulPose(Axis.YP.rotationDegrees(invert * 10f * k * rot));
            }
            case "Overhead" -> {                                    // colpo dall'alto
                float k = Mth.sin((double) (Math.min(1f, p * 1.25f) * PI));
                ps.translate(0f, 0.35f * k * mv, -0.25f * k * mv);
                ps.mulPose(Axis.XP.rotationDegrees(-95f * k * rot));
            }
            case "Barrel" -> {                                      // giro completo
                ps.translate(0f, 0.1f * s * mv, -0.3f * s * mv);
                ps.mulPose(Axis.ZP.rotationDegrees(invert * 360f * smooth(p) * rot));
            }
            case "Whip" -> {                                        // frustata laterale
                float w = Mth.sin((double) (p * 2f * PI));
                ps.translate(invert * 0.5f * w * mv, 0.1f * s * mv, -0.5f * s * mv);
                ps.mulPose(Axis.ZP.rotationDegrees(invert * 45f * w * rot));
                ps.mulPose(Axis.YP.rotationDegrees(invert * -40f * w * rot));
            }
            case "Katana" -> {                                      // carica e sguainata veloce
                float w = katana(p);
                ps.translate(invert * w * 0.3f * mv, -0.1f * Math.abs(w) * mv, -0.2f * (1f - Math.abs(w)) * mv);
                ps.mulPose(Axis.ZP.rotationDegrees(invert * -w * 70f * rot));
                ps.mulPose(Axis.YP.rotationDegrees(invert * w * 35f * rot));
            }
            case "Smash" -> {                                       // hammer blow with a shake
                float k = p < 0.55f ? smooth(p / 0.55f) : 1f - smooth((p - 0.55f) / 0.45f);
                float shake = Mth.sin((double) (p * 40f)) * (1f - p) * (p > 0.5f ? 0.04f : 0f);
                ps.translate(0f, 0.35f * k * mv + shake, -0.35f * k * mv);
                ps.mulPose(Axis.XP.rotationDegrees(-100f * k * rot));
            }
            default -> { }
        }
        ps.mulPose(Axis.YP.rotationDegrees(invert * -45f));
        return true;
    }
}

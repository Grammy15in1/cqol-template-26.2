package grami.qol.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import grami.qol.client.ViewModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {

    // wraps the whole rendering of one hand (view model, stretch, inspect)
    @Inject(method = "submitArmWithItem", at = @At("HEAD"))
    private void gqol$begin(AbstractClientPlayer player, float frameInterp, float xRot, InteractionHand hand,
                            float attack, ItemStack itemStack, float inverseArmHeight, PoseStack poseStack,
                            SubmitNodeCollector collector, int light, CallbackInfo ci) {
        ViewModel.begin(player, hand, attack, itemStack, poseStack);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    private void gqol$end(AbstractClientPlayer player, float frameInterp, float xRot, InteractionHand hand,
                          float attack, ItemStack itemStack, float inverseArmHeight, PoseStack poseStack,
                          SubmitNodeCollector collector, int light, CallbackInfo ci) {
        ViewModel.end(poseStack);
    }

    // swing: custom duration (main hand is the first call, off hand the second)
    @ModifyArg(method = "submitHandsWithItems", at = @At(value = "INVOKE", target = "submitArmWithItem", ordinal = 0), index = 4)
    private float gqol$mainSwing(float attack) {
        return ViewModel.swing(0, attack);
    }

    @ModifyArg(method = "submitHandsWithItems", at = @At(value = "INVOKE", target = "submitArmWithItem", ordinal = 1), index = 4)
    private float gqol$offSwing(float attack) {
        return ViewModel.swing(1, attack);
    }

    // equip animation (percentuale)
    @ModifyArg(method = "submitHandsWithItems", at = @At(value = "INVOKE", target = "submitArmWithItem", ordinal = 0), index = 6)
    private float gqol$mainEquip(float inverseArmHeight) {
        return ViewModel.equip(inverseArmHeight);
    }

    @ModifyArg(method = "submitHandsWithItems", at = @At(value = "INVOKE", target = "submitArmWithItem", ordinal = 1), index = 6)
    private float gqol$offEquip(float inverseArmHeight) {
        return ViewModel.equip(inverseArmHeight);
    }

    // equip animation personalizzata (stili)
    @Inject(method = "applyItemArmTransform", at = @At("HEAD"), cancellable = true)
    private void gqol$equipStyle(PoseStack poseStack, HumanoidArm arm, float inverseArmHeight, CallbackInfo ci) {
        if (ViewModel.customEquip(poseStack, arm, inverseArmHeight)) ci.cancel();
    }

    // swing: ampiezza e stili personalizzati (sostituisce quello vanilla)
    @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
    private void gqol$swingArm(float attack, PoseStack poseStack, int invert, HumanoidArm arm, CallbackInfo ci) {
        if (ViewModel.customSwing(attack, poseStack, invert)) ci.cancel();
    }

    // sword block (1.7/1.8 pose) while holding right click with a sword
    @Inject(method = "renderItem", at = @At("HEAD"))
    private void gqol$itemBegin(LivingEntity mob, ItemStack itemStack, ItemDisplayContext type, PoseStack poseStack,
                                SubmitNodeCollector collector, int light, CallbackInfo ci) {
        ViewModel.itemBegin(mob, itemStack, type, poseStack);
    }

    @Inject(method = "renderItem", at = @At("RETURN"))
    private void gqol$itemEnd(LivingEntity mob, ItemStack itemStack, ItemDisplayContext type, PoseStack poseStack,
                              SubmitNodeCollector collector, int light, CallbackInfo ci) {
        ViewModel.itemEnd(poseStack);
    }
}

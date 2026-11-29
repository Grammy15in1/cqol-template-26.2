package grami.qol.client.mixin;

import grami.qol.client.AspectRatio;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    /** Aspect ratio: changes the world projection right as it is copied in renderLevel. */
    @Redirect(method = "renderLevel",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/level/CameraRenderState;projectionMatrix:Lorg/joml/Matrix4f;", opcode = Opcodes.GETFIELD))
    private Matrix4f gqol$stretch(CameraRenderState state) {
        Matrix4f projection = new Matrix4f(state.projectionMatrix);
        AspectRatio.apply(projection);
        return projection;
    }
}

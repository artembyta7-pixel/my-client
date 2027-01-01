package dev.myclient.mixin;

import dev.myclient.Extras;
import dev.myclient.Modules;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Приближение и растянутая картинка. */
@Mixin(GameRenderer.class)
public class CameraMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void myclient$zoom(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        if (!changingFov) return;
        float zoom = Extras.zoom();
        if (zoom > 1.001f) cir.setReturnValue(cir.getReturnValueF() / zoom);
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void myclient$steady(net.minecraft.client.util.math.MatrixStack matrices, float tickProgress,
                                 org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (Modules.on("hurtcam")) ci.cancel();
    }

    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"))
    private void myclient$stretch(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
        if (!Modules.on("aspect")) return;
        Matrix4f matrix = cir.getReturnValue();
        matrix.m00(matrix.m00() * (float) (Modules.num("aspect", "width") / 100));
    }
}

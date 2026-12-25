package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.render.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;

/** Отодвигает все шесть границ тумана. */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
    private static final String APPLY = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V";

    @ModifyVariable(method = APPLY, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float myclient$fog0(float distance) {
        return Modules.on("fog") ? distance * (float) Modules.num("fog", "distance") : distance;
    }

    @ModifyVariable(method = APPLY, at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float myclient$fog1(float distance) {
        return Modules.on("fog") ? distance * (float) Modules.num("fog", "distance") : distance;
    }

    @ModifyVariable(method = APPLY, at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private float myclient$fog2(float distance) {
        return Modules.on("fog") ? distance * (float) Modules.num("fog", "distance") : distance;
    }

    @ModifyVariable(method = APPLY, at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float myclient$fog3(float distance) {
        return Modules.on("fog") ? distance * (float) Modules.num("fog", "distance") : distance;
    }

    @ModifyVariable(method = APPLY, at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private float myclient$fog4(float distance) {
        return Modules.on("fog") ? distance * (float) Modules.num("fog", "distance") : distance;
    }

    @ModifyVariable(method = APPLY, at = @At("HEAD"), argsOnly = true, ordinal = 5)
    private float myclient$fog5(float distance) {
        return Modules.on("fog") ? distance * (float) Modules.num("fog", "distance") : distance;
    }

    /** Горизонт красится в тот же цвет, что и небо. */
    @Inject(method = "getFogColor", at = @At("RETURN"))
    private void myclient$tint(Camera camera, float tickProgress, ClientWorld world, int viewDistance,
                               float skyDarkness, CallbackInfoReturnable<Vector4f> cir) {
        if (!Modules.on("sky")) return;
        cir.getReturnValue().x = (float) Modules.num("sky", "r") / 255f;
        cir.getReturnValue().y = (float) Modules.num("sky", "g") / 255f;
        cir.getReturnValue().z = (float) Modules.num("sky", "b") / 255f;
    }
}

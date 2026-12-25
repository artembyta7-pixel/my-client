package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.render.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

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
}

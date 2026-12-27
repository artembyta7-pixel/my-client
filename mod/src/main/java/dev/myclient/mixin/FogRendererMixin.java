package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.render.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;

/** Цвет тумана под выбранное небо и отключение тумана. */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
    /** «Убрать туман»: отодвигает начало и конец тумана так далеко, что его не видно. */
    @ModifyVariable(method = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float myclient$envStart(float value) { return Modules.on("no_fog") ? 1.0E8f : value; }

    @ModifyVariable(method = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float myclient$envEnd(float value) { return Modules.on("no_fog") ? 2.0E8f : value; }

    @ModifyVariable(method = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private float myclient$farStart(float value) { return Modules.on("no_fog") ? 1.0E8f : value; }

    @ModifyVariable(method = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float myclient$farEnd(float value) { return Modules.on("no_fog") ? 2.0E8f : value; }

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

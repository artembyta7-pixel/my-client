package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.render.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;

/** Туман на горизонте в цвет выбранного неба. */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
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

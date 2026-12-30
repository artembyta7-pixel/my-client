package dev.myclient.mixin;

import dev.myclient.Modules;
import dev.myclient.SkyPaint;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Туман вдали — цвета горизонта своего неба, иначе остаётся голубая полоса. */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @Inject(method = "getFogColor", at = @At("RETURN"))
    private void myclient$horizon(Camera camera, float tickProgress, ClientWorld world, int viewDistance, float skyDarkness,
                                  CallbackInfoReturnable<Vector4f> cir) {
        if (!Modules.on("sky") || world.getRegistryKey() != World.OVERWORLD
                || camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        int rgb = SkyPaint.horizon();
        Vector4f color = cir.getReturnValue();
        color.set((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, color.w);
    }
}

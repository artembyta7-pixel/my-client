package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** «Без тумана»: только на воздухе; в воде и лаве туман остаётся как был. */
@Mixin(FogRenderer.class)
public class FogDistanceMixin {
    @Unique
    private static float myclient$far(float value) {
        if (!Modules.on("nofog")) return value;
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        return camera.getSubmersionType() == CameraSubmersionType.NONE ? 1.0E7f : value;
    }

    private static final String APPLY = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V";

    @ModifyVariable(method = APPLY, at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float myclient$start(float value) { return myclient$far(value); }

    @ModifyVariable(method = APPLY, at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private float myclient$end(float value) { return myclient$far(value); }

    @ModifyVariable(method = APPLY, at = @At("HEAD"), ordinal = 2, argsOnly = true)
    private float myclient$renderStart(float value) { return myclient$far(value); }

    @ModifyVariable(method = APPLY, at = @At("HEAD"), ordinal = 3, argsOnly = true)
    private float myclient$renderEnd(float value) { return myclient$far(value); }
}

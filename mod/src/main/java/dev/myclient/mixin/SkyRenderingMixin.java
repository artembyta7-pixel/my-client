package dev.myclient.mixin;

import dev.myclient.SkyPaint;
import net.minecraft.client.render.SkyRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Сразу после обычного неба — своё, ещё до блоков. */
@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
    @Inject(method = "renderCelestialBodies", at = @At("TAIL"))
    private void myclient$sky(CallbackInfo ci) {
        SkyPaint.draw(false);
    }
}

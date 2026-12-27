package dev.myclient.mixin;

import dev.myclient.SkyTint;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Сразу после мира и до руки: глубина ещё показывает, где небо. */
@Mixin(GameRenderer.class)
public class SkyTintMixin {
    @Inject(method = "renderWorld", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/WorldRenderer;render", shift = At.Shift.AFTER))
    private void myclient$sky(CallbackInfo ci) {
        SkyTint.apply();
    }
}

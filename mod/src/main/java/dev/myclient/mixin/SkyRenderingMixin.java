package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void myclient$color(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo ci) {
        if (!Modules.on("sky")) return;
        state.skyColor = 0xFF000000 | ((int) Modules.num("sky", "r") << 16)
                | ((int) Modules.num("sky", "g") << 8) | (int) Modules.num("sky", "b");
        // Рассветная полоса перекрашивала бы выбранный цвет.
        state.sunriseAndSunsetColor = 0;
        if (Modules.num("sky", "stars") == 1) state.starBrightness = 1f;
    }
}

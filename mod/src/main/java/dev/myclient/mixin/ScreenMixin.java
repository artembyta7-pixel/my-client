package dev.myclient.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Фон главного меню: ровный чёрный цвет вместо панорамы. */
@Mixin(Screen.class)
public class ScreenMixin {
    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true)
    private void myclient$sky(DrawContext context, float delta, CallbackInfo ci) {
        int w = context.getScaledWindowWidth(), h = context.getScaledWindowHeight();
        context.fillGradient(0, 0, w, h, 0xFF0B0B0D, 0xFF000000);
        ci.cancel();
    }
}

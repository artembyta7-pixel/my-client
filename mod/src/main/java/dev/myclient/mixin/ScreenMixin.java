package dev.myclient.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Фон главного меню: ровный тёмный цвет вместо панорамы. */
@Mixin(Screen.class)
public class ScreenMixin {
    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true)
    private void myclient$sky(DrawContext context, float delta, CallbackInfo ci) {
        int w = context.getScaledWindowWidth(), h = context.getScaledWindowHeight();
        context.fillGradient(0, 0, w, h, 0xFF141B33, 0xFF07090F);
        dev.myclient.Sky.stars(context, w, h, 1f);
        dev.myclient.Sky.moons(context, w, h, 0.6f);
        ci.cancel();
    }
}

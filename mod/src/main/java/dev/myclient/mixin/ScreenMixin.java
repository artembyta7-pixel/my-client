package dev.myclient.mixin;

import dev.myclient.Stars;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Фон главного меню: чёрное небо и падающие звёзды вместо панорамы. */
@Mixin(Screen.class)
public class ScreenMixin {
    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true)
    private void myclient$sky(DrawContext context, float delta, CallbackInfo ci) {
        int w = context.getScaledWindowWidth(), h = context.getScaledWindowHeight();
        context.fill(0, 0, w, h, 0xFF000000);
        Stars.draw(context, w, h, 1f);
        ci.cancel();
    }
}

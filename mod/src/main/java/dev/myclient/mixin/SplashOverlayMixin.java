package dev.myclient.mixin;

import dev.myclient.LoadingScreen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Вместо заставки Mojang — «Moon Launcher». Сама загрузка идёт как обычно. */
@Mixin(SplashOverlay.class)
public class SplashOverlayMixin {
    @Shadow @Final private boolean reloading;
    @Shadow private float progress;
    @Shadow private long reloadCompleteTime;
    @Shadow private long reloadStartTime;

    @Inject(method = "render", at = @At("TAIL"))
    private void myclient$moon(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        long now = Util.getMeasuringTimeMs();
        float done = reloadCompleteTime > -1L ? (now - reloadCompleteTime) / 1000f : -1f;
        float started = reloadStartTime > -1L ? (now - reloadStartTime) / 500f : -1f;
        float alpha = done >= 1f ? 1f - Math.min(1f, done - 1f) : reloading && done < 0f ? Math.min(1f, Math.max(0f, started)) : 1f;
        LoadingScreen.draw(context, progress, alpha);
    }
}

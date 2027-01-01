package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Свой белый прицел вместо обычного. */
@Mixin(InGameHud.class)
public class InGameHudMixin {
    /** «Режим стримера»: боковая таблица сервера не показывается. */
    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
            at = @At("HEAD"), cancellable = true)
    private void myclient$noSidebar(DrawContext g, RenderTickCounter counter, CallbackInfo ci) {
        if (Modules.on("streamer")) ci.cancel();
    }

    /** «Scope Overlay»: без чёрной рамки подзорной трубы. */
    @Inject(method = "renderSpyglassOverlay", at = @At("HEAD"), cancellable = true)
    private void myclient$noScope(DrawContext g, float scale, CallbackInfo ci) {
        if (Modules.on("scope")) ci.cancel();
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void myclient$crosshair(DrawContext g, RenderTickCounter counter, CallbackInfo ci) {
        if (!Modules.on("crosshair")) return;
        ci.cancel();
        if (!MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) return;
        int x = g.getScaledWindowWidth() / 2, y = g.getScaledWindowHeight() / 2;
        int size = (int) Modules.num("crosshair", "size"), style = (int) Modules.num("crosshair", "style");
        int white = 0xFFFFFFFF;
        if (style == 0) {
            g.fill(x - size - 1, y, x - 1, y + 1, white);
            g.fill(x + 2, y, x + size + 2, y + 1, white);
            g.fill(x, y - size - 1, x + 1, y - 1, white);
            g.fill(x, y + 2, x + 1, y + size + 2, white);
        } else if (style == 1) {
            int r = Math.max(1, size / 3);
            g.fill(x - r, y - r, x + r, y + r, white);
        } else {
            for (int i = 0; i < 48; i++) {
                double a = Math.PI * 2 * i / 48;
                int px = x + (int) Math.round(Math.cos(a) * size), py = y + (int) Math.round(Math.sin(a) * size);
                g.fill(px, py, px + 1, py + 1, white);
            }
        }
    }
}

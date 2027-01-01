package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** «Низкий огонь»: пламя на экране опущено. */
@Mixin(InGameOverlayRenderer.class)
public class OverlayMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void myclient$lower(MatrixStack matrices, VertexConsumerProvider consumers, Sprite sprite, CallbackInfo ci) {
        matrices.push();
        if (Modules.on("lowfire")) matrices.translate(0f, -0.28f, 0f);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void myclient$restore(MatrixStack matrices, VertexConsumerProvider consumers, Sprite sprite, CallbackInfo ci) {
        matrices.pop();
    }
}

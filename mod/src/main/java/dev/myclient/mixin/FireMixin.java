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

/** «Низкий огонь»: пламя на экране опускается и не закрывает обзор. */
@Mixin(InGameOverlayRenderer.class)
public class FireMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void myclient$down(MatrixStack matrices, VertexConsumerProvider consumers, Sprite sprite, CallbackInfo ci) {
        matrices.push();
        if (Modules.on("low_fire")) matrices.translate(0f, -(float) Modules.num("low_fire", "down") / 100f, 0f);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void myclient$restore(MatrixStack matrices, VertexConsumerProvider consumers, Sprite sprite, CallbackInfo ci) {
        matrices.pop();
    }
}

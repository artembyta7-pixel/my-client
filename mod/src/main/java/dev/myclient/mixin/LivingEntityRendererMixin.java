package dev.myclient.mixin;

import dev.myclient.World3D;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Белая обводка видимых существ и поза взлетающего после убийства. */
@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void myclient$pose(LivingEntity entity, LivingEntityRenderState state, float tickProgress, CallbackInfo ci) {
        if (World3D.outline(entity)) state.outlineColor = 0xFFFFFFFF;
        World3D.pose(entity, state);
    }

    /** «Свой ник»: надпись над собой от третьего лица. */
    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
    private void myclient$ownName(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
        var client = net.minecraft.client.MinecraftClient.getInstance();
        if (entity == client.player && client.currentScreen == null && dev.myclient.Modules.on("nametag") && !dev.myclient.Modules.on("streamer")
                && !client.options.getPerspective().isFirstPerson()) cir.setReturnValue(true);
    }
}

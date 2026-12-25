package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** У мобов своя проверка имени: без этого имена видны только у игроков. */
@Mixin(MobEntityRenderer.class)
public class MobEntityRendererMixin {
    @Inject(method = "hasLabel(Lnet/minecraft/entity/mob/MobEntity;D)Z", at = @At("HEAD"), cancellable = true)
    private void myclient$names(MobEntity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (Modules.on("names") && distance < 4096) cir.setReturnValue(true);
    }
}

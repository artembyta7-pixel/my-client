package dev.myclient.mixin;

import dev.myclient.World3D;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Серый дым смерти не нужен, когда убитый взлетает своим эффектом. */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "addDeathParticles", at = @At("HEAD"), cancellable = true)
    private void myclient$noSmoke(CallbackInfo ci) {
        if (World3D.hidden((LivingEntity) (Object) this)) ci.cancel();
    }
}

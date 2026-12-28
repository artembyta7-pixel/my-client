package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "getHandSwingDuration", at = @At("HEAD"), cancellable = true)
    private void myclient$swing(CallbackInfoReturnable<Integer> cir) {
        // Только свой игрок на стороне клиента.
        if ((Object) this == MinecraftClient.getInstance().player && Modules.on("swing")) {
            cir.setReturnValue((int) Modules.num("swing", "ticks"));
        }
    }
}

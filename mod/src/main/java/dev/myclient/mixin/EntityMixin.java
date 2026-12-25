package dev.myclient.mixin;

import dev.myclient.Esp;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void myclient$color(CallbackInfoReturnable<Integer> cir) {
        Integer color = Esp.color((Entity) (Object) this);
        if (color != null) cir.setReturnValue(color);
    }
}

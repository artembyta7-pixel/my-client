package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Своё время суток: время с сервера заменяется выбранным, на сервер ничего не уходит. */
@Mixin(ClientWorld.class)
public class ClientWorldMixin {
    @ModifyVariable(method = "setTime", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private long myclient$time(long timeOfDay) {
        return Modules.on("time") ? Modules.dayTime() : timeOfDay;
    }

    @ModifyVariable(method = "setTime", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean myclient$frozen(boolean ticking) {
        return !Modules.on("time") && ticking;
    }
}

package dev.myclient.mixin;

import dev.myclient.Extras;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** «Время суток»: меняется только то, что видит игрок. */
@Mixin(ClientWorld.class)
public class ClientWorldMixin {
    @ModifyVariable(method = "setTime", at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private long myclient$timeOfDay(long timeOfDay) {
        long own = Extras.time();
        return own < 0 ? timeOfDay : own;
    }

    @ModifyVariable(method = "setTime", at = @At("HEAD"), argsOnly = true)
    private boolean myclient$stand(boolean tick) {
        return Extras.time() < 0 && tick;
    }
}

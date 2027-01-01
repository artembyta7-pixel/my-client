package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** «Lock Slot»: клавиша выброса на выбранном слоте не срабатывает. */
@Mixin(ClientPlayerEntity.class)
public class LockSlotMixin {
    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void myclient$keep(boolean all, CallbackInfoReturnable<Boolean> cir) {
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        if (Modules.on("lockslot") && self.getInventory().getSelectedSlot() == (int) Modules.num("lockslot", "slot") - 1) {
            cir.setReturnValue(false);
        }
    }
}

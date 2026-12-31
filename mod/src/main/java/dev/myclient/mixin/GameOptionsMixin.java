package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.option.GameOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Пока настройки пишутся в файл, «Яркость» не подменяет значение. */
@Mixin(GameOptions.class)
public class GameOptionsMixin {
    @Inject(method = "write", at = @At("HEAD"))
    private void myclient$begin(CallbackInfo ci) {
        Modules.savingOptions = true;
    }

    @Inject(method = "write", at = @At("RETURN"))
    private void myclient$end(CallbackInfo ci) {
        Modules.savingOptions = false;
    }
}

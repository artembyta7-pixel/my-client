package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * «Яркость»: игра и шейдеры читают яркость выше обычного предела. Сама настройка не меняется:
 * на экранах настроек и при записи в файл остаётся то, что выбрал игрок.
 */
@Mixin(SimpleOption.class)
public class SimpleOptionMixin {
    @Inject(method = "getValue", at = @At("HEAD"), cancellable = true)
    private void myclient$bright(CallbackInfoReturnable<Object> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.options == null || (Object) this != client.options.getGamma()) return;
        if (Modules.on("bright") && !Modules.savingOptions && !(client.currentScreen instanceof GameOptionsScreen)) {
            cir.setReturnValue(Double.valueOf(12.0));
        }
    }
}

package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** «Яркость»: освещение считается как при ночном зрении, но самого эффекта у игрока нет. */
@Mixin(LightmapTextureManager.class)
public class LightmapMixin {
    @Redirect(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;hasStatusEffect(Lnet/minecraft/registry/entry/RegistryEntry;)Z"))
    private boolean myclient$bright(ClientPlayerEntity player, RegistryEntry<StatusEffect> effect) {
        return effect == StatusEffects.NIGHT_VISION && Modules.on("light") || player.hasStatusEffect(effect);
    }
}

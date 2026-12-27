package dev.myclient.mixin;

import dev.myclient.MyClient;
import net.minecraft.client.gui.screen.ingame.StatusEffectsDisplay;
import net.minecraft.entity.effect.StatusEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Collection;

/** В инвентаре эффект «Яркости» не показывается. */
@Mixin(StatusEffectsDisplay.class)
public class StatusEffectsMixin {
    @ModifyVariable(method = "drawStatusEffects", at = @At("HEAD"), argsOnly = true)
    private Collection<StatusEffectInstance> myclient$hide(Collection<StatusEffectInstance> effects) {
        return effects.stream().filter(effect -> !MyClient.hidden(effect)).toList();
    }
}

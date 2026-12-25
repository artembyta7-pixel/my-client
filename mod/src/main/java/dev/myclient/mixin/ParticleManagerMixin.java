package dev.myclient.mixin;

import dev.myclient.Effects;
import dev.myclient.Modules;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.ThreadLocalRandom;

@Mixin(ParticleManager.class)
public class ParticleManagerMixin {
    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"), cancellable = true)
    private void myclient$density(ParticleEffect effect, double x, double y, double z,
                                  double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        if (!Effects.own && Modules.on("particles")
                && ThreadLocalRandom.current().nextInt(100) >= (int) Modules.num("particles", "percent")) {
            cir.setReturnValue(null);
        }
    }
}

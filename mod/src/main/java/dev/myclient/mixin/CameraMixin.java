package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Camera.class)
public class CameraMixin {
    @ModifyVariable(method = "clipToSpace", at = @At("HEAD"), argsOnly = true)
    private float myclient$distance(float distance) {
        return Modules.on("third") ? (float) Modules.num("third", "distance") : distance;
    }
}

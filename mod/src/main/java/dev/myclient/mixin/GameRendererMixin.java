package dev.myclient.mixin;

import dev.myclient.Modules;
import dev.myclient.MyClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void myclient$fov(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        if (!changingFov) return;
        MinecraftClient client = MinecraftClient.getInstance();
        float fov = cir.getReturnValueF();
        if (Modules.on("fov")) fov *= (float) (Modules.num("fov", "value") / client.options.getFov().getValue());
        if (Modules.on("zoom") && client.currentScreen == null && MyClient.keyDown(GLFW.GLFW_KEY_C)) {
            fov /= (float) Modules.num("zoom", "power");
        }
        cir.setReturnValue(Math.min(170f, fov));
    }

    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void myclient$bob(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (Modules.on("no_bob")) ci.cancel();
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void myclient$hurt(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (Modules.on("no_hurt")) ci.cancel();
    }
}

package dev.myclient.mixin;

import dev.myclient.Modules;
import dev.myclient.MyClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Unique
    private float myclient$zoom = 1f;
    @Unique
    private long myclient$zoomTime;

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void myclient$fov(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        if (!changingFov) return;
        MinecraftClient client = MinecraftClient.getInstance();
        float fov = cir.getReturnValueF();
        if (Modules.on("fov")) fov *= (float) (Modules.num("fov", "value") / client.options.getFov().getValue());
        boolean zooming = Modules.on("zoom") && client.currentScreen == null && MyClient.keyDown(GLFW.GLFW_KEY_C);
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - myclient$zoomTime) / 1e9f);
        myclient$zoomTime = now;
        float wanted = zooming ? (float) Modules.num("zoom", "power") : 1f;
        myclient$zoom += (wanted - myclient$zoom) * (1f - (float) Math.exp(-Modules.num("zoom", "smooth") * dt));
        fov /= myclient$zoom;
        fov = Math.min(170f, fov);
        cir.setReturnValue(fov);
    }

    /** Растяг экрана: меняется только ширина картинки в мире. */
    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"))
    private void myclient$aspect(float fov, CallbackInfoReturnable<org.joml.Matrix4f> cir) {
        if (!Modules.on("aspect")) return;
        var window = MinecraftClient.getInstance().getWindow();
        float real = (float) window.getFramebufferWidth() / Math.max(1, window.getFramebufferHeight());
        org.joml.Matrix4f matrix = cir.getReturnValue();
        matrix.m00(matrix.m00() * real / (float) Modules.num("aspect", "ratio"));
    }

    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void myclient$bob(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (Modules.on("steady") && Modules.num("steady", "bob") == 1) ci.cancel();
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void myclient$hurt(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (Modules.on("steady") && Modules.num("steady", "hurt") == 1) ci.cancel();
    }
}

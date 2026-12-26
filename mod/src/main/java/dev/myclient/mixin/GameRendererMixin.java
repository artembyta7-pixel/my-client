package dev.myclient.mixin;

import dev.myclient.Glass;
import dev.myclient.Modules;
import dev.myclient.MyClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.joml.Matrix4f;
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

    /** Мир уже нарисован, интерфейс ещё нет — самое время снять копию для стекла. */
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/GameRenderer;renderWorld(Lnet/minecraft/client/render/RenderTickCounter;)V",
            shift = At.Shift.AFTER))
    private void myclient$glass(RenderTickCounter counter, boolean tick, CallbackInfo ci) {
        Glass.capture();
    }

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
        myclient$zoom += (wanted - myclient$zoom) * (1f - (float) Math.exp(-14 * dt));
        fov /= myclient$zoom;
        fov = Math.min(170f, fov);
        cir.setReturnValue(fov);
    }

    @Inject(method = "getNightVisionStrength", at = @At("HEAD"), cancellable = true)
    private static void myclient$bright(LivingEntity entity, float tickProgress, CallbackInfoReturnable<Float> cir) {
        if (Modules.on("light")) cir.setReturnValue(1f);
    }

    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"))
    private void myclient$aspect(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        if (Modules.on("aspect")) {
            cir.getReturnValue().m00(cir.getReturnValue().m00() * (float) Modules.num("aspect", "stretch"));
        }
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

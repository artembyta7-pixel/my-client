package dev.myclient.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import dev.myclient.SkyPaint;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.memory.ObjectAllocator;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Запоминает камеру для своего неба; с шейдерами рисует его после мира. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @WrapOperation(method = "renderWorld", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/WorldRenderer;render(Lnet/minecraft/client/util/memory/ObjectAllocator;"
                    + "Lnet/minecraft/client/render/RenderTickCounter;ZLnet/minecraft/client/render/Camera;Lorg/joml/Matrix4f;"
                    + "Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V"))
    private void myclient$sky(WorldRenderer world, ObjectAllocator allocator, RenderTickCounter counter, boolean outline,
                              Camera camera, Matrix4f view, Matrix4f projection, Matrix4f culling, GpuBufferSlice fog,
                              Vector4f fogColor, boolean sky, Operation<Void> original) {
        SkyPaint.camera(view, projection);
        original.call(world, allocator, counter, outline, camera, view, projection, culling, fog, fogColor, sky);
        SkyPaint.draw(true);
    }
}

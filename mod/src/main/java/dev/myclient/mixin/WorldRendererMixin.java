package dev.myclient.mixin;

import dev.myclient.World3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Добавляет в кадр модели убитых и включает проход обводки, когда он нужен. */
@Mixin(WorldRenderer.class)
public class WorldRendererMixin {
    @Inject(method = "fillEntityRenderStates", at = @At("TAIL"))
    private void myclient$ghosts(Camera camera, Frustum frustum, RenderTickCounter counter, WorldRenderState states, CallbackInfo ci) {
        var manager = MinecraftClient.getInstance().getEntityRenderDispatcher();
        for (LivingEntity ghost : World3D.ghosts()) {
            states.entityRenderStates.add(manager.getAndUpdateRenderState(ghost, counter.getTickProgress(false)));
        }
        for (EntityRenderState state : states.entityRenderStates) {
            if (state.hasOutline()) states.hasOutline = true;
        }
    }
}

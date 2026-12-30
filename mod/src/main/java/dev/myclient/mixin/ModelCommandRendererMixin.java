package dev.myclient.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.myclient.World3D;
import net.minecraft.client.model.Model;
import net.minecraft.client.render.command.ModelCommandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Части модели убитого разлетаются после того, как игра выставила их позу. */
@Mixin(ModelCommandRenderer.class)
public class ModelCommandRendererMixin {
    @WrapOperation(method = "render(Lnet/minecraft/client/render/command/OrderedRenderCommandQueueImpl$ModelCommand;"
            + "Lnet/minecraft/client/render/RenderLayer;Lnet/minecraft/client/render/VertexConsumer;"
            + "Lnet/minecraft/client/render/OutlineVertexConsumerProvider;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;setAngles(Ljava/lang/Object;)V"))
    private void myclient$burst(Model<?> model, Object state, Operation<Void> original) {
        original.call(model, state);
        World3D.burst(state, model.getParts());
    }
}

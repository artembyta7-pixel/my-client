package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Unique
    private boolean myclient$pushed;

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void myclient$move(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                               float swing, ItemStack item, float equip, MatrixStack matrices,
                               OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        myclient$pushed = Modules.on("hands");
        if (!myclient$pushed) return;
        // Левая рука зеркально правой.
        float side = hand == Hand.MAIN_HAND ? 1f : -1f;
        float x = (float) Modules.num("hands", "x") * side;
        float y = (float) Modules.num("hands", "y");
        float z = (float) -Modules.num("hands", "z");
        float scale = (float) Modules.num("hands", "scale");
        matrices.push();
        // Уменьшаем вокруг точки, где находится рука, а не вокруг камеры.
        matrices.translate(x + 0.56f * side, y - 0.52f, z - 0.72f);
        matrices.scale(scale, scale, scale);
        matrices.translate(-0.56f * side, 0.52f, 0.72f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void myclient$restore(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                  float swing, ItemStack item, float equip, MatrixStack matrices,
                                  OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        if (myclient$pushed) {
            myclient$pushed = false;
            matrices.pop();
        }
    }
}

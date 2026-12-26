package dev.myclient.mixin;

import dev.myclient.Hands;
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
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Unique
    private float myclient$swing;

    /** Свой стиль удара заменяет обычный взмах: игре отдаём ноль. */
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), ordinal = 2, argsOnly = true)
    private float myclient$style(float swing) {
        myclient$swing = swing;
        return Hands.customSwing() ? 0f : swing;
    }

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void myclient$move(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                               float swing, ItemStack item, float equip, MatrixStack matrices,
                               OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        matrices.push();
        Hands.apply(matrices, hand, myclient$swing);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void myclient$restore(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                  float swing, ItemStack item, float equip, MatrixStack matrices,
                                  OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        matrices.pop();
    }
}

package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** «Вид руки»: сдвиг и размер предмета от первого лица. */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Unique
    private boolean myclient$pushed;

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void myclient$move(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand, float swing,
                               ItemStack item, float equip, MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                               CallbackInfo ci) {
        myclient$pushed = Modules.on("hand");
        if (!myclient$pushed) return;
        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        float side = arm == Arm.RIGHT ? 1 : -1;
        float size = (float) Modules.num("hand", "size");
        matrices.push();
        matrices.translate(side * (float) Modules.num("hand", "x"), (float) Modules.num("hand", "y"),
                (float) Modules.num("hand", "z"));
        // Размер меняется вокруг самой руки, а не вокруг камеры — иначе разницы не видно.
        matrices.translate(side * 0.56f, -0.52f, -0.72f);
        matrices.scale(size, size, size);
        matrices.translate(side * -0.56f, 0.52f, 0.72f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void myclient$back(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand, float swing,
                               ItemStack item, float equip, MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                               CallbackInfo ci) {
        if (myclient$pushed) matrices.pop();
        myclient$pushed = false;
    }
}

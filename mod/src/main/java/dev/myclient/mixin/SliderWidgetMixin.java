package dev.myclient.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.myclient.Buttons;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Ползунки в настройках игры — тоже стеклянные. */
@Mixin(SliderWidget.class)
public class SliderWidgetMixin {
    @Redirect(method = "renderWidget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIIII)V"))
    private void myclient$glass(DrawContext context, RenderPipeline pipeline, Identifier sprite,
                                int x, int y, int width, int height, int color) {
        // Узкая часть — это ручка ползунка, она ярче.
        Buttons.slider(context, x, y, width, height, width <= 8, (color >>> 24) / 255f);
    }
}

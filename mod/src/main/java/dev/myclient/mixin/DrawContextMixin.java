package dev.myclient.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Тёмно-серые подписи окон (инвентарь, сундук) на чёрном стекле становятся светлыми. */
@Mixin(DrawContext.class)
public class DrawContextMixin {
    @ModifyVariable(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;IIIZ)V",
            at = @At("HEAD"), ordinal = 2, argsOnly = true)
    private int myclient$light(int color) {
        return color == 0xFF404040 && MinecraftClient.getInstance().currentScreen instanceof HandledScreen ? 0xFFE9EBF0 : color;
    }
}

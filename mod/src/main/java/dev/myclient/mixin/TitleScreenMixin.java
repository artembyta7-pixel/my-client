package dev.myclient.mixin;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashTextRenderer;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Убирает строку с версией и жёлтую надпись в главном меню. */
@Mixin(TitleScreen.class)
public class TitleScreenMixin {
    @Shadow private SplashTextRenderer splashText;

    @Inject(method = "render", at = @At("HEAD"))
    private void myclient$noSplash(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        splashText = null;
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V"))
    private void myclient$noVersion(DrawContext context, TextRenderer font, String text, int x, int y, int color) {
    }
}

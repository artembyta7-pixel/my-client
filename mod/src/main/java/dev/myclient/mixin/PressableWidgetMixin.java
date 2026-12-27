package dev.myclient.mixin;

import dev.myclient.Buttons;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Все кнопки игры — из жидкого стекла. */
@Mixin(PressableWidget.class)
public class PressableWidgetMixin {
    @Inject(method = "drawButton", at = @At("HEAD"), cancellable = true)
    private void myclient$glass(DrawContext context, CallbackInfo ci) {
        Buttons.draw(context, (ClickableWidget) (Object) this);
        ci.cancel();
    }
}

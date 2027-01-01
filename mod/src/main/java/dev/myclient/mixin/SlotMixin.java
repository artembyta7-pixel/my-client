package dev.myclient.mixin;

import dev.myclient.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.collection.DefaultedList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** «Item Highlighter» и «Шалкер превью» в окнах с предметами. */
@Mixin(HandledScreen.class)
public class SlotMixin {
    @Shadow
    protected Slot focusedSlot;

    @Inject(method = "drawSlot", at = @At("HEAD"))
    private void myclient$highlight(DrawContext g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        if (!Modules.on("highlighter")) return;
        ItemStack stack = slot.getStack();
        if (stack.isOf(Items.TOTEM_OF_UNDYING) || stack.isOf(Items.GOLDEN_APPLE) || stack.isOf(Items.ENCHANTED_GOLDEN_APPLE)
                || stack.isOf(Items.ENDER_PEARL)) {
            g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0x66FFFFFF);
        }
    }

    @Inject(method = "drawMouseoverTooltip", at = @At("TAIL"))
    private void myclient$shulker(DrawContext g, int mouseX, int mouseY, CallbackInfo ci) {
        if (!Modules.on("shulker") || focusedSlot == null) return;
        ItemStack stack = focusedSlot.getStack();
        var content = stack.get(DataComponentTypes.CONTAINER);
        if (content == null || !stack.getItem().toString().contains("shulker_box")) return;
        DefaultedList<ItemStack> items = DefaultedList.ofSize(27, ItemStack.EMPTY);
        content.copyTo(items);
        int x = g.getScaledWindowWidth() / 2 - 85, y = 4;
        g.fill(x, y, x + 170, y + 62, 0xF00C0D10);
        var font = MinecraftClient.getInstance().textRenderer;
        for (int i = 0; i < 27; i++) {
            int sx = x + 4 + (i % 9) * 18, sy = y + 4 + (i / 9) * 18;
            g.fill(sx, sy, sx + 16, sy + 16, 0x22FFFFFF);
            g.drawItem(items.get(i), sx, sy);
            g.drawStackOverlay(font, items.get(i), sx, sy);
        }
    }
}

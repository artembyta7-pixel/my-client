package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

final class Hud {
    private Hud() {}

    static void render(DrawContext g) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        int y = 6;
        if (Modules.on("fps")) y = line(g, client.getCurrentFps() + " кадр/с", y);
        if (Modules.on("coords")) {
            String[] facing = {"юг", "запад", "север", "восток"};
            int dir = Math.floorMod(Math.round(client.player.getYaw() / 90f), 4);
            y = line(g, String.format("X %.0f  Y %.0f  Z %.0f  (%s)",
                    client.player.getX(), client.player.getY(), client.player.getZ(), facing[dir]), y);
        }
        if (Modules.on("armor")) armor(g, client, y);
        if (Modules.on("target") && client.targetedEntity instanceof LivingEntity target) target(g, client, target);
    }

    private static int line(DrawContext g, String text, int y) {
        MinecraftClient client = MinecraftClient.getInstance();
        Draw.round(g, 4, y - 3, client.textRenderer.getWidth(text) + 10, 15, 5, 0x90101220);
        g.drawTextWithShadow(client.textRenderer, text, 9, y, 0xFFFFFFFF);
        return y + 18;
    }

    private static void armor(DrawContext g, MinecraftClient client, int y) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (EquipmentSlot slot : slots) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (stack.isEmpty()) continue;
            Draw.round(g, 4, y - 2, 56, 20, 6, 0x90101220);
            g.drawItem(stack, 6, y);
            if (stack.getMaxDamage() > 0) {
                int percent = 100 * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage();
                int color = percent > 50 ? 0xFF5CF08A : percent > 20 ? 0xFFFFD84F : 0xFFFF5C6C;
                g.drawTextWithShadow(client.textRenderer, percent + "%", 26, y + 4, color);
            }
            y += 22;
        }
    }

    private static void target(DrawContext g, MinecraftClient client, LivingEntity target) {
        int w = 130, x = client.getWindow().getScaledWidth() / 2 - w / 2, y = 8;
        float share = Math.max(0f, Math.min(1f, target.getHealth() / target.getMaxHealth()));
        Draw.round(g, x, y, w, 34, 8, 0xB0101220);
        g.drawTextWithShadow(client.textRenderer, target.getName(), x + 8, y + 5, 0xFFFFFFFF);
        String info = String.format("%.0f ♥  броня %d", target.getHealth(), target.getArmor());
        g.drawTextWithShadow(client.textRenderer, info, x + 8, y + 16, 0xFFC9CBE0);
        Draw.round(g, x + 8, y + 27, w - 16, 3, 1, 0x60FFFFFF);
        Draw.round(g, x + 8, y + 27, Math.round((w - 16) * share), 3, 1,
                share > 0.5f ? 0xFF5CF08A : share > 0.25f ? 0xFFFFD84F : 0xFFFF5C6C);
    }
}

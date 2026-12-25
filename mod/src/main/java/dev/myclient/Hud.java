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
        if (Modules.on("watermark")) y = line(g, "MY CLIENT  |  " + client.getCurrentFps() + " FPS", y);
        if (Modules.on("keys")) keys(g, client);
        if (Modules.on("potions")) potions(g, client);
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
        Draw.round(g, 4, y - 3, client.textRenderer.getWidth(Ui.text(text)) + 10, 15, 5, 0x90101220);
        g.drawTextWithShadow(client.textRenderer, Ui.text(text), 9, y, 0xFFFFFFFF);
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

    /** Рисует свой прицел. false — пусть игра рисует обычный. */
    static boolean crosshair(DrawContext g) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Modules.on("crosshair") || !client.options.getPerspective().isFirstPerson()) return false;
        if (client.options.hudHidden) return true;
        int x = g.getScaledWindowWidth() / 2, y = g.getScaledWindowHeight() / 2;
        int c = 0xFF000000 | Modules.color((int) Modules.num("crosshair", "color"));
        int size = (int) Modules.num("crosshair", "size"), gap = (int) Modules.num("crosshair", "gap");
        g.fill(x - gap - size, y, x - gap, y + 1, c);
        g.fill(x + gap + 1, y, x + gap + 1 + size, y + 1, c);
        g.fill(x, y - gap - size, x + 1, y - gap, c);
        g.fill(x, y + gap + 1, x + 1, y + gap + 1 + size, c);
        if (Modules.num("crosshair", "dot") == 1) g.fill(x, y, x + 1, y + 1, c);
        return true;
    }

    private static void keys(DrawContext g, MinecraftClient client) {
        int x = g.getScaledWindowWidth() - 70, y = g.getScaledWindowHeight() - 92;
        var o = client.options;
        key(g, "W", x + 22, y, 20, o.forwardKey.isPressed());
        key(g, "A", x, y + 22, 20, o.leftKey.isPressed());
        key(g, "S", x + 22, y + 22, 20, o.backKey.isPressed());
        key(g, "D", x + 44, y + 22, 20, o.rightKey.isPressed());
        key(g, "ЛКМ", x, y + 44, 31, o.attackKey.isPressed());
        key(g, "ПКМ", x + 33, y + 44, 31, o.useKey.isPressed());
        key(g, "—", x, y + 66, 64, o.jumpKey.isPressed());
    }

    private static void key(DrawContext g, String label, int x, int y, int w, boolean down) {
        var font = MinecraftClient.getInstance().textRenderer;
        Draw.round(g, x, y, w, 20, 5, down ? 0xF0FFFFFF : 0x90000000);
        g.drawText(font, Ui.text(label), x + (w - font.getWidth(Ui.text(label))) / 2, y + 6,
                down ? 0xFF000000 : 0xFFFFFFFF, false);
    }

    private static void potions(DrawContext g, MinecraftClient client) {
        int y = g.getScaledWindowHeight() / 2 - 40;
        for (var effect : client.player.getStatusEffects()) {
            String time = effect.isInfinite() ? "∞"
                    : String.format("%d:%02d", effect.getDuration() / 1200, effect.getDuration() / 20 % 60);
            var text = net.minecraft.text.Text.translatable(effect.getTranslationKey())
                    .append(effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "")
                    .append("  " + time).setStyle(Ui.STYLE);
            Draw.round(g, 4, y - 3, client.textRenderer.getWidth(text) + 10, 15, 5, 0x90000000);
            g.drawTextWithShadow(client.textRenderer, text, 9, y, 0xFFFFFFFF);
            y += 18;
        }
    }
}

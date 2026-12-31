package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Инвентарь и зелья на экране. Открыв чат, их можно двигать и менять размер. */
final class Hud {
    private static final int WHITE = 0xFFFFFFFF, MUTED = 0xFFB9BDC6;

    private Hud() {}

    private interface Content { void draw(); }

    private static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    private static int width(String s) { return mc().textRenderer.getWidth(Ui.text(s)); }

    private static void text(DrawContext g, String s, int x, int y, int color) {
        g.drawText(mc().textRenderer, Ui.text(s), x, y, color, false);
    }

    /** Ставит элемент на место, плавно показывает и рисует содержимое в его собственных координатах. */
    private static void element(DrawContext g, String id, int defaultX, int defaultY, int w, int h,
                                boolean visible, Content content) {
        float shown = Anim.to("hud." + id, visible ? 1f : 0f, 14f, 0f);
        if (shown < 0.03f) return;
        float scale = Layout.scale(id);
        int sw = g.getScaledWindowWidth(), sh = g.getScaledWindowHeight();
        int[] at = Layout.place(id, defaultX, defaultY, Math.round(w * scale), Math.round(h * scale), sw, sh);
        float x = Anim.to("x." + id, at[0], 30f), y = Anim.to("y." + id, at[1], 30f);
        float grow = Anim.to("s." + id, scale, 20f) * (0.85f + 0.15f * shown);
        Glass.panel(g, x, y, w * grow, h * grow, 7 * grow, Glass.BODY, shown);
        // Пока элемент проявляется, видно только стекло: содержимое появляется следом.
        if (shown < 0.5f) return;
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(x, y);
        g.getMatrices().scale(grow, grow);
        content.draw();
        g.getMatrices().popMatrix();
    }

    static void render(DrawContext g) {
        MinecraftClient client = mc();
        Layout.RECTS.clear();
        if (client.player == null || client.options.hudHidden || client.currentScreen instanceof MenuScreen) return;
        boolean editing = client.currentScreen instanceof ChatScreen;
        inventory(g, client);
        potions(g, client, editing);
        target(g, client, editing);
        durability(g, client, editing);
        fps(g, client);
    }

    private static void fps(DrawContext g, MinecraftClient client) {
        String text = client.getCurrentFps() + " FPS";
        int w = width(text) + 16;
        element(g, "fps", g.getScaledWindowWidth() / 2 - w / 2, 4, w, 18, Modules.on("fps_hud"),
                () -> text(g, text, 8, 5, WHITE));
    }

    private static void target(DrawContext g, MinecraftClient client, boolean editing) {
        var aimed = World3D.aimed();
        String name = aimed != null ? aimed.getName().getString() : "Цель";
        float health = aimed != null ? aimed.getHealth() : 20, max = aimed != null ? Math.max(1, aimed.getMaxHealth()) : 20;
        String hp = String.format("%.1f / %.0f", health, max);
        int w = Math.max(100, width(name) + width(hp) + 24);
        element(g, "target", g.getScaledWindowWidth() / 2 - w / 2, g.getScaledWindowHeight() / 2 + 46, w, 28,
                Modules.on("targethud") && (aimed != null || editing), () -> {
            text(g, name, 7, 6, WHITE);
            text(g, hp, w - 7 - width(hp), 6, MUTED);
            g.fill(7, 19, w - 7, 22, 0x40FFFFFF);
            g.fill(7, 19, 7 + Math.round((w - 14) * Math.min(1f, health / max)), 22, WHITE);
        });
    }

    /** Броня и предметы в руках с остатком прочности. */
    private static void durability(DrawContext g, MinecraftClient client, boolean editing) {
        List<ItemStack> items = new ArrayList<>();
        for (var slot : new net.minecraft.entity.EquipmentSlot[]{net.minecraft.entity.EquipmentSlot.HEAD,
                net.minecraft.entity.EquipmentSlot.CHEST, net.minecraft.entity.EquipmentSlot.LEGS,
                net.minecraft.entity.EquipmentSlot.FEET, net.minecraft.entity.EquipmentSlot.MAINHAND,
                net.minecraft.entity.EquipmentSlot.OFFHAND}) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (!stack.isEmpty() && stack.isDamageable()) items.add(stack);
        }
        element(g, "durability", g.getScaledWindowWidth() - 66, g.getScaledWindowHeight() - 150, 60,
                Math.max(1, items.size()) * 18 + 6, Modules.on("durability") && (!items.isEmpty() || editing), () -> {
            for (int i = 0; i < items.size(); i++) {
                ItemStack stack = items.get(i);
                int y = 3 + i * 18, left = stack.getMaxDamage() - stack.getDamage();
                g.drawItem(stack, 4, y + 1);
                text(g, Integer.toString(left), 24, y + 5, left * 8 < stack.getMaxDamage() ? 0xFFFF5A5A : WHITE);
            }
        });
    }

    /** Три ряда инвентаря с количеством предметов. */
    private static void inventory(DrawContext g, MinecraftClient client) {
        int sw = g.getScaledWindowWidth();
        element(g, "inventory", sw - 9 * 18 - 13, 34, 9 * 18 + 8, 3 * 18 + 8, Modules.on("inventory"), () -> {
            for (int i = 0; i < 27; i++) {
                int x = 4 + (i % 9) * 18, y = 4 + (i / 9) * 18;
                g.fill(x + 1, y + 1, x + 17, y + 17, 0x14FFFFFF);
                ItemStack stack = client.player.getInventory().getStack(9 + i);
                if (stack.isEmpty()) continue;
                g.drawItem(stack, x + 1, y + 1);
                g.drawStackOverlay(client.textRenderer, stack, x + 1, y + 1);
            }
        });
    }

    private static void potions(DrawContext g, MinecraftClient client, boolean editing) {
        List<StatusEffectInstance> effects = new ArrayList<>(client.player.getStatusEffects());
        List<String[]> lines = new ArrayList<>();
        for (StatusEffectInstance effect : effects) {
            String time = effect.isInfinite() ? "∞"
                    : String.format("%d:%02d", effect.getDuration() / 1200, effect.getDuration() / 20 % 60);
            String name = Text.translatable(effect.getTranslationKey()).getString()
                    + (effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "");
            lines.add(new String[]{name, time});
        }
        boolean visible = Modules.on("potions") && (!lines.isEmpty() || editing);
        if (lines.isEmpty()) lines.add(new String[]{"Зелья", ""});
        int w = 0;
        for (String[] line : lines) w = Math.max(w, Math.max(width(line[0]), width(line[1])) + 36);
        element(g, "potions", 6, 6, w, lines.size() * 24 + 4, visible, () -> {
            for (int i = 0; i < lines.size(); i++) {
                int y = 4 + i * 24;
                if (i < effects.size()) {
                    g.drawGuiTexture(RenderPipelines.GUI_TEXTURED,
                            InGameHud.getEffectTexture(effects.get(i).getEffectType()), 5, y + 1, 18, 18);
                }
                text(g, lines.get(i)[0], 28, y + 1, WHITE);
                text(g, lines.get(i)[1], 28, y + 11, MUTED);
            }
        });
    }
}

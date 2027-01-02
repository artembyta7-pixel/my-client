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
        keys(g, client);
        coords(g, client);
        ping(g, client);
        saturation(g, client);
        cooldowns(g, client, editing);
        pickups(g, client, editing);
        watermark(g, client);
        modules(g, client);
        totems(g, client);
        damage(g, client);
        notices(g);
    }

    private static void watermark(DrawContext g, MinecraftClient client) {
        String name = Modules.on("streamer") ? "Стример" : client.player.getGameProfile().name();
        String label = "Moon Visuals, " + name;
        line(g, "watermark", label, g.getScaledWindowWidth() / 2 - 60 - width(label), 4, Modules.on("watermark"));
    }

    private static void modules(DrawContext g, MinecraftClient client) {
        List<String> names = new ArrayList<>();
        int w = 60;
        for (Module m : Modules.all()) {
            if (!m.enabled || m.id.equals("binds")) continue;
            names.add(m.key > 0 ? m.name + " [" + Binds.name(m.key) + "]" : m.name);
            w = Math.max(w, width(names.getLast()) + 14);
            if (names.size() == 12) break;
        }
        int width = w;
        element(g, "modules", g.getScaledWindowWidth() / 2 + 110, 30, width, Math.max(1, names.size()) * 11 + 8,
                Modules.on("binds"), () -> {
            for (int i = 0; i < names.size(); i++) text(g, names.get(i), 7, 5 + i * 11, WHITE);
        });
    }

    private static void totems(DrawContext g, MinecraftClient client) {
        int count = 0;
        var inventory = client.player.getInventory();
        for (int i = 0; i < inventory.size(); i++) {
            if (inventory.getStack(i).isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)) count += inventory.getStack(i).getCount();
        }
        String label = Integer.toString(count);
        var icon = new ItemStack(net.minecraft.item.Items.TOTEM_OF_UNDYING);
        element(g, "totems", g.getScaledWindowWidth() / 2 + 96, g.getScaledWindowHeight() - 24,
                width(label) + 30, 20, Modules.on("totems"), () -> {
            g.drawItem(icon, 4, 2);
            text(g, label, 23, 6, WHITE);
        });
    }

    /** Цифры у прицела всплывают и гаснут. */
    private static void damage(DrawContext g, MinecraftClient client) {
        if (!Modules.on("damage")) return;
        long now = System.currentTimeMillis();
        for (var d : Fight.DAMAGE) {
            float age = Math.min(1f, (now - d.at()) / 900f);
            int alpha = Math.max(8, Math.round(255 * (1 - age * age)));
            String label = "-" + String.format("%.1f", d.amount());
            g.drawTextWithShadow(client.textRenderer, Ui.text(label), g.getScaledWindowWidth() / 2 + 10,
                    g.getScaledWindowHeight() / 2 - 12 - Math.round(age * 16), alpha << 24 | 0xFFFFFF);
        }
    }

    private static void notices(DrawContext g) {
        int y = g.getScaledWindowHeight() - 62;
        for (var toast : Extras.TOASTS) {
            int w = width(toast.text()) + 14, x = g.getScaledWindowWidth() - w - 6;
            Glass.panel(g, x, y, w, 16, 7, Glass.BODY, 1f);
            text(g, toast.text(), x + 7, y + 4, WHITE);
            y -= 19;
        }
    }

    private static final java.util.ArrayDeque<Long> LEFT = new java.util.ArrayDeque<>(), RIGHT = new java.util.ArrayDeque<>();
    private static boolean leftDown, rightDown;

    /** Клики за последнюю секунду. */
    private static int clicks(java.util.ArrayDeque<Long> times, boolean down, boolean was) {
        long now = System.currentTimeMillis();
        if (down && !was) times.add(now);
        while (!times.isEmpty() && now - times.peekFirst() > 1000) times.removeFirst();
        return times.size();
    }

    private static void key(DrawContext g, String label, int x, int y, int w, boolean down) {
        g.fill(x, y, x + w, y + 18, down ? 0xF0FFFFFF : 0x22FFFFFF);
        text(g, label, x + (w - width(label)) / 2, y + 5, down ? 0xFF0A0B0E : WHITE);
    }

    private static void keys(DrawContext g, MinecraftClient client) {
        var o = client.options;
        boolean left = o.attackKey.isPressed(), right = o.useKey.isPressed();
        int cpsLeft = clicks(LEFT, left, leftDown), cpsRight = clicks(RIGHT, right, rightDown);
        leftDown = left;
        rightDown = right;
        element(g, "keys", 6, g.getScaledWindowHeight() - 104, 66, 86, Modules.on("keys"), () -> {
            key(g, "W", 23, 4, 20, o.forwardKey.isPressed());
            key(g, "A", 2, 24, 20, o.leftKey.isPressed());
            key(g, "S", 23, 24, 20, o.backKey.isPressed());
            key(g, "D", 44, 24, 20, o.rightKey.isPressed());
            key(g, "Л " + cpsLeft, 2, 44, 31, left);
            key(g, "П " + cpsRight, 34, 44, 30, right);
            key(g, "Пробел", 2, 64, 62, o.jumpKey.isPressed());
        });
    }

    /** Один ряд текста в своей стеклянной плашке. */
    private static void line(DrawContext g, String id, String text, int x, int y, boolean visible) {
        element(g, id, x, y, width(text) + 14, 18, visible, () -> text(g, text, 7, 5, WHITE));
    }

    private static void coords(DrawContext g, MinecraftClient client) {
        var pos = client.player.getBlockPos();
        String side = switch (client.player.getHorizontalFacing()) {
            case NORTH -> "север";
            case SOUTH -> "юг";
            case WEST -> "запад";
            default -> "восток";
        };
        line(g, "coords", Modules.on("streamer") ? "Координаты скрыты" : pos.getX() + " " + pos.getY() + " " + pos.getZ() + ", " + side,
                6, g.getScaledWindowHeight() / 2 - 22, Modules.on("coords"));
    }

    private static void ping(DrawContext g, MinecraftClient client) {
        var network = client.getNetworkHandler();
        var entry = network == null ? null : network.getPlayerListEntry(client.player.getUuid());
        var now = java.time.LocalTime.now();
        line(g, "ping", (entry == null ? 0 : entry.getLatency()) + " мс, " + String.format("%02d:%02d", now.getHour(), now.getMinute()),
                g.getScaledWindowWidth() / 2 + 46, 4, Modules.on("ping"));
    }

    private static void saturation(DrawContext g, MinecraftClient client) {
        var hunger = client.player.getHungerManager();
        line(g, "saturation", "Еда " + hunger.getFoodLevel() + ", насыщение " + String.format("%.1f", hunger.getSaturationLevel()),
                6, g.getScaledWindowHeight() / 2, Modules.on("saturation"));
    }

    private static void cooldowns(DrawContext g, MinecraftClient client, boolean editing) {
        List<ItemStack> items = new ArrayList<>();
        List<Integer> left = new ArrayList<>();
        var manager = client.player.getItemCooldownManager();
        var seen = new java.util.HashSet<net.minecraft.item.Item>();
        for (int i = 0; i < client.player.getInventory().size(); i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.isEmpty() || !seen.add(stack.getItem())) continue;
            float progress = manager.getCooldownProgress(stack, 0);
            if (progress <= 0) continue;
            items.add(stack);
            left.add(Math.round(progress * 100));
        }
        element(g, "cooldowns", g.getScaledWindowWidth() / 2 - 40, g.getScaledWindowHeight() / 2 + 80,
                Math.max(1, items.size()) * 40, 24, Modules.on("cooldowns") && (!items.isEmpty() || editing), () -> {
            for (int i = 0; i < items.size(); i++) {
                g.drawItem(items.get(i), 3 + i * 40, 4);
                text(g, left.get(i) + "%", 21 + i * 40, 9, WHITE);
            }
        });
    }

    private static void pickups(DrawContext g, MinecraftClient client, boolean editing) {
        var list = new ArrayList<>(Extras.PICKUPS);
        int w = 100;
        for (var p : list) w = Math.max(w, width("+" + p.count() + " " + p.stack().getName().getString()) + 30);
        element(g, "pickups", g.getScaledWindowWidth() - w - 6, 104, w, Math.max(1, list.size()) * 18 + 4,
                Modules.on("pickups") && (!list.isEmpty() || editing), () -> {
            for (int i = 0; i < list.size(); i++) {
                var p = list.get(i);
                g.drawItem(p.stack(), 4, 3 + i * 18);
                text(g, "+" + p.count() + " " + p.stack().getName().getString(), 24, 7 + i * 18, WHITE);
            }
        });
    }

    private static void fps(DrawContext g, MinecraftClient client) {
        String text = client.getCurrentFps() + " FPS";
        int w = width(text) + 16;
        element(g, "fps", g.getScaledWindowWidth() / 2 - w / 2, 4, w, 18, Modules.on("fps_hud"),
                () -> text(g, text, 8, 5, WHITE));
    }

    private static void target(DrawContext g, MinecraftClient client, boolean editing) {
        var aimed = World3D.aimed();
        var shown = aimed != null ? aimed : editing ? client.player : null;
        if (shown != null) last = shown;
        var who = last;
        if (who == null) return;
        String name = who.getName().getString();
        float health = who.getHealth() + who.getAbsorptionAmount(), max = Math.max(1, who.getMaxHealth());
        String hp = String.format("%.1f", health);
        float part = Math.min(1f, who.getHealth() / max);
        int w = Math.max(136, width(name) + width(hp) + 62);
        element(g, "target", g.getScaledWindowWidth() / 2 - w / 2, g.getScaledWindowHeight() / 2 + 40, w, 44,
                Modules.on("targethud") && shown != null, () -> {
            if (who instanceof net.minecraft.client.network.AbstractClientPlayerEntity other) {
                net.minecraft.client.gui.PlayerSkinDrawer.draw(g, other.getSkin(), 7, 7, 30);
            } else {
                Draw.round(g, 7, 7, 30, 30, 8, 0x33FFFFFF);
                String letter = name.isEmpty() ? "?" : name.substring(0, 1);
                text(g, letter, 22 - width(letter) / 2, 18, WHITE);
            }
            text(g, name, 45, 7, WHITE);
            text(g, hp, w - 8 - width(hp), 7, WHITE);
            // Броня цели.
            int at = 45;
            for (var slot : new net.minecraft.entity.EquipmentSlot[]{net.minecraft.entity.EquipmentSlot.HEAD,
                    net.minecraft.entity.EquipmentSlot.CHEST, net.minecraft.entity.EquipmentSlot.LEGS,
                    net.minecraft.entity.EquipmentSlot.FEET, net.minecraft.entity.EquipmentSlot.MAINHAND}) {
                ItemStack stack = who.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                g.getMatrices().pushMatrix();
                g.getMatrices().translate(at, 17);
                g.getMatrices().scale(0.75f, 0.75f);
                g.drawItem(stack, 0, 0);
                g.getMatrices().popMatrix();
                at += 13;
            }
            int bar = w - 53;
            float now = Anim.to("target.hp", part, 14f), trail = Anim.to("target.trail", part, 3.5f);
            Draw.round(g, 45, 32, bar, 5, 2, 0x33FFFFFF);
            Draw.round(g, 45, 32, Math.round(bar * Math.max(now, trail)), 5, 2, 0x70FFFFFF);
            Draw.round(g, 45, 32, Math.round(bar * now), 5, 2, WHITE);
        });
    }

    private static net.minecraft.entity.LivingEntity last;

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

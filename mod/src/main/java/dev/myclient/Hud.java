package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Стеклянные элементы на экране. Открыв чат, их можно двигать и менять размер. */
final class Hud {
    private static final int WHITE = 0xFFFFFFFF, MUTED = 0xFFAFC0E8;
    private static LivingEntity shownTarget;

    private Hud() {}

    private interface Content { void draw(); }

    private static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    private static int width(String s) { return mc().textRenderer.getWidth(Ui.text(s)); }

    private static void text(DrawContext g, String s, int x, int y, int color) {
        g.drawText(mc().textRenderer, Ui.text(s), x, y, color, false);
    }

    /**
     * Ставит элемент на место, плавно показывает и рисует содержимое в его собственных координатах.
     * glass — подложить общую стеклянную панель.
     */
    private static void element(DrawContext g, String id, int defaultX, int defaultY, int w, int h,
                                boolean visible, boolean glass, Content content) {
        float shown = Anim.to("hud." + id, visible ? 1f : 0f, 14f, 0f);
        if (shown < 0.03f) return;
        float scale = Layout.scale(id);
        int sw = g.getScaledWindowWidth(), sh = g.getScaledWindowHeight();
        int[] at = Layout.place(id, defaultX, defaultY, Math.round(w * scale), Math.round(h * scale), sw, sh);
        float x = Anim.to("x." + id, at[0], 30f), y = Anim.to("y." + id, at[1], 30f);
        float size = Anim.to("s." + id, scale, 20f);
        float grow = size * (0.85f + 0.15f * shown);
        x += w * (size - grow) / 2;
        y += h * (size - grow) / 2;
        if (glass) Glass.panel(g, x, y, w * grow, h * grow, 4 * grow, shown);
        // Пока элемент проявляется, видно только стекло: текст появляется следом.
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
        int sw = g.getScaledWindowWidth(), sh = g.getScaledWindowHeight();
        watermark(g, client);
        coords(g, client);
        modules(g, sw, sh);
        keys(g, client, sw, sh);
        armor(g, client, editing, sw, sh);
        potions(g, client, editing);
        target(g, client, editing, sw, sh);
        hitMarker(g);
    }

    private static void watermark(DrawContext g, MinecraftClient client) {
        PlayerListEntry entry = client.getNetworkHandler() == null ? null
                : client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        LocalTime now = LocalTime.now();
        String info = client.getCurrentFps() + " FPS  ·  " + (entry == null ? 0 : entry.getLatency()) + " мс  ·  "
                + String.format("%02d:%02d", now.getHour(), now.getMinute());
        String name = "Moon Visuals";
        int w = 24 + width(name) + 12 + width(info) + 9;
        element(g, "watermark", 5, 5, w, 19, Modules.on("watermark"), true, () -> {
            Draw.moon(g, 13, 9.5f, 6, 0xFF8FC2FF);
            text(g, name, 23, 6, WHITE);
            g.fill(23 + width(name) + 5, 5, 23 + width(name) + 6, 14, 0x50FFFFFF);
            text(g, info, 23 + width(name) + 12, 6, MUTED);
        });
    }

    private static void coords(DrawContext g, MinecraftClient client) {
        var p = client.player;
        String[] facing = {"юг", "запад", "север", "восток"};
        String s = String.format("X %.0f   Y %.0f   Z %.0f   %s", p.getX(), p.getY(), p.getZ(),
                facing[Math.floorMod(Math.round(p.getYaw() / 90f), 4)]);
        element(g, "coords", 5, 28, width(s) + 16, 19, Modules.on("coords"), true, () -> text(g, s, 8, 6, WHITE));
    }

    /** Список включённых функций справа сверху. */
    private static void modules(DrawContext g, int sw, int sh) {
        List<Module> list = new ArrayList<>();
        for (Module m : Modules.all()) {
            if (m.enabled && m.category != Module.Category.HUD && m.category != Module.Category.SPEED) list.add(m);
        }
        list.sort(Comparator.comparingInt((Module m) -> -width(m.name)));
        // Список не длиннее, чем свободное место над клавишами.
        int fits = Math.max(3, (sh - 125) / 12);
        if (list.size() > fits) list = list.subList(0, fits);
        int w = 40;
        for (Module m : list) w = Math.max(w, width(m.name) + 16);
        int h = Math.max(1, list.size()) * 12 + 6, total = w;
        List<Module> shown = list;
        element(g, "modules", sw - w - 5, 5, w, h, Modules.on("modules") && !list.isEmpty(), true, () -> {
            for (int i = 0; i < shown.size(); i++) {
                int color = 0xFF000000 | Modules.gradient(i);
                text(g, shown.get(i).name, total - 9 - width(shown.get(i).name), 5 + i * 12, WHITE);
                Draw.round(g, total - 5, 4 + i * 12, 2, 10, 1, color);
            }
        });
    }

    private static void keys(DrawContext g, MinecraftClient client, int sw, int sh) {
        var o = client.options;
        element(g, "keys", sw - 75, sh - 104, 70, 93, Modules.on("keys"), false, () -> {
            key(g, "w", "W", 24, 0, 22, 22, o.forwardKey.isPressed());
            key(g, "a", "A", 0, 24, 22, 22, o.leftKey.isPressed());
            key(g, "s", "S", 24, 24, 22, 22, o.backKey.isPressed());
            key(g, "d", "D", 48, 24, 22, 22, o.rightKey.isPressed());
            key(g, "l", "ЛКМ", 0, 48, 34, 22, o.attackKey.isPressed());
            key(g, "r", "ПКМ", 36, 48, 34, 22, o.useKey.isPressed());
            key(g, "j", "", 0, 72, 70, 20, o.jumpKey.isPressed());
            Draw.round(g, 23, 81, 24, 2, 1, WHITE);
        });
    }

    private static void key(DrawContext g, String id, String label, int x, int y, int w, int h, boolean down) {
        float press = Anim.to("key." + id, down ? 1f : 0f, 25f, 0f);
        float in = press * 1.2f;
        // Стекло рисуется в координатах экрана, поэтому переводим клавишу туда сами.
        var m = g.getMatrices();
        float scale = m.m00(), sx = m.m20() + (x + in) * scale, sy = m.m21() + (y + in) * scale;
        m.pushMatrix();
        m.identity();
        Glass.panel(g, sx, sy, (w - in * 2) * scale, (h - in * 2) * scale, 3 * scale, 1f);
        if (press > 0.02f) Glass.panel(g, sx, sy, (w - in * 2) * scale, (h - in * 2) * scale, 3 * scale, press, true);
        m.popMatrix();
        text(g, label, x + (w - width(label)) / 2, y + (h - 8) / 2, WHITE);
    }

    private static void armor(DrawContext g, MinecraftClient client, boolean editing, int sw, int sh) {
        List<ItemStack> worn = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (!stack.isEmpty()) worn.add(stack);
        }
        int w = Math.max(1, worn.size()) * 24 + 8;
        boolean visible = Modules.on("armor") && (!worn.isEmpty() || editing);
        element(g, "armor", sw / 2 - 96 - w, sh - 40, worn.isEmpty() ? width("Броня") + 16 : w, 34, visible, true, () -> {
            if (worn.isEmpty()) text(g, "Броня", 8, 13, WHITE);
            int x = 4;
            for (ItemStack stack : worn) {
                g.drawItem(stack, x + 4, 5);
                if (stack.getMaxDamage() > 0) {
                    float share = 1f - (float) stack.getDamage() / stack.getMaxDamage();
                    int color = share > 0.5f ? 0xFF4ADE9A : share > 0.2f ? 0xFFFFD84F : 0xFFFF5C6C;
                    Draw.round(g, x + 3, 25, 18, 3, 1, 0x50FFFFFF);
                    Draw.round(g, x + 3, 25, Math.max(2, Math.round(18 * share)), 3, 1, color);
                }
                x += 24;
            }
        });
    }

    private static void potions(DrawContext g, MinecraftClient client, boolean editing) {
        List<String[]> lines = new ArrayList<>();
        for (var effect : client.player.getStatusEffects()) {
            if (MyClient.hidden(effect)) continue;
            String time = effect.isInfinite() ? "∞"
                    : String.format("%d:%02d", effect.getDuration() / 1200, effect.getDuration() / 20 % 60);
            String name = Text.translatable(effect.getTranslationKey()).getString()
                    + (effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "");
            lines.add(new String[]{name, time});
        }
        boolean visible = Modules.on("potions") && (!lines.isEmpty() || editing);
        if (lines.isEmpty()) lines.add(new String[]{"Эффекты зелий", ""});
        int w = 0;
        for (String[] line : lines) w = Math.max(w, width(line[0]) + width(line[1]) + 30);
        int total = w;
        element(g, "potions", 5, 51, w, lines.size() * 13 + 6, visible, true, () -> {
            for (int i = 0; i < lines.size(); i++) {
                text(g, lines.get(i)[0], 8, 6 + i * 13, WHITE);
                text(g, lines.get(i)[1], total - 8 - width(lines.get(i)[1]), 6 + i * 13, MUTED);
            }
        });
    }

    private static void target(DrawContext g, MinecraftClient client, boolean editing, int sw, int sh) {
        LivingEntity now = client.targetedEntity instanceof LivingEntity living ? living : World3D.hitTarget();
        if (now != null) shownTarget = now;
        LivingEntity target = shownTarget;
        if (target != null && target.getEntityWorld() != client.world) target = shownTarget = null;
        boolean visible = Modules.on("target") && (now != null || editing);
        LivingEntity t = target;
        int w = 140;
        element(g, "target", sw / 2 + 14, sh / 2 + 14, w, 40, visible, true, () -> {
            if (t == null) {
                text(g, "Цель", 10, 16, WHITE);
                return;
            }
            float share = Math.max(0f, Math.min(1f, t.getHealth() / t.getMaxHealth()));
            float shown = Anim.to("health." + t.getId(), share, 9f);
            String name = t.getName().getString();
            while (width(name) > w - 50 && name.length() > 1) name = name.substring(0, name.length() - 1);
            text(g, name, 10, 8, WHITE);
            String hp = String.format("%.0f ♥", t.getHealth());
            text(g, hp, w - 10 - width(hp), 8, 0xFFFF8A96);
            text(g, "Броня " + t.getArmor(), 10, 19, MUTED);
            Draw.round(g, 10, 31, w - 20, 4, 2, 0x40FFFFFF);
            Draw.round(g, 10, 31, Math.max(2, Math.round((w - 20) * shown)), 4, 2, 0xFF3D7BFF);
        });
    }

    private static void hitMarker(DrawContext g) {
        float left = 1f - (System.currentTimeMillis() - World3D.hitAt) / 260f;
        if (!Modules.on("marker") || left <= 0) return;
        int color = ((int) (left * 255) << 24) | Modules.rgb("marker");
        int cx = g.getScaledWindowWidth() / 2, cy = g.getScaledWindowHeight() / 2;
        int from = 3 + Math.round((1 - left) * 4);
        for (int i = from; i < from + 4; i++) {
            g.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, color);
            g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
            g.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, color);
            g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
        }
    }

    /** Рисует свой прицел. false — пусть игра рисует обычный. */
    static boolean crosshair(DrawContext g) {
        MinecraftClient client = mc();
        if (!Modules.on("crosshair") || !client.options.getPerspective().isFirstPerson()) return false;
        if (client.options.hudHidden) return true;
        float x = g.getScaledWindowWidth() / 2f, y = g.getScaledWindowHeight() / 2f;
        int c = 0xFF000000 | Modules.rgb("crosshair");
        int size = (int) Modules.num("crosshair", "size");
        // Прицел плавно расходится при ударе и в движении.
        boolean attack = client.options.attackKey.isPressed();
        boolean moving = client.player != null && client.player.getVelocity().horizontalLengthSquared() > 0.003;
        float gap = Anim.to("cross", (float) Modules.num("crosshair", "gap") + (attack ? 3 : moving ? 1.5f : 0), 18f);
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(x, y);
        g.getMatrices().pushMatrix();
        for (int i = 0; i < 4; i++) {
            g.getMatrices().pushMatrix();
            g.getMatrices().rotate((float) (Math.PI / 2 * i));
            g.getMatrices().translate(gap, -0.5f);
            g.fill(0, 0, size, 1, c);
            g.getMatrices().popMatrix();
        }
        g.getMatrices().popMatrix();
        if (Modules.num("crosshair", "dot") == 1) Draw.round(g, -1, -1, 2, 2, 1, c);
        g.getMatrices().popMatrix();
        return true;
    }
}

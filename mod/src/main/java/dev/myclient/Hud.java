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
import java.util.List;

/** Элементы на экране. Открыв чат, их можно двигать и менять размер. */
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
     * glass — подложить общую панель.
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
        if (glass) Panel.panel(g, x, y, w * grow, h * grow, radius() * grow, shown);
        // Пока элемент проявляется, видно только панель: текст появляется следом.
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
        clicks(0, client.options.attackKey.isPressed());
        clicks(1, client.options.useKey.isPressed());
        if (client.player == null || client.options.hudHidden || client.currentScreen instanceof MenuScreen) return;
        boolean editing = client.currentScreen instanceof ChatScreen;
        int sw = g.getScaledWindowWidth(), sh = g.getScaledWindowHeight();
        watermark(g, client);
        binds(g, client);
        coords(g, client);
        keys(g, client, sw, sh);
        armor(g, client, editing, sw, sh);
        potions(g, client, editing);
        target(g, client, editing, sw, sh);
        items(g, client, editing, sh);
        hitMarker(g);
        combat(g, client, editing, sw, sh);
        death(g, client, editing, sw);
        warn(g, editing, sw, sh);
        ruler(g, editing, sw, sh);
        held(g, client, editing, sw, sh);
        food(g, client, sw, sh);
        marks(g, client, editing, sh);
    }

    private static float radius() { return (float) Modules.num("theme", "radius"); }

    private static void items(DrawContext g, MinecraftClient client, boolean editing, int sh) {
        var wanted = new net.minecraft.item.Item[]{net.minecraft.item.Items.TOTEM_OF_UNDYING, net.minecraft.item.Items.GOLDEN_APPLE,
                net.minecraft.item.Items.ENCHANTED_GOLDEN_APPLE, net.minecraft.item.Items.ENDER_PEARL, net.minecraft.item.Items.ARROW};
        List<ItemStack> found = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (var item : wanted) {
            int count = client.player.getInventory().count(item);
            if (count > 0) {
                found.add(new ItemStack(item));
                counts.add(count);
            }
        }
        boolean visible = Modules.on("items") && (!found.isEmpty() || editing);
        int w = found.isEmpty() ? width("Предметы") + 16 : found.size() * 36 + 8;
        element(g, "items", 5, sh - 90, w, 24, visible, true, () -> {
            if (found.isEmpty()) text(g, "Предметы", 8, 8, WHITE);
            for (int i = 0; i < found.size(); i++) {
                g.drawItem(found.get(i), 5 + i * 36, 4);
                text(g, String.valueOf(counts.get(i)), 23 + i * 36, 9, WHITE);
            }
        });
    }

    private static void death(DrawContext g, MinecraftClient client, boolean editing, int sw) {
        var last = client.player.getLastDeathPos()
                .filter(d -> d.dimension() == client.world.getRegistryKey()).orElse(null);
        boolean visible = Modules.on("death") && (last != null || editing);
        String s = "Метка смерти";
        if (last != null) {
            net.minecraft.util.math.BlockPos at = last.pos();
            double dx = at.getX() + 0.5 - client.player.getX(), dz = at.getZ() + 0.5 - client.player.getZ();
            String where = Tools.direction(client.player, at);
            s = "Вещи: " + (int) Math.hypot(dx, dz) + " м, " + where + "  (" + at.getX() + " " + at.getY() + " " + at.getZ() + ")";
        }
        String line = s;
        element(g, "death", sw / 2 - (width(s) + 16) / 2, 24, width(s) + 16, 17, visible, true, () -> text(g, line, 8, 5, WHITE));
    }

    private static void warn(DrawContext g, boolean editing, int sw, int sh) {
        String s = Alerts.text != null ? "Прочность на исходе — " + Alerts.text : "Прочность на исходе";
        boolean visible = Modules.on("warn") && (Alerts.text != null || editing);
        element(g, "warn", sw / 2 - (width(s) + 16) / 2, sh / 2 - 44, width(s) + 16, 19, visible, true,
                () -> text(g, s, 8, 6, 0xFFFFC0C6));
    }

    private static void ruler(DrawContext g, boolean editing, int sw, int sh) {
        int[] size = Tools.measure();
        boolean visible = Modules.on("ruler") && (size != null || editing);
        String s = size == null ? "Линейка: нажмите B, глядя на блок"
                : "По X " + size[0] + "  ·  высота " + size[1] + "  ·  по Z " + size[2]
                + "  ·  всего " + (long) size[0] * size[1] * size[2];
        element(g, "ruler", sw / 2 - (width(s) + 16) / 2, sh / 2 + 62, width(s) + 16, 18, visible, true, () -> text(g, s, 8, 5, WHITE));
    }

    /** Сколько всего в инвентаре блоков того вида, что в руке. */
    private static void held(DrawContext g, MinecraftClient client, boolean editing, int sw, int sh) {
        ItemStack hand = client.player.getMainHandStack();
        boolean block = hand.getItem() instanceof net.minecraft.item.BlockItem;
        int count = block ? client.player.getInventory().count(hand.getItem()) : 0;
        int stack = block ? hand.getMaxCount() : 64;
        String s = !block ? "Блоки в запасе" : count + "  (" + count / stack + " ст. + " + count % stack + ")";
        int w = width(s) + (block ? 32 : 16);
        element(g, "held", sw - w - 5, sh - 152, w, 22, Modules.on("held") && (block || editing), true, () -> {
            if (block) g.drawItem(hand, 5, 3);
            text(g, s, block ? 26 : 8, 7, WHITE);
        });
    }

    private static void food(DrawContext g, MinecraftClient client, int sw, int sh) {
        var hunger = client.player.getHungerManager();
        var food = client.player.getMainHandStack().get(net.minecraft.component.DataComponentTypes.FOOD);
        String s = String.format("Еда %d/20  ·  насыщение %.1f", hunger.getFoodLevel(), hunger.getSaturationLevel());
        if (food != null) s += String.format("  ·  в руке +%d / +%.1f", food.nutrition(), food.saturation());
        String line = s;
        element(g, "food", sw - width(s) - 21, sh - 126, width(s) + 16, 18, Modules.on("food"), true, () -> text(g, line, 8, 5, WHITE));
    }

    private static void marks(DrawContext g, MinecraftClient client, boolean editing, int sh) {
        List<String> lines = new ArrayList<>();
        if (Modules.on("marks")) {
            var list = Tools.here(client);
            for (int i = 0; i < list.size(); i++) {
                var at = list.get(i);
                int far = (int) Math.hypot(at.getX() + 0.5 - client.player.getX(), at.getZ() + 0.5 - client.player.getZ());
                lines.add((i + 1) + ".  " + far + " м, " + Tools.direction(client.player, at) + "  (" + at.getX() + " " + at.getZ() + ")");
            }
        }
        boolean visible = Modules.on("marks") && (!lines.isEmpty() || editing);
        if (lines.isEmpty()) lines.add("Метки: нажмите N");
        int w = 0;
        for (String line : lines) w = Math.max(w, width(line) + 16);
        element(g, "marks", 5, sh / 2 - 10, w, lines.size() * 12 + 7, visible, true, () -> {
            for (int i = 0; i < lines.size(); i++) text(g, lines.get(i), 8, 5 + i * 12, WHITE);
        });
    }

    private static void binds(DrawContext g, MinecraftClient client) {
        List<String> lines = new ArrayList<>();
        for (Module m : Modules.all()) {
            if (m.enabled && !m.settingsOnly && !m.id.equals("binds")) {
                lines.add(m.key > 0 ? m.name + "  [" + Binds.name(m.key) + "]" : m.name);
            }
        }
        if (lines.size() > 14) {
            int more = lines.size() - 13;
            lines = new ArrayList<>(lines.subList(0, 13));
            lines.add("и ещё " + more);
        }
        int w = 80;
        for (String line : lines) w = Math.max(w, width(line) + 16);
        List<String> shown = lines;
        element(g, "binds", g.getScaledWindowWidth() - w - 5, 32, w, 8 + Math.max(1, lines.size()) * 12,
                Modules.on("binds"), true, () -> {
            for (int i = 0; i < shown.size(); i++) text(g, shown.get(i), 8, 5 + i * 12, WHITE);
        });
    }

    private static void watermark(DrawContext g, MinecraftClient client) {
        PlayerListEntry entry = client.getNetworkHandler() == null ? null
                : client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        LocalTime now = LocalTime.now();
        List<String> parts = new ArrayList<>();
        if (Modules.num("watermark", "fps") == 1) parts.add(client.getCurrentFps() + " FPS");
        if (Modules.num("watermark", "ping") == 1) parts.add((entry == null ? 0 : entry.getLatency()) + " мс");
        if (Modules.num("watermark", "clock") == 1) parts.add(String.format("%02d:%02d", now.getHour(), now.getMinute()));
        String info = String.join("  ·  ", parts);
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
        if (Modules.num("coords", "nether") == 1) {
            boolean nether = client.world.getRegistryKey() == net.minecraft.world.World.NETHER;
            double k = nether ? 8 : 0.125;
            if (client.world.getRegistryKey() != net.minecraft.world.World.END) {
                s += String.format("   |  %s %.0f %.0f", nether ? "Верх" : "Ад", p.getX() * k, p.getZ() * k);
            }
        }
        if (Modules.num("coords", "speed") == 1) {
            s += String.format("   |  %.1f м/с", Math.hypot(p.getX() - p.lastX, p.getZ() - p.lastZ) * 20);
        }
        String line = s;
        element(g, "coords", 5, 28, width(line) + 16, 19, Modules.on("coords"), true, () -> text(g, line, 8, 6, WHITE));
    }

    private static void keys(DrawContext g, MinecraftClient client, int sw, int sh) {
        var o = client.options;
        boolean mouse = Modules.num("keys", "mouse") == 1, space = Modules.num("keys", "space") == 1;
        boolean cps = Modules.num("keys", "cps") == 1;
        int h = 46 + (mouse ? 24 : 0) + (space ? 23 : 0);
        element(g, "keys", sw - 75, sh - h - 11, 70, h, Modules.on("keys"), false, () -> {
            key(g, "w", "W", 24, 0, 22, 22, o.forwardKey.isPressed());
            key(g, "a", "A", 0, 24, 22, 22, o.leftKey.isPressed());
            key(g, "s", "S", 24, 24, 22, 22, o.backKey.isPressed());
            key(g, "d", "D", 48, 24, 22, 22, o.rightKey.isPressed());
            if (mouse) {
                key(g, "l", cps && !CLICKS.get(0).isEmpty() ? CLICKS.get(0).size() + " CPS" : "ЛКМ", 0, 48, 34, 22, o.attackKey.isPressed());
                key(g, "r", cps && !CLICKS.get(1).isEmpty() ? CLICKS.get(1).size() + " CPS" : "ПКМ", 36, 48, 34, 22, o.useKey.isPressed());
            }
            if (space) {
                int y = mouse ? 72 : 48;
                key(g, "j", "", 0, y, 70, 20, o.jumpKey.isPressed());
                Draw.round(g, 23, y + 9, 24, 2, 1, WHITE);
            }
        });
    }

    private static final List<java.util.ArrayDeque<Long>> CLICKS = List.of(new java.util.ArrayDeque<>(), new java.util.ArrayDeque<>());
    private static final boolean[] HELD = new boolean[2];

    /** Считает нажатия кнопки мыши за последнюю секунду. */
    private static void clicks(int button, boolean down) {
        long now = System.currentTimeMillis();
        if (down && !HELD[button]) CLICKS.get(button).add(now);
        HELD[button] = down;
        while (!CLICKS.get(button).isEmpty() && now - CLICKS.get(button).peek() > 1000) CLICKS.get(button).poll();
    }

    private static void key(DrawContext g, String id, String label, int x, int y, int w, int h, boolean down) {
        float press = Anim.to("key." + id, down ? 1f : 0f, 25f, 0f);
        float in = press * 1.2f;
        // Стекло рисуется в координатах экрана, поэтому переводим клавишу туда сами.
        var m = g.getMatrices();
        float scale = m.m00(), sx = m.m20() + (x + in) * scale, sy = m.m21() + (y + in) * scale;
        m.pushMatrix();
        m.identity();
        Panel.panel(g, sx, sy, (w - in * 2) * scale, (h - in * 2) * scale, radius() * scale, 1f);
        if (press > 0.02f) Panel.panel(g, sx, sy, (w - in * 2) * scale, (h - in * 2) * scale, radius() * scale, press, true);
        m.popMatrix();
        text(g, label, x + (w - width(label)) / 2, y + (h - 8) / 2, WHITE);
    }

    private static void armor(DrawContext g, MinecraftClient client, boolean editing, int sw, int sh) {
        List<ItemStack> worn = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (!stack.isEmpty()) worn.add(stack);
        }
        boolean column = Modules.num("armor", "layout") == 1;
        boolean percent = Modules.num("armor", "percent") == 1;
        int step = percent ? 28 : 24;
        int count = Math.max(1, worn.size());
        int w = column ? (percent ? 52 : 30) : count * step + 8;
        int h = column ? count * 22 + 8 : 34;
        boolean visible = Modules.on("armor") && (!worn.isEmpty() || editing);
        element(g, "armor", sw / 2 - 96 - w, sh - h - 6, worn.isEmpty() ? width("Броня") + 16 : w, h, visible, true, () -> {
            if (worn.isEmpty()) text(g, "Броня", 8, 13, WHITE);
            for (int i = 0; i < worn.size(); i++) {
                ItemStack stack = worn.get(i);
                int x = column ? 4 : 4 + i * step, y = column ? 4 + i * 22 : 0;
                g.drawItem(stack, x + (column ? 2 : (step - 16) / 2), y + (column ? 1 : 5));
                if (stack.getMaxDamage() <= 0) continue;
                float share = 1f - (float) stack.getDamage() / stack.getMaxDamage();
                int color = share > 0.5f ? 0xFF4ADE9A : share > 0.2f ? 0xFFFFD84F : 0xFFFF5C6C;
                String text = Math.round(share * 100) + "%";
                if (column) {
                    if (percent) text(g, text, x + 22, y + 5, color);
                    Draw.round(g, x + 1, y + 18, 18, 2, 1, color);
                } else if (percent) {
                    text(g, text, x + (step - width(text)) / 2, 23, color);
                } else {
                    Draw.round(g, x + 3, 25, Math.max(2, Math.round(18 * share)), 3, 1, color);
                }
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
            Draw.round(g, 10, 31, Math.max(2, Math.round((w - 20) * shown)), 4, 2, Modules.accent());
        });
    }

    private static void combat(DrawContext g, MinecraftClient client, boolean editing, int sw, int sh) {
        chip(g, "combo", "Комбо " + Combat.combo, sw / 2 - 70, sh / 2 + 14, Modules.on("combo") && (Combat.combo > 0 || editing));
        chip(g, "reach", String.format("%.2f м", Combat.reach), sw / 2 - 70, sh / 2 + 36,
                Modules.on("reach") && (Combat.recent() || editing));
        chip(g, "cps", CLICKS.get(0).size() + " | " + CLICKS.get(1).size() + " CPS", sw / 2 - 70, sh / 2 + 58, Modules.on("cps"));
    }

    private static void chip(DrawContext g, String id, String s, int x, int y, boolean visible) {
        int w = width(s) + 16;
        element(g, id, x, y, w, 18, visible, true, () -> text(g, s, 8, 5, WHITE));
    }

    private static void hitMarker(DrawContext g) {
        float left = 1f - (System.currentTimeMillis() - World3D.hitAt) / 260f;
        if (!Modules.on("marker") || left <= 0) return;
        int color = ((int) (left * 255) << 24) | Modules.rgb("marker");
        int cx = g.getScaledWindowWidth() / 2, cy = g.getScaledWindowHeight() / 2;
        int from = 3 + Math.round((1 - left) * 4);
        for (int i = from; i < from + (int) Modules.num("marker", "size"); i++) {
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
            int thick = (int) Modules.num("crosshair", "thick");
            g.getMatrices().translate(gap, -thick / 2f);
            g.fill(0, 0, size, thick, c);
            g.getMatrices().popMatrix();
        }
        g.getMatrices().popMatrix();
        if (Modules.num("crosshair", "dot") == 1) Draw.round(g, -1, -1, 2, 2, 1, c);
        g.getMatrices().popMatrix();
        return true;
    }
}

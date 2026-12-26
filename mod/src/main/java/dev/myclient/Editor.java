package dev.myclient;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;

import java.util.Map;

/** Пока открыт чат, элементы экрана двигаются мышью и меняют размер. */
public final class Editor {
    private static String dragged;
    private static boolean resizing;
    private static double grabX, grabY;
    private static float startScale;

    private Editor() {}

    /** Кнопка «Настроить руку» над строкой чата: x, y, ширина, высота. */
    private static int[] handButton(int w, int h) {
        return new int[]{w / 2 - 55, h - 48, 110, 19};
    }

    /** Центр этой кнопки — нужен проверке в игре. */
    public static int[] handle(int w, int h) {
        int[] b = handButton(w, h);
        return new int[]{b[0] + b[2] / 2, b[1] + b[3] / 2};
    }

    private static boolean inside(double mx, double my, int[] r) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    /** Кружок в правом нижнем углу, за который тянут размер. */
    private static boolean onCorner(double mx, double my, int[] r) {
        return Math.hypot(mx - (r[0] + r[2]), my - (r[1] + r[3])) <= 6;
    }

    private static String under(double mx, double my) {
        String found = null;
        for (Map.Entry<String, int[]> e : Layout.RECTS.entrySet()) {
            if (inside(mx, my, e.getValue()) || onCorner(mx, my, e.getValue())) found = e.getKey();
        }
        return found;
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof ChatScreen)) return;
            dragged = null;
            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
                if (click.button() != 0 || client.player == null) return true;
                double mx = mouseX(), my = mouseY();
                if (inside(mx, my, handButton(s.width, s.height))) {
                    client.setScreen(new HandScreen(null));
                    return false;
                }
                String id = under(mx, my);
                if (id == null) return true;
                int[] r = Layout.RECTS.get(id);
                dragged = id;
                resizing = onCorner(mx, my, r);
                grabX = resizing ? mx : mx - r[0];
                grabY = resizing ? my : my - r[1];
                startScale = Layout.scale(id);
                if (resizing) {
                    // Закрепляем угол, чтобы элемент рос от него.
                    Layout.move(id, (float) r[0] / s.width, (float) r[1] / s.height);
                }
                return false;
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((s, click) -> {
                if (dragged == null) return true;
                dragged = null;
                Modules.save();
                return false;
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, horizontal, vertical) -> {
                String id = under(mx, my);
                if (id == null) return true;
                Layout.resize(id, Layout.scale(id) + (float) vertical * 0.1f);
                Modules.save();
                return false;
            });
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> draw(g, s.width, s.height));
            ScreenEvents.remove(screen).register(s -> {
                if (dragged != null) Modules.save();
                dragged = null;
            });
        });
    }

    private static double mouseX() {
        MinecraftClient c = MinecraftClient.getInstance();
        return c.mouse.getScaledX(c.getWindow());
    }

    private static double mouseY() {
        MinecraftClient c = MinecraftClient.getInstance();
        return c.mouse.getScaledY(c.getWindow());
    }

    private static void draw(DrawContext g, int w, int h) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        double mx = mouseX(), my = mouseY();
        int[] r = dragged == null ? null : Layout.RECTS.get(dragged);
        if (r != null && resizing) {
            double base = Math.max(30, (r[2] + r[3]) / 2.0 / Layout.scale(dragged));
            Layout.resize(dragged, startScale + (float) ((mx - grabX + my - grabY) / 2 / base));
        } else if (r != null) {
            float nx = (float) Math.max(0, Math.min(mx - grabX, w - r[2])) / w;
            float ny = (float) Math.max(0, Math.min(my - grabY, h - r[3])) / h;
            Layout.move(dragged, nx, ny);
        }
        for (Map.Entry<String, int[]> e : Layout.RECTS.entrySet()) {
            int[] box = e.getValue();
            boolean active = e.getKey().equals(dragged) || dragged == null && e.getKey().equals(under(mx, my));
            int c = active ? 0xFF5FA8FF : 0x50FFFFFF;
            g.fill(box[0] - 1, box[1] - 2, box[0] + box[2] + 1, box[1] - 1, c);
            g.fill(box[0] - 1, box[1] + box[3] + 1, box[0] + box[2] + 1, box[1] + box[3] + 2, c);
            g.fill(box[0] - 2, box[1] - 1, box[0] - 1, box[1] + box[3] + 1, c);
            g.fill(box[0] + box[2] + 1, box[1] - 1, box[0] + box[2] + 2, box[1] + box[3] + 1, c);
            Draw.round(g, box[0] + box[2] - 3, box[1] + box[3] - 3, 7, 7, 3, active ? 0xFF5FA8FF : 0xC0FFFFFF);
        }
        int[] b = handButton(w, h);
        Glass.panel(g, b[0], b[1], b[2], b[3], 9, 1f, inside(mx, my, b));
        var label = Ui.text("Настроить руку");
        g.drawText(client.textRenderer, label, b[0] + (b[2] - client.textRenderer.getWidth(label)) / 2, b[1] + 6, 0xFFFFFFFF, false);
        var hint = Ui.text("Тяните мышью. Размер — колёсиком или за уголок");
        g.drawTextWithShadow(client.textRenderer, hint, (w - client.textRenderer.getWidth(hint)) / 2, h - 61, 0xFFFFFFFF);
    }
}

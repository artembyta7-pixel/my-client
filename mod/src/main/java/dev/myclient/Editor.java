package dev.myclient;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;

import java.util.Map;

/** Пока открыт чат, элементы экрана и руку можно перетаскивать мышью. */
public final class Editor {
    private static String dragged;
    private static double grabX, grabY;

    private Editor() {}

    /** Центр кружка «Рука» — двигается вместе с рукой. */
    public static int[] handle(int w, int h) {
        Module hands = Modules.get("hands");
        double x = hands.enabled ? hands.num("x") : 0, y = hands.enabled ? hands.num("y") : 0;
        return new int[]{(int) Math.max(20, Math.min(w - 20, w * 0.78 + x * w / 1.8)),
                (int) Math.max(20, Math.min(h - 30, h * 0.52 - y * h))};
    }

    private static boolean onHandle(double mx, double my, int w, int h) {
        int[] c = handle(w, h);
        return Math.hypot(mx - c[0], my - c[1]) <= 16;
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof ChatScreen)) return;
            dragged = null;
            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
                if (click.button() != 0 || client.player == null) return true;
                double mx = mouseX(), my = mouseY();
                for (Map.Entry<String, int[]> e : Layout.RECTS.entrySet()) {
                    int[] r = e.getValue();
                    if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
                        dragged = e.getKey();
                        grabX = mx - r[0];
                        grabY = my - r[1];
                        return false;
                    }
                }
                if (onHandle(mx, my, s.width, s.height)) {
                    dragged = "hand";
                    grabX = mx;
                    grabY = my;
                    Modules.get("hands").enabled = true;
                    return false;
                }
                return true;
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((s, click) -> {
                if (dragged == null) return true;
                dragged = null;
                Modules.save();
                return false;
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, horizontal, vertical) -> {
                if (!onHandle(mx, my, s.width, s.height)) return true;
                Module hands = Modules.get("hands");
                hands.enabled = true;
                Module.Setting scale = hands.settings.get(3);
                scale.set(scale.value + vertical * scale.step);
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
        if ("hand".equals(dragged)) {
            Module hands = Modules.get("hands");
            Module.Setting x = hands.settings.get(0), y = hands.settings.get(1);
            // Считаем от прошлой точки мыши, чтобы мелкие движения не терялись при округлении.
            double stepX = Math.round((mx - grabX) * 1.8 / w / x.step), stepY = Math.round((grabY - my) / h / y.step);
            if (stepX != 0) {
                x.set(x.value + stepX * x.step);
                grabX = mx;
            }
            if (stepY != 0) {
                y.set(y.value + stepY * y.step);
                grabY = my;
            }
        } else if (dragged != null) {
            int[] r = Layout.RECTS.get(dragged);
            if (r != null) {
                float nx = (float) Math.max(0, Math.min(mx - grabX, w - r[2])) / w;
                float ny = (float) Math.max(0, Math.min(my - grabY, h - r[3])) / h;
                Layout.SAVED.put(dragged, new float[]{nx, ny});
            }
        }
        for (int[] r : Layout.RECTS.values()) {
            int c = 0x90FFFFFF;
            g.fill(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1], c);
            g.fill(r[0] - 1, r[1] + r[3], r[0] + r[2] + 1, r[1] + r[3] + 1, c);
            g.fill(r[0] - 1, r[1], r[0], r[1] + r[3], c);
            g.fill(r[0] + r[2], r[1], r[0] + r[2] + 1, r[1] + r[3], c);
        }
        int[] c = handle(w, h);
        Draw.round(g, c[0] - 16, c[1] - 16, 32, 32, 16, onHandle(mx, my, w, h) ? 0xD0FFFFFF : 0x90000000);
        int color = onHandle(mx, my, w, h) ? 0xFF000000 : 0xFFFFFFFF;
        g.drawText(client.textRenderer, Ui.text("Рука"), c[0] - client.textRenderer.getWidth(Ui.text("Рука")) / 2, c[1] - 4, color, false);
        String hint = "Перетаскивайте мышью. Колёсико над «Рука» — размер";
        g.drawTextWithShadow(client.textRenderer, Ui.text(hint),
                (w - client.textRenderer.getWidth(Ui.text(hint))) / 2, h - 28, 0xFFFFFFFF);
    }
}

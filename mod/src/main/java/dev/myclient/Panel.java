package dev.myclient;

import net.minecraft.client.gui.DrawContext;

/** Плоская тёмная панель с тонкой рамкой. Все панели, кнопки и ползунки клиента рисуются здесь. */
public final class Panel {
    private Panel() {}

    static void panel(DrawContext g, float x, float y, float w, float h, float radius, float opacity) {
        panel(g, x, y, w, h, radius, opacity, false);
    }

    /** bright — выделенное: включено, нажато или под курсором. Координаты дробные, чтобы движение было плавным. */
    static void panel(DrawContext g, float x, float y, float w, float h, float radius, float opacity, boolean bright) {
        float a = Math.max(0, Math.min(1, opacity));
        if (a <= 0.01f || w <= 0 || h <= 0) return;
        float solid = a * (float) Modules.num("style", "opacity") / 100f;
        int fill = bright ? 0x262A33 : 0x0E1014;
        int edge = bright ? Modules.accent() & 0xFFFFFF : 0x2C3038;
        int body = ((int) (255 * solid) << 24) | fill;
        int line = ((int) (255 * a) << 24) | edge;
        Draw.boxed(g, x, y, w, h, radius, body, line);
    }
}

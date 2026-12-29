package dev.myclient;

import net.minecraft.client.gui.DrawContext;

/** Скруглённая тёмная панель; выделенная заливается переходом цвета клиента. */
public final class Panel {
    private Panel() {}

    static void panel(DrawContext g, float x, float y, float w, float h, float radius, float opacity) {
        panel(g, x, y, w, h, radius, opacity, false);
    }

    /** bright — выделенное: нажато или под курсором. Координаты дробные, чтобы движение было плавным. */
    static void panel(DrawContext g, float x, float y, float w, float h, float radius, float opacity, boolean bright) {
        float a = Math.max(0, Math.min(1, opacity));
        if (a <= 0.01f || w <= 0 || h <= 0) return;
        if (bright) {
            int alpha = (int) (255 * a) << 24;
            Draw.shade(g, x, y, w, h, radius, alpha | Modules.deep(), alpha | Modules.light(), true, true);
        } else {
            int body = ((int) (255 * a * (float) Modules.num("theme", "opacity") / 100f) << 24) | 0x0C101D;
            Draw.shade(g, x, y, w, h, radius, body, body, true, true);
        }
    }
}

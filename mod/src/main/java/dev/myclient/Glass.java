package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Чёрное жидкое стекло: тень, тёмное тело, блик сверху и светящаяся кромка. Вид один, без настроек. */
final class Glass {
    static final int BODY = 0xD9060607;

    private Glass() {}

    static void panel(DrawContext g, float x, float y, float w, float h, float r, int body, float alpha) {
        if (alpha <= 0.01f || w <= 0 || h <= 0) return;
        for (int i = 3; i > 0; i--) {
            shade(g, x - i, y - i + 2, w + i * 2, h + i * 2, r + i, scale(0x22000000, alpha));
        }
        shade(g, x, y, w, h, r, scale(body, alpha));
        float shine = Math.min(h * 0.45f, 22);
        for (int i = 0; i < 4; i++) {
            int light = scale(0x05FFFFFF, alpha);
            Draw.shade(g, x, y, w, shine * (4 - i) / 4f, r, light, light, true, false);
        }
        rim(g, x, y, w, h, r, alpha);
    }

    /** Прозрачное стекло: без тёмного тела и тени, мягкий блик сверху и светлая кромка. */
    static void clear(DrawContext g, float x, float y, float w, float h, float r, int tint, float alpha) {
        if (alpha <= 0.01f || w <= 0 || h <= 0) return;
        shade(g, x, y, w, h, r, scale(tint, alpha));
        float shine = Math.min(h * 0.5f, 34);
        for (int i = 0; i < 5; i++) {
            int light = scale(0x06FFFFFF, alpha);
            Draw.shade(g, x, y, w, shine * (5 - i) / 5f, r, light, light, true, false);
        }
        rim(g, x, y, w, h, r, alpha);
        // Вторая, еле видная кромка внутри даёт толщину стекла.
        rim(g, x + 1, y + 1, w - 2, h - 2, r - 1, alpha * 0.28f);
    }

    private static void shade(DrawContext g, float x, float y, float w, float h, float r, int color) {
        Draw.shade(g, x, y, w, h, r, color, color, true, true);
    }

    static int scale(int color, float alpha) {
        return (Math.round((color >>> 24) * Math.max(0, Math.min(1, alpha))) << 24) | (color & 0xFFFFFF);
    }

    /** Кромка в один пиксель: яркая сверху и снизу, еле видна по бокам. */
    private static void rim(DrawContext g, float x, float y, float w, float h, float r, float alpha) {
        int s = Math.max(1, (int) MinecraftClient.getInstance().getWindow().getScaleFactor());
        int px = Math.round(x * s), py = Math.round(y * s), pw = Math.round(w * s), ph = Math.round(h * s);
        int radius = Math.max(0, Math.min(Math.round(r * s), Math.min(pw, ph) / 2));
        g.getMatrices().pushMatrix();
        g.getMatrices().scale(1f / s, 1f / s);
        int previous = radius;
        for (int i = 0; i < radius; i++) {
            double d = radius - i - 0.5;
            int inset = (int) Math.ceil(radius - Math.sqrt(radius * (double) radius - d * d));
            int run = Math.max(1, previous - inset);
            previous = inset;
            int top = scale(light(i / (float) ph), alpha), bottom = scale(light(1 - i / (float) ph), alpha);
            g.fill(px + inset, py + i, px + inset + run, py + i + 1, top);
            g.fill(px + pw - inset - run, py + i, px + pw - inset, py + i + 1, top);
            g.fill(px + inset, py + ph - 1 - i, px + inset + run, py + ph - i, bottom);
            g.fill(px + pw - inset - run, py + ph - 1 - i, px + pw - inset, py + ph - i, bottom);
        }
        g.fill(px + radius, py, px + pw - radius, py + 1, scale(light(0), alpha));
        g.fill(px + radius, py + ph - 1, px + pw - radius, py + ph, scale(light(1), alpha));
        g.fill(px, py + radius, px + 1, py + ph - radius, scale(0x30FFFFFF, alpha));
        g.fill(px + pw - 1, py + radius, px + pw, py + ph - radius, scale(0x30FFFFFF, alpha));
        g.getMatrices().popMatrix();
    }

    private static int light(float t) {
        int a = t < 0.5f ? Math.round(0xA0 - (0xA0 - 0x2C) * Math.min(1, t * 4))
                : Math.round(0x2C + (0x66 - 0x2C) * Math.max(0, (t - 0.75f) * 4));
        return (a << 24) | 0xFFFFFF;
    }
}

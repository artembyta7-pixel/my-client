package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** «Жидкое стекло»: тень, полупрозрачное тело, блик сверху и светящаяся кромка. */
final class Glass {
    private Glass() {}

    static void panel(DrawContext g, float x, float y, float w, float h, float r, int body, float alpha) {
        for (int i = 3; i > 0; i--) {
            shade(g, x - i, y - i + 2, w + i * 2, h + i * 2, r + i, scale(0x16000000, alpha));
        }
        shade(g, x, y, w, h, r, scale(body, alpha));
        // Мягкий блик: чем ниже, тем слабее.
        float shine = Math.min(h * 0.45f, 26);
        for (int i = 0; i < 4; i++) {
            Draw.shade(g, x, y, w, shine * (4 - i) / 4f, r, scale(0x05FFFFFF, alpha), scale(0x05FFFFFF, alpha), true, false);
        }
        rim(g, x, y, w, h, r, alpha);
    }

    private static void shade(DrawContext g, float x, float y, float w, float h, float r, int color) {
        Draw.shade(g, x, y, w, h, r, color, color, true, true);
    }

    static int scale(int color, float alpha) {
        return (Math.round((color >>> 24) * Math.max(0, Math.min(1, alpha))) << 24) | (color & 0xFFFFFF);
    }

    /** Кромка в один пиксель: ярче сверху и снизу, еле видна по бокам. */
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
        g.fill(px + previous, py, px + pw - previous, py + 1, scale(light(0), alpha));
        g.fill(px + previous, py + ph - 1, px + pw - previous, py + ph, scale(light(1), alpha));
        g.fill(px, py + radius, px + 1, py + ph - radius, scale(0x26FFFFFF, alpha));
        g.fill(px + pw - 1, py + radius, px + pw, py + ph - radius, scale(0x26FFFFFF, alpha));
        g.getMatrices().popMatrix();
    }

    private static int light(float t) {
        int a = t < 0.5f ? Math.round(0x78 - (0x78 - 0x24) * Math.min(1, t * 4))
                : Math.round(0x24 + (0x4A - 0x24) * Math.max(0, (t - 0.75f) * 4));
        return (a << 24) | 0xFFFFFF;
    }
}

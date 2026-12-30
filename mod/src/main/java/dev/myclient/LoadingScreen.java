package dev.myclient;

import net.minecraft.client.gui.DrawContext;

/**
 * Экран загрузки вместо заставки Mojang. Буквы нарисованы линиями: при первом запуске
 * шрифты игры ещё не загружены.
 */
public final class LoadingScreen {
    private LoadingScreen() {}

    private static float shown;

    public static void draw(DrawContext g, float progress, float alpha) {
        if (alpha <= 0.01f) return;
        int w = g.getScaledWindowWidth(), h = g.getScaledWindowHeight();
        g.createNewRootLayer();
        g.fill(0, 0, w, h, color(alpha, 0x000000));
        shown = progress < shown - 0.5f ? progress : shown + (progress - shown) * 0.1f;

        float unit = Math.min(3.2f, w / 110f);
        String name = "MOON LAUNCHER";
        float x = w / 2f - Lettering.width(name, unit) / 2, y = h / 2f - 3 * unit;
        Draw.crescent(g, w / 2f, y - 7 * unit, 4.5f * unit, -0.6f, color(alpha, 0xFFFFFF));
        Lettering.draw(g, name, x, y, unit, color(alpha, 0xF2F3F5));
        float bar = 46 * unit, left = w / 2f - bar / 2, top = y + 10 * unit;
        Draw.shade(g, left, top, bar, 2, 1, color(alpha * 0.18f, 0xFFFFFF), color(alpha * 0.18f, 0xFFFFFF), true, true);
        Draw.shade(g, left, top, bar * Math.max(0.02f, Math.min(1f, shown)), 2, 1,
                color(alpha, 0x8A8D94), color(alpha, 0xFFFFFF), true, true);
    }

    private static int color(float alpha, int rgb) {
        return ((int) (Math.max(0f, Math.min(1f, alpha)) * 255) << 24) | rgb;
    }
}

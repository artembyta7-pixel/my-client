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
        g.fill(0, 0, w, h, color(alpha, 0x0A0D18));
        Sky.stars(g, w, h, alpha);
        Sky.moons(g, w, h, alpha * 0.7f);
        shown = progress < shown - 0.5f ? progress : shown + (progress - shown) * 0.1f;

        float unit = Math.min(3.2f, w / 110f);
        String name = "MOON LAUNCHER";
        float x = w / 2f - Lettering.width(name, unit) / 2, y = h / 2f - 3 * unit;
        Draw.crescent(g, w / 2f, y - 7 * unit, 4.5f * unit, -0.6f, color(alpha, 0x8FC2FF));
        Lettering.draw(g, name, x, y, unit, color(alpha, 0xDCE6FF));
        float bar = 46 * unit, left = w / 2f - bar / 2, top = y + 10 * unit;
        Draw.shade(g, left, top, bar, 2, 1, color(alpha * 0.18f, 0xFFFFFF), color(alpha * 0.18f, 0xFFFFFF), true, true);
        Draw.shade(g, left, top, bar * Math.max(0.02f, Math.min(1f, shown)), 2, 1,
                color(alpha, 0x2D5BE3), color(alpha, 0x3DA0FF), true, true);
    }

    private static int color(float alpha, int rgb) {
        return ((int) (Math.max(0f, Math.min(1f, alpha)) * 255) << 24) | rgb;
    }
}

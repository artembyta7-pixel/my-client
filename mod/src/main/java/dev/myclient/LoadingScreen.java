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
        Sky.moons(g, w, h, alpha);
        shown = progress < shown - 0.5f ? progress : shown + (progress - shown) * 0.1f;

        float unit = Math.min(3.2f, w / 110f);
        String name = "MOON LAUNCHER";
        float total = 0;
        for (char c : name.toCharArray()) total += c == ' ' ? 3.5f : 6f;
        float x = w / 2f - (total - 2) * unit / 2, y = h / 2f - 3 * unit;
        Draw.crescent(g, w / 2f, y - 7 * unit, 4.5f * unit, -0.6f, color(alpha, 0x8FC2FF));
        for (char c : name.toCharArray()) {
            if (c != ' ') letter(g, c, x, y, unit, color(alpha, 0xFFFFFF));
            x += (c == ' ' ? 3.5f : 6f) * unit;
        }
        float bar = 46 * unit, left = w / 2f - bar / 2, top = y + 10 * unit;
        Draw.shade(g, left, top, bar, 2, 1, color(alpha * 0.18f, 0xFFFFFF), color(alpha * 0.18f, 0xFFFFFF), true, true);
        Draw.shade(g, left, top, bar * Math.max(0.02f, Math.min(1f, shown)), 2, 1,
                color(alpha, 0x2D5BE3), color(alpha, 0x3DA0FF), true, true);
    }

    private static int color(float alpha, int rgb) {
        return ((int) (Math.max(0f, Math.min(1f, alpha)) * 255) << 24) | rgb;
    }

    /** Ломаные на сетке 4×6: пары чисел — точки, «|» начинает новую линию. */
    private static String shape(char c) {
        return switch (c) {
            case 'M' -> "06 00 23 40 46";
            case 'O' -> "10 30 41 45 36 16 05 01 10";
            case 'N' -> "06 00 46 40";
            case 'L' -> "00 06 46";
            case 'A' -> "06 20 46|13 33";
            case 'U' -> "00 05 16 36 45 40";
            case 'C' -> "41 30 10 01 05 16 36 45";
            case 'H' -> "00 06|40 46|03 43";
            case 'E' -> "40 00 06 46|03 33";
            case 'R' -> "06 00 30 41 42 33 03|23 46";
            default -> "";
        };
    }

    private static void letter(DrawContext g, char c, float x, float y, float unit, int color) {
        for (String part : shape(c).split("\\|")) {
            String[] points = part.split(" ");
            for (int i = 1; i < points.length; i++) {
                line(g, x + (points[i - 1].charAt(0) - '0') * unit, y + (points[i - 1].charAt(1) - '0') * unit,
                        x + (points[i].charAt(0) - '0') * unit, y + (points[i].charAt(1) - '0') * unit, color);
            }
        }
    }

    private static void line(DrawContext g, float x1, float y1, float x2, float y2, int color) {
        float length = (float) Math.hypot(x2 - x1, y2 - y1);
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(x1, y1);
        g.getMatrices().rotate((float) Math.atan2(y2 - y1, x2 - x1));
        g.getMatrices().scale(0.25f, 0.25f);
        g.fill(-2, -2, Math.round(length * 4) + 2, 2, color);
        g.getMatrices().popMatrix();
    }
}

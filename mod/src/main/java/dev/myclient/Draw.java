package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;

/** Скруглённые прямоугольники. Рисуются в настоящих пикселях экрана, поэтому края гладкие. */
final class Draw {
    private Draw() {}

    /** Переход цвета слева направо. Скругляются только те углы, что отмечены. */
    static void shade(DrawContext g, float x, float y, float w, float h, float r, int left, int right,
                      boolean top, boolean bottom) {
        int s = Math.max(1, (int) MinecraftClient.getInstance().getWindow().getScaleFactor());
        int px = Math.round(x * s), py = Math.round(y * s), pw = Math.round(w * s), ph = Math.round(h * s);
        if (pw <= 0 || ph <= 0 || ((left | right) >>> 24) == 0) return;
        int radius = Math.max(0, Math.min(Math.round(r * s), Math.min(pw, ph) / 2));
        g.getMatrices().pushMatrix();
        g.getMatrices().scale(1f / s, 1f / s);
        if (left == right) {
            for (int i = 0; i < radius; i++) {
                int up = top ? inset(i, radius) : 0, down = bottom ? inset(i, radius) : 0;
                g.fill(px + up, py + i, px + pw - up, py + i + 1, left);
                g.fill(px + down, py + ph - 1 - i, px + pw - down, py + ph - i, left);
            }
            g.fill(px, py + radius, px + pw, py + ph - radius, left);
        } else {
            // Полоски по два пикселя: переход гладкий, а рисовать вдвое меньше.
            for (int col = 0; col < pw; col += 2) {
                int end = Math.min(pw, col + 2);
                int edge = Math.min(col, pw - end);
                int cut = edge < radius ? inset(edge, radius) : 0;
                g.fill(px + col, py + (top ? cut : 0), px + end, py + ph - (bottom ? cut : 0),
                        mix(left, right, col / (float) pw));
            }
        }
        g.getMatrices().popMatrix();
    }

    private static int inset(int i, int radius) {
        double d = radius - i - 0.5;
        return (int) Math.ceil(radius - Math.sqrt(radius * (double) radius - d * d));
    }

    static void round(DrawContext g, int x, int y, int w, int h, int r, int color) {
        round(g, x, y, w, h, r, color, color);
    }

    /** То же с плавным переходом цвета сверху вниз. */
    static void round(DrawContext g, int x, int y, int w, int h, int r, int top, int bottom) {
        if (w <= 0 || h <= 0 || ((top | bottom) >>> 24) == 0) return;
        int s = Math.max(1, (int) MinecraftClient.getInstance().getWindow().getScaleFactor());
        g.getMatrices().pushMatrix();
        g.getMatrices().scale(1f / s, 1f / s);
        int px = x * s, py = y * s, pw = w * s, ph = h * s;
        int radius = Math.min(r * s, Math.min(pw, ph) / 2);
        for (int i = 0; i < radius; i++) {
            double dy = radius - i - 0.5;
            double edge = radius - Math.sqrt(radius * (double) radius - dy * dy);
            int inset = (int) Math.ceil(edge);
            for (int row : new int[]{i, ph - i - 1}) {
                int c = mix(top, bottom, row / (float) ph);
                g.fill(px + inset, py + row, px + pw - inset, py + row + 1, c);
                // Крайний пиксель полупрозрачный — это и есть сглаживание.
                double part = inset - edge;
                if (part > 0.05 && inset > 0) {
                    int soft = ((int) ((c >>> 24) * part) << 24) | (c & 0xFFFFFF);
                    g.fill(px + inset - 1, py + row, px + inset, py + row + 1, soft);
                    g.fill(px + pw - inset, py + row, px + pw - inset + 1, py + row + 1, soft);
                }
            }
        }
        if (top == bottom) {
            g.fill(px, py + radius, px + pw, py + ph - radius, top);
        } else {
            g.fillGradient(px, py + radius, px + pw, py + ph - radius,
                    mix(top, bottom, radius / (float) ph), mix(top, bottom, 1 - radius / (float) ph));
        }
        g.getMatrices().popMatrix();
    }

    private static final Identifier MOON = Identifier.of("myclient", "textures/gui/moon.png");

    /** Луна радиуса r с центром в (cx, cy). Из color берётся только прозрачность. */
    static void moon(DrawContext g, float cx, float cy, float r, int color) {
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(cx - r, cy - r);
        g.getMatrices().scale(r / 32f, r / 32f);
        g.drawTexture(RenderPipelines.GUI_TEXTURED, MOON, 0, 0, 0f, 0f, 64, 64, 64, 64, color | 0xFFFFFF);
        g.getMatrices().popMatrix();
    }

    /** Тонкий полумесяц-ниточка: радиус r, повёрнут на angle радиан. Кончики сходят на нет. */
    static void crescent(DrawContext g, float cx, float cy, float r, float angle, int color) {
        crescent(g, cx, cy, r, angle, 0.26f, color);
    }

    /** width — толщина серпа в долях радиуса. */
    static void crescent(DrawContext g, float cx, float cy, float r, float angle, float width, int color) {
        if ((color >>> 24) <= 3) return;
        int s = Math.max(1, (int) MinecraftClient.getInstance().getWindow().getScaleFactor());
        float size = r * s, thick = Math.max(1.6f, size * width);
        g.getMatrices().pushMatrix();
        g.getMatrices().scale(1f / s, 1f / s);
        g.getMatrices().translate(cx * s, cy * s);
        g.getMatrices().rotate(angle);
        int rows = (int) Math.ceil(size);
        for (int y = -rows; y < rows; y++) {
            float dy = y + 0.5f;
            if (Math.abs(dy) >= size) continue;
            float a = (float) Math.sqrt(size * size - dy * dy);
            int from = Math.round(-a), width = Math.max(1, Math.round(thick * a / size));
            g.fill(from, y, from + width, y + 1, color);
        }
        g.getMatrices().popMatrix();
    }

    static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int ca = (a >>> shift) & 255, cb = (b >>> shift) & 255;
            result |= Math.round(ca + (cb - ca) * t) << shift;
        }
        return result;
    }
}

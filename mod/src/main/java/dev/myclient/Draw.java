package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Скруглённые прямоугольники. Рисуются в настоящих пикселях экрана, поэтому края гладкие. */
final class Draw {
    private Draw() {}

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

    /** Полумесяц: круг, из которого вырезан такой же круг со сдвигом. */
    static void moon(DrawContext g, float cx, float cy, float r, int color) {
        int s = Math.max(1, (int) MinecraftClient.getInstance().getWindow().getScaleFactor()) * 2;
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(cx, cy);
        g.getMatrices().scale(1f / s, 1f / s);
        int radius = Math.round(r * s);
        double ox = radius * 0.55, oy = -radius * 0.35;
        for (int row = -radius; row < radius; row++) {
            double y = row + 0.5, half = Math.sqrt(radius * (double) radius - y * y);
            double cut = radius * (double) radius - (y - oy) * (y - oy);
            double end = cut > 0 ? Math.min(half, ox - Math.sqrt(cut)) : half;
            if (end > -half) g.fill((int) Math.round(-half), row, (int) Math.round(end), row + 1, color);
        }
        g.getMatrices().popMatrix();
    }

    private static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int ca = (a >>> shift) & 255, cb = (b >>> shift) & 255;
            result |= Math.round(ca + (cb - ca) * t) << shift;
        }
        return result;
    }
}

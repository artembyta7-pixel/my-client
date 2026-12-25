package dev.myclient;

import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/** Звёзды и падающие звёзды. Положение считается от времени, без накопления состояния. */
public final class Stars {
    private static final float[][] STILL = new float[140][4];

    static {
        Random r = new Random(5);
        for (float[] s : STILL) {
            s[0] = r.nextFloat();
            s[1] = r.nextFloat();
            s[2] = r.nextFloat() * 6.3f;
            s[3] = 0.4f + r.nextFloat();
        }
    }

    private Stars() {}

    public static void draw(DrawContext g, int w, int h, float strength) {
        double t = (System.nanoTime() / 1_000_000L % 10_000_000L) / 1000.0;
        for (float[] s : STILL) {
            int alpha = (int) ((50 + 140 * Math.abs(Math.sin(t * s[3] + s[2]))) * strength);
            int x = (int) (s[0] * w), y = (int) (s[1] * h);
            g.fill(x, y, x + 1, y + 1, (alpha << 24) | 0xFFFFFF);
        }
        for (int i = 0; i < 6; i++) {
            double period = 1.6 + i * 0.37, phase = t / period + i * 0.173;
            long round = (long) phase;
            double life = (phase - round) * 1.6;
            if (life > 1) continue;
            Random r = new Random(round * 31 + i);
            double x = (0.2 + r.nextDouble()) * w - life * w * 0.45;
            double y = (r.nextDouble() * 0.6 - 0.1) * h + life * h * 0.5;
            double length = 24 + r.nextInt(36), n = Math.hypot(w * 0.45, h * 0.5);
            double dx = w * 0.45 / n, dy = -h * 0.5 / n;
            double glow = Math.sin(Math.PI * life) * strength;
            for (int k = 0; k < length; k++) {
                int alpha = (int) (255 * glow * (1 - k / length));
                if (alpha < 4) continue;
                int px = (int) (x + dx * k), py = (int) (y + dy * k);
                g.fill(px, py, px + 1, py + 1, (alpha << 24) | 0xFFFFFF);
            }
        }
    }
}

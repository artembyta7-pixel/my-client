package dev.myclient;

import net.minecraft.client.gui.DrawContext;

/** Ночной фон меню и загрузки: медленно падающие тонкие полумесяцы. */
public final class Sky {
    private Sky() {}

    private static float hash(int i, int salt) {
        double v = Math.sin(i * 127.1 + salt * 311.7) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    public static void moons(DrawContext g, int width, int height, float alpha) {
        double time = (System.nanoTime() / 1_000_000 % 3_600_000) / 1000.0;
        for (int i = 0; i < 42; i++) {
            float size = 2.5f + hash(i, 1) * hash(i, 1) * 8f;
            double fall = (hash(i, 2) * (height + 40) + time * (5 + hash(i, 3) * 11)) % (height + 40) - 20;
            double sway = Math.sin(time * (0.2 + hash(i, 4) * 0.4) + i) * 6;
            float x = (float) (hash(i, 5) * width + sway);
            float turn = (float) (hash(i, 6) * Math.PI * 2 + time * (hash(i, 7) - 0.5) * 0.8);
            float shine = 0.25f + 0.55f * hash(i, 8) + 0.2f * (float) Math.sin(time * 1.5 + i);
            int a = (int) (Math.max(0f, Math.min(1f, shine * alpha)) * 255);
            Draw.crescent(g, x, (float) fall, size, turn, (a << 24) | 0xCFE0FF);
        }
    }
}

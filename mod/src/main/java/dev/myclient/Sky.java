package dev.myclient;

import net.minecraft.client.gui.DrawContext;

/** Ночной фон меню и загрузки: медленно падающие тонкие полумесяцы. */
public final class Sky {
    private Sky() {}

    private static float hash(int i, int salt) {
        double v = Math.sin(i * 127.1 + salt * 311.7) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    /** Мерцающие звёзды-точки. */
    public static void stars(DrawContext g, int width, int height, float alpha) {
        double time = (System.nanoTime() / 1_000_000 % 3_600_000) / 1000.0;
        for (int i = 0; i < 220; i++) {
            float shine = hash(i, 11) * hash(i, 11);
            float twinkle = 0.75f + 0.25f * (float) Math.sin(time * (0.4 + hash(i, 12)) + i);
            int a = (int) (Math.max(0f, Math.min(1f, (0.2f + 0.8f * shine) * twinkle * alpha)) * 255);
            if (a < 4) continue;
            g.getMatrices().pushMatrix();
            g.getMatrices().translate(hash(i, 13) * width, hash(i, 14) * height);
            g.getMatrices().scale(shine > 0.7f ? 0.667f : 0.334f, shine > 0.7f ? 0.667f : 0.334f);
            g.fill(0, 0, 2, 2, (a << 24) | 0xDFE6FF);
            g.getMatrices().popMatrix();
        }
    }

    public static void moon(DrawContext g, int x, int y, int size, float alpha) {
        g.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,
                net.minecraft.util.Identifier.of("myclient", "textures/gui/" + (size <= 40 ? "moon_small" : "moon") + ".png"),
                x, y, 0f, 0f, size, size, size <= 40 ? 68 : 900, size <= 40 ? 68 : 900, size <= 40 ? 68 : 900,
                size <= 40 ? 68 : 900, ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | 0xFFFFFF);
    }

    public static void moons(DrawContext g, int width, int height, float alpha) {
        double time = (System.nanoTime() / 1_000_000 % 3_600_000) / 1000.0;
        for (int i = 0; i < 12; i++) {
            float size = 2f + hash(i, 1) * hash(i, 1) * 5f;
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

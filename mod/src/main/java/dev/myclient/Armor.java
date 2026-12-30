package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Наборы брони: цвет × узор, отдельно на каждый материал. Основа — форма брони из самой игры. */
public final class Armor {
    static final String[] MATERIALS = {"chainmail", "copper", "iron", "golden", "diamond", "netherite"};
    static final String[] NAMES = {"Кольчуга", "Медная", "Железная", "Золотая", "Алмазная", "Незеритовая"};
    static final String[] COLORS = {"Белый неон", "Чёрный", "Лунный", "Рубин", "Лёд", "Золото",
            "Сакура", "Изумруд", "Аметист", "Океан", "Закат", "Радуга"};
    static final String[] PATTERNS = {"Гладкая", "Неон-кайма", "Полосы", "Луна", "Градиент", "Чешуя"};
    static final String[] PARTS = {"helmet", "chestplate", "leggings", "boots"};
    /** Тень, основной цвет, свет и кайма. */
    private static final int[][] TONES = {
            {0xB8C2D8, 0xEDF1FA, 0xFFFFFF, 0xFFFFFF}, {0x050507, 0x141519, 0x2C2E36, 0xF4F7FF},
            {0x141830, 0x2C3566, 0x5B6AB8, 0xC9D1FF}, {0x3A0712, 0x9C1530, 0xF0586C, 0xFFC9A0},
            {0x2A5A78, 0x7CC4E0, 0xE4F8FF, 0xFFFFFF}, {0x5A3A05, 0xC8860F, 0xFFE27A, 0xFFF6C8},
            {0x6B2A4A, 0xD96C9A, 0xFFC3DA, 0xFFFFFF}, {0x06351F, 0x128A52, 0x55E89A, 0xD8FFE8},
            {0x23104A, 0x6A36C8, 0xB98CFF, 0xEBDDFF}, {0x041A3A, 0x0C55A8, 0x38B6F0, 0xC8F4FF},
            {0x3A0A3A, 0xE0453A, 0xFFB347, 0xFFF0B8}, {0, 0, 0, 0xFFFFFF}};

    /** Какой набор надет на каждый материал. Нет записи — обычная броня. */
    static final Map<String, Integer> CHOSEN = new LinkedHashMap<>();
    public static final int TOTAL = 12 * 6;

    private Armor() {}

    static int chosen(int material) { return CHOSEN.getOrDefault(MATERIALS[material], -1); }

    static void wear(int material, int code) {
        if (code < 0 || code >= TOTAL) CHOSEN.remove(MATERIALS[material]);
        else CHOSEN.put(MATERIALS[material], code);
        Modules.save();
        Pack.apply(MinecraftClient.getInstance());
    }

    private static int luma(int c) {
        return (((c >> 16) & 255) * 30 + ((c >> 8) & 255) * 59 + (c & 255) * 11) / 100;
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int g = Math.round(((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Яркость исходной брони растягивается на три цвета, сверху узор. */
    static int[] paint(int[] from, int w, int h, int code, boolean chest) {
        int color = code / PATTERNS.length, pattern = code % PATTERNS.length;
        int low = 255, high = 0;
        for (int c : from) {
            if ((c >>> 24) == 0) continue;
            low = Math.min(low, luma(c));
            high = Math.max(high, luma(c));
        }
        int[] out = from.clone();
        for (int i = 0; i < from.length; i++) {
            if ((from[i] >>> 24) == 0) continue;
            int x = i % w, y = i / w;
            float t = high > low ? (luma(from[i]) - low) / (float) (high - low) : 0.5f;
            int[] tone = TONES[color];
            if (color == 11) {
                float hue = (x + y) / 24f;
                tone = new int[]{java.awt.Color.HSBtoRGB(hue, 0.9f, 0.45f), java.awt.Color.HSBtoRGB(hue, 0.85f, 0.85f),
                        java.awt.Color.HSBtoRGB(hue, 0.45f, 1f), 0xFFFFFF};
            }
            if (pattern == 4) t = Math.max(0, Math.min(1, 1 - (y % 16) / 15f + (t - 0.5f) * 0.4f));
            int rgb = t < 0.5f ? mix(tone[0], tone[1], t * 2) : mix(tone[1], tone[2], t * 2 - 1);
            boolean edge = x == 0 || (from[i - 1] >>> 24) == 0 || x == w - 1 || (from[i + 1] >>> 24) == 0
                    || y == 0 || (from[i - w] >>> 24) == 0 || y == h - 1 || (from[i + w] >>> 24) == 0;
            if (pattern == 1 && edge) rgb = tone[3];
            if (pattern == 2 && x % 4 == 1) rgb = tone[3];
            if (pattern == 5 && (x + (y / 2 % 2) * 2) % 4 == 0 | y % 2 == 1 && x % 4 == 2) rgb = tone[0];
            out[i] = (from[i] & 0xFF000000) | (rgb & 0xFFFFFF);
        }
        if (pattern == 3) {
            // Полумесяц на груди: на разложенной броне это место 20..28 × 20..32, на значке — середина.
            int[][] moon = chest && w == 64 ? new int[][]{{23, 22}, {24, 22}, {22, 23}, {22, 24}, {22, 25}, {23, 26}, {24, 26}, {34, 23}, {37, 26}}
                    : w == 16 ? new int[][]{{8, 6}, {9, 6}, {7, 7}, {7, 8}, {7, 9}, {8, 10}, {9, 10}} : new int[0][];
            for (int[] d : moon) {
                int at = d[1] * w + d[0];
                if (at < out.length && (out[at] >>> 24) != 0) out[at] = 0xFF000000 | (color == 0 ? 0x151922 : TONES[color][3]);
            }
        }
        return out;
    }

    static int[] pixels(NativeImage image) {
        int w = image.getWidth();
        int[] p = new int[w * image.getHeight()];
        for (int i = 0; i < p.length; i++) p[i] = image.getColorArgb(i % w, i / w);
        return p;
    }

    static void write(MinecraftClient client, Path pack) throws IOException {
        Path root = pack.resolve("assets/minecraft");
        for (String material : MATERIALS) {
            // Картинка на теле у золота называется gold, а значок — golden.
            String body = material.equals("golden") ? "gold" : material;
            Map<String, Boolean> files = new LinkedHashMap<>();
            files.put("textures/entity/equipment/humanoid/" + body + ".png", true);
            files.put("textures/entity/equipment/humanoid_leggings/" + body + ".png", false);
            for (String part : PARTS) files.put("textures/item/" + material + "_" + part + ".png", part.equals("chestplate"));
            Integer code = CHOSEN.get(material);
            for (var file : files.entrySet()) {
                Path to = root.resolve(file.getKey());
                if (code == null || code < 0 || code >= TOTAL) {
                    Files.deleteIfExists(to);
                    continue;
                }
                try (NativeImage from = Pack.original(client, file.getKey())) {
                    if (from == null) continue;
                    int w = from.getWidth(), h = from.getHeight();
                    Pack.png(to, paint(pixels(from), w, h, code, file.getValue()), w, h);
                }
            }
        }
    }
}

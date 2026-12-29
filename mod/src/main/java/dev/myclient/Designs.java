package dev.myclient;

import java.util.LinkedHashMap;
import java.util.Map;

/** Готовые мечи и комплекты брони. Всё рисуется здесь, чужих картинок нет. */
final class Designs {
    private Designs() {}

    static final String[] SWORDS = {"Катана", "Лунный серп", "Клеймор", "Кристалл", "Пламя", "Рапира"};
    /** Цвета клинка (свет, середина, тень), гарды и камня. */
    private static final int[][] SWORD_COLORS = {
            {0xFFF4F7FF, 0xFFBFC8DA, 0xFF7C869E, 0xFFD6A53A, 0xFFE5384F},
            {0xFFFFFFFF, 0xFFAEBBFF, 0xFF6B78C8, 0xFF39427E, 0xFFFFF2C4},
            {0xFFDCE1EA, 0xFF9AA2B1, 0xFF5E6676, 0xFF8A6A2C, 0xFF3D7BFF},
            {0xFFE6FBFF, 0xFF5CE1FF, 0xFF2477B8, 0xFF5B3FA8, 0xFFFF6FC0},
            {0xFFFFF27A, 0xFFFF8A2C, 0xFFB52616, 0xFF3A1414, 0xFFFFC53D},
            {0xFFFFFFFF, 0xFFCFD6E6, 0xFF8A93AA, 0xFFE0B64A, 0xFF2FD07A}};

    /** Меч по диагонали: a — вдоль клинка (0 — яблоко, 30 — остриё), c — поперёк. */
    static int[] sword(int design) {
        int[] colors = SWORD_COLORS[design];
        int[] p = new int[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int up = 15 - y, a = x + up, c = x - up, color = 0;
                if (a >= 11 && a <= 30) {
                    double t = (a - 11) / 19.0, centre = 0, half = 1.6;
                    switch (design) {
                        case 0 -> { centre = -3.2 * t * t; half = t > 0.92 ? 0.6 : 1.2; }
                        case 1 -> { centre = 5.5 * Math.sin(Math.PI * t * 0.85); half = 0.6 + 2.4 * Math.sin(Math.PI * Math.min(1, t * 0.95)); }
                        case 2 -> half = t > 0.8 ? 3.4 * (1 - t) / 0.2 + 0.4 : 3.2;
                        case 3 -> half = (1 - t * 0.6) * (1.2 + (a / 2) % 3);
                        case 4 -> { centre = 1.7 * Math.sin(a * 0.85); half = t > 0.85 ? 0.8 : 2.1; }
                        default -> half = 0.7;
                    }
                    double off = c - centre;
                    if (Math.abs(off) <= half) color = off < -0.5 ? colors[0] : off > 0.5 ? colors[2] : colors[1];
                }
                int guard = design == 2 ? 7 : design == 0 ? 3 : 5;
                if (a >= 9 && a <= 11 && Math.abs(c) <= guard) color = colors[3];
                if (design == 5 && a >= 6 && a <= 9 && Math.abs(c) >= 3 && Math.abs(c) <= 4) color = colors[3];
                if (design == 1 && a >= 8 && a <= 10 && Math.abs(c) >= 4 && Math.abs(c) <= 7) color = colors[3];
                if (a >= 3 && a <= 8 && Math.abs(c) <= 1) color = a % 4 < 2 ? 0xFF4A2F1B : 0xFF7A5230;
                if (a <= 3 && Math.abs(c) <= 2 && a >= 1) color = colors[4];
                if (a >= 9 && a <= 11 && Math.abs(c) <= 1) color = colors[4];
                p[y * 16 + x] = color;
            }
        }
        // Тёмная обводка вокруг всего силуэта.
        int[] out = p.clone();
        for (int i = 0; i < p.length; i++) {
            if (p[i] != 0) continue;
            int x = i % 16, y = i / 16;
            if (x > 0 && p[i - 1] != 0 || x < 15 && p[i + 1] != 0 || y > 0 && p[i - 16] != 0 || y < 15 && p[i + 16] != 0) {
                out[i] = 0xFF12141F;
            }
        }
        return out;
    }

    /** Комплект: тени, основной цвет, свет, кайма и знак. */
    record Kit(String name, int dark, int mid, int light, int trim, int emblem) {}

    static final Kit[] KITS = {
            new Kit("Лунный", 0x141830, 0x2C3566, 0x5B6AB8, 0xC9D1FF, 0xFFF2C4),
            new Kit("Рубин", 0x3A0712, 0x9C1530, 0xF0586C, 0xFFC9A0, 0xFFE9D0),
            new Kit("Неон", 0x07090F, 0x141A26, 0x2C3850, 0x39F0FF, 0x39F0FF),
            new Kit("Золотой", 0x5A3A05, 0xC8860F, 0xFFE27A, 0xFFF6C8, 0xB3202E),
            new Kit("Сакура", 0x6B2A4A, 0xD96C9A, 0xFFC3DA, 0xFFFFFF, 0xFFFFFF),
            new Kit("Лёд", 0x2A5A78, 0x7CC4E0, 0xE4F8FF, 0xFFFFFF, 0x3D7BFF)};

    /** Все шесть картинок одного материала в цветах комплекта. */
    static Map<String, int[]> set(String material, Kit kit) {
        Map<String, int[]> set = new LinkedHashMap<>();
        for (String part : new String[]{"_layer", "_legs", "_helmet", "_chestplate", "_leggings", "_boots"}) {
            Studio.Item item = Studio.item(material + part);
            int[] pixels = paint(Studio.original(item.id()), item.w(), item.h(), kit);
            if (part.equals("_layer")) emblem(pixels, item.w(), kit);
            set.put(item.id(), pixels);
        }
        return set;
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

    /** Яркость исходной брони растягивается на три цвета, по краю идёт кайма. */
    private static int[] paint(int[] from, int w, int h, Kit kit) {
        int low = 255, high = 0;
        for (int c : from) {
            if ((c >>> 24) == 0) continue;
            low = Math.min(low, luma(c));
            high = Math.max(high, luma(c));
        }
        int[] out = from.clone();
        for (int i = 0; i < from.length; i++) {
            if ((from[i] >>> 24) == 0) continue;
            float t = high > low ? (luma(from[i]) - low) / (float) (high - low) : 0.5f;
            int color = t < 0.5f ? mix(kit.dark, kit.mid, t * 2) : mix(kit.mid, kit.light, t * 2 - 1);
            int x = i % w, y = i / w;
            boolean edge = x > 0 && (from[i - 1] >>> 24) == 0 || x < w - 1 && (from[i + 1] >>> 24) == 0
                    || y < h - 1 && (from[i + w] >>> 24) == 0;
            out[i] = (from[i] & 0xFF000000) | (edge ? kit.trim : color);
        }
        return out;
    }

    /** Полумесяц на груди, звёзды на спине и камень на шлеме. */
    private static void emblem(int[] p, int w, Kit kit) {
        int[][] dots = {{23, 22}, {24, 22}, {22, 23}, {22, 24}, {22, 25}, {23, 26}, {24, 26},
                {34, 22}, {37, 25}, {35, 28}, {11, 9}, {12, 9}};
        for (int[] d : dots) {
            int at = d[1] * w + d[0];
            if ((p[at] >>> 24) != 0) p[at] = 0xFF000000 | kit.emblem;
        }
    }
}

package dev.myclient;

import net.minecraft.client.gui.DrawContext;

/** Тонкие буквы из линий на сетке 4×6 — общий почерк загрузки и главного меню. Шрифт игры не нужен. */
final class Lettering {
    private Lettering() {}

    static float width(String text, float unit) {
        float total = 0;
        for (char c : text.toCharArray()) total += c == ' ' ? 3.5f : 6f;
        return (total - 2) * unit;
    }

    static void draw(DrawContext g, String text, float x, float y, float unit, int color) {
        for (char c : text.toCharArray()) {
            if (c != ' ') letter(g, c, x, y, unit, color);
            x += (c == ' ' ? 3.5f : 6f) * unit;
        }
    }

    /** Пары цифр — точки, «|» начинает новую линию. */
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
            case 'V' -> "00 26 40";
            case 'I' -> "10 30|20 26|16 36";
            case 'S' -> "41 30 10 01 02 13 33 44 45 36 16 05";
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
        g.fill(-1, -1, Math.round(length * 4) + 1, 2, color);
        g.getMatrices().popMatrix();
    }
}

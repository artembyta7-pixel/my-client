package dev.myclient;

import java.util.HashMap;
import java.util.Map;

/** Где стоят элементы экрана. Хранится в долях экрана, чтобы не зависеть от размера окна. */
public final class Layout {
    static final Map<String, float[]> SAVED = new HashMap<>();
    /** Прямоугольники, нарисованные в последнем кадре: x, y, ширина, высота. */
    static final Map<String, int[]> RECTS = new java.util.LinkedHashMap<>();

    private Layout() {}

    static int[] place(String id, int defaultX, int defaultY, int w, int h, int screenW, int screenH) {
        float[] at = SAVED.get(id);
        int x = at == null ? defaultX : Math.round(at[0] * screenW);
        int y = at == null ? defaultY : Math.round(at[1] * screenH);
        x = Math.max(0, Math.min(x, screenW - w));
        y = Math.max(0, Math.min(y, screenH - h));
        RECTS.put(id, new int[]{x, y, w, h});
        return new int[]{x, y};
    }

    public static int saved() { return SAVED.size(); }

    /** Текущее положение элемента или null — нужно проверке в игре. */
    public static int[] rect(String id) { return RECTS.get(id); }
}

package dev.myclient;

import java.util.HashMap;
import java.util.Map;

/** Где стоят элементы экрана и какого они размера. Место хранится в долях экрана. */
public final class Layout {
    /** x, y (в долях экрана, -1 — обычное место) и масштаб. */
    static final Map<String, float[]> SAVED = new HashMap<>();
    /** Прямоугольники, нарисованные в последнем кадре: x, y, ширина, высота. */
    static final Map<String, int[]> RECTS = new java.util.LinkedHashMap<>();

    static final float MIN = 0.6f, MAX = 2.5f;

    private Layout() {}

    public static float scale(String id) {
        float[] at = SAVED.get(id);
        return at == null ? 1f : at[2];
    }

    static void resize(String id, float scale) {
        float[] at = SAVED.computeIfAbsent(id, k -> new float[]{-1, -1, 1});
        at[2] = Math.max(MIN, Math.min(MAX, scale));
    }

    static void move(String id, float x, float y) {
        SAVED.put(id, new float[]{x, y, scale(id)});
    }

    /** Ширина и высота уже с учётом масштаба. */
    static int[] place(String id, int defaultX, int defaultY, int w, int h, int screenW, int screenH) {
        float[] at = SAVED.get(id);
        int x = at == null || at[0] < 0 ? defaultX : Math.round(at[0] * screenW);
        int y = at == null || at[1] < 0 ? defaultY : Math.round(at[1] * screenH);
        x = Math.max(0, Math.min(x, screenW - w));
        y = Math.max(0, Math.min(y, screenH - h));
        RECTS.put(id, new int[]{x, y, w, h});
        return new int[]{x, y};
    }

    public static int saved() { return SAVED.size(); }

    /** Текущее положение элемента или null — нужно проверке в игре. */
    public static int[] rect(String id) { return RECTS.get(id); }
}

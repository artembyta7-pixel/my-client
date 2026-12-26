package dev.myclient;

import java.util.HashMap;
import java.util.Map;

/** Плавное приближение значений к цели, одинаковое при любом FPS. */
final class Anim {
    private static final Map<String, float[]> VALUES = new HashMap<>();

    private Anim() {}

    static float to(String id, float target, float speed) {
        return to(id, target, speed, target);
    }

    static float to(String id, float target, float speed, float start) {
        long now = System.nanoTime();
        float[] v = VALUES.get(id);
        if (v == null) {
            v = new float[]{start, 0};
            VALUES.put(id, v);
            last.put(id, now);
            return start;
        }
        float dt = Math.min(0.1f, (now - last.put(id, now)) / 1e9f);
        v[0] += (target - v[0]) * (1f - (float) Math.exp(-speed * dt));
        return v[0];
    }

    private static final Map<String, Long> last = new HashMap<>();

    static void forget(String id) {
        VALUES.remove(id);
        last.remove(id);
    }
}

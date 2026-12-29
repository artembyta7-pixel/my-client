package dev.myclient;

import java.util.ArrayList;
import java.util.List;

/** Одна функция клиента: переключатель и её настройки. */
public final class Module {
    public enum Category {
        PVP("Бой"), VISUAL("Визуалы"), BUILD("Стройка"), PVE("PvE"), HUD("Экран"), WORLD("Мир"), CAMERA("Камера"), SPEED("Оптимизация");
        public final String title;
        Category(String title) { this.title = title; }
    }

    /** Ползунок, либо выбор из списка, если options не пустой. */
    public static final class Setting {
        public final String key, name;
        public final double min, max, step, initial;
        public final String[] options;
        public double value;

        Setting(String key, String name, double min, double max, double step, double value, String[] options) {
            this.key = key; this.name = name; this.min = min; this.max = max; this.step = step;
            this.value = value; this.initial = value; this.options = options;
        }

        public void set(double v) {
            if (Double.isNaN(v)) return;
            double snapped = Math.round((v - min) / step) * step + min;
            value = Math.max(min, Math.min(max, snapped));
        }

        public String text() {
            if (options != null) return options[(int) value];
            return step >= 1 ? Integer.toString((int) value) : String.format("%.2f", value);
        }
    }

    public final String id, name, description;
    public final Category category;
    /** Работает только в одиночной игре: на серверах это было бы читом. */
    public final boolean singleOnly;
    public final List<Setting> settings = new ArrayList<>();
    public boolean enabled;
    /** У такой строки нет переключателя: только настройки. */
    public boolean settingsOnly;
    /** Клавиша функции (код GLFW), 0 — не назначена. */
    public int key;
    int initialKey;

    Module(String id, String name, String description, Category category, boolean singleOnly) {
        this.id = id; this.name = name; this.description = description;
        this.category = category; this.singleOnly = singleOnly;
    }

    Module slider(String key, String name, double min, double max, double step, double value) {
        settings.add(new Setting(key, name, min, max, step, value, null));
        return this;
    }

    Module choice(String key, String name, int value, String... options) {
        settings.add(new Setting(key, name, 0, options.length - 1, 1, value, options));
        return this;
    }

    Module bind(int code) {
        key = initialKey = code;
        return this;
    }

    Module onlySettings() {
        settingsOnly = true;
        return this;
    }

    public double num(String key) {
        for (Setting s : settings) if (s.key.equals(key)) return s.value;
        throw new IllegalArgumentException(id + "." + key);
    }
}

package dev.myclient;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.myclient.Module.Category;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Modules {
    private static final Map<String, Module> ALL = new LinkedHashMap<>();
    public static final String[] COLOR_NAMES = {"Белый", "Голубой", "Фиолетовый", "Зелёный", "Жёлтый", "Красный", "Розовый", "Синий", "Радуга"};
    private static final int[] COLORS = {0xFFFFFF, 0x4FD6FF, 0x9B7BFF, 0x5CF08A, 0xFFD84F, 0xFF5C6C, 0xFF8FD0, 0x3D7BFF};

    static {
        add(new Module("block", "Подсветка блока", "Куда смотрите и куда встанет блок", Category.BUILD, false)
                .choice("place", "Место установки", 1, "Нет", "Да")
                .choice("color", "Цвет", 1, COLOR_NAMES)
                .slider("fill", "Заливка, %", 0, 80, 5, 20)
                .slider("line", "Толщина рамки", 1, 6, 0.5, 2.5));
        add(new Module("ruler", "Линейка", "B: первая точка, вторая, убрать", Category.BUILD, false)
                .choice("color", "Цвет", 4, COLOR_NAMES));
        add(new Module("circle", "Круг и купол", "V: центр там, куда смотрите", Category.BUILD, false)
                .choice("shape", "Фигура", 0, "Круг", "Купол")
                .slider("radius", "Радиус", 2, 24, 1, 6)
                .slider("height", "Высота круга", 1, 8, 1, 1)
                .choice("color", "Цвет", 3, COLOR_NAMES));
        add(new Module("held", "Блоки в запасе", "Сколько блока из руки", Category.BUILD, false));
        add(new Module("spawn", "Спавн мобов", "Крестики там, где темно", Category.BUILD, false)
                .slider("radius", "Радиус", 4, 16, 1, 10));

        add(new Module("mobhp", "Здоровье мобов", "Полоски над теми, кого видно", Category.PVE, false)
                .slider("range", "Дальность", 8, 32, 2, 20));
        add(new Module("target", "Цель", "Здоровье и броня", Category.PVE, false));
        add(new Module("food", "Еда", "И что даст еда в руке", Category.PVE, false));
        add(new Module("marks", "Метки", "N: поставить или убрать", Category.PVE, false)
                .choice("beam", "Луч в мире", 1, "Нет", "Да")
                .choice("color", "Цвет луча", 1, COLOR_NAMES));
        add(new Module("death", "Метка смерти", "Куда идти за вещами", Category.PVE, false));
        add(new Module("items", "Тотемы и стрелы", "Сколько осталось", Category.PVE, false));
        add(new Module("warn", "Прочность", "Предупредит заранее", Category.PVE, false)
                .slider("percent", "Порог, %", 5, 50, 5, 15)
                .choice("sound", "Звук", 1, "Нет", "Да"));

        add(new Module("style", "Вид панелей", "Цвет, плотность, углы", Category.HUD, false)
                .choice("color", "Цвет выделения", 0, COLOR_NAMES)
                .slider("opacity", "Плотность, %", 40, 100, 5, 90)
                .slider("radius", "Скругление", 0, 8, 1, 2)
                .onlySettings());
        add(new Module("watermark", "FPS и время", "Строка сверху", Category.HUD, false)
                .choice("fps", "FPS", 1, "Нет", "Да").choice("ping", "Пинг", 1, "Нет", "Да")
                .choice("clock", "Часы", 1, "Нет", "Да"));
        add(new Module("coords", "Координаты", "Где вы и куда смотрите", Category.HUD, false)
                .choice("nether", "Нижний мир", 1, "Нет", "Да").choice("speed", "Скорость бега", 0, "Нет", "Да"));
        add(new Module("armor", "Броня", "Прочность", Category.HUD, false)
                .choice("layout", "Расположение", 0, "В ряд", "Столбиком").choice("percent", "Проценты", 1, "Нет", "Да"));
        add(new Module("potions", "Эффекты зелий", "Список и время", Category.HUD, false));
        add(new Module("keys", "Клавиши", "WASD и мышь", Category.HUD, false)
                .choice("mouse", "Кнопки мыши", 1, "Нет", "Да").choice("space", "Пробел", 1, "Нет", "Да")
                .choice("cps", "Клики в секунду", 1, "Нет", "Да"));

        add(new Module("sky", "Цвет неба", "Любой оттенок", Category.WORLD, false)
                .slider("r", "Красный", 0, 255, 5, 0)
                .slider("g", "Зелёный", 0, 255, 5, 0)
                .slider("b", "Синий", 0, 255, 5, 0)
                .slider("strength", "С шейдерами, %", 30, 100, 5, 90));
        add(new Module("time", "Время суток", "Только на экране", Category.WORLD, false)
                .slider("hour", "Час", 0, 23, 1, 18));
        add(new Module("no_fog", "Убрать туман", "Даль видно чётко", Category.WORLD, false));
        add(new Module("light", "Яркость", "Видно в темноте", Category.WORLD, true));
        add(new Module("shaders", "Шейдеры", "Тени, вода, свет", Category.WORLD, false)
                .choice("pack", "Набор", 1, "Быстрые", "Красивые"));

        add(new Module("fov", "Угол обзора", "Свой FOV", Category.CAMERA, false)
                .slider("value", "Угол обзора", 30, 130, 1, 90));
        add(new Module("zoom", "Приближение", "Держите клавишу C", Category.CAMERA, false)
                .slider("power", "Во сколько раз", 2, 8, 0.5, 4)
                .slider("smooth", "Плавность", 4, 30, 2, 14));
        add(new Module("low_fire", "Низкий огонь", "Не закрывает обзор", Category.CAMERA, false)
                .slider("down", "Опустить, %", 10, 60, 5, 30));
        add(new Module("steady", "Ровная камера", "Без покачивания и тряски", Category.CAMERA, false)
                .choice("bob", "Без качания", 1, "Нет", "Да")
                .choice("hurt", "Без тряски", 1, "Нет", "Да"));

        add(new Module("opt_all", "Максимум FPS", "Включает всё сразу", Category.SPEED, false));
        add(new Module("opt_distance", "Меньше чанков", "Дальность прорисовки", Category.SPEED, false)
                .slider("chunks", "Чанков", 2, 16, 1, 6)
                .slider("sim", "Симуляция, чанков", 5, 12, 1, 5));
        add(new Module("opt_graphics", "Простая графика", "Свет, листва, тени, облака", Category.SPEED, false)
                .slider("percent", "Мобы видны, %", 50, 100, 25, 50));
        add(new Module("particles", "Мало частиц", "Сколько показывать", Category.SPEED, false)
                .slider("percent", "Частиц, %", 0, 100, 5, 30));
        add(new Module("opt_vsync", "Без лимита FPS", "Верт. синхронизация выкл.", Category.SPEED, false));
    }

    private Modules() {}

    private static void add(Module m) { ALL.put(m.id, m); }

    public static Iterable<Module> all() { return ALL.values(); }

    /** Выключает все функции, настройки остаются. */
    public static void disableAll() {
        for (Module m : ALL.values()) m.enabled = false;
        save();
    }

    /** Всё как при первом запуске: выключено, настройки и расположение элементов сброшены. */
    public static void reset() {
        for (Module m : ALL.values()) {
            m.enabled = false;
            for (Module.Setting s : m.settings) s.value = s.initial;
        }
        Layout.SAVED.clear();
        save();
    }

    public static Module get(String id) { return ALL.get(id); }

    /** Включена ли функция и можно ли ей работать прямо сейчас. */
    public static boolean on(String id) {
        Module m = ALL.get(id);
        return m.enabled && (!m.singleOnly || MinecraftClient.getInstance().isInSingleplayer());
    }

    /** Выбранный час в тиках игры: тик 0 — это шесть утра. */
    public static long dayTime() {
        return Math.floorMod((long) num("time", "hour") - 6, 24L) * 1000;
    }

    /** Функция оптимизации работает и сама по себе, и через «Максимум FPS». */
    public static boolean boost(String id) { return on(id) || on("opt_all"); }

    /** Прежние значения настроек игры, пока их меняет оптимизация. Переживают перезапуск. */
    static final Map<String, String> ORIGINALS = new LinkedHashMap<>();

    public static double num(String id, String key) { return ALL.get(id).num(key); }

    /** Цвет из настройки функции. shift сдвигает радугу вдоль фигуры. */
    public static int rgb(String id, float shift) {
        int index = (int) num(id, "color");
        if (index < COLORS.length) return COLORS[Math.max(0, index)];
        float hue = (System.currentTimeMillis() % 4000) / 4000f + shift;
        return java.awt.Color.HSBtoRGB(hue - (float) Math.floor(hue), 0.55f, 1f) & 0xFFFFFF;
    }

    public static int rgb(String id) { return rgb(id, 0); }

    /** Цвет выделения в меню и на экране. */
    static int accent() { return 0xFF000000 | rgb("style"); }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("myclient.json"); }

    public static void load() {
        try {
            if (!Files.exists(file())) return;
            JsonObject root = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            if (root.has("layout")) {
                for (var at : root.getAsJsonObject("layout").entrySet()) {
                    var pair = at.getValue().getAsJsonArray();
                    Layout.SAVED.put(at.getKey(), new float[]{pair.get(0).getAsFloat(), pair.get(1).getAsFloat(),
                            pair.size() > 2 ? pair.get(2).getAsFloat() : 1f});
                }
            }
            if (root.has("originals")) {
                for (var at : root.getAsJsonObject("originals").entrySet()) ORIGINALS.put(at.getKey(), at.getValue().getAsString());
            }
            for (Module m : ALL.values()) {
                JsonElement e = root.get(m.id);
                if (e == null || !e.isJsonObject()) continue;
                JsonObject o = e.getAsJsonObject();
                if (o.has("enabled")) m.enabled = o.get("enabled").getAsBoolean();
                for (Module.Setting s : m.settings) if (o.has(s.key)) s.set(o.get(s.key).getAsDouble());
            }
        } catch (IOException | RuntimeException e) {
            MyClient.LOG.warn("Настройки не прочитаны, используются обычные", e);
        }
    }

    public static void save() {
        JsonObject root = new JsonObject();
        for (Module m : ALL.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled);
            for (Module.Setting s : m.settings) o.addProperty(s.key, s.value);
            root.add(m.id, o);
        }
        JsonObject layout = new JsonObject();
        Layout.SAVED.forEach((id, at) -> {
            var pair = new com.google.gson.JsonArray();
            pair.add(at[0]);
            pair.add(at[1]);
            pair.add(at[2]);
            layout.add(id, pair);
        });
        root.add("layout", layout);
        JsonObject originals = new JsonObject();
        ORIGINALS.forEach(originals::addProperty);
        root.add("originals", originals);
        try {
            Files.createDirectories(file().getParent());
            Path tmp = file().resolveSibling("myclient.json.tmp");
            Files.writeString(tmp, root.toString());
            Files.move(tmp, file(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            MyClient.LOG.warn("Настройки не сохранены", e);
        }
    }
}

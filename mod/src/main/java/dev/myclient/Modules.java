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
    public static final String[] COLOR_NAMES = {"Белый", "Голубой", "Фиолетовый", "Зелёный", "Жёлтый", "Красный", "Розовый", "Синий", "Радуга", "Лунный"};
    private static final int[] COLORS = {0xFFFFFF, 0x4FD6FF, 0x9B7BFF, 0x5CF08A, 0xFFD84F, 0xFF5C6C, 0xFF8FD0, 0x3D7BFF};

    static {
        add(new Module("crosshair", "Свой прицел", "Расходится при ударе и на бегу", Category.PVP, false)
                .choice("color", "Цвет", 0, COLOR_NAMES)
                .slider("size", "Длина", 2, 10, 1, 4)
                .slider("gap", "Зазор", 0, 8, 1, 2)
                .slider("thick", "Толщина", 1, 3, 1, 1)
                .choice("dot", "Точка в центре", 1, "Нет", "Да"));
        add(new Module("target", "Цель", "Здоровье и броня того, на кого смотрите", Category.PVP, false));
        add(new Module("combo", "Комбо", "Сколько ударов подряд без урона", Category.PVP, false));
        add(new Module("reach", "Дальность удара", "С какого расстояния попали", Category.PVP, false));
        add(new Module("cps", "CPS", "Клики в секунду", Category.PVP, false));
        add(new Module("marker", "Маркер удара", "Крестик у прицела", Category.PVP, false)
                .choice("color", "Цвет", 0, COLOR_NAMES)
                .slider("size", "Размер", 3, 10, 1, 4));
        add(new Module("critsound", "Звук крита", "Свой звук критического удара", Category.PVP, false)
                .choice("sound", "Звук", 0, "Колокол", "Опыт", "Аметист", "Металл", "Динь")
                .slider("volume", "Громкость, %", 10, 100, 10, 70)
                .slider("pitch", "Высота", 0.5, 2, 0.1, 1.2));
        add(new Module("items", "Тотемы, яблоки", "И жемчуг, и стрелы", Category.PVP, false));
        add(new Module("swap", "Свап предметов", "Клавишей во вторую руку", Category.PVP, false)
                .choice("first", "Первый", 0, "Тотем", "Шар", "Яблоко", "Щит")
                .choice("second", "Второй", 2, "Тотем", "Шар", "Яблоко", "Щит")
                .bind(org.lwjgl.glfw.GLFW.GLFW_KEY_G));
        add(new Module("hitsound", "Звук удара", "Свой звук на каждый удар", Category.PVP, false)
                .choice("sound", "Звук", 0, "Щелчок", "Дерево", "Стекло", "Пузырь")
                .slider("volume", "Громкость, %", 10, 100, 10, 60)
                .slider("pitch", "Высота", 0.5, 2, 0.1, 1.4));

        add(new Module("rhombs", "Ромбики у цели", "3D-ромбы вокруг того, на кого смотрите", Category.VISUAL, false)
                .choice("color", "Цвет", 9, COLOR_NAMES)
                .slider("count", "Количество", 3, 10, 1, 5)
                .slider("size", "Размер", 0.06, 0.3, 0.02, 0.14)
                .slider("speed", "Скорость", 0, 3, 0.25, 1)
                .slider("range", "Дальность", 4, 32, 2, 16));
        add(new Module("hitcolor", "Цвет удара", "Каким цветом краснеет тот, кого ударили", Category.VISUAL, false)
                .choice("color", "Цвет", 9, COLOR_NAMES));
        add(new Module("ring", "Кольцо у цели", "Вокруг того, кого ударили", Category.VISUAL, false)
                .choice("color", "Цвет", 7, COLOR_NAMES)
                .slider("speed", "Скорость", 0.5, 3, 0.25, 1));
        add(new Module("hit", "Частицы ударов", "Вспышка при ударе", Category.VISUAL, false)
                .choice("kind", "Вид", 0, "Полумесяцы", "Крит", "Сердечки")
                .slider("amount", "Количество", 4, 40, 2, 16));
        add(new Module("jump", "Круги прыжка", "Светящееся кольцо", Category.VISUAL, false)
                .choice("color", "Цвет", 7, COLOR_NAMES)
                .slider("size", "Размер", 0.5, 3, 0.25, 1.5)
                .slider("time", "Длительность, мс", 300, 2000, 100, 800));
        add(new Module("trail", "След", "Виден от 3 лица", Category.VISUAL, false)
                .choice("color", "Цвет", 7, COLOR_NAMES)
                .slider("time", "Длина, мс", 200, 2000, 100, 600)
                .slider("height", "Высота", 0.2, 1.8, 0.1, 1.1));
        add(new Module("hat", "Китайская шляпа", "Видна от 3 лица", Category.VISUAL, false)
                .choice("color", "Цвет", 8, COLOR_NAMES)
                .slider("size", "Ширина", 0.3, 1, 0.02, 0.62)
                .slider("height", "Высота", 0.1, 0.8, 0.02, 0.34));
        add(new Module("air", "Частицы вокруг", "Летают вокруг вас", Category.VISUAL, false)
                .choice("kind", "Вид", 0, "Полумесяцы", "Снежинки", "Сердечки", "Огоньки")
                .slider("amount", "Количество", 1, 10, 1, 4)
                .choice("color", "Цвет", 7, COLOR_NAMES)
                .slider("radius", "Радиус", 4, 24, 2, 12));
        add(new Module("swing", "Взмах меча", "Стиль и скорость взмаха", Category.VISUAL, false)
                .choice("style", "Стиль", 1, "Обычный", "Рубящий", "Тычок", "Вращение")
                .slider("ticks", "Длительность", 3, 20, 1, 10));

        add(new Module("block", "Подсветка", "Куда смотрите и куда встанет блок", Category.BUILD, false)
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

        add(new Module("mobhp", "ХП мобов", "Полоски над теми, кого видно", Category.PVE, false)
                .slider("range", "Дальность", 8, 32, 2, 20));
        add(new Module("food", "Еда", "И что даст еда в руке", Category.PVE, false));
        add(new Module("marks", "Метки", "N: поставить или убрать", Category.PVE, false)
                .choice("beam", "Луч в мире", 1, "Нет", "Да")
                .choice("color", "Цвет луча", 1, COLOR_NAMES));
        add(new Module("death", "Метка смерти", "Куда идти за вещами", Category.PVE, false));
        add(new Module("warn", "Прочность", "Предупредит заранее", Category.PVE, false)
                .slider("percent", "Порог, %", 5, 50, 5, 15)
                .choice("sound", "Звук", 1, "Нет", "Да"));

        add(new Module("theme", "Вид клиента", "Цвет, плотность, скругление", Category.HUD, false)
                .choice("color", "Цвет", 9, COLOR_NAMES)
                .slider("opacity", "Плотность, %", 50, 100, 5, 95)
                .slider("radius", "Скругление", 0, 10, 1, 6)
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

        add(new Module("binds", "Список включённого", "Что работает и на какой клавише", Category.HUD, false));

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
        add(new Module("aspect", "Растяг экрана", "Как 4:3 и другие", Category.CAMERA, false)
                .slider("ratio", "Соотношение", 1, 2.4, 0.05, 1.45));
        add(new Module("low_fire", "Низкий огонь", "Не закрывает обзор", Category.CAMERA, false)
                .slider("down", "Опустить, %", 10, 60, 5, 30));
        add(new Module("steady", "Ровная камера", "Без покачивания и тряски", Category.CAMERA, false)
                .choice("bob", "Без качания", 1, "Нет", "Да")
                .choice("hurt", "Без тряски", 1, "Нет", "Да"));

        add(new Module("opt_all", "Максимум FPS", "Включает всё сразу", Category.SPEED, false));
        add(new Module("opt_distance", "Меньше чанков", "Дальность прорисовки", Category.SPEED, false)
                .slider("chunks", "Чанков", 2, 16, 1, 6)
                .slider("sim", "Симуляция, чанков", 5, 12, 1, 5));
        add(new Module("opt_graphics", "Проще графика", "Свет, листва, тени, облака", Category.SPEED, false)
                .slider("percent", "Мобы видны, %", 50, 100, 25, 50));
        add(new Module("particles", "Мало частиц", "Сколько показывать", Category.SPEED, false)
                .slider("percent", "Частиц, %", 0, 100, 5, 30));
        add(new Module("opt_vsync", "Без лимита FPS", "Верт. синхронизация выкл.", Category.SPEED, false));
    }

    private static final int GLFW_LAST = 348;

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
            m.key = m.initialKey;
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
        if (index == 9) return 0x8F9CFF;
        if (index < COLORS.length) return COLORS[Math.max(0, index)];
        float hue = (System.currentTimeMillis() % 4000) / 4000f + shift;
        return java.awt.Color.HSBtoRGB(hue - (float) Math.floor(hue), 0.55f, 1f) & 0xFFFFFF;
    }

    public static int rgb(String id) { return rgb(id, 0); }

    private static int mix(int a, int b, float t) {
        int r = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            r |= Math.round(((a >> shift) & 255) * (1 - t) + ((b >> shift) & 255) * t) << shift;
        }
        return r;
    }

    /** Концы перехода для шапок и выделенного: чуть темнее и чуть светлее выбранного цвета. */
    static int deep() { return mix(rgb("theme"), 0x1A2FB8, 0.45f); }

    static int light() { return mix(rgb("theme"), 0x3FD8FF, 0.4f); }

    /** Цвет выделения в меню и на экране. */
    static int accent() { return 0xFF000000 | rgb("theme"); }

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
            apply(root);
            // Настройки от прошлой версии: новый «лунный» цвет вместо прежнего синего.
            if (!root.has("v")) get("theme").settings.get(0).set(9);
        } catch (IOException | RuntimeException e) {
            MyClient.LOG.warn("Настройки не прочитаны, используются обычные", e);
        }
    }

    /** Берёт из JSON только знакомые функции и настройки. */
    static void apply(JsonObject root) {
        for (Module m : ALL.values()) {
            JsonElement e = root.get(m.id);
            if (e == null || !e.isJsonObject()) continue;
            JsonObject o = e.getAsJsonObject();
            if (o.has("key")) m.key = Math.max(0, Math.min(GLFW_LAST, o.get("key").getAsInt()));
            if (o.has("enabled")) m.enabled = o.get("enabled").getAsBoolean();
            for (Module.Setting s : m.settings) if (o.has(s.key)) s.set(o.get(s.key).getAsDouble());
        }
    }

    static JsonObject toJson() {
        JsonObject root = new JsonObject();
        for (Module m : ALL.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled);
            o.addProperty("key", m.key);
            for (Module.Setting s : m.settings) o.addProperty(s.key, s.value);
            root.add(m.id, o);
        }
        root.addProperty("v", 2);
        return root;
    }

    public static void save() {
        JsonObject root = toJson();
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

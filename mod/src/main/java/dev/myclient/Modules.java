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
        add(new Module("air", "Частицы в воздухе", "Летают вокруг вас", Category.EFFECTS, false)
                .choice("kind", "Вид", 0, "Звёздочки", "Снежинки", "Сердечки", "Огоньки")
                .slider("amount", "Количество", 1, 10, 1, 4)
                .choice("color", "Цвет огоньков", 7, COLOR_NAMES));
        add(new Module("jump", "Круги от прыжка", "Светящееся кольцо", Category.EFFECTS, false)
                .choice("color", "Цвет", 7, COLOR_NAMES)
                .slider("size", "Размер", 0.5, 3, 0.25, 1.5));
        add(new Module("ring", "Кольцо у цели", "Кого вы ударили", Category.EFFECTS, false)
                .choice("color", "Цвет", 7, COLOR_NAMES));
        add(new Module("hit", "Частицы ударов", "Вспышка при ударе", Category.EFFECTS, false)
                .choice("kind", "Вид", 0, "Звёздочки", "Крит", "Сердечки")
                .slider("amount", "Количество", 4, 40, 2, 16));
        add(new Module("marker", "Маркер попадания", "Крестик у прицела", Category.EFFECTS, false)
                .choice("color", "Цвет", 0, COLOR_NAMES));
        add(new Module("block", "Подсветка блока", "Куда вы смотрите", Category.EFFECTS, false)
                .choice("color", "Цвет", 7, COLOR_NAMES)
                .slider("fill", "Заливка, %", 0, 80, 5, 25));
        add(new Module("shaders", "Шейдеры", "Тени, вода, свет", Category.EFFECTS, false)
                .choice("pack", "Набор", 1, "Быстрые", "Красивые"));

        add(new Module("swing", "Анимация удара", "Стиль и скорость", Category.PLAYER, false)
                .choice("style", "Стиль", 1, "Обычный", "Рубящий", "Тычок", "Вращение")
                .slider("ticks", "Длительность взмаха", 3, 20, 1, 10));
        add(new Module("hat", "Китайская шляпа", "Видна от 3 лица", Category.PLAYER, false)
                .choice("color", "Цвет", 8, COLOR_NAMES));
        add(new Module("trail", "След за игроком", "Виден от 3 лица", Category.PLAYER, false)
                .choice("color", "Цвет", 7, COLOR_NAMES));

        add(new Module("sky", "Цвет неба", "Любой оттенок", Category.WORLD, false)
                .slider("r", "Красный", 0, 255, 5, 0)
                .slider("g", "Зелёный", 0, 255, 5, 0)
                .slider("b", "Синий", 0, 255, 5, 0)
                .choice("stars", "Звёзды на небе", 1, "Нет", "Да"));
        add(new Module("time", "Своё время суток", "Только на экране", Category.WORLD, false)
                .slider("hour", "Час", 0, 23, 1, 18));
        add(new Module("no_fog", "Убрать туман", "Даль видно чётко", Category.WORLD, false));
        add(new Module("light", "Яркость", "Видно в темноте", Category.WORLD, true));

        add(new Module("watermark", "Водяной знак", "FPS, пинг, время", Category.HUD, false));
        add(new Module("modules", "Список функций", "Что включено", Category.HUD, false));
        add(new Module("target", "Цель", "Здоровье и броня", Category.HUD, false));
        add(new Module("keys", "Клавиши", "WASD и мышь", Category.HUD, false));
        add(new Module("armor", "Броня", "Прочность", Category.HUD, false));
        add(new Module("potions", "Эффекты зелий", "Список и время", Category.HUD, false));
        add(new Module("coords", "Координаты", "Где вы", Category.HUD, false));
        add(new Module("crosshair", "Свой прицел", "Живой, плавный", Category.HUD, false)
                .choice("color", "Цвет", 0, COLOR_NAMES)
                .slider("size", "Длина", 2, 10, 1, 4)
                .slider("gap", "Зазор", 0, 8, 1, 2)
                .choice("dot", "Точка в центре", 1, "Нет", "Да"));

        add(new Module("fov", "Угол обзора", "Свой FOV", Category.CAMERA, false)
                .slider("value", "Угол обзора", 30, 130, 1, 90));
        add(new Module("zoom", "Приближение", "Держите клавишу C", Category.CAMERA, false)
                .slider("power", "Во сколько раз", 2, 8, 0.5, 4));
        add(new Module("aspect", "Растянутый экран", "Шире модели", Category.CAMERA, false)
                .slider("stretch", "Растяжение", 1, 1.8, 0.05, 1.3));
        add(new Module("no_bob", "Без покачивания", "Ровная камера", Category.CAMERA, false));
        add(new Module("no_hurt", "Без тряски", "При получении урона", Category.CAMERA, false));
        add(new Module("third", "Дальность камеры", "Вид от третьего лица", Category.CAMERA, false)
                .slider("distance", "Расстояние", 2, 16, 0.5, 6));

        add(new Module("opt_all", "Максимум FPS", "Включает всё сразу", Category.SPEED, false));
        add(new Module("opt_distance", "Меньше чанков", "Дальность прорисовки", Category.SPEED, false)
                .slider("chunks", "Чанков", 2, 16, 1, 6));
        add(new Module("opt_sim", "Меньше симуляции", "Дальняя жизнь мира", Category.SPEED, false));
        add(new Module("opt_entities", "Ближние существа", "Дальних не видно", Category.SPEED, false)
                .slider("percent", "Дальность, %", 50, 100, 25, 50));
        add(new Module("opt_shadows", "Без теней существ", "Меньше нагрузка", Category.SPEED, false));
        add(new Module("opt_clouds", "Без облаков", "Меньше нагрузка", Category.SPEED, false));
        add(new Module("particles", "Мало частиц", "Сколько показывать", Category.SPEED, false)
                .slider("percent", "Частиц, %", 0, 100, 5, 30));
        add(new Module("opt_light", "Простой свет", "Без мягких теней", Category.SPEED, false));
        add(new Module("opt_biome", "Резкие биомы", "Без смешивания цветов", Category.SPEED, false));
        add(new Module("opt_leaves", "Простая листва", "Сплошные листья", Category.SPEED, false));
        add(new Module("opt_transparency", "Простая прозрачность", "Вода и стекло проще", Category.SPEED, false));
        add(new Module("opt_vsync", "Без лимита кадров", "Верт. синхронизация выкл.", Category.SPEED, false));
        add(new Module("opt_blur", "Без размытия", "Панели без стекла", Category.SPEED, false));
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

    /** Переливы от голубого к синему для списка функций. */
    static int gradient(int row) {
        float t = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 500.0 - row * 0.5));
        int r = (int) (0x2C + (0x8F - 0x2C) * t), g = (int) (0x6A + (0xD0 - 0x6A) * t);
        return (r << 16) | (g << 8) | 0xFF;
    }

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

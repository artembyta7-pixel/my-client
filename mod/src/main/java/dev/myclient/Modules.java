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
    public static final String[] COLOR_NAMES = {"Фиолетовый", "Голубой", "Зелёный", "Жёлтый", "Красный", "Белый"};
    private static final int[] COLORS = {0x9B7BFF, 0x4FD6FF, 0x5CF08A, 0xFFD84F, 0xFF5C6C, 0xFFFFFF};

    static {
        add(new Module("esp_players", "ESP игроков", "Контур игроков сквозь стены", Category.ENTITIES, true)
                .choice("color", "Цвет", 0, COLOR_NAMES));
        add(new Module("esp_mobs", "ESP мобов", "Контур мобов сквозь стены", Category.ENTITIES, true)
                .choice("color", "Цвет", 4, COLOR_NAMES)
                .choice("who", "Кого подсвечивать", 0, "Всех", "Только врагов"));
        add(new Module("esp_items", "ESP предметов", "Контур лежащих предметов", Category.ENTITIES, true)
                .choice("color", "Цвет", 3, COLOR_NAMES));
        add(new Module("names", "Никнеймы", "Имена над всеми существами", Category.ENTITIES, true));
        add(new Module("target", "Индикатор здоровья", "Здоровье и броня того, на кого смотришь", Category.ENTITIES, false));

        add(new Module("fov", "Настройки FOV", "Свой угол обзора", Category.CAMERA, false)
                .slider("value", "Угол обзора", 30, 130, 1, 90));
        add(new Module("zoom", "Приближение", "Держите клавишу C", Category.CAMERA, false)
                .slider("power", "Во сколько раз", 2, 8, 0.5, 4));
        add(new Module("no_bob", "Без покачивания", "Камера не трясётся при ходьбе", Category.CAMERA, false));
        add(new Module("no_hurt", "Без тряски от урона", "Камера не наклоняется при ударе", Category.CAMERA, false));
        add(new Module("third", "Дальность камеры", "Расстояние в виде от третьего лица", Category.CAMERA, false)
                .slider("distance", "Расстояние", 2, 16, 0.5, 6));

        add(new Module("time", "Настройки неба", "Своё время суток (видно только вам)", Category.WORLD, false)
                .choice("when", "Время", 1, "Утро", "День", "Вечер", "Ночь"));
        add(new Module("weather", "Настройки погоды", "Своя погода (видно только вам)", Category.WORLD, false)
                .choice("kind", "Погода", 0, "Ясно", "Дождь", "Гроза"));
        add(new Module("fog", "Настройки тумана", "Дальность тумана, в том числе в воде", Category.WORLD, false)
                .slider("distance", "Дальность, раз", 0.25, 5, 0.25, 3));
        add(new Module("light", "Настройки освещения", "Всё видно в темноте", Category.WORLD, true));
        add(new Module("particles", "Настройки частиц", "Сколько частиц показывать", Category.WORLD, false)
                .slider("percent", "Частиц, %", 0, 100, 5, 30));

        add(new Module("hands", "Настройки рук", "Положение и размер руки с предметом", Category.HANDS, false)
                .slider("x", "Вбок", -1, 1, 0.05, 0)
                .slider("y", "Вверх", -1, 1, 0.05, 0)
                .slider("z", "Вперёд", -1, 1, 0.05, 0)
                .slider("scale", "Размер", 0.3, 1.5, 0.05, 0.8));
        add(new Module("swing", "Настройки анимаций", "Скорость взмаха руки", Category.HANDS, false)
                .slider("ticks", "Длительность взмаха", 3, 20, 1, 12));

        add(new Module("fps", "Счётчик кадров", "FPS в левом верхнем углу", Category.HUD, false));
        add(new Module("coords", "Координаты", "Где вы и куда смотрите", Category.HUD, false));
        add(new Module("armor", "Индикатор брони", "Прочность надетой брони", Category.HUD, false));

        add(new Module("accent", "Цвет меню", "Переливающийся цвет меню", Category.CLIENT, false)
                .choice("color", "Основной цвет", 0, COLOR_NAMES));
    }

    private Modules() {}

    private static void add(Module m) { ALL.put(m.id, m); }

    public static Iterable<Module> all() { return ALL.values(); }

    public static Module get(String id) { return ALL.get(id); }

    /** Включена ли функция и можно ли ей работать прямо сейчас. */
    public static boolean on(String id) {
        Module m = ALL.get(id);
        return m.enabled && (!m.singleOnly || MinecraftClient.getInstance().isInSingleplayer());
    }

    public static double num(String id, String key) { return ALL.get(id).num(key); }

    public static int color(int index) { return COLORS[Math.floorMod(index, COLORS.length)]; }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("myclient.json"); }

    public static void load() {
        try {
            if (!Files.exists(file())) return;
            JsonObject root = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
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

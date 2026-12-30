package dev.myclient;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.myclient.Module.Category;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

/** Все функции клиента и их настройки. Вид самого клиента один: чёрное стекло. */
public final class Modules {
    private static final Map<String, Module> ALL = new LinkedHashMap<>();
    /** Цвета подсветки. Последний — радужный. */
    public static final String[] COLOR_NAMES = {"Белый", "Голубой", "Синий", "Фиолетовый", "Розовый", "Красный", "Оранжевый", "Жёлтый", "Зелёный", "Радуга"};
    private static final int[] COLORS = {0xFFFFFF, 0x35D6FF, 0x2E6BFF, 0x9B4DFF, 0xFF4FC3, 0xFF2D46, 0xFF8A1F, 0xFFE11F, 0x21E66B};

    static {
        add(new Module("tracking", "Player Tracking", "Нимб и ромбы у того, на кого навёлся", Category.PVP)
                .choice("who", "На ком", 1, "Только игроки", "Игроки и мобы")
                .slider("count", "Ромбов", 3, 10, 1, 5)
                .slider("speed", "Скорость", 0, 3, 0.5, 1)
                .slider("range", "Дальность", 4, 32, 2, 20));
        add(new Module("kill", "Kill Effect", "Убитый взлетает и рассыпается", Category.PVP));
        add(new Module("swap", "Auto Swap", "По клавише во вторую руку", Category.PVP)
                .choice("mode", "Пара", 1, "Тотем - Тотем", "Сфера - Тотем", "Сфера - Сфера")
                .bind(org.lwjgl.glfw.GLFW.GLFW_KEY_G));
        add(new Module("hitsound", "Hit Sound", "Свой звук попадания", Category.PVP)
                .choice("sound", "Звук", 0, "Щелчок", "Колокол", "Опыт", "Аметист", "Металл", "Стекло", "Пузырь", "Кость", "Дерево", "Динь")
                .slider("volume", "Громкость, %", 10, 100, 10, 70)
                .slider("pitch", "Высота", 0.5, 2, 0.1, 1.2)
                .choice("who", "По кому", 1, "Только игроки", "Игроки и мобы"));
        add(new Module("inventory", "Inventory HUD", "Инвентарь прямо на экране", Category.PVP));
        add(new Module("potions", "Potion HUD", "Зелья: значок, название, время", Category.PVP));
        add(new Module("esp", "Player & Mob ESP", "Подсветка тех, кого видно", Category.PVP)
                .choice("players", "Игроки", 1, "Нет", "Да")
                .choice("playerColor", "Цвет игроков", 5, COLOR_NAMES)
                .choice("mobs", "Мобы", 1, "Нет", "Да")
                .choice("mobColor", "Цвет мобов", 1, COLOR_NAMES));
        add(new Module("sword", "Custom Sword", "Каталог мечей: ПКМ", Category.PVP));

        add(new Module("overlay", "Block Overlay", "Рамка блока, на который смотришь", Category.PVE)
                .choice("color", "Цвет рамки", 0, COLOR_NAMES)
                .slider("line", "Толщина", 1, 6, 0.5, 3));
        add(new Module("preview", "Block Preview", "Куда и как встанет блок из руки", Category.PVE));
    }

    private Modules() {}

    private static void add(Module m) { ALL.put(m.id, m); }

    public static Iterable<Module> all() { return ALL.values(); }

    public static Module get(String id) { return ALL.get(id); }

    public static boolean on(String id) { return ALL.get(id).enabled; }

    public static double num(String id, String key) { return ALL.get(id).num(key); }

    /** Цвет по номеру из списка. shift сдвигает радугу вдоль фигуры. */
    public static int color(int index, float shift) {
        if (index < COLORS.length) return COLORS[Math.max(0, index)];
        float hue = (System.currentTimeMillis() % 3000) / 3000f + shift;
        return java.awt.Color.HSBtoRGB(hue - (float) Math.floor(hue), 0.85f, 1f) & 0xFFFFFF;
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("moonvisuals.json"); }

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
            if (root.has("skin")) Swords.chosen = root.get("skin").getAsInt();
            for (Module m : ALL.values()) {
                JsonElement e = root.get(m.id);
                if (e == null || !e.isJsonObject()) continue;
                JsonObject o = e.getAsJsonObject();
                if (o.has("key")) m.key = Math.max(0, Math.min(348, o.get("key").getAsInt()));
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
            o.addProperty("key", m.key);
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
        root.addProperty("skin", Swords.chosen);
        try {
            Files.createDirectories(file().getParent());
            Path tmp = file().resolveSibling("moonvisuals.json.tmp");
            Files.writeString(tmp, root.toString());
            Files.move(tmp, file(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            MyClient.LOG.warn("Настройки не сохранены", e);
        }
    }
}

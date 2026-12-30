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

/** Все функции клиента и их настройки. Вид один: чёрное стекло и белый неон. */
public final class Modules {
    private static final Map<String, Module> ALL = new LinkedHashMap<>();
    static {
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

        add(new Module("overlay", "Block Overlay", "Неоновая рамка блока", Category.PVE)
                .slider("line", "Толщина", 1, 6, 0.5, 3));
        add(new Module("preview", "Block Preview", "Куда и как встанет блок", Category.PVE));
        add(new Module("targethud", "Здоровье цели", "Имя и здоровье того, на кого смотришь", Category.PVE));
        add(new Module("durability", "Прочность", "Броня и предмет в руке", Category.PVE));
        add(new Module("spawn", "Тёмные места", "Где могут появиться мобы", Category.PVE)
                .slider("radius", "Радиус", 4, 16, 1, 8));

        add(new Module("sky", "Небо", "Пять своих небес", Category.VISUAL)
                .choice("type", "Небо", 0, "Аврора", "Закат", "Звёздная ночь", "Космос", "Белая луна"));
        add(new Module("particles", "Частицы", "Белые искры в воздухе", Category.VISUAL));
        add(new Module("hat", "Китайская шляпа", "Белая неоновая", Category.VISUAL));
        add(new Module("tracking", "Неоновые ромбы", "Нимб и ромбы у цели", Category.VISUAL));
        add(new Module("esp", "ESP", "Обводка по телу, только видимых", Category.VISUAL)
                .choice("players", "Игроки", 1, "Нет", "Да")
                .choice("mobs", "Мобы", 1, "Нет", "Да"));
        add(new Module("kill", "Kill Effect", "Убитый взлетает и распадается", Category.VISUAL));
        add(new Module("sparks", "Искры удара", "Белый всплеск при ударе", Category.VISUAL));
        add(new Module("rings", "Кольца прыжка", "Неоновый круг под ногами", Category.VISUAL));
        add(new Module("trail", "Шлейф", "Белый след за тобой", Category.VISUAL));
        add(new Module("sword", "Мечи", "Свой меч для каждого материала", Category.VISUAL));
        add(new Module("armor", "Наборы брони", "Своя броня для каждого материала", Category.VISUAL));

        add(new Module("fps", "Буст FPS", "Лёгкие настройки игры, потом вернёт", Category.OPT));
        add(new Module("calm", "Спокойный экран", "Без тряски и искажений", Category.OPT));
        add(new Module("graphics", "Графика", "Шейдеры: свет, тени, отражения", Category.OPT));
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
            if (root.has("swords")) read(root.getAsJsonObject("swords"), Swords.CHOSEN);
            if (root.has("armor")) read(root.getAsJsonObject("armor"), Armor.CHOSEN);
            if (root.has("backup")) for (var e : root.getAsJsonObject("backup").entrySet()) {
                Tweaks.BACKUP.put(e.getKey(), e.getValue().getAsString());
            }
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

    private static void read(JsonObject from, Map<String, Integer> to) {
        for (var e : from.entrySet()) to.put(e.getKey(), e.getValue().getAsInt());
    }

    private static JsonObject write(Map<String, Integer> from) {
        JsonObject o = new JsonObject();
        from.forEach(o::addProperty);
        return o;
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
        root.add("swords", write(Swords.CHOSEN));
        root.add("armor", write(Armor.CHOSEN));
        JsonObject backup = new JsonObject();
        Tweaks.BACKUP.forEach(backup::addProperty);
        root.add("backup", backup);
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

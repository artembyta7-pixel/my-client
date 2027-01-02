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
        add(new Module("sky", "Небо", "Пять своих небес", Category.VISUAL)
                .choice("type", "Небо", 0, "Аврора", "Закат", "Звёздная ночь", "Космос", "Белая луна"));
        add(new Module("bright", "Full Bright", "Видно в темноте", Category.VISUAL));
        add(new Module("particles", "Particles", "Белые полумесяцы в воздухе", Category.VISUAL));
        add(new Module("hat", "China Hat", "Белая неоновая", Category.VISUAL));
        add(new Module("tracking", "Target ESP", "Нимб и ромбы у цели", Category.VISUAL));
        add(new Module("esp", "ESP", "Обводка по телу, только видимых", Category.VISUAL)
                .choice("players", "Игроки", 1, "Нет", "Да")
                .choice("mobs", "Мобы", 1, "Нет", "Да"));
        add(new Module("kill", "Kill Effect", "Убитый взлетает и распадается", Category.VISUAL));
        add(new Module("sparks", "Hit Particles", "Белый всплеск при ударе", Category.VISUAL));
        add(new Module("hitbubble", "Hit Bubble", "Круг в точке удара", Category.VISUAL));
        add(new Module("hitcolor", "Hit Color", "Цвет вспышки при ударе", Category.VISUAL)
                .choice("color", "Цвет", 0, "Белый", "Синий", "Фиолетовый", "Жёлтый"));
        add(new Module("rings", "Jump Circles", "Неоновый круг под ногами", Category.VISUAL));
        add(new Module("trail", "Trails", "Белый след за тобой", Category.VISUAL));
        add(new Module("nimbus", "Nimbus", "Нимб над головой, по F5", Category.VISUAL));
        add(new Module("aura", "Aura", "Кольца вокруг тебя, по F5", Category.VISUAL));
        add(new Module("wings", "Крылья", "Белые неоновые, по F5", Category.VISUAL));
        add(new Module("overlay", "Block Overlay", "Неоновая рамка блока", Category.VISUAL)
                .slider("line", "Толщина", 1, 6, 0.5, 3));
        add(new Module("crosshair", "Crosshair", "Свой белый прицел", Category.VISUAL)
                .choice("style", "Вид", 0, "Крест", "Точка", "Кольцо")
                .slider("size", "Размер", 2, 8, 1, 4));
        add(new Module("hand", "Custom Hand", "Положение и размер в руке", Category.VISUAL)
                .slider("x", "Вбок", -0.6, 0.6, 0.1, 0.1)
                .slider("y", "Вверх", -0.6, 0.6, 0.1, -0.1)
                .slider("z", "Дальше", -0.6, 0.6, 0.1, -0.2)
                .slider("size", "Размер", 0.4, 1.5, 0.1, 0.8));
        add(new Module("animations", "Animations", "Скорость взмаха руки", Category.VISUAL)
                .slider("ticks", "Длина взмаха", 6, 20, 1, 12));
        add(new Module("aspect", "Aspect Ratio", "Растягивает картинку", Category.VISUAL)
                .slider("width", "Ширина, %", 100, 160, 5, 130));
        add(new Module("time", "Time Changer", "Видишь только ты", Category.VISUAL)
                .choice("type", "Время", 1, "День", "Закат", "Ночь", "Рассвет"));
        add(new Module("nofog", "No Fog", "Чистая даль на воздухе", Category.VISUAL));
        add(new Module("hurtcam", "No Hurt Cam", "Камера не дёргается от удара", Category.VISUAL));
        add(new Module("lowfire", "Low Fire", "Огонь не закрывает экран", Category.VISUAL));
        add(new Module("scope", "Scope Overlay", "Труба без чёрной рамки", Category.VISUAL));
        add(new Module("nametag", "Self Name Tag", "Твой ник над головой по F5", Category.VISUAL));

        add(new Module("watermark", "Watermark", "Moon Visuals и твой ник", Category.HUD));
        add(new Module("binds", "Hot Keys", "Что сейчас включено", Category.HUD));
        add(new Module("targethud", "Target HUD", "Имя и здоровье того, на кого смотришь", Category.HUD));
        add(new Module("durability", "Armor HUD", "Броня и предмет в руке", Category.HUD));
        add(new Module("potions", "Potion HUD", "Зелья: значок, название, время", Category.HUD));
        add(new Module("inventory", "Inventory HUD", "Инвентарь прямо на экране", Category.HUD));
        add(new Module("cooldowns", "Cooldowns HUD", "Что сейчас перезаряжается", Category.HUD));
        add(new Module("coords", "Position", "Где ты и куда смотришь", Category.HUD));
        add(new Module("keys", "Keystrokes", "WASD, мышь и клики в секунду", Category.HUD));
        add(new Module("saturation", "Saturation HUD", "Еда и скрытое насыщение", Category.HUD));
        add(new Module("totems", "Totem Tracker", "Сколько тотемов осталось", Category.HUD));
        add(new Module("pickups", "Item Pickup Logger", "Что только что подобрал", Category.HUD));
        add(new Module("damage", "Damage Particles", "Сколько снял ударом", Category.HUD));
        add(new Module("ping", "Ping", "Задержка и часы", Category.HUD));
        add(new Module("notify", "Notifications", "Пишет, что включил и выключил", Category.HUD));

        add(new Module("swap", "Auto Swap", "По клавише во вторую руку", Category.UTIL)
                .choice("mode", "Пара", 1, "Тотем - Тотем", "Сфера - Тотем", "Сфера - Сфера")
                .bind(org.lwjgl.glfw.GLFW.GLFW_KEY_G));
        add(new Module("hitsound", "Hit Sound", "Свой звук попадания", Category.UTIL)
                .choice("sound", "Звук", 0, "Щелчок", "Колокол", "Опыт", "Аметист", "Металл", "Стекло", "Пузырь", "Кость", "Дерево", "Динь")
                .slider("volume", "Громкость, %", 10, 100, 10, 70)
                .slider("pitch", "Высота", 0.5, 2, 0.1, 1.2)
                .choice("who", "По кому", 1, "Только игроки", "Игроки и мобы"));
        add(new Module("preview", "Block Preview", "Куда и как встанет блок", Category.UTIL));
        add(new Module("zoom", "Zoom", "Приближает, пока держишь C", Category.UTIL)
                .slider("power", "Во сколько раз", 2, 8, 1, 4)
                .bind(org.lwjgl.glfw.GLFW.GLFW_KEY_C));
        add(new Module("highlighter", "Item Highlighter", "Тотемы, яблоки и жемчуг видны в инвентаре", Category.UTIL));
        add(new Module("shulker", "Шалкер превью", "Что внутри, при наведении", Category.UTIL));
        add(new Module("lockslot", "Lock Slot", "Q не выбрасывает из этого слота", Category.UTIL)
                .slider("slot", "Слот", 1, 9, 1, 1));
        add(new Module("streamer", "Стример мод", "Прячет координаты, ник и таблицу", Category.UTIL));
        add(new Module("respawn", "AutoRespawn", "Возрождает через секунду", Category.UTIL));

        add(new Module("fps", "Буст FPS", "Лёгкие настройки игры, потом вернёт", Category.OPT));
        add(new Module("calm", "Спокойный экран", "Без тряски и искажений", Category.OPT));
        add(new Module("graphics", "Графика", "Complementary: вода и отражения", Category.OPT)
                .choice("quality", "Качество", 0, "Быстро", "Средне", "Красиво")
                .choice("blocks", "Блоки", 1, "Обычные", "Зеркальные"));
        add(new Module("fps_hud", "Показ FPS", "Кадры в секунду на экране", Category.OPT));

        // Лишнее для ПвП убрано из меню и не включается.
        for (String id : new String[]{"sky", "bright", "particles", "hat", "rings", "trail", "nimbus", "aura", "wings", "overlay",
                "aspect", "time", "nofog", "hurtcam", "lowfire", "scope", "nametag", "watermark", "binds", "coords",
                "saturation", "pickups", "damage", "ping", "notify", "preview", "highlighter", "shulker", "lockslot",
                "streamer", "respawn"}) {
            ALL.get(id).hidden = true;
        }
    }

    /** Идёт запись options.txt: яркость в это время настоящая. */
    public static boolean savingOptions;

    private Modules() {}

    private static void add(Module m) { ALL.put(m.id, m); }

    public static Iterable<Module> all() { return ALL.values(); }

    public static Module get(String id) { return ALL.get(id); }

    public static boolean on(String id) { return ALL.get(id).enabled; }

    public static double num(String id, String key) { return ALL.get(id).num(key); }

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
            if (root.has("backup")) for (var e : root.getAsJsonObject("backup").entrySet()) {
                Tweaks.BACKUP.put(e.getKey(), e.getValue().getAsString());
            }
            for (Module m : ALL.values()) {
                JsonElement e = root.get(m.id);
                if (m.hidden || e == null || !e.isJsonObject()) continue;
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

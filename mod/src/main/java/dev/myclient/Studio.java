package dev.myclient;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Свои скины предметов: хранятся как маленький набор ресурсов, который игра подхватывает на ходу. */
public final class Studio {
    static final String PACK = "moon-studio";

    /** Картинка, которую можно перерисовать: файл, название, вкладка и размер. */
    record Item(String id, String name, int group, int w, int h) {
        /** Путь внутри ресурсов игры. */
        String path() {
            if (id.endsWith("_layer")) return "textures/entity/equipment/humanoid/" + id.replace("_layer", "") + ".png";
            if (id.endsWith("_legs")) return "textures/entity/equipment/humanoid_leggings/" + id.replace("_legs", "") + ".png";
            return "textures/item/" + id + ".png";
        }
    }

    static final String[] GROUPS = {"Мечи", "Броня", "Инструменты", "Разное"};
    static final String[] MATERIALS = {"diamond", "netherite"};
    static final Item[] ITEMS = items();

    private static Item[] items() {
        List<Item> all = new ArrayList<>();
        String[][] swords = {{"diamond", "Алмазный"}, {"netherite", "Незеритовый"}, {"iron", "Железный"},
                {"golden", "Золотой"}, {"stone", "Каменный"}};
        for (String[] m : swords) all.add(new Item(m[0] + "_sword", m[1] + " меч", 0, 16, 16));
        for (String m : MATERIALS) {
            all.add(new Item(m + "_layer", "На теле: верх", 1, 64, 32));
            all.add(new Item(m + "_legs", "На теле: ноги", 1, 64, 32));
            all.add(new Item(m + "_helmet", "Значок шлема", 1, 16, 16));
            all.add(new Item(m + "_chestplate", "Значок груди", 1, 16, 16));
            all.add(new Item(m + "_leggings", "Значок поножей", 1, 16, 16));
            all.add(new Item(m + "_boots", "Значок ботинок", 1, 16, 16));
        }
        all.add(new Item("diamond_axe", "Алмазный топор", 2, 16, 16));
        all.add(new Item("netherite_axe", "Незеритовый топор", 2, 16, 16));
        all.add(new Item("diamond_pickaxe", "Алмазная кирка", 2, 16, 16));
        all.add(new Item("netherite_pickaxe", "Незеритовая кирка", 2, 16, 16));
        all.add(new Item("totem_of_undying", "Тотем", 3, 16, 16));
        all.add(new Item("golden_apple", "Золотое яблоко", 3, 16, 16));
        all.add(new Item("ender_pearl", "Жемчуг края", 3, 16, 16));
        return all.toArray(new Item[0]);
    }

    static Item item(String id) {
        for (Item i : ITEMS) if (i.id.equals(id)) return i;
        return null;
    }

    /** Готовые раскраски: название, цвет кружка, оттенок, насыщенность, яркость. */
    record Preset(String name, int swatch, float hue, float saturation, float light) {}

    static final Preset[] PRESETS = {
            new Preset("Рубин", 0xFFE5384F, 0.98f, 0.85f, 1f), new Preset("Сапфир", 0xFF3D7BFF, 0.61f, 0.8f, 1.05f),
            new Preset("Аметист", 0xFFA65CFF, 0.75f, 0.7f, 1f), new Preset("Изумруд", 0xFF2FD07A, 0.39f, 0.8f, 1f),
            new Preset("Золото", 0xFFFFC53D, 0.12f, 0.85f, 1.1f), new Preset("Розовый", 0xFFFF6FC0, 0.91f, 0.6f, 1.1f),
            new Preset("Обсидиан", 0xFF3A3550, 0.72f, 0.3f, 0.45f), new Preset("Лёд", 0xFFCDEFFF, 0.55f, 0.18f, 1.25f)};

    /** Сохранённые скины: имя картинки и её цвета. */
    private static final Map<String, int[]> SKINS = new LinkedHashMap<>();
    private static boolean loaded;

    private Studio() {}

    private static Path folder() { return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("moon-skins"); }

    private static int[] read(InputStream in, Item item) throws IOException {
        try (in; NativeImage image = NativeImage.read(in)) {
            int[] pixels = new int[item.w * item.h];
            for (int y = 0; y < item.h; y++) {
                for (int x = 0; x < item.w; x++) {
                    pixels[y * item.w + x] = image.getColorArgb(x * image.getWidth() / item.w, y * image.getHeight() / item.h);
                }
            }
            return pixels;
        }
    }

    private static void write(int[] pixels, Item item, Path file) throws IOException {
        Files.createDirectories(file.getParent());
        try (NativeImage image = new NativeImage(item.w, item.h, true)) {
            for (int i = 0; i < pixels.length; i++) image.setColorArgb(i % item.w, i / item.w, pixels[i]);
            image.writeTo(file);
        }
    }

    /** Обычная картинка игры, без наших и чужих наборов. */
    static int[] original(String item) {
        Item info = item(item);
        try {
            var source = MinecraftClient.getInstance().getDefaultResourcePack().open(ResourceType.CLIENT_RESOURCES,
                    Identifier.ofVanilla(info.path()));
            return read(source.get(), info);
        } catch (IOException | RuntimeException e) {
            MyClient.LOG.warn("Не прочитана картинка {}", item, e);
            return new int[info.w * info.h];
        }
    }

    private static Map<String, int[]> skins() {
        if (loaded) return SKINS;
        loaded = true;
        for (Item item : ITEMS) {
            Path file = folder().resolve(item.id + ".png");
            if (!Files.exists(file)) continue;
            try {
                SKINS.put(item.id, read(Files.newInputStream(file), item));
            } catch (IOException | RuntimeException e) {
                MyClient.LOG.warn("Скин {} не прочитан", item.id, e);
            }
        }
        return SKINS;
    }

    /** То, что сейчас надето: свой скин или обычная картинка. */
    static int[] current(String item) {
        int[] skin = skins().get(item);
        return skin != null ? skin.clone() : original(item);
    }

    static boolean custom(String item) { return skins().containsKey(item); }

    /** Раскраска поверх картинки: тени остаются, обводка и деревянная рукоять не меняются. */
    static int[] recolor(String item, int[] base, Preset p) {
        int[] pixels = base.clone();
        boolean tool = item.endsWith("_sword") || item.endsWith("_axe") || item.endsWith("_pickaxe");
        boolean armor = item(item).group == 1;
        float[] hsb = new float[3];
        for (int i = 0; i < pixels.length; i++) {
            int c = pixels[i];
            if ((c >>> 24) == 0) continue;
            Color.RGBtoHSB((c >> 16) & 255, (c >> 8) & 255, c & 255, hsb);
            boolean wood = tool && hsb[0] > 0.04f && hsb[0] < 0.14f && hsb[1] > 0.45f;
            boolean outline = !armor && hsb[2] < 0.22f;
            if (wood || outline) continue;
            // Незеритовая броня почти чёрная: без подсветки цвет на ней не виден.
            float value = armor ? 0.2f + hsb[2] * 0.85f : hsb[2];
            float brightness = Math.min(1f, value * p.light);
            float saturation = hsb[2] > 0.93f ? p.saturation * 0.45f : p.saturation;
            pixels[i] = (c & 0xFF000000) | (Color.HSBtoRGB(p.hue, saturation, brightness) & 0xFFFFFF);
        }
        return pixels;
    }

    /** Надевает скин (null — вернуть обычный) и просит игру перечитать картинки. */
    static void wear(String item, int[] pixels) {
        Map<String, int[]> one = new LinkedHashMap<>();
        one.put(item, pixels);
        wear(one);
    }

    /** Несколько картинок сразу, чтобы игра перечитывала ресурсы один раз. */
    static void wear(Map<String, int[]> set) {
        try {
            for (var entry : set.entrySet()) {
                String item = entry.getKey();
                int[] pixels = entry.getValue();
                if (pixels == null || Arrays.equals(pixels, original(item))) skins().remove(item);
                else skins().put(item, pixels.clone());
                Path file = folder().resolve(item + ".png");
                if (skins().containsKey(item)) write(pixels, item(item), file);
                else Files.deleteIfExists(file);
            }
            apply();
        } catch (IOException e) {
            MyClient.LOG.warn("Скин не сохранён", e);
        }
    }

    private static void apply() throws IOException {
        MinecraftClient client = MinecraftClient.getInstance();
        Path pack = client.getResourcePackDir().resolve(PACK);
        Files.createDirectories(pack);
        Files.writeString(pack.resolve("pack.mcmeta"),
                "{\"pack\":{\"description\":\"Moon Visuals\",\"pack_format\":75,\"min_format\":75,\"max_format\":75}}");
        for (Item item : ITEMS) {
            Path file = pack.resolve("assets/minecraft/" + item.path());
            int[] skin = skins().get(item.id);
            if (skin != null) write(skin, item, file);
            else Files.deleteIfExists(file);
        }
        var manager = client.getResourcePackManager();
        manager.scanPacks();
        manager.enable("file/" + PACK);
        if (!client.options.resourcePacks.contains("file/" + PACK)) client.options.resourcePacks.add("file/" + PACK);
        client.options.write();
        client.reloadResources();
    }

    /** Код с настройками и скинами, чтобы отправить другу. */
    static String export() {
        JsonObject root = new JsonObject();
        root.add("m", Modules.toJson());
        JsonObject textures = new JsonObject();
        skins().forEach((item, pixels) -> {
            JsonArray a = new JsonArray();
            for (int c : pixels) a.add(c);
            textures.add(item, a);
        });
        root.add("t", textures);
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (GZIPOutputStream zip = new GZIPOutputStream(bytes)) {
                zip.write(root.toString().getBytes(StandardCharsets.UTF_8));
            }
            return "MOON1:" + Base64.getEncoder().encodeToString(bytes.toByteArray());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Код чужой, поэтому берём из него только знакомое: настройки в своих пределах и картинки нужного размера. */
    static boolean load(String code) {
        code = code == null ? "" : code.trim();
        if (!code.startsWith("MOON1:") || code.length() > 300_000) return false;
        try (var zip = new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(code.substring(6))))) {
            byte[] bytes = zip.readNBytes(900_000);
            if (bytes.length >= 900_000) return false;
            JsonObject root = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, int[]> textures = new LinkedHashMap<>();
            for (var entry : root.getAsJsonObject("t").entrySet()) {
                JsonArray a = entry.getValue().getAsJsonArray();
                Item info = item(entry.getKey());
                if (info == null || a.size() != info.w * info.h) continue;
                int[] pixels = new int[a.size()];
                for (int i = 0; i < pixels.length; i++) pixels[i] = a.get(i).getAsInt();
                textures.put(entry.getKey(), pixels);
            }
            Modules.apply(root.getAsJsonObject("m"));
            Modules.save();
            boolean changed = !textures.isEmpty() || !skins().isEmpty();
            skins().clear();
            skins().putAll(textures);
            for (Item item : ITEMS) {
                Path file = folder().resolve(item.id + ".png");
                if (textures.containsKey(item.id)) write(textures.get(item.id), item, file);
                else Files.deleteIfExists(file);
            }
            if (changed) apply();
            return true;
        } catch (IOException | RuntimeException e) {
            MyClient.LOG.warn("Код не подошёл", e);
            return false;
        }
    }
}

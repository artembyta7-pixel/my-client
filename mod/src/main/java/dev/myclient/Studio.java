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
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Свои скины предметов: хранятся как маленький набор ресурсов, который игра подхватывает на ходу. */
public final class Studio {
    static final int SIZE = 16;
    static final String PACK = "moon-studio";

    /** Что можно перерисовать: имя картинки в игре и название. */
    static final String[][] ITEMS = {
            {"diamond_sword", "Алмазный меч"}, {"netherite_sword", "Незеритовый меч"}, {"iron_sword", "Железный меч"},
            {"diamond_axe", "Алмазный топор"}, {"netherite_axe", "Незеритовый топор"},
            {"diamond_pickaxe", "Алмазная кирка"}, {"netherite_pickaxe", "Незеритовая кирка"},
            {"totem_of_undying", "Тотем"}, {"golden_apple", "Золотое яблоко"}, {"ender_pearl", "Жемчуг края"}};

    /** Готовые раскраски: название, цвет кружка, оттенок, насыщенность, яркость. */
    record Preset(String name, int swatch, float hue, float saturation, float light) {}

    static final Preset[] PRESETS = {
            new Preset("Рубин", 0xFFE5384F, 0.98f, 0.85f, 1f), new Preset("Сапфир", 0xFF3D7BFF, 0.61f, 0.8f, 1.05f),
            new Preset("Аметист", 0xFFA65CFF, 0.75f, 0.7f, 1f), new Preset("Изумруд", 0xFF2FD07A, 0.39f, 0.8f, 1f),
            new Preset("Золото", 0xFFFFC53D, 0.12f, 0.85f, 1.1f), new Preset("Розовый", 0xFFFF6FC0, 0.91f, 0.6f, 1.1f),
            new Preset("Обсидиан", 0xFF3A3550, 0.72f, 0.3f, 0.45f), new Preset("Лёд", 0xFFCDEFFF, 0.55f, 0.18f, 1.25f)};

    /** Сохранённые скины: имя предмета и 256 цветов. */
    private static final Map<String, int[]> SKINS = new LinkedHashMap<>();
    private static boolean loaded;

    private Studio() {}

    private static boolean known(String item) {
        return Arrays.stream(ITEMS).anyMatch(i -> i[0].equals(item));
    }

    private static Path folder() { return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("moon-skins"); }

    private static int[] read(InputStream in) throws IOException {
        try (in; NativeImage image = NativeImage.read(in)) {
            int[] pixels = new int[SIZE * SIZE];
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    pixels[y * SIZE + x] = image.getColorArgb(x * image.getWidth() / SIZE, y * image.getHeight() / SIZE);
                }
            }
            return pixels;
        }
    }

    private static void write(int[] pixels, Path file) throws IOException {
        Files.createDirectories(file.getParent());
        try (NativeImage image = new NativeImage(SIZE, SIZE, true)) {
            for (int i = 0; i < pixels.length; i++) image.setColorArgb(i % SIZE, i / SIZE, pixels[i]);
            image.writeTo(file);
        }
    }

    /** Обычная картинка игры, без наших и чужих наборов. */
    static int[] original(String item) {
        try {
            var source = MinecraftClient.getInstance().getDefaultResourcePack().open(ResourceType.CLIENT_RESOURCES,
                    Identifier.ofVanilla("textures/item/" + item + ".png"));
            return read(source.get());
        } catch (IOException | RuntimeException e) {
            MyClient.LOG.warn("Не прочитана картинка {}", item, e);
            return new int[SIZE * SIZE];
        }
    }

    private static Map<String, int[]> skins() {
        if (loaded) return SKINS;
        loaded = true;
        for (String[] item : ITEMS) {
            Path file = folder().resolve(item[0] + ".png");
            if (!Files.exists(file)) continue;
            try {
                SKINS.put(item[0], read(Files.newInputStream(file)));
            } catch (IOException | RuntimeException e) {
                MyClient.LOG.warn("Скин {} не прочитан", item[0], e);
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

    /** Раскраска поверх обычной картинки: тени остаются, обводка и деревянная рукоять не меняются. */
    static int[] recolor(String item, Preset p) {
        int[] pixels = original(item);
        boolean tool = item.endsWith("_sword") || item.endsWith("_axe") || item.endsWith("_pickaxe");
        float[] hsb = new float[3];
        for (int i = 0; i < pixels.length; i++) {
            int c = pixels[i];
            if ((c >>> 24) == 0) continue;
            Color.RGBtoHSB((c >> 16) & 255, (c >> 8) & 255, c & 255, hsb);
            boolean wood = tool && hsb[0] > 0.04f && hsb[0] < 0.14f && hsb[1] > 0.45f;
            boolean outline = hsb[2] < 0.22f;
            if (wood || outline) continue;
            float brightness = Math.min(1f, hsb[2] * p.light);
            float saturation = hsb[2] > 0.93f ? p.saturation * 0.45f : p.saturation;
            pixels[i] = (c & 0xFF000000) | (Color.HSBtoRGB(p.hue, saturation, brightness) & 0xFFFFFF);
        }
        return pixels;
    }

    /** Надевает скин (null — вернуть обычный) и просит игру перечитать картинки. */
    static void wear(String item, int[] pixels) {
        if (pixels == null || Arrays.equals(pixels, original(item))) skins().remove(item);
        else skins().put(item, pixels.clone());
        try {
            Path file = folder().resolve(item + ".png");
            if (skins().containsKey(item)) write(pixels, file);
            else Files.deleteIfExists(file);
            apply();
        } catch (IOException e) {
            MyClient.LOG.warn("Скин {} не сохранён", item, e);
        }
    }

    private static void apply() throws IOException {
        MinecraftClient client = MinecraftClient.getInstance();
        Path pack = client.getResourcePackDir().resolve(PACK);
        Files.createDirectories(pack);
        Files.writeString(pack.resolve("pack.mcmeta"),
                "{\"pack\":{\"description\":\"Moon Visuals\",\"pack_format\":75,\"min_format\":75,\"max_format\":75}}");
        for (String[] item : ITEMS) {
            Path file = pack.resolve("assets/minecraft/textures/item/" + item[0] + ".png");
            int[] skin = skins().get(item[0]);
            if (skin != null) write(skin, file);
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

    /** Код чужой, поэтому берём из него только знакомое: настройки в своих пределах и картинки 16×16. */
    static boolean load(String code) {
        code = code == null ? "" : code.trim();
        if (!code.startsWith("MOON1:") || code.length() > 100_000) return false;
        try (var zip = new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(code.substring(6))))) {
            byte[] bytes = zip.readNBytes(300_000);
            if (bytes.length >= 300_000) return false;
            JsonObject root = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, int[]> textures = new LinkedHashMap<>();
            for (var entry : root.getAsJsonObject("t").entrySet()) {
                JsonArray a = entry.getValue().getAsJsonArray();
                if (!known(entry.getKey()) || a.size() != SIZE * SIZE) continue;
                int[] pixels = new int[a.size()];
                for (int i = 0; i < pixels.length; i++) pixels[i] = a.get(i).getAsInt();
                textures.put(entry.getKey(), pixels);
            }
            Modules.apply(root.getAsJsonObject("m"));
            Modules.save();
            boolean changed = !textures.isEmpty() || !skins().isEmpty();
            skins().clear();
            skins().putAll(textures);
            for (String[] item : ITEMS) {
                Path file = folder().resolve(item[0] + ".png");
                if (textures.containsKey(item[0])) write(textures.get(item[0]), file);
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

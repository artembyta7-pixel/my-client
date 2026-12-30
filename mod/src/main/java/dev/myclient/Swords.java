package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Каталог мечей: форма × цвет × рукоять, всего 3456. Все картинки рисуются здесь, чужих нет.
 * Выбранный меч подменяет картинки мечей только в вашей игре.
 */
public final class Swords {
    private Swords() {}

    static final String[] SHAPES = {"Катана", "Серп", "Клеймор", "Кристалл", "Пламя", "Рапира",
            "Ятаган", "Пила", "Копьё", "Широкий", "Двойной", "Клык"};
    static final int COLORS = 24, HILTS = 12, PER_SHAPE = COLORS * HILTS;
    public static final int TOTAL = 12 * PER_SHAPE;
    private static final String PACK = "moon-swords";
    private static final String[] MATERIALS = {"wooden", "stone", "copper", "iron", "golden", "diamond", "netherite"};

    /** Номер надетого меча, -1 — обычные мечи. */
    static int chosen = -1;

    /** Свет, середина, тень клинка и камень. */
    private static int[] palette(int color, int a) {
        if (color == 20) return new int[]{0xFFF2F4F8, 0xFFB6BCC8, 0xFF70778A, 0xFFE5384F};
        if (color == 21) return new int[]{0xFF6A6478, 0xFF332F42, 0xFF17141F, 0xFFB04DFF};
        if (color == 22) return new int[]{0xFFFFFFFF, 0xFFC9D2FF, 0xFF7480C8, 0xFFFFF0B8};
        float hue = color == 23 ? (a % 20) / 20f : color / 20f;
        return new int[]{0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.35f, 1f), 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.85f, 1f),
                0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.95f, 0.6f), 0xFF000000 | java.awt.Color.HSBtoRGB(hue + 0.5f, 0.8f, 1f)};
    }

    /** Меч по диагонали: a — вдоль (0 — низ рукояти, 30 — остриё), c — поперёк. */
    static int[] draw(int code) {
        int shape = code / PER_SHAPE, color = code % PER_SHAPE / HILTS, hilt = code % HILTS;
        int guard = hilt / 3, grip = hilt % 3;
        int[] p = new int[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int up = 15 - y, a = x + up, c = x - up, out = 0;
                int[] colors = palette(color, a);
                if (a >= 11 && a <= 30) {
                    double t = (a - 11) / 19.0, centre = 0, half = 1.6;
                    switch (shape) {
                        case 0 -> { centre = -3.2 * t * t; half = t > 0.92 ? 0.6 : 1.2; }
                        case 1 -> { centre = 5.5 * Math.sin(Math.PI * t * 0.85); half = 0.6 + 2.4 * Math.sin(Math.PI * Math.min(1, t * 0.95)); }
                        case 2 -> half = t > 0.8 ? 3.4 * (1 - t) / 0.2 + 0.4 : 3.2;
                        case 3 -> half = (1 - t * 0.6) * (1.2 + (a / 2) % 3);
                        case 4 -> { centre = 1.7 * Math.sin(a * 0.85); half = t > 0.85 ? 0.8 : 2.1; }
                        case 5 -> half = 0.7;
                        case 6 -> { centre = -2.5 * t; half = t > 0.85 ? 1 : 1.2 + 3 * t * t; }
                        case 7 -> half = (t > 0.9 ? 0.8 : 1.4) + (a % 4 < 2 ? 1.4 : 0);
                        case 8 -> half = t < 0.55 ? 0.7 : 4.2 * (1 - t) / 0.45 + 0.3;
                        case 9 -> half = t > 0.75 ? 4.6 * (1 - t) / 0.25 + 0.3 : 4.4;
                        case 10 -> half = t > 0.9 ? 1 : 3.2;
                        default -> { centre = 4 * t * t; half = 3.2 * (1 - t) + 0.4; }
                    }
                    double off = c - centre;
                    if (Math.abs(off) <= half && !(shape == 10 && Math.abs(off) < 1 && a > 13)) {
                        out = off < -0.5 ? colors[0] : off > 0.5 ? colors[2] : colors[1];
                    }
                }
                int metal = color == 20 ? 0xFFD6A53A : 0xFFB9BFCC;
                boolean cross = switch (guard) {
                    case 0 -> a >= 9 && a <= 11 && Math.abs(c) <= 4;
                    case 1 -> a >= 9 && a <= 10 && Math.abs(c) <= 7;
                    case 2 -> a >= 8 && a <= 11 && Math.abs(c) <= 2;
                    default -> a >= 9 && a <= 11 && Math.abs(c) <= 3 || a >= 10 && a <= 13 && Math.abs(c) >= 4 && Math.abs(c) <= 6;
                };
                if (cross) out = metal;
                int[] dark = {0xFF4A2F1B, 0xFF17141F, 0xFFD9DCE4}, pale = {0xFF7A5230, 0xFF363244, 0xFFFFFFFF};
                if (a >= 3 && a <= 8 && Math.abs(c) <= 1) out = a % 4 < 2 ? dark[grip] : pale[grip];
                if (a >= 1 && a <= 3 && Math.abs(c) <= 2) out = colors[3];
                if (a >= 9 && a <= 11 && Math.abs(c) <= 1) out = colors[3];
                p[y * 16 + x] = out;
            }
        }
        // Тёмная обводка вокруг всего силуэта.
        int[] out = p.clone();
        for (int i = 0; i < p.length; i++) {
            if (p[i] != 0) continue;
            int x = i % 16, y = i / 16;
            if (x > 0 && p[i - 1] != 0 || x < 15 && p[i + 1] != 0 || y > 0 && p[i - 16] != 0 || y < 15 && p[i + 16] != 0) {
                out[i] = 0xFF101118;
            }
        }
        return out;
    }

    /** Надевает меч (-1 — вернуть обычные) и просит игру перечитать картинки. */
    static void wear(int code) {
        chosen = code < 0 || code >= TOTAL ? -1 : code;
        Modules.save();
        MinecraftClient client = MinecraftClient.getInstance();
        try {
            Path pack = client.getResourcePackDir().resolve(PACK);
            Path items = pack.resolve("assets/minecraft/textures/item");
            Files.createDirectories(items);
            Files.writeString(pack.resolve("pack.mcmeta"),
                    "{\"pack\":{\"description\":\"Moon Visuals\",\"pack_format\":75,\"min_format\":75,\"max_format\":75}}");
            int[] pixels = chosen < 0 ? null : draw(chosen);
            for (String material : MATERIALS) {
                Path file = items.resolve(material + "_sword.png");
                if (pixels == null) {
                    Files.deleteIfExists(file);
                    continue;
                }
                try (NativeImage image = new NativeImage(16, 16, true)) {
                    for (int i = 0; i < pixels.length; i++) image.setColorArgb(i % 16, i / 16, pixels[i]);
                    image.writeTo(file);
                }
            }
            var manager = client.getResourcePackManager();
            manager.scanPacks();
            manager.enable("file/" + PACK);
            if (!client.options.resourcePacks.contains("file/" + PACK)) client.options.resourcePacks.add("file/" + PACK);
            client.options.write();
            client.reloadResources();
        } catch (IOException e) {
            MyClient.LOG.warn("Меч не сохранён", e);
        }
    }

    /** Свои картинки прошлой версии клиента больше не нужны: иначе они остались бы навсегда. */
    static void removeOld(MinecraftClient client) {
        Path old = client.getResourcePackDir().resolve("moon-studio");
        if (!Files.isDirectory(old)) return;
        try (var paths = Files.walk(old)) {
            for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(path);
            client.options.resourcePacks.remove("file/moon-studio");
            client.options.write();
            client.getResourcePackManager().scanPacks();
            client.getResourcePackManager().disable("file/moon-studio");
            client.reloadResources();
        } catch (IOException e) {
            MyClient.LOG.warn("Старый набор картинок не удалён", e);
        }
    }
}

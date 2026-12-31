package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Свой набор картинок: стеклянные окна инвентаря. Картинки собираются на компьютере игрока
 * из его же игры и видны только ему.
 */
final class Pack {
    private static final String NAME = "moon-swords";
    /** Меняется, когда меняется вид окон: тогда они перерисовываются. */
    private static final String VERSION = "glass-4";
    private static final String[] WINDOWS = {"inventory", "generic_54", "crafting_table", "furnace", "blast_furnace", "smoker",
            "shulker_box", "dispenser", "hopper", "anvil", "enchanting_table", "brewing_stand", "smithing", "grindstone",
            "cartography_table", "stonecutter", "loom", "beacon", "villager", "crafter", "horse",
            "creative_inventory/tab_items", "creative_inventory/tab_inventory", "creative_inventory/tab_item_search"};

    private Pack() {}

    private static Path folder(MinecraftClient client) { return client.getResourcePackDir().resolve(NAME); }

    /** При первом запуске делает стеклянные окна и включает набор. */
    static void start(MinecraftClient client) {
        try {
            Path mark = folder(client).resolve("version.txt");
            if (!Files.exists(mark) || !Files.readString(mark).equals(VERSION)) apply(client);
        } catch (IOException e) {
            MyClient.LOG.warn("Набор картинок не проверен", e);
        }
    }

    /** Картинка из самой игры, без чужих наборов. */
    private static NativeImage original(MinecraftClient client, String path) throws IOException {
        var input = client.getDefaultResourcePack().open(ResourceType.CLIENT_RESOURCES, Identifier.ofVanilla(path));
        if (input == null) return null;
        try (InputStream stream = input.get()) {
            return NativeImage.read(stream);
        }
    }

    private static void png(Path file, int[] pixels, int w, int h) throws IOException {
        Files.createDirectories(file.getParent());
        try (NativeImage image = new NativeImage(w, h, true)) {
            for (int i = 0; i < pixels.length; i++) image.setColorArgb(i % w, i / w, pixels[i]);
            image.writeTo(file);
        }
    }

    /** Искры (они же частицы стержня Края) становятся тонкими белыми полумесяцами. */
    private static void crescents(Path pack) throws IOException {
        int size = 64;
        for (int frame = 0; frame < 8; frame++) {
            int[] pixels = new int[size * size];
            // Тонкий серп: большой круг минус чуть сдвинутый; в разные моменты жизни частицы разного размера.
            double r = 22 + frame * 1.2;
            for (int i = 0; i < pixels.length; i++) {
                int inside = 0;
                for (int sx = 0; sx < 4; sx++) {
                    for (int sy = 0; sy < 4; sy++) {
                        double x = i % size + (sx + 0.5) / 4 - 32, y = i / size + (sy + 0.5) / 4 - 32;
                        if (Math.hypot(x, y) <= r && Math.hypot(x - r * 0.13, y + r * 0.08) > r * 0.95) inside++;
                    }
                }
                if (inside > 0) pixels[i] = (inside * 255 / 16) << 24 | 0xFFFFFF;
            }
            png(pack.resolve("assets/minecraft/textures/particle/glitter_" + frame + ".png"), pixels, size, size);
        }
    }

    /** Серое окно игры превращается в чёрное стекло с белыми кромками. Цветные значки не меняются. */
    private static int glass(int c) {
        int a = c >>> 24, r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        if (a < 16) return c;
        if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) > 24) return c;
        int light = (r + g + b) / 3;
        if (light >= 236) return 0x66FFFFFF;
        if (light >= 170) return 0xE4090A0D;
        if (light >= 100) return 0xF017181D;
        if (light >= 40) return 0x38FFFFFF;
        return 0xD0F4F7FF;
    }

    private static void windows(MinecraftClient client, Path pack) throws IOException {
        for (String name : WINDOWS) {
            String path = "textures/gui/container/" + name + ".png";
            try (NativeImage from = original(client, path)) {
                if (from == null) continue;
                int w = from.getWidth(), h = from.getHeight();
                int[] pixels = new int[w * h];
                for (int i = 0; i < pixels.length; i++) pixels[i] = glass(from.getColorArgb(i % w, i / w));
                png(pack.resolve("assets/minecraft/" + path), pixels, w, h);
            }
        }
    }

    static void apply(MinecraftClient client) {
        try {
            Path pack = folder(client);
            clear(pack);
            // Набор из самой первой версии клиента.
            clear(client.getResourcePackDir().resolve("moon-studio"));
            Files.createDirectories(pack);
            Files.writeString(pack.resolve("pack.mcmeta"),
                    "{\"pack\":{\"description\":\"Moon Visuals\",\"pack_format\":75,\"min_format\":75,\"max_format\":75}}");
            windows(client, pack);
            crescents(pack);
            Files.writeString(pack.resolve("version.txt"), VERSION);
            var manager = client.getResourcePackManager();
            manager.scanPacks();
            manager.enable("file/" + NAME);
            if (!client.options.resourcePacks.contains("file/" + NAME)) client.options.resourcePacks.add("file/" + NAME);
            client.options.write();
            client.reloadResources();
        } catch (IOException e) {
            MyClient.LOG.warn("Набор картинок не сохранён", e);
        }
    }

    /** Прежние картинки (в том числе мечи и броня) удаляются целиком. */
    private static void clear(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) return;
        try (var files = Files.walk(folder)) {
            for (Path file : files.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(file);
        }
    }
}

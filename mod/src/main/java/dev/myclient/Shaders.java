package dev.myclient;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.nio.file.Files;

/** «Графика»: переключатель шейдеров Iris. Набор лаунчер кладёт в папку shaderpacks. */
final class Shaders {
    private static final String PACK = "MoonBeautiful.zip";
    private static Boolean applied;

    private Shaders() {}

    static void tick(MinecraftClient client) {
        // Перезагрузка шейдеров подвешивает кадр, поэтому ждём, пока меню закроют.
        if (client.currentScreen != null || client.getOverlay() != null) return;
        boolean wanted = Modules.on("graphics");
        if (applied == null && !wanted) applied = false;
        if (applied != null && applied == wanted) return;
        applied = wanted;
        try {
            apply(client, wanted);
        } catch (ReflectiveOperationException | RuntimeException e) {
            MyClient.LOG.warn("Шейдеры не переключились", e);
            say(client, "Шейдеры не переключились. Подробности в логе игры.");
        }
    }

    /** Рисуется ли мир сейчас шейдерами. */
    static boolean inUse() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return false;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            return (boolean) api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null));
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static void apply(MinecraftClient client, boolean on) throws ReflectiveOperationException {
        if (!FabricLoader.getInstance().isModLoaded("iris")
                || on && !Files.exists(FabricLoader.getInstance().getGameDir().resolve("shaderpacks").resolve(PACK))) {
            if (on) say(client, "Нет файлов графики: нажмите в лаунчере «Проверить файлы».");
            return;
        }
        if (on) options();
        Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
        Object config = iris.getMethod("getIrisConfig").invoke(null);
        if (on) config.getClass().getMethod("setShaderPackName", String.class).invoke(config, PACK);
        config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, on);
        config.getClass().getMethod("save").invoke(config);
        iris.getMethod("reload").invoke(null);
    }

    /** Настройки набора для более заметных отражений. Свои настройки игрока не перезаписываются. */
    private static void options() {
        var file = FabricLoader.getInstance().getGameDir().resolve("shaderpacks").resolve(PACK + ".txt");
        if (Files.exists(file)) return;
        try {
            Files.writeString(file, "BLOCK_REFLECT_QUALITY=3\nWATER_REFLECT_QUALITY=2\nREFLECTION_RES=1.0\n"
                    + "GENERATED_NORMALS=true\nCOATED_TEXTURES=true\n");
        } catch (java.io.IOException e) {
            MyClient.LOG.warn("Настройки графики не записаны", e);
        }
    }

    private static void say(MinecraftClient client, String text) {
        if (client.player != null) client.player.sendMessage(Text.literal(text), false);
    }
}

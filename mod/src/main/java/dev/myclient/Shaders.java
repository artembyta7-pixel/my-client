package dev.myclient;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.nio.file.Files;

/** Шейдеры: переключатель для мода Iris. Наборы лаунчер кладёт в папку shaderpacks. */
final class Shaders {
    private static final String[] PACKS = {"MoonFast.zip", "MoonBeautiful.zip"};
    /** Что мы последний раз передали в Iris: -1 — выключено. null — ещё не трогали. */
    private static Integer applied;

    private Shaders() {}

    static void tick(MinecraftClient client) {
        // Перезагрузка шейдеров подвешивает кадр, поэтому ждём, пока меню закроют.
        if (client.currentScreen != null) return;
        sync(client);
    }

    private static void sync(MinecraftClient client) {
        // «Максимум FPS» временно выключает шейдеры: они самые тяжёлые.
        int wanted = Modules.on("shaders") && !Modules.on("opt_all") ? (int) Modules.num("shaders", "pack") : -1;
        if (applied == null && wanted < 0) applied = -1;
        if (applied != null && applied == wanted) return;
        applied = wanted;
        try {
            apply(client, wanted);
        } catch (ReflectiveOperationException | RuntimeException e) {
            MyClient.LOG.warn("Шейдеры не переключились", e);
            say(client, "Шейдеры не переключились. Подробности в логе игры.");
        }
    }

    /** Открывает настройки графики самого Iris: тени, свет, вода и всё остальное. */
    static void openSettings(MinecraftClient client, Screen parent) {
        if (!FabricLoader.getInstance().isModLoaded("iris")) {
            say(client, "Шейдеры не установлены: нажмите в лаунчере «Проверить файлы».");
            return;
        }
        sync(client);
        try {
            Object screen = Class.forName("net.irisshaders.iris.gui.screen.ShaderPackScreen")
                    .getConstructor(Screen.class).newInstance(parent);
            client.setScreen((Screen) screen);
        } catch (ReflectiveOperationException | RuntimeException e) {
            MyClient.LOG.warn("Настройки шейдеров не открылись", e);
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

    private static void apply(MinecraftClient client, int pack) throws ReflectiveOperationException {
        if (!FabricLoader.getInstance().isModLoaded("iris")) {
            if (pack >= 0) say(client, "Шейдеры не установлены: нажмите в лаунчере «Проверить файлы».");
            return;
        }
        if (pack >= 0 && !Files.exists(FabricLoader.getInstance().getGameDir().resolve("shaderpacks").resolve(PACKS[pack]))) {
            say(client, "Нет файла шейдеров: нажмите в лаунчере «Проверить файлы».");
            return;
        }
        Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
        Object config = iris.getMethod("getIrisConfig").invoke(null);
        if (pack >= 0) config.getClass().getMethod("setShaderPackName", String.class).invoke(config, PACKS[pack]);
        config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, pack >= 0);
        config.getClass().getMethod("save").invoke(config);
        iris.getMethod("reload").invoke(null);
    }

    private static void say(MinecraftClient client, String text) {
        if (client.player != null) client.player.sendMessage(Text.literal(text), false);
    }
}

package dev.myclient;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gl.RenderPipelines;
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
        if (on) {
            options();
            neon();
        }
        Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
        Object config = iris.getMethod("getIrisConfig").invoke(null);
        if (on) config.getClass().getMethod("setShaderPackName", String.class).invoke(config, PACK);
        config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, on);
        config.getClass().getMethod("save").invoke(config);
        iris.getMethod("reload").invoke(null);
    }

    private static boolean assigned;

    /** Без этого Iris не знает, какой программой рисовать объёмный неон, и он под шейдерами почти пропадает. */
    private static void neon() throws ReflectiveOperationException {
        if (assigned) return;
        assigned = true;
        Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
        Class<?> program = Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
        Object iris = api.getMethod("getInstance").invoke(null);
        Object basic = null;
        for (Object value : program.getEnumConstants()) if (value.toString().equals("BASIC")) basic = value;
        for (RenderPipeline pipeline : new RenderPipeline[]{RenderPipelines.DEBUG_FILLED_BOX, RenderPipelines.DEBUG_QUADS,
                RenderPipelines.DEBUG_TRIANGLE_FAN}) {
            api.getMethod("assignPipeline", RenderPipeline.class, program).invoke(iris, pipeline, basic);
        }
    }

    /** Набор остаётся таким, каким его сделали авторы; только отражения в полном разрешении. */
    private static void options() {
        var file = FabricLoader.getInstance().getGameDir().resolve("shaderpacks").resolve(PACK + ".txt");
        if (Files.exists(file)) return;
        try {
            Files.writeString(file, "REFLECTION_RES=1.0\n");
        } catch (java.io.IOException e) {
            MyClient.LOG.warn("Настройки графики не записаны", e);
        }
    }

    private static void say(MinecraftClient client, String text) {
        if (client.player != null) client.player.sendMessage(Text.literal(text), false);
    }
}

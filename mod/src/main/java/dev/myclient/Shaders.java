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
    private static String applied;

    private Shaders() {}

    static void tick(MinecraftClient client) {
        // Перезагрузка шейдеров подвешивает кадр, поэтому ждём, пока меню закроют.
        if (client.currentScreen != null || client.getOverlay() != null) return;
        boolean wanted = Modules.on("graphics");
        boolean mirror = Modules.num("graphics", "blocks") == 1;
        String state = wanted ? "on " + mirror : "off";
        if (applied == null && !wanted) applied = state;
        if (state.equals(applied)) return;
        applied = state;
        try {
            apply(client, wanted, mirror);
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

    private static void apply(MinecraftClient client, boolean on, boolean mirror) throws ReflectiveOperationException {
        if (!FabricLoader.getInstance().isModLoaded("iris")
                || on && !Files.exists(FabricLoader.getInstance().getGameDir().resolve("shaderpacks").resolve(PACK))) {
            if (on) say(client, "Нет файлов графики: нажмите в лаунчере «Проверить файлы».");
            return;
        }
        if (on) {
            options(mirror);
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

    /**
     * Обычные настройки самого набора, его код не меняется: вода стиля Unbound, отражения в полном
     * разрешении и, если выбрано, сплошная зеркальная плёнка на земле и блоках.
     */
    private static void options(boolean mirror) {
        var file = FabricLoader.getInstance().getGameDir().resolve("shaderpacks").resolve(PACK + ".txt");
        try {
            Files.writeString(file, "SHADER_STYLE=4\nWATER_REFLECT_QUALITY=2\nBLOCK_REFLECT_QUALITY=3\n"
                    + "REFLECTION_RES=1.0\nSKY_EFFECT_REFLECTION_DEFINE=2\nMORE_REFLECTIVE_DISTANT_GLASS=true\n"
                    + "MIRROR_TINTED_GLASS=100\nWATER_ALPHA_MULT=170\nWATER_FOG_MULT=150\nWATER_BUMPINESS=1.50\n"
                    + "WATER_REFRACTION_DEFINE=1\nRAIN_PUDDLES=" + (mirror ? 4 : 0) + "\n");
        } catch (java.io.IOException e) {
            MyClient.LOG.warn("Настройки графики не записаны", e);
        }
    }

    private static void say(MinecraftClient client, String text) {
        if (client.player != null) client.player.sendMessage(Text.literal(text), false);
    }
}

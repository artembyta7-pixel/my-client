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
        int quality = (int) Modules.num("graphics", "quality");
        String state = wanted ? "on " + quality + " " + mirror : "off";
        if (applied == null && !wanted) applied = state;
        if (state.equals(applied)) return;
        applied = state;
        try {
            apply(client, wanted, quality, mirror);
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

    private static void apply(MinecraftClient client, boolean on, int quality, boolean mirror) throws ReflectiveOperationException {
        if (!FabricLoader.getInstance().isModLoaded("iris")
                || on && !Files.exists(FabricLoader.getInstance().getGameDir().resolve("shaderpacks").resolve(PACK))) {
            if (on) say(client, "Нет файлов графики: нажмите в лаунчере «Проверить файлы».");
            return;
        }
        if (on) {
            options(quality, mirror);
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
     * Обычные настройки самого набора, его код не меняется. «Быстро» и «Средне» взяты по образцу его же
     * профилей: без самого дорогого (тени, лучи, отражения по экрану), но с водой и небом.
     */
    private static void options(int quality, boolean mirror) {
        var file = FabricLoader.getInstance().getGameDir().resolve("shaderpacks").resolve(PACK + ".txt");
        String level = switch (quality) {
            case 0 -> "SHADOW_QUALITY=-1\nshadowDistance=64.0\nWATER_REFLECT_QUALITY=1\nBLOCK_REFLECT_QUALITY=1\n"
                    + "REFLECTION_RES=0.5\nSKY_EFFECT_REFLECTION_DEFINE=0\nLIGHTSHAFT_QUALI_DEFINE=0\nSSAO_QUALI_DEFINE=0\n"
                    + "FXAA_DEFINE=-1\nDETAIL_QUALITY=0\nCLOUD_QUALITY=1\nENTITY_SHADOW=-1\nANISOTROPIC_FILTER=0\n";
            case 1 -> "SHADOW_QUALITY=0\nshadowDistance=96.0\nWATER_REFLECT_QUALITY=2\nBLOCK_REFLECT_QUALITY=2\n"
                    + "REFLECTION_RES=0.5\nSKY_EFFECT_REFLECTION_DEFINE=1\nLIGHTSHAFT_QUALI_DEFINE=0\nSSAO_QUALI_DEFINE=2\n"
                    + "FXAA_DEFINE=-1\nDETAIL_QUALITY=2\nCLOUD_QUALITY=1\nENTITY_SHADOW=-1\n";
            default -> "SHADOW_QUALITY=2\nshadowDistance=192.0\nWATER_REFLECT_QUALITY=2\nBLOCK_REFLECT_QUALITY=3\n"
                    + "REFLECTION_RES=1.0\nSKY_EFFECT_REFLECTION_DEFINE=2\nMORE_REFLECTIVE_DISTANT_GLASS=true\n";
        };
        try {
            Files.writeString(file, "SHADER_STYLE=4\n" + level + "MIRROR_TINTED_GLASS=100\nWATER_ALPHA_MULT=170\n"
                    + "WATER_FOG_MULT=150\nWATER_BUMPINESS=1.50\nWATER_REFRACTION_DEFINE=1\n"
                    + "RAIN_PUDDLES=" + (mirror ? 4 : 0) + "\n");
        } catch (java.io.IOException e) {
            MyClient.LOG.warn("Настройки графики не записаны", e);
        }
    }

    private static void say(MinecraftClient client, String text) {
        if (client.player != null) client.player.sendMessage(Text.literal(text), false);
    }
}

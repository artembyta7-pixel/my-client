package dev.myclient.test;

import dev.myclient.MenuScreen;
import dev.myclient.Module;
import dev.myclient.Modules;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.option.Perspective;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.MixinEnvironment;

/** Запускает настоящую игру, нажимает мышью в меню и включает все функции. */
@SuppressWarnings("UnstableApiUsage")
public class ClientTest implements FabricClientGameTest {
    /** Координаты в единицах интерфейса игры. */
    private static void click(ClientGameTestContext context, int[] p, int button) {
        double scale = context.computeOnClient(client -> (double) client.getWindow().getScaleFactor());
        context.getInput().setCursorPos(p[0] * scale, p[1] * scale);
        context.waitTicks(2);
        context.getInput().pressMouse(button);
        context.waitTicks(2);
    }

    private static int[] card(ClientGameTestContext context, int index) {
        return context.computeOnClient(client -> ((MenuScreen) client.currentScreen).cardCenter(index));
    }

    private static void check(ClientGameTestContext context, String what, java.util.function.BooleanSupplier ok) {
        boolean passed = context.computeOnClient(client -> ok.getAsBoolean());
        if (!passed) throw new AssertionError("Не работает: " + what);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        context.waitTicks(40);
        context.takeScreenshot("0-title");
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            for (String mob : new String[]{"pig ~2 ~ ~5", "zombie ~-2 ~ ~5", "cow ~ ~ ~7"}) {
                world.getServer().runCommand("execute at @p run summon " + mob + " {NoAI:1b}");
            }
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 0");
            world.getServer().runCommand("item replace entity @p weapon.mainhand with diamond_sword");
            world.getServer().runCommand("item replace entity @p armor.chest with iron_chestplate");
            world.getServer().runCommand("effect give @p speed 600 1");
            context.waitTicks(120);
            context.takeScreenshot("1-vanilla");

            context.getInput().holdKeyFor(GLFW.GLFW_KEY_RIGHT_SHIFT, 3);
            context.waitForScreen(MenuScreen.class);
            context.waitTicks(20);
            context.takeScreenshot("2-menu");
            click(context, card(context, 0), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "ЛКМ включает функцию", () -> Modules.get("air").enabled);
            click(context, card(context, 0), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "ЛКМ выключает функцию", () -> !Modules.get("air").enabled);
            click(context, card(context, 0), GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            context.waitTicks(10);
            context.takeScreenshot("3-settings");
            click(context, card(context, 0), GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            click(context, context.computeOnClient(client ->
                    ((MenuScreen) client.currentScreen).tabCenter(Module.Category.SKY)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            click(context, card(context, 0), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "вкладка Небо включает цвет неба", () -> Modules.get("sky").enabled);
            context.getInput().typeChars("туман");
            context.waitTicks(10);
            context.takeScreenshot("4-search");
            click(context, card(context, 0), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "поиск находит туман", () -> Modules.get("fog").enabled);
            check(context, "настройки сохраняются в файл", () -> {
                Modules.get("fog").enabled = false;
                Modules.load();
                return Modules.get("fog").enabled;
            });
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);
            context.runOnClient(client -> Modules.get("fog").enabled = false);
            context.waitTicks(40);
            context.takeScreenshot("5-black-sky");

            context.runOnClient(client -> {
                for (Module m : Modules.all()) m.enabled = true;
                Modules.get("sky").settings.get(2).set(90);
            });
            context.waitTicks(60);
            context.getInput().holdKey(GLFW.GLFW_KEY_W);
            context.waitTicks(3);
            context.takeScreenshot("6-all-on");
            context.getInput().releaseKey(GLFW.GLFW_KEY_W);
            context.getInput().holdKeyFor(GLFW.GLFW_KEY_SPACE, 3);
            context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.runOnClient(client -> client.options.setPerspective(Perspective.THIRD_PERSON_BACK));
            context.waitTicks(3);
            context.takeScreenshot("7-third-person");
            MixinEnvironment.getCurrentEnvironment().audit();
            context.runOnClient(client -> {
                for (Module m : Modules.all()) m.enabled = false;
                client.options.setPerspective(Perspective.FIRST_PERSON);
            });
            context.waitTicks(20);
        }
    }
}

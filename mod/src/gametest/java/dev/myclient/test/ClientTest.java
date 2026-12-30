package dev.myclient.test;

import dev.myclient.MenuScreen;
import dev.myclient.Module;
import dev.myclient.Modules;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import org.lwjgl.glfw.GLFW;

/** Запускает настоящую игру, нажимает мышью в меню и проверяет каждую функцию. */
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

    private static void key(ClientGameTestContext context, int key) {
        context.getInput().holdKeyFor(key, 3);
        context.waitTicks(3);
    }

    private static void check(ClientGameTestContext context, String what, java.util.function.BooleanSupplier ok) {
        boolean passed = context.computeOnClient(client -> ok.getAsBoolean());
        if (!passed) throw new AssertionError("Не работает: " + what);
    }

    private static void menu(ClientGameTestContext context) {
        context.getInput().holdKeyFor(GLFW.GLFW_KEY_RIGHT_SHIFT, 3);
        context.waitForScreen(MenuScreen.class);
        context.waitTicks(20);
    }

    private static int[] card(ClientGameTestContext context, String id) {
        return context.computeOnClient(c -> ((MenuScreen) c.currentScreen).cardCenter(id));
    }

    private static net.minecraft.client.network.ClientPlayerEntity player() {
        return net.minecraft.client.MinecraftClient.getInstance().player;
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(1600, 900);
        context.waitTicks(40);
        context.takeScreenshot("0-title");
        context.waitTicks(100);
        context.takeScreenshot("0a-title-later");
        context.runOnClient(client -> client.reloadResources());
        context.waitTicks(2);
        try {
            Thread.sleep(700);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        context.takeScreenshot("0b-loading");
        context.waitFor(client -> client.getOverlay() == null, 1200);
        context.waitTicks(10);
        // Настоящий клик по новой кнопке «Настройки» в главном меню.
        click(context, context.computeOnClient(client -> dev.myclient.TitleMenu.buttonCenter(
                client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight(), 2)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
        context.waitForScreen(net.minecraft.client.gui.screen.option.OptionsScreen.class);
        context.waitTicks(10);
        context.takeScreenshot("0c-options");
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        context.waitForScreen(net.minecraft.client.gui.screen.TitleScreen.class);
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("gamemode survival @p");
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 12");
            world.getServer().runCommand("item replace entity @p weapon.mainhand with diamond_sword");
            world.getServer().runCommand("effect give @p speed 600 1");
            world.getServer().runCommand("effect give @p strength 600 0");
            context.waitTicks(100);

            // Меню: карточки включаются настоящими кликами.
            menu(context);
            context.takeScreenshot("2-menu");
            for (String id : new String[]{"tracking", "kill", "swap", "hitsound", "inventory", "potions", "esp"}) {
                click(context, card(context, id), GLFW.GLFW_MOUSE_BUTTON_LEFT);
                check(context, "включается " + id, () -> Modules.get(id).enabled);
            }
            click(context, card(context, "esp"), GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            context.waitTicks(10);
            context.takeScreenshot("3-settings");
            click(context, card(context, "esp"), GLFW.GLFW_MOUSE_BUTTON_RIGHT);

            // Каталог мечей: выбрать и надеть.
            click(context, card(context, "sword"), GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            context.waitForScreen(dev.myclient.SwordScreen.class);
            context.waitTicks(10);
            click(context, context.computeOnClient(c -> ((dev.myclient.SwordScreen) c.currentScreen).shapeCenter(1)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            click(context, context.computeOnClient(c -> ((dev.myclient.SwordScreen) c.currentScreen).cellCenter(14)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.takeScreenshot("4-swords");
            click(context, context.computeOnClient(c -> ((dev.myclient.SwordScreen) c.currentScreen).wearCenter()), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(20);
            context.waitFor(c -> c.getOverlay() == null, 1200);
            check(context, "меч из каталога виден игре", () -> {
                var c = net.minecraft.client.MinecraftClient.getInstance();
                var found = c.getResourceManager().getResource(net.minecraft.util.Identifier.ofVanilla("textures/item/diamond_sword.png"));
                return found.isPresent() && found.get().getPackId().contains("moon-swords");
            });
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(MenuScreen.class);
            click(context, context.computeOnClient(c -> ((MenuScreen) c.currentScreen).categoryCenter(1)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(10);
            for (String id : new String[]{"overlay", "preview"}) {
                click(context, card(context, id), GLFW.GLFW_MOUSE_BUTTON_LEFT);
                check(context, "включается " + id, () -> Modules.get(id).enabled);
            }
            context.waitTicks(10);
            context.takeScreenshot("5-pve");
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);

            // Player Tracking и ESP на неподвижных мобах.
            for (String mob : new String[]{"pig ^ ^ ^5", "zombie ^3 ^ ^7"}) {
                world.getServer().runCommand("execute as @p at @s rotated ~ 0 run summon " + mob + " {NoAI:1b,Silent:1b}");
            }
            context.waitTicks(30);
            context.takeScreenshot("6-tracking-esp");

            // Удар и убийство.
            world.getServer().runCommand("execute as @p at @s rotated ~ 0 run tp @e[type=pig] ^ ^ ^2.2");
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 25");
            world.getServer().runCommand("data merge entity @e[type=pig,limit=1] {Health:1f}");
            context.waitTicks(30);
            context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(12);
            check(context, "эффект убийства", () -> dev.myclient.World3D.kills() > 0);
            context.takeScreenshot("7-kill");
            context.waitTicks(10);
            context.takeScreenshot("7b-kill-burst");

            // Auto Swap: сфера ↔ тотем, тотем лежит в самом инвентаре.
            world.getServer().runCommand("kill @e[type=!player]");
            world.getServer().runCommand("item replace entity @p inventory.4 with totem_of_undying");
            world.getServer().runCommand("item replace entity @p inventory.12 with player_head");
            world.getServer().runCommand("item replace entity @p inventory.13 with golden_apple 12");
            context.waitTicks(20);
            key(context, GLFW.GLFW_KEY_G);
            context.waitTicks(10);
            check(context, "свап ставит сферу", () -> player().getOffHandStack().isOf(net.minecraft.item.Items.PLAYER_HEAD));
            key(context, GLFW.GLFW_KEY_G);
            context.waitTicks(10);
            check(context, "свап ставит тотем", () -> player().getOffHandStack().isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING));

            // Block Overlay и предпросмотр ступенек.
            world.getServer().runCommand("item replace entity @p weapon.mainhand with oak_stairs 16");
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 20 40");
            context.waitTicks(40);
            context.takeScreenshot("8-preview");

            // Элементы экрана и меч в руке.
            world.getServer().runCommand("item replace entity @p weapon.mainhand with diamond_sword");
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 0");
            context.waitTicks(30);
            context.takeScreenshot("9-hud-sword");

            // Обычные кнопки игры тоже из чёрного стекла.
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitTicks(20);
            context.takeScreenshot("10-pause");
            context.runOnClient(client -> {
                for (Module m : Modules.all()) m.enabled = false;
                client.setScreen(null);
            });
            context.waitTicks(10);
        }
    }
}

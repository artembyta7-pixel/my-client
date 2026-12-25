package dev.myclient.test;

import dev.myclient.MenuScreen;
import dev.myclient.Module;
import dev.myclient.Modules;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.MixinEnvironment;

/** Запускает настоящую игру, открывает меню и включает все функции по очереди. */
@SuppressWarnings("UnstableApiUsage")
public class ClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            for (String mob : new String[]{"pig ~2 ~ ~5", "zombie ~-2 ~ ~5", "cow ~ ~ ~7"}) {
                world.getServer().runCommand("execute at @p run summon " + mob + " {NoAI:1b}");
            }
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 10");
            world.getServer().runCommand("item replace entity @p weapon.mainhand with diamond_sword");
            world.getServer().runCommand("item replace entity @p armor.chest with iron_chestplate");
            context.waitTicks(40);
            context.takeScreenshot("1-vanilla");

            context.getInput().holdKeyFor(GLFW.GLFW_KEY_RIGHT_SHIFT, 3);
            context.waitForScreen(MenuScreen.class);
            context.waitTicks(20);
            context.takeScreenshot("2-menu");
            context.runOnClient(client -> ((MenuScreen) client.currentScreen).open(Modules.get("hands")));
            context.waitTicks(10);
            context.takeScreenshot("3-settings");
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);

            context.runOnClient(client -> {
                for (Module m : Modules.all()) m.enabled = true;
            });
            context.waitTicks(40);
            context.takeScreenshot("4-all-on");
            context.getInput().holdKeyFor(GLFW.GLFW_KEY_C, 10);
            context.runOnClient(client -> client.player.swingHand(net.minecraft.util.Hand.MAIN_HAND));
            context.waitTicks(5);
            context.runOnClient(client -> client.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_BACK));
            world.getServer().runCommand("execute at @p run particle flame ~ ~1 ~3 1 1 1 0.1 100");
            context.waitTicks(10);
            context.takeScreenshot("5-third-person");
            MixinEnvironment.getCurrentEnvironment().audit();
            context.runOnClient(client -> {
                for (Module m : Modules.all()) m.enabled = false;
                client.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
            });
            context.waitTicks(20);
        }
    }
}

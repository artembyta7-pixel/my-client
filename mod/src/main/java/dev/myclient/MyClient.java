package dev.myclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MyClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("myclient");

    private boolean menuKeyWasDown, cleaned;

    @Override
    public void onInitializeClient() {
        Modules.load();
        HudElementRegistry.addLast(Identifier.of("myclient", "hud"), (context, counter) -> Hud.render(context));
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) Fight.attack(MinecraftClient.getInstance(), entity);
            return ActionResult.PASS;
        });
        WorldRenderEvents.END_EXTRACTION.register(context -> World3D.draw());
        Editor.register();
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.MODIFY_GAME.register(Extras::hideName);
        TitleMenu.register();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    public static boolean keyDown(int key) {
        return InputUtil.isKeyPressed(MinecraftClient.getInstance().getWindow(), key);
    }

    private void tick(MinecraftClient client) {
        boolean down = keyDown(GLFW.GLFW_KEY_RIGHT_SHIFT);
        if (down && !menuKeyWasDown && (client.currentScreen == null || client.currentScreen instanceof TitleScreen)) {
            client.setScreen(new MenuScreen(client.currentScreen));
        }
        menuKeyWasDown = down;

        if (!cleaned && client.getOverlay() == null) {
            cleaned = true;
            Pack.start(client);
        }
        Binds.tick(client);
        Fight.tick(client);
        Tweaks.tick(client);
        Shaders.tick(client);
        World3D.tick(client);
        Extras.tick(client);
    }
}

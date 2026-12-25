package dev.myclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MyClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("myclient");

    private boolean menuKeyWasDown;
    private ClientWorld weatherWorld;
    private float rainBefore, thunderBefore;
    private boolean nightVisionAdded;

    @Override
    public void onInitializeClient() {
        Modules.load();
        HudElementRegistry.addLast(Identifier.of("myclient", "hud"), (context, counter) -> Hud.render(context));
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

        if (client.world == null || client.player == null) {
            weatherWorld = null;
            nightVisionAdded = false;
            return;
        }
        if (Modules.on("time")) {
            long[] times = {500, 6000, 12500, 18000};
            ((ClientWorld.Properties) client.world.getLevelProperties())
                    .setTimeOfDay(times[(int) Modules.num("time", "when")]);
        }
        weather(client.world);
        nightVision(client);
    }

    private void weather(ClientWorld world) {
        if (Modules.on("weather")) {
            if (weatherWorld != world) {
                weatherWorld = world;
                rainBefore = world.getRainGradient(1f);
                thunderBefore = world.getThunderGradient(1f);
            }
            int kind = (int) Modules.num("weather", "kind");
            world.setRainGradient(kind >= 1 ? 1f : 0f);
            world.setThunderGradient(kind == 2 ? 1f : 0f);
        } else if (weatherWorld != null) {
            if (weatherWorld == world) {
                world.setRainGradient(rainBefore);
                world.setThunderGradient(thunderBefore);
            }
            weatherWorld = null;
        }
    }

    private void nightVision(MinecraftClient client) {
        if (Modules.on("light")) {
            if (!client.player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
                client.player.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.NIGHT_VISION, StatusEffectInstance.INFINITE, 0, false, false, false));
                nightVisionAdded = true;
            }
        } else if (nightVisionAdded) {
            client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            nightVisionAdded = false;
        }
    }
}

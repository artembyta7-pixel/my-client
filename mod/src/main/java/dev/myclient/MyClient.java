package dev.myclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.SimpleOption;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

public final class MyClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("myclient");

    private boolean menuKeyWasDown;
    private boolean nightVisionAdded;

    @Override
    public void onInitializeClient() {
        Modules.load();
        HudElementRegistry.addLast(Identifier.of("myclient", "hud"), (context, counter) -> Hud.render(context));
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (context, counter) -> {
            if (!Hud.crosshair(context)) vanilla.render(context, counter);
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) Effects.hit(entity);
            return ActionResult.PASS;
        });
        Editor.register();
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> Chests.draw());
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
            nightVisionAdded = false;
            return;
        }
        Effects.tick(client);
        Chests.tick(client);
        if (Modules.on("sprint") && client.options.forwardKey.isPressed() && !client.player.isSneaking()
                && !client.player.isUsingItem() && client.player.getHungerManager().getFoodLevel() > 6
                && !client.player.horizontalCollision) {
            client.player.setSprinting(true);
        }
        optimize(client);
        nightVision(client);
    }

    private final Map<String, Object> saved = new HashMap<>();

    /** Меняет настройку игры, пока функция включена, и возвращает прежнюю после выключения. */
    @SuppressWarnings("unchecked")
    private <T> void override(String id, SimpleOption<T> option, T value) {
        if (Modules.on(id)) {
            saved.putIfAbsent(id, option.getValue());
            if (!option.getValue().equals(value)) option.setValue(value);
        } else if (saved.containsKey(id)) {
            option.setValue((T) saved.remove(id));
        }
    }

    private void optimize(MinecraftClient client) {
        override("opt_shadows", client.options.getEntityShadows(), false);
        override("opt_entities", client.options.getEntityDistanceScaling(), Modules.num("opt_entities", "percent") / 100.0);
        override("opt_clouds", client.options.getCloudRenderMode(), CloudRenderMode.OFF);
        if (Modules.on("opt_rain")) {
            client.world.setRainGradient(0f);
            client.world.setThunderGradient(0f);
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

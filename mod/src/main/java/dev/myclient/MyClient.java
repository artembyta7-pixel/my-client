package dev.myclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.SimpleOption;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public final class MyClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("myclient");

    private boolean menuKeyWasDown;
    private boolean nightVisionAdded;

    @Override
    public void onInitializeClient() {
        Modules.load();
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (context, counter) -> {
            if (!Hud.crosshair(context)) vanilla.render(context, counter);
        });
        HudElementRegistry.addLast(Identifier.of("myclient", "hud"), (context, counter) -> Hud.render(context));
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) {
                World3D.hit(entity);
                Effects.hit(entity);
                Combat.attack(MinecraftClient.getInstance(), entity);
            }
            return ActionResult.PASS;
        });
        WorldRenderEvents.END_EXTRACTION.register(context -> World3D.draw());
        Editor.register();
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

        Binds.tick(client);
        HitColor.tick(client);
        if (client.world == null || client.player == null) {
            nightVisionAdded = false;
            Tools.forget();
            return;
        }
        Tools.tick(client);
        Effects.tick(client);
        Combat.tick(client);
        optimize(client);
        Shaders.tick(client);
        Alerts.tick(client);
        nightVision(client);
        if (Modules.on("time")) client.world.setTime(client.world.getTime(), Modules.dayTime(), false);
    }

    /** Меняет настройку игры, пока функция включена, и возвращает прежнюю после выключения. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> void override(String key, boolean active, SimpleOption<T> option, T value) {
        Object now = option.getValue();
        String saved = Modules.ORIGINALS.get(key);
        if (active) {
            if (saved == null) {
                Modules.ORIGINALS.put(key, now instanceof Enum e ? e.name() : String.valueOf(now));
                Modules.save();
            }
            if (!now.equals(value)) option.setValue(value);
        } else if (saved != null) {
            Object old = now instanceof Enum e ? Enum.valueOf(e.getDeclaringClass(), saved)
                    : now instanceof Integer ? (Object) Integer.parseInt(saved)
                    : now instanceof Double ? (Object) Double.parseDouble(saved)
                    : (Object) Boolean.parseBoolean(saved);
            option.setValue((T) old);
            Modules.ORIGINALS.remove(key);
            Modules.save();
        }
    }

    private void optimize(MinecraftClient client) {
        var o = client.options;
        override("opt_distance", Modules.boost("opt_distance"), o.getViewDistance(), (int) Modules.num("opt_distance", "chunks"));
        override("opt_sim", Modules.boost("opt_distance"), o.getSimulationDistance(), (int) Modules.num("opt_distance", "sim"));
        boolean simple = Modules.boost("opt_graphics");
        override("opt_entities", simple, o.getEntityDistanceScaling(), Modules.num("opt_graphics", "percent") / 100.0);
        override("opt_shadows", simple, o.getEntityShadows(), false);
        override("opt_clouds", simple, o.getCloudRenderMode(), CloudRenderMode.OFF);
        override("opt_light", simple, o.getAo(), false);
        override("opt_biome", simple, o.getBiomeBlendRadius(), 0);
        override("opt_leaves", simple, o.getCutoutLeaves(), false);
        override("opt_transparency", simple, o.getImprovedTransparency(), false);
        override("opt_vsync", Modules.boost("opt_vsync"), o.getEnableVsync(), false);
        override("opt_vsync.fps", Modules.boost("opt_vsync"), o.getMaxFps(), 260);
        override("opt_blur", simple, o.getMenuBackgroundBlurriness(), 0);
    }

    /** «Яркость»: ночное зрение только на вашем экране, без значка и без строки в списках. */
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

    /** Это наш эффект яркости, а не настоящее зелье. */
    public static boolean hidden(StatusEffectInstance effect) {
        return Modules.on("light") && effect.getEffectType() == StatusEffects.NIGHT_VISION && !effect.shouldShowIcon();
    }
}

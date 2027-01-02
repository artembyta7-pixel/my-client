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

    private static void copyShaders() {
        String from = System.getenv("MOON_SHADERS");
        if (from == null) return;
        try {
            var to = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("shaderpacks");
            java.nio.file.Files.createDirectories(to);
            java.nio.file.Files.copy(java.nio.file.Path.of(from, "MoonBeautiful.zip"), to.resolve("MoonBeautiful.zip"),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static void clickCard(ClientGameTestContext context, String id) {
        // Карточки ниже края меню сначала прокручиваются.
        for (int i = 0; i < 40; i++) {
            int[] p = card(context, id);
            boolean visible = context.computeOnClient(c -> ((MenuScreen) c.currentScreen).visible(id));
            if (visible) {
                click(context, p, GLFW.GLFW_MOUSE_BUTTON_LEFT);
                return;
            }
            context.getInput().scroll(-2);
            context.waitTicks(2);
        }
        throw new AssertionError("Не видно карточки: " + id);
    }

    private static void category(ClientGameTestContext context, int index) {
        click(context, context.computeOnClient(c -> ((MenuScreen) c.currentScreen).categoryCenter(index)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
        context.waitTicks(10);
    }

    private static boolean packed(String path) {
        var found = net.minecraft.client.MinecraftClient.getInstance().getResourceManager()
                .getResource(net.minecraft.util.Identifier.ofVanilla(path));
        return found.isPresent() && found.get().getPackId().contains("moon-swords");
    }

    private static void reloaded(ClientGameTestContext context) {
        context.waitTicks(20);
        context.waitFor(c -> c.getOverlay() == null, 1200);
        context.waitTicks(10);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(1600, 900);
        copyShaders();
        context.waitTicks(40);
        reloaded(context);
        check(context, "стеклянный инвентарь в наборе", () -> packed("textures/gui/container/inventory.png"));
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
            for (String id : new String[]{"tracking", "esp", "kill", "sparks", "hitbubble"}) {
                clickCard(context, id);
                check(context, "включается " + id, () -> Modules.get(id).enabled);
            }
            context.takeScreenshot("2c-visual");
            category(context, 1);
            for (String id : new String[]{"targethud", "durability", "potions", "inventory"}) {
                clickCard(context, id);
                check(context, "включается " + id, () -> Modules.get(id).enabled);
            }
            context.takeScreenshot("2b-hud");
            category(context, 2);
            for (String id : new String[]{"swap", "hitsound"}) {
                clickCard(context, id);
                check(context, "включается " + id, () -> Modules.get(id).enabled);
            }
            context.takeScreenshot("2d-utilities");
            // Убранные из меню функции включаются напрямую: их прежние проверки ниже остаются.
            context.runOnClient(client -> {
                for (String id : new String[]{"sky", "particles", "hat", "rings", "trail", "overlay", "preview"}) {
                    Modules.get(id).enabled = true;
                }
            });

            category(context, 3);
            clickCard(context, "fps_hud");
            check(context, "включается показ FPS", () -> Modules.get("fps_hud").enabled);
            context.takeScreenshot("5-opt");
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);

            context.runOnClient(client -> {
                for (String id : new String[]{"coords", "ping", "saturation", "cooldowns", "pickups",
                        "crosshair", "hand", "aspect", "zoom", "time"}) Modules.get(id).enabled = true;
            });
            world.getServer().runCommand("give @p ender_pearl 3");
            context.waitTicks(30);
            context.takeScreenshot("8a-hud");
            // «Время суток» видно без своего неба.
            context.runOnClient(client -> {
                Modules.get("sky").enabled = false;
                Modules.get("time").settings.get(0).set(0);
            });
            context.waitTicks(50);
            context.takeScreenshot("8d-time-day");
            context.runOnClient(client -> System.out.println("TIME " + client.world.getTimeOfDay()));
            check(context, "своё время суток держится", () -> net.minecraft.client.MinecraftClient.getInstance().world.getTimeOfDay() == 6000);
            context.runOnClient(client -> {
                Modules.get("sky").enabled = true;
                Modules.get("time").settings.get(0).set(1);
            });
            context.getInput().holdKey(GLFW.GLFW_KEY_C);
            context.waitTicks(20);
            context.takeScreenshot("8b-zoom");
            context.getInput().releaseKey(GLFW.GLFW_KEY_C);
            context.runOnClient(client -> client.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT));
            context.runOnClient(client -> Modules.get("nametag").enabled = true);
            context.waitTicks(20);
            context.takeScreenshot("8c-nametag");
            context.runOnClient(client -> {
                client.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                for (String id : new String[]{"keys", "coords", "ping", "saturation", "cooldowns", "pickups",
                        "crosshair", "hand", "aspect", "zoom", "time", "nametag"}) Modules.get(id).enabled = false;
            });
            world.getServer().runCommand("clear @p ender_pearl");
            context.waitTicks(30);

            // Вторая пачка: крылья, аура, знак, список, тотемы, уведомления.
            context.runOnClient(client -> {
                for (String id : new String[]{"notify", "watermark", "totems", "damage", "wings", "aura", "hurtcam",
                        "lowfire", "nofog", "streamer", "respawn"}) Modules.get(id).enabled = true;
            });
            context.waitTicks(5);
            context.runOnClient(client -> {
                Modules.get("binds").enabled = true;
                client.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_BACK);
            });
            context.waitTicks(20);
            context.takeScreenshot("8e-wings");
            context.runOnClient(client -> {
                client.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                Modules.get("binds").enabled = false;
                Modules.get("notify").enabled = false;
                for (String id : new String[]{"watermark", "totems", "damage", "wings", "aura", "hurtcam",
                        "lowfire", "nofog", "streamer", "respawn"}) Modules.get(id).enabled = false;
            });
            context.waitTicks(10);

            // Nimbus, Hit Color, превью шалкера и подсветка предметов.
            world.getServer().runCommand("give @p shulker_box[container=[{slot:0,item:{id:\"minecraft:diamond\",count:5}},{slot:13,item:{id:\"minecraft:ender_pearl\",count:3}}]]");
            world.getServer().runCommand("give @p totem_of_undying");
            context.runOnClient(client -> {
                for (String id : new String[]{"nimbus", "hitbubble", "hitcolor", "animations", "scope", "highlighter", "lockslot",
                        "shulker"}) Modules.get(id).enabled = true;
                client.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_BACK);
            });
            context.waitTicks(20);
            context.takeScreenshot("8f-nimbus");
            context.runOnClient(client -> {
                client.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
                client.setScreen(new net.minecraft.client.gui.screen.ingame.InventoryScreen(client.player));
            });
            context.waitTicks(10);
            // Курсор на шалкер: первый свободный слот панели после меча.
            int[] shulker = context.computeOnClient(client -> {
                var screen = (net.minecraft.client.gui.screen.ingame.InventoryScreen) client.currentScreen;
                double scale = client.getWindow().getScaleFactor();
                for (var slot : screen.getScreenHandler().slots) {
                    if (!slot.getStack().getItem().toString().contains("shulker_box")) continue;
                    int left = (client.getWindow().getScaledWidth() - 176) / 2, top = (client.getWindow().getScaledHeight() - 166) / 2;
                    return new int[]{(int) ((left + slot.x + 8) * scale), (int) ((top + slot.y + 8) * scale)};
                }
                return new int[]{0, 0};
            });
            context.getInput().setCursorPos(shulker[0], shulker[1]);
            context.waitTicks(5);
            context.takeScreenshot("8g-shulker");
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);
            context.runOnClient(client -> {
                for (String id : new String[]{"nimbus", "hitbubble", "animations", "scope", "highlighter", "lockslot",
                        "shulker"}) Modules.get(id).enabled = false;
            });
            world.getServer().runCommand("clear @p shulker_box");
            world.getServer().runCommand("clear @p totem_of_undying");
            context.waitTicks(20);

            // Пять небес по очереди.
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 90 -25");
            context.waitTicks(40);
            for (int sky = 0; sky < 5; sky++) {
                int type = sky;
                context.runOnClient(client -> Modules.get("sky").settings.get(0).set(type));
                context.waitTicks(10);
                context.takeScreenshot("5s-sky" + sky);
            }
            check(context, "своё небо рисуется", () -> dev.myclient.SkyPaint.painted > 0);
            context.runOnClient(client -> Modules.get("sky").settings.get(0).set(0));
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 12");

            // Шляпа, шлейф и броня — от третьего лица.
            for (String slot : new String[]{"head diamond_helmet", "chest diamond_chestplate", "legs diamond_leggings", "feet diamond_boots"}) {
                world.getServer().runCommand("item replace entity @p armor." + slot.replace(" ", " with "));
            }
            context.runOnClient(client -> client.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT));
            context.waitTicks(20);
            context.getInput().pressKey(GLFW.GLFW_KEY_SPACE);
            context.waitTicks(8);
            context.takeScreenshot("5h-hat-armor");
            context.runOnClient(client -> client.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON));

            // Инвентарь и сундук в стекле.
            context.getInput().pressKey(GLFW.GLFW_KEY_E);
            context.waitForScreen(net.minecraft.client.gui.screen.ingame.InventoryScreen.class);
            context.waitTicks(10);
            context.takeScreenshot("5i-inventory");
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);
            world.getServer().runCommand("execute at @p run setblock ~ ~ ~2 chest");
            world.getServer().runCommand("execute at @p run item replace block ~ ~ ~2 container.4 with golden_apple 7");
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 35");
            context.waitTicks(20);
            context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            context.waitForScreen(net.minecraft.client.gui.screen.ingame.GenericContainerScreen.class);
            context.waitTicks(10);
            context.takeScreenshot("5c-chest");
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);
            world.getServer().runCommand("execute at @p run setblock ~ ~ ~2 air");
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 12");
            context.waitTicks(10);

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
            context.waitTicks(9);
            check(context, "эффект убийства", () -> dev.myclient.World3D.kills() > 0);
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 4");
            context.waitTicks(2);
            context.takeScreenshot("7-kill");
            context.waitTicks(15);
            context.takeScreenshot("7b-kill-burst");
            context.waitTicks(8);
            context.takeScreenshot("7c-kill-sand");
            check(context, "модель убитого разлетается", () -> dev.myclient.World3D.bursts() > 0);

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

            // «Буст FPS» меняет настройки и возвращает их обратно.
            int before = context.computeOnClient(client -> client.options.getViewDistance().getValue());
            context.runOnClient(client -> Modules.get("fps").enabled = true);
            context.waitTicks(10);
            check(context, "буст снижает дальность", () ->
                    net.minecraft.client.MinecraftClient.getInstance().options.getViewDistance().getValue() <= 6);
            context.runOnClient(client -> Modules.get("fps").enabled = false);
            context.waitTicks(10);
            check(context, "настройки возвращаются", () ->
                    net.minecraft.client.MinecraftClient.getInstance().options.getViewDistance().getValue() == before);

            // «Графика»: шейдеры включаются, своё небо рисуется поверх их неба.
            context.runOnClient(client -> Modules.get("graphics").enabled = true);
            context.waitTicks(200);
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 30 -8");
            context.waitTicks(60);
            context.takeScreenshot("9c-graphics-sky");
            context.runOnClient(client -> Modules.get("sky").enabled = false);
            context.waitTicks(20);
            context.takeScreenshot("9d-graphics");

            // Неон поверх шейдеров: шляпа, шлейф, рамка блока и ромбы.
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 20");
            context.runOnClient(client -> client.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_BACK));
            context.waitTicks(40);
            context.takeScreenshot("9e-graphics-hat");
            context.runOnClient(client -> client.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON));
            world.getServer().runCommand("execute at @p run summon pig ~ ~ ~3 {NoAI:1b,Silent:1b}");
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 20");
            context.waitTicks(40);
            context.takeScreenshot("9f-graphics-pig");
            world.getServer().runCommand("kill @e[type=pig]");
            context.runOnClient(client -> Modules.get("graphics").enabled = false);
            context.waitTicks(100);

            // Сцена для сравнения графики: вода, дерево, стекло, металл и фонари.
            context.runOnClient(client -> {
                for (var m : Modules.all()) m.enabled = false;
                client.options.getViewDistance().setValue(10);
                Modules.get("fps_hud").enabled = true;
            });
            world.getServer().runCommand("kill @e[type=!player]");
            world.getServer().runCommand("gamerule advance_time false");
            for (String command : new String[]{
                    "fill ~-1 ~ ~-1 ~1 ~1 ~1 polished_andesite",
                    "fill ~-9 ~-3 ~3 ~9 ~-1 ~22 water",
                    "fill ~-9 ~-1 ~23 ~9 ~-1 ~24 polished_blackstone",
                    "fill ~-7 ~ ~23 ~-3 ~4 ~23 quartz_block",
                    "fill ~-6 ~1 ~23 ~-4 ~3 ~23 glass",
                    "fill ~3 ~ ~23 ~5 ~3 ~23 iron_block",
                    "fill ~6 ~ ~23 ~7 ~2 ~23 gold_block",
                    "fill ~-2 ~ ~23 ~0 ~1 ~23 diamond_block",
                    "place feature minecraft:fancy_oak ~-11 ~ ~15",
                    "place feature minecraft:birch ~11 ~ ~12",
                    "place feature minecraft:spruce ~10 ~ ~22",
                    "setblock ~-5 ~ ~9 polished_andesite", "setblock ~-5 ~1 ~9 lantern",
                    "setblock ~5 ~ ~13 polished_andesite", "setblock ~5 ~1 ~13 sea_lantern",
                    "setblock ~1 ~ ~23 glowstone", "setblock ~2 ~ ~23 glowstone"}) {
                world.getServer().runCommand("execute at @p run " + command);
            }
            world.getServer().runCommand("execute at @p run tp @p ~ ~2 ~ 0 14");
            context.runOnClient(client -> client.options.hudHidden = true);
            // Без графики и три уровня качества; кадры в секунду пишутся в лог для сравнения.
            String[] levels = {"vanilla", "fast", "medium", "shaders"};
            for (int level = 0; level < levels.length; level++) {
                int quality = level - 1;
                context.runOnClient(client -> {
                    var graphics = Modules.get("graphics");
                    for (var setting : graphics.settings) if (quality >= 0 && setting.key.equals("quality")) setting.set(quality);
                    graphics.enabled = quality >= 0;
                });
                context.waitTicks(200);
                String name = levels[level];
                for (var time : new String[][]{{"day", "3000"}, {"sunset", "12200"}, {"night", "18000"}}) {
                    world.getServer().runCommand("time set " + time[1]);
                    context.waitTicks(60);
                    context.takeScreenshot("9g-" + name + "-" + time[0]);
                    context.runOnClient(client -> System.out.println("FPS " + name + " " + time[0] + " " + client.getCurrentFps()));
                }
            }
            context.runOnClient(client -> Modules.get("particles").enabled = true);
            context.waitTicks(160);
            context.takeScreenshot("9h-particles");
            // «Яркость» ночью: с графикой и без.
            context.runOnClient(client -> {
                Modules.get("particles").enabled = false;
                Modules.get("bright").enabled = true;
            });
            context.waitTicks(40);
            context.takeScreenshot("9i-bright-shaders");
            context.runOnClient(client -> Modules.get("graphics").enabled = false);
            context.waitTicks(100);
            context.takeScreenshot("9i-bright-vanilla");
            context.runOnClient(client -> {
                client.options.write();
                Modules.get("bright").enabled = false;
            });
            context.runOnClient(client -> {
                client.options.hudHidden = false;
                Modules.get("graphics").enabled = false;
            });
            world.getServer().runCommand("time set noon");
            context.waitTicks(100);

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

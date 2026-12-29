package dev.myclient.test;

import dev.myclient.MenuScreen;
import dev.myclient.Module;
import dev.myclient.Modules;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screen.ChatScreen;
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

    private static void drag(ClientGameTestContext context, int[] from, int[] to) {
        double scale = context.computeOnClient(client -> (double) client.getWindow().getScaleFactor());
        context.getInput().setCursorPos(from[0] * scale, from[1] * scale);
        context.waitTicks(2);
        context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
        context.getInput().setCursorPos(to[0] * scale, to[1] * scale);
        context.waitTicks(5);
        context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        context.waitTicks(3);
    }

    private static int[] row(ClientGameTestContext context, String id) {
        return context.computeOnClient(client -> ((MenuScreen) client.currentScreen).rowCenter(id));
    }

    private static void key(ClientGameTestContext context, int key) {
        context.getInput().holdKeyFor(key, 3);
        context.waitTicks(3);
    }

    private static void check(ClientGameTestContext context, String what, java.util.function.BooleanSupplier ok) {
        boolean passed = context.computeOnClient(client -> ok.getAsBoolean());
        if (!passed) throw new AssertionError("Не работает: " + what);
    }

    private static void copyShaders() {
        String from = System.getenv("MOON_SHADERS");
        if (from == null) return;
        try {
            java.nio.file.Path to = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("shaderpacks");
            java.nio.file.Files.createDirectories(to);
            for (String name : new String[]{"MoonFast.zip", "MoonBeautiful.zip"}) {
                java.nio.file.Files.copy(java.nio.file.Path.of(from, name), to.resolve(name),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(1600, 900);
        context.waitTicks(40);
        context.takeScreenshot("0-title");
        // Экран загрузки: перечитываем ресурсы и снимаем, пока он на экране.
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
        context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        context.waitForScreen(net.minecraft.client.gui.screen.TitleScreen.class);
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
            click(context, row(context, "ruler"), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "ЛКМ включает функцию", () -> Modules.get("ruler").enabled);
            click(context, row(context, "ruler"), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "ЛКМ выключает функцию", () -> !Modules.get("ruler").enabled);
            click(context, row(context, "circle"), GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            context.waitTicks(10);
            context.takeScreenshot("3-settings");
            click(context, row(context, "circle"), GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            click(context, row(context, "sky"), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "колонка Мир включает цвет неба", () -> Modules.get("sky").enabled);
            // Клавиша на функцию: колёсиком по карточке, потом клавиша.
            click(context, row(context, "sky"), GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
            context.getInput().pressKey(GLFW.GLFW_KEY_K);
            context.waitTicks(3);
            check(context, "клавиша назначается", () -> Modules.get("sky").key == GLFW.GLFW_KEY_K);
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);
            key(context, GLFW.GLFW_KEY_K);
            check(context, "клавиша переключает функцию", () -> !Modules.get("sky").enabled);
            key(context, GLFW.GLFW_KEY_K);
            check(context, "клавиша включает обратно", () -> Modules.get("sky").enabled);
            context.getInput().holdKeyFor(GLFW.GLFW_KEY_RIGHT_SHIFT, 3);
            context.waitForScreen(MenuScreen.class);
            context.waitTicks(20);
            context.getInput().typeChars("огонь");
            context.waitTicks(10);
            context.takeScreenshot("4-search");
            click(context, row(context, "low_fire"), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "поиск находит огонь", () -> Modules.get("low_fire").enabled);
            check(context, "настройки сохраняются в файл", () -> {
                Modules.get("low_fire").enabled = false;
                Modules.load();
                return Modules.get("low_fire").enabled;
            });
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);
            context.runOnClient(client -> Modules.get("low_fire").enabled = false);
            context.waitTicks(40);
            context.takeScreenshot("5-black-sky");

            context.runOnClient(client -> {
                Modules.get("watermark").enabled = true;
                Modules.get("keys").enabled = true;
            });
            context.waitTicks(20);

            // Перетаскивание при открытом чате.
            context.getInput().pressKey(options -> options.chatKey);
            context.waitForScreen(ChatScreen.class);
            context.waitTicks(10);
            int[] mark = context.computeOnClient(client -> dev.myclient.Layout.rect("watermark").clone());
            drag(context, new int[]{mark[0] + 5, mark[1] + 5}, new int[]{150, 80});
            check(context, "элемент перетаскивается", () -> dev.myclient.Layout.rect("watermark")[0] > 100
                    && dev.myclient.Layout.rect("watermark")[1] > 50);
            // Колёсико меняет размер элемента.
            int[] moved = context.computeOnClient(client -> dev.myclient.Layout.rect("keys").clone());
            double factor = context.computeOnClient(client -> (double) client.getWindow().getScaleFactor());
            context.getInput().setCursorPos((moved[0] + 20) * factor, (moved[1] + 10) * factor);
            context.waitTicks(2);
            context.getInput().scroll(3);
            context.waitTicks(10);
            check(context, "размер меняется колёсиком", () -> dev.myclient.Layout.scale("keys") > 1.1f);
            context.takeScreenshot("5b-editor");
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);
            context.runOnClient(client -> {
                for (Module m : Modules.all()) m.enabled = !m.id.equals("shaders");
                Modules.get("sky").settings.get(2).set(90);
            });
            context.waitTicks(60);
            context.takeScreenshot("6-all-on");
            MixinEnvironment.getCurrentEnvironment().audit();

            // Линейка, круг, блоки в руке, здоровье мобов, тёмные блоки, метки.
            context.runOnClient(client -> {
                for (Module m : Modules.all()) m.enabled = false;
                for (String id : new String[]{"block", "ruler", "circle", "held", "mobhp", "marks", "food", "target"}) {
                    Modules.get(id).enabled = true;
                }
                client.options.setPerspective(Perspective.FIRST_PERSON);
            });
            world.getServer().runCommand("kill @e[type=!player]");
            world.getServer().runCommand("item replace entity @p weapon.mainhand with stone 64");
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 40");
            context.waitTicks(30);
            key(context, GLFW.GLFW_KEY_B);
            key(context, GLFW.GLFW_KEY_N);
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 30 30");
            context.waitTicks(20);
            key(context, GLFW.GLFW_KEY_B);
            check(context, "линейка ставит две точки", () -> dev.myclient.Tools.from != null && dev.myclient.Tools.to != null);
            check(context, "метка ставится", () -> dev.myclient.Tools.here(net.minecraft.client.MinecraftClient.getInstance()).size() == 1);
            context.takeScreenshot("7a-ruler");
            key(context, GLFW.GLFW_KEY_B);
            check(context, "третье нажатие убирает линейку", () -> dev.myclient.Tools.from == null);
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 25");
            context.waitTicks(20);
            key(context, GLFW.GLFW_KEY_V);
            check(context, "круг ставится", () -> dev.myclient.Tools.center != null && dev.myclient.Tools.shape().size() > 20);
            world.getServer().runCommand("execute at @p run tp @p ~ ~3 ~-4 0 35");
            context.waitTicks(15);
            context.takeScreenshot("7b-circle");
            key(context, GLFW.GLFW_KEY_N);
            context.runOnClient(client -> Modules.get("circle").enabled = false);
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 10");
            world.getServer().runCommand("execute at @p run summon pig ~1 ~ ~4 {NoAI:1b,Health:6f}");
            world.getServer().runCommand("execute at @p run summon cow ~-1 ~ ~4 {NoAI:1b}");
            context.waitTicks(30);
            context.takeScreenshot("7c-mobs");
            world.getServer().runCommand("kill @e[type=!player]");
            world.getServer().runCommand("item replace entity @p weapon.mainhand with diamond_sword");

            // PvP и визуалы.
            context.runOnClient(client -> {
                for (Module m : Modules.all()) m.enabled = false;
                for (String id : new String[]{"crosshair", "target", "combo", "reach", "cps", "marker", "ring", "hit", "jump", "air"}) {
                    Modules.get(id).enabled = true;
                }
            });
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 25");
            world.getServer().runCommand("execute at @p run summon pig ~ ~ ~2.2 {NoAI:1b}");
            context.waitTicks(30);
            context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(4);
            context.takeScreenshot("7d-pvp");
            context.runOnClient(client -> {
                Modules.get("trail").enabled = true;
                Modules.get("hat").enabled = true;
                client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            });
            context.getInput().holdKey(GLFW.GLFW_KEY_A);
            context.getInput().holdKeyFor(GLFW.GLFW_KEY_SPACE, 2);
            context.waitTicks(6);
            context.takeScreenshot("7e-visuals");
            context.getInput().releaseKey(GLFW.GLFW_KEY_A);
            context.runOnClient(client -> {
                for (Module m : Modules.all()) m.enabled = false;
                client.options.setPerspective(Perspective.FIRST_PERSON);
            });
            world.getServer().runCommand("kill @e[type=!player]");
            context.waitTicks(10);

            // Студия скинов, звук крита и код для друга.
            context.getInput().holdKeyFor(GLFW.GLFW_KEY_RIGHT_SHIFT, 3);
            context.waitForScreen(MenuScreen.class);
            context.waitTicks(20);
            click(context, context.computeOnClient(c -> ((MenuScreen) c.currentScreen).bottomCenter(2)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitForScreen(dev.myclient.StudioScreen.class);
            context.waitTicks(20);
            click(context, context.computeOnClient(c -> ((dev.myclient.StudioScreen) c.currentScreen).presetCenter(0)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(10);
            context.takeScreenshot("14-studio");
            click(context, context.computeOnClient(c -> ((dev.myclient.StudioScreen) c.currentScreen).buttonCenter(0)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(20);
            context.waitFor(c -> c.getOverlay() == null, 1200);
            check(context, "скин надет и игра его видит", () -> {
                var c = net.minecraft.client.MinecraftClient.getInstance();
                var found = c.getResourceManager().getResource(net.minecraft.util.Identifier.ofVanilla("textures/item/diamond_sword.png"));
                return found.isPresent() && found.get().getPackId().contains("moon-studio");
            });
            // Готовый меч на холст и комплект брони целиком.
            click(context, context.computeOnClient(c -> ((dev.myclient.StudioScreen) c.currentScreen).tileCenter(1)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(10);
            context.takeScreenshot("14d-sword-design");
            click(context, context.computeOnClient(c -> ((dev.myclient.StudioScreen) c.currentScreen).tabCenter(1)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(10);
            click(context, context.computeOnClient(c -> ((dev.myclient.StudioScreen) c.currentScreen).tileCenter(0)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(20);
            context.waitFor(c -> c.getOverlay() == null, 1200);
            check(context, "комплект брони надет на тело", () -> {
                var c = net.minecraft.client.MinecraftClient.getInstance();
                var found = c.getResourceManager().getResource(net.minecraft.util.Identifier.ofVanilla("textures/entity/equipment/humanoid/diamond.png"));
                return found.isPresent() && found.get().getPackId().contains("moon-studio");
            });
            context.takeScreenshot("14e-armor");
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(MenuScreen.class);
            context.waitTicks(10);
            context.runOnClient(c -> Modules.get("critsound").enabled = true);
            click(context, context.computeOnClient(c -> ((MenuScreen) c.currentScreen).bottomCenter(3)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "код копируется", () -> net.minecraft.client.MinecraftClient.getInstance().keyboard.getClipboard().startsWith("MOON1:"));
            context.runOnClient(c -> Modules.get("critsound").enabled = false);
            click(context, context.computeOnClient(c -> ((MenuScreen) c.currentScreen).bottomCenter(4)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            click(context, context.computeOnClient(c -> ((MenuScreen) c.currentScreen).bottomCenter(4)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "код возвращает настройки", () -> Modules.get("critsound").enabled);
            context.waitTicks(20);
            context.waitFor(c -> c.getOverlay() == null, 1200);
            context.takeScreenshot("14b-code");
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);
            world.getServer().runCommand("item replace entity @p weapon.mainhand with diamond_sword");
            context.waitTicks(20);
            context.takeScreenshot("14c-sword");
            for (String slot : new String[]{"head helmet", "chest chestplate", "legs leggings", "feet boots"}) {
                String[] part = slot.split(" ");
                world.getServer().runCommand("item replace entity @p armor." + part[0] + " with diamond_" + part[1]);
            }
            context.runOnClient(c -> c.options.setPerspective(Perspective.THIRD_PERSON_FRONT));
            context.waitTicks(20);
            context.takeScreenshot("14f-armor-worn");
            context.runOnClient(c -> c.options.setPerspective(Perspective.FIRST_PERSON));

            // Ромбики, свап, растяг, цвет удара.
            world.getServer().runCommand("gamemode survival @p");
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 8");
            world.getServer().runCommand("execute at @p run summon pig ~ ~ ~5 {NoAI:1b}");
            world.getServer().runCommand("item replace entity @p weapon.offhand with totem_of_undying");
            world.getServer().runCommand("item replace entity @p hotbar.3 with golden_apple 3");
            context.runOnClient(c -> {
                for (String id : new String[]{"rhombs", "swap", "hitcolor", "binds"}) Modules.get(id).enabled = true;
            });
            context.waitTicks(30);
            context.takeScreenshot("15a-rhombs");
            key(context, GLFW.GLFW_KEY_G);
            context.waitTicks(10);
            check(context, "свап берёт яблоко", () -> net.minecraft.client.MinecraftClient.getInstance().player
                    .getOffHandStack().isOf(net.minecraft.item.Items.GOLDEN_APPLE));
            key(context, GLFW.GLFW_KEY_G);
            context.waitTicks(10);
            check(context, "свап возвращает тотем", () -> net.minecraft.client.MinecraftClient.getInstance().player
                    .getOffHandStack().isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING));
            context.getInput().pressKey(options -> options.inventoryKey);
            context.waitTicks(3);
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);
            context.runOnClient(c -> Modules.get("aspect").enabled = true);
            context.waitTicks(10);
            context.takeScreenshot("15b-aspect");
            context.runOnClient(c -> {
                for (Module m : Modules.all()) m.enabled = false;
            });
            world.getServer().runCommand("kill @e[type=!player]");
            world.getServer().runCommand("item replace entity @p weapon.offhand with air");
            world.getServer().runCommand("gamemode creative @p");
            context.waitTicks(10);

            // Яркость не выдаёт эффект ночного зрения.
            world.getServer().runCommand("time set midnight");
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 45");
            context.runOnClient(client -> Modules.get("spawn").enabled = true);
            context.waitTicks(60);
            check(context, "тёмные блоки найдены", () -> !dev.myclient.Tools.DARK.isEmpty());
            context.takeScreenshot("7f-dark");
            context.runOnClient(client -> Modules.get("spawn").enabled = false);
            context.runOnClient(client -> Modules.get("light").enabled = true);
            context.waitTicks(40);
            check(context, "яркость не видна в списке эффектов", () -> dev.myclient.MyClient.hidden(
                    net.minecraft.client.MinecraftClient.getInstance().player
                            .getStatusEffect(net.minecraft.entity.effect.StatusEffects.NIGHT_VISION)));
            context.runOnClient(client -> Modules.get("potions").enabled = true);
            context.getInput().pressKey(options -> options.inventoryKey);
            context.waitTicks(10);
            context.takeScreenshot("7g-inventory");
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);
            context.waitTicks(10);
            context.takeScreenshot("7f-bright");
            context.runOnClient(client -> Modules.get("light").enabled = false);
            world.getServer().runCommand("time set 1000");
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 10");
            // Шейдеры: оба набора.
            copyShaders();
            for (int pack = 0; pack < 2; pack++) {
                int index = pack;
                context.runOnClient(client -> {
                    Modules.get("shaders").settings.get(0).set(index);
                    Modules.get("shaders").enabled = true;
                });
                context.waitTicks(100);
                context.takeScreenshot("9-shaders-" + pack);
                context.getInput().holdKeyFor(GLFW.GLFW_KEY_RIGHT_SHIFT, 3);
                context.waitForScreen(MenuScreen.class);
                context.waitTicks(20);
                context.takeScreenshot("9-shaders-menu-" + pack);
                context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
                context.waitForScreen(null);
            }
            context.getInput().holdKeyFor(GLFW.GLFW_KEY_RIGHT_SHIFT, 3);
            context.waitForScreen(MenuScreen.class);
            click(context, row(context, "shaders"), GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            context.waitTicks(20);
            click(context, context.computeOnClient(client -> ((MenuScreen) client.currentScreen).graphicsCenter()),
                    GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(20);
            context.takeScreenshot("9-shader-settings");
            check(context, "открываются настройки графики", () -> net.minecraft.client.MinecraftClient.getInstance()
                    .currentScreen.getClass().getName().contains("ShaderPackScreen"));
            context.runOnClient(client -> {
                client.setScreen(null);
                Modules.get("shaders").enabled = false;
            });
            context.waitTicks(40);
            context.runOnClient(client -> {
                Modules.get("time").enabled = true;
                Modules.get("no_fog").enabled = true;
            });
            context.waitTicks(40);
            check(context, "своё время суток", () -> net.minecraft.client.MinecraftClient.getInstance()
                    .world.getTimeOfDay() == 12000);
            context.takeScreenshot("9b-evening");
            context.runOnClient(client -> {
                Modules.get("time").enabled = false;
                Modules.get("no_fog").enabled = false;
            });

            // «Максимум FPS» меняет настройки игры и возвращает их обратно.
            int far = context.computeOnClient(client -> client.options.getViewDistance().getValue());
            context.runOnClient(client -> {
                client.options.getViewDistance().setValue(10);
                Modules.get("opt_all").enabled = true;
            });
            context.waitTicks(20);
            check(context, "оптимизация включается", () -> net.minecraft.client.MinecraftClient.getInstance()
                    .options.getViewDistance().getValue() == 6);
            context.getInput().holdKeyFor(GLFW.GLFW_KEY_RIGHT_SHIFT, 3);
            context.waitForScreen(MenuScreen.class);
            context.waitTicks(20);
            context.takeScreenshot("7h-boost");
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);
            context.runOnClient(client -> Modules.get("opt_all").enabled = false);
            context.waitTicks(20);
            check(context, "настройки возвращаются", () -> net.minecraft.client.MinecraftClient.getInstance()
                    .options.getViewDistance().getValue() == 10);
            context.runOnClient(client -> client.options.getViewDistance().setValue(far));

            // Цвет неба поверх шейдеров.
            context.runOnClient(client -> {
                for (Module m : Modules.all()) m.enabled = false;
                Modules.get("shaders").enabled = true;
                Modules.get("sky").enabled = true;
                Modules.get("sky").settings.get(0).set(120);
                Modules.get("sky").settings.get(2).set(160);
            });
            world.getServer().runCommand("execute at @p run tp @p ~ ~ ~ 0 0");
            context.waitTicks(100);
            context.takeScreenshot("10-sky-shaders");
            context.runOnClient(client -> {
                Modules.get("shaders").enabled = false;
                Modules.get("sky").enabled = false;
                Modules.get("sky").settings.get(2).set(90);
            });
            context.waitTicks(40);
            // Новые элементы на экране.
            world.getServer().runCommand("gamemode survival @p");
            world.getServer().runCommand("item replace entity @p weapon.offhand with totem_of_undying");
            world.getServer().runCommand("give @p arrow 32");
            world.getServer().runCommand("item replace entity @p armor.head with iron_helmet[damage=155]");
            context.runOnClient(client -> {
                for (String id : new String[]{"items", "death", "warn", "armor", "keys", "coords", "watermark", "food", "marks", "potions"}) {
                    Modules.get(id).enabled = true;
                }
            });
            world.getServer().runCommand("damage @p 16 minecraft:generic");
            context.waitTicks(30);
            context.takeScreenshot("11-hud");
            context.runOnClient(client -> {
                for (Module m : Modules.all()) m.enabled = false;
            });
            // Обычные кнопки игры тоже стеклянные.
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitTicks(20);
            context.takeScreenshot("12-pause");
            context.runOnClient(client -> client.setScreen(
                    new net.minecraft.client.gui.screen.option.SoundOptionsScreen(client.currentScreen, client.options)));
            context.waitTicks(20);
            context.takeScreenshot("13-sliders");
            context.runOnClient(client -> client.setScreen(null));
            context.waitTicks(10);

            // Кнопки «Выключить всё» и «Сбросить всё».
            context.runOnClient(client -> client.options.setPerspective(Perspective.FIRST_PERSON));
            context.getInput().holdKeyFor(GLFW.GLFW_KEY_RIGHT_SHIFT, 3);
            context.waitForScreen(MenuScreen.class);
            context.waitTicks(20);
            context.takeScreenshot("8-buttons");
            click(context, context.computeOnClient(client -> ((MenuScreen) client.currentScreen).bottomCenter(0)), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "выключить всё", () -> {
                for (Module m : Modules.all()) if (m.enabled) return false;
                return Modules.get("sky").num("b") == 90;
            });
            int[] reset = context.computeOnClient(client -> ((MenuScreen) client.currentScreen).bottomCenter(1));
            click(context, reset, GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "сброс ждёт подтверждения", () -> Modules.get("sky").num("b") == 90);
            click(context, reset, GLFW.GLFW_MOUSE_BUTTON_LEFT);
            check(context, "сброс настроек", () -> Modules.get("sky").num("b") == 0 && dev.myclient.Layout.saved() == 0);
            context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            context.waitForScreen(null);
            context.runOnClient(client -> {
                for (Module m : Modules.all()) m.enabled = false;
                client.options.setPerspective(Perspective.FIRST_PERSON);
            });
            context.waitTicks(20);
        }
    }
}

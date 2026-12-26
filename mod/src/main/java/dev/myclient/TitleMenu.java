package dev.myclient;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Главное меню в стиле лаунчера. Кнопки игры остаются настоящими, меняются только их вид и место. */
public final class TitleMenu {
    private record Item(ClickableWidget widget, String label) {}

    private static final Style TITLE = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("myclient", "title")));

    private TitleMenu() {}

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof TitleScreen)) return;
            List<Item> items = new ArrayList<>();
            for (ClickableWidget widget : Screens.getButtons(screen)) {
                String key = widget.getMessage().getContent() instanceof TranslatableTextContent t ? t.getKey() : "";
                int index = switch (key) {
                    case "menu.singleplayer" -> 0;
                    case "menu.multiplayer" -> 1;
                    case "menu.options" -> 2;
                    case "menu.quit" -> 3;
                    default -> -1;
                };
                // Realms, значки языка и специальных возможностей, подпись Mojang.
                if (index < 0) {
                    widget.visible = false;
                    continue;
                }
                String[] labels = {"Одиночная игра", "Сетевая игра", "Настройки", "Выйти"};
                widget.setDimensions(W, H);
                widget.setPosition(X, top(height) + index * (H + 3));
                items.add(new Item(widget, labels[index]));
            }
            // Родную кнопку не рисуем, иначе её углы выглядывают из-под нашей. Нажатия работают как раньше.
            ScreenEvents.beforeRender(screen).register((s, g, mx, my, delta) -> items.forEach(i -> i.widget.setAlpha(0f)));
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> draw(g, items, s.width, s.height));
        });
    }

    private static final int X = 32, W = 130, H = 20;

    private static int top(int height) { return height / 2 - 24; }

    /** Центр кнопки по её номеру сверху вниз — нужен проверке в игре. */
    public static int[] buttonCenter(int width, int height, int index) {
        return new int[]{X + W / 2, top(height) + index * (H + 3) + H / 2};
    }

    private static void draw(DrawContext g, List<Item> items, int width, int height) {
        var font = MinecraftClient.getInstance().textRenderer;
        Draw.moon(g, X + 8, top(height) - 26, 8, 0xFF8FC2FF);
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(X + 22, top(height) - 34);
        g.getMatrices().scale(1.6f, 1.6f);
        g.drawText(font, Text.literal("Moon Visuals").setStyle(TITLE), 0, 0, 0xFFFFFFFF, false);
        g.getMatrices().popMatrix();
        g.drawText(font, Ui.text("1.21.11"), X + 23, top(height) - 17, 0xFF66749A, false);

        for (Item item : items) {
            ClickableWidget w = item.widget;
            boolean hover = w.isHovered() || w.isSelected();
            float on = Anim.to("title." + item.label, hover ? 1f : 0f, 16f, 0f);
            int x = w.getX(), y = w.getY();
            Draw.round(g, x, y, W, H, 3, ((int) (0x14 + on * 0x22) << 24) | 0xFFFFFF);
            g.fill(x, y + 3, x + 2, y + H - 3, ((int) (on * 255) << 24) | 0x4A9CFF);
            g.drawText(font, Ui.text(item.label), x + 9 + Math.round(on * 3), y + 6, hover ? 0xFFFFFFFF : 0xFFC4CCE0, false);
        }
    }
}

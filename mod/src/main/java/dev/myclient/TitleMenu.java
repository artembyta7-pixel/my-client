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

/** Главное меню в стиле клиента. Кнопки игры остаются настоящими, меняются только их вид и место. */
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
                widget.setPosition(left(width, index), top(height));
                items.add(new Item(widget, labels[index]));
            }
            // Родную кнопку не рисуем, иначе её углы выглядывают из-под нашей. Нажатия работают как раньше.
            ScreenEvents.beforeRender(screen).register((s, g, mx, my, delta) -> items.forEach(i -> i.widget.setAlpha(0f)));
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> draw(g, items, s.width, s.height));
        });
    }

    private static final int W = 108, H = 24, GAP = 4;

    /** Кнопки стоят в ряд внизу по центру. */
    private static int left(int width, int index) { return width / 2 - (4 * W + 3 * GAP) / 2 + index * (W + GAP); }

    private static int top(int height) { return height - 58; }

    /** Центр кнопки по её номеру слева направо — нужен проверке в игре. */
    public static int[] buttonCenter(int width, int height, int index) {
        return new int[]{left(width, index) + W / 2, top(height) + H / 2};
    }

    private static void draw(DrawContext g, List<Item> items, int width, int height) {
        var font = MinecraftClient.getInstance().textRenderer;
        Text name = Text.literal("MOON VISUALS").setStyle(TITLE);
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(width / 2f - font.getWidth(name), height * 0.36f);
        g.getMatrices().scale(2f, 2f);
        g.drawText(font, name, 0, 0, 0xFFFFFFFF, false);
        g.getMatrices().popMatrix();
        Draw.shade(g, width / 2f - 30, height * 0.36f + 26, 60, 3, 1.5f, 0xFF000000 | Modules.deep(), 0xFF000000 | Modules.light(), true, true);

        for (Item item : items) {
            ClickableWidget w = item.widget;
            boolean hover = w.isHovered() || w.isSelected();
            int x = w.getX(), y = w.getY();
            float on = Anim.to("title." + item.label, hover ? 1f : 0f, 12f, 0f);
            Panel.panel(g, x, y, W, H, 8, 1f);
            if (on > 0.02f) Panel.panel(g, x, y, W, H, 8, on, true);
            int tw = font.getWidth(Ui.text(item.label));
            g.drawText(font, Ui.text(item.label), x + (W - tw) / 2, y + 8, hover ? 0xFFFFFFFF : 0xFFB8BDC8, false);
        }
    }
}

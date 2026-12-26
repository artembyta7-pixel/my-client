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
    private record Item(ClickableWidget widget, String label, boolean primary) {}

    private static final Style TITLE = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("myclient", "title")));

    private TitleMenu() {}

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof TitleScreen)) return;
            List<Item> items = new ArrayList<>();
            int top = height / 2 - 14, half = 98;
            for (ClickableWidget widget : Screens.getButtons(screen)) {
                String key = widget.getMessage().getContent() instanceof TranslatableTextContent t ? t.getKey() : "";
                switch (key) {
                    case "menu.singleplayer" -> items.add(place(widget, "Одиночная игра", true, width / 2 - 100, top, 200, 28));
                    case "menu.multiplayer" -> items.add(place(widget, "Сетевая игра", false, width / 2 - 100, top + 34, 200, 24));
                    case "menu.options" -> items.add(place(widget, "Настройки", false, width / 2 - 100, top + 64, half, 22));
                    case "menu.quit" -> items.add(place(widget, "Выход", false, width / 2 + 100 - half, top + 64, half, 22));
                    // Realms, значки языка и специальных возможностей, подпись Mojang.
                    default -> widget.visible = false;
                }
            }
            // Родную кнопку не рисуем, иначе её углы выглядывают из-под нашей. Нажатия работают как раньше.
            ScreenEvents.beforeRender(screen).register((s, g, mx, my, delta) -> items.forEach(i -> i.widget.setAlpha(0f)));
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> draw(g, items, s.width, s.height));
        });
    }

    private static Item place(ClickableWidget widget, String label, boolean primary, int x, int y, int w, int h) {
        widget.setDimensions(w, h);
        widget.setPosition(x, y);
        return new Item(widget, label, primary);
    }

    /** Центр кнопки по её номеру сверху вниз — нужен проверке в игре. */
    public static int[] buttonCenter(int width, int height, int index) {
        int top = height / 2 - 14;
        return switch (index) {
            case 0 -> new int[]{width / 2, top + 14};
            case 1 -> new int[]{width / 2, top + 46};
            case 2 -> new int[]{width / 2 - 51, top + 75};
            default -> new int[]{width / 2 + 51, top + 75};
        };
    }

    private static void draw(DrawContext g, List<Item> items, int width, int height) {
        var font = MinecraftClient.getInstance().textRenderer;
        Text title = Text.literal("M O O N").setStyle(TITLE);
        float scale = 2.8f;
        float mx = width / 2f - font.getWidth(title) * scale / 2f, my = height / 2f - 80;
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(mx + 16, my);
        g.getMatrices().scale(scale, scale);
        g.drawText(font, title, 0, 0, 0xFFFFFFFF, false);
        g.getMatrices().popMatrix();
        Draw.moon(g, mx - 6, my + 11, 12, 0xFF8FC2FF);
        Text version = Ui.text("V I S U A L S   ·   1.21.11");
        g.drawText(font, version, (width - font.getWidth(version)) / 2, height / 2 - 40, 0xFF6C8AD0, false);

        for (Item item : items) {
            ClickableWidget w = item.widget;
            boolean hover = w.isHovered() || w.isSelected();
            int x = w.getX(), y = w.getY(), bw = w.getWidth(), bh = w.getHeight();
            int radius = 9;
            if (item.primary) {
                Draw.round(g, x - 1, y - 1, bw + 2, bh + 2, radius + 1, hover ? 0xFF9AD6FF : 0xFF4A86F5);
                Draw.round(g, x, y, bw, bh, radius, hover ? 0xFF3A74FF : 0xFF2456E6, hover ? 0xFF4AC4FF : 0xFF2C93F5);
            } else {
                Draw.round(g, x - 1, y - 1, bw + 2, bh + 2, radius + 1, hover ? 0xFF4A9CFF : 0xFF1D2C52);
                Draw.round(g, x, y, bw, bh, radius, hover ? 0xFF14244A : 0xFF0A1122);
            }
            Text label = Ui.text(item.label);
            g.drawText(font, label, x + (bw - font.getWidth(label)) / 2, y + (bh - 8) / 2, 0xFFFFFFFF, false);
        }
    }
}

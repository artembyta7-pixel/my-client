package dev.myclient;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;

import java.util.ArrayList;
import java.util.List;

/** Главное меню в стиле клиента. Кнопки игры остаются настоящими, меняются только их вид и место. */
public final class TitleMenu {
    private record Item(ClickableWidget widget, String label) {}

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
                widget.setPosition(left(width), top(height, index));
                items.add(new Item(widget, labels[index]));
            }
            // Родную кнопку не рисуем, иначе её углы выглядывают из-под нашей. Нажатия работают как раньше.
            ScreenEvents.beforeRender(screen).register((s, g, mx, my, delta) -> items.forEach(i -> i.widget.setAlpha(0f)));
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> draw(g, items, s.width, s.height));
        });
    }

    private static final int W = 170, H = 24, GAP = 1;

    /** Всё выровнено по одной левой линии. */
    private static int left(int width) { return Math.max(24, Math.round(width * 0.09f)); }

    private static int top(int height, int index) { return Math.round(height * 0.5f) + index * (H + GAP); }

    /** Центр кнопки по её номеру сверху вниз — нужен проверке в игре. */
    public static int[] buttonCenter(int width, int height, int index) {
        return new int[]{left(width) + W / 2, top(height, index) + H / 2};
    }

    private static void draw(DrawContext g, List<Item> items, int width, int height) {
        var font = MinecraftClient.getInstance().textRenderer;
        int x = left(width);
        // Один крупный тонкий месяц справа — единственное украшение экрана.
        float r = Math.min(height * 0.36f, width * 0.24f);
        float breathe = (float) Math.sin(System.nanoTime() / 1e9 * 0.25) * 0.04f;
        Draw.crescent(g, width * 0.72f, height * 0.47f, r, -0.55f + breathe, 0.13f, 0xFFDCE6FF);

        float unit = Math.min(4f, height / 80f);
        float y = height * 0.5f - 17 * unit;
        Lettering.draw(g, "MOON", x, y, unit, 0xFFDCE6FF);
        Lettering.draw(g, "VISUALS", x, y + 8.5f * unit, unit, 0xFFDCE6FF);

        for (Item item : items) {
            ClickableWidget w = item.widget;
            boolean hover = w.isHovered() || w.isSelected();
            int top = w.getY();
            float on = Anim.to("title." + item.label, hover ? 1f : 0f, 14f, 0f);
            g.fill(x, top + H, x + W, top + H + 1, Draw.mix(0x26DCE6FF, 0xFF3D8BFF, on));
            if (on > 0.05f) Draw.crescent(g, x + 5, top + H / 2f, 5f, -0.5f, 0.42f, ((int) (on * 255) << 24) | 0x3D8BFF);
            g.getMatrices().pushMatrix();
            g.getMatrices().translate(x + on * 16, 0);
            g.drawText(font, Ui.text(item.label), 0, top + 8, hover ? 0xFFFFFFFF : 0xFF9AA5C4, false);
            g.getMatrices().popMatrix();
        }
    }
}

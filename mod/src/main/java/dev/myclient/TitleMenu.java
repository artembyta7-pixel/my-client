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

    private static final int W = 164, H = 24, GAP = 5;

    private static int left(int width) { return Math.max(24, Math.round(width * 0.08f)); }

    private static int top(int height, int index) { return Math.round(height * 0.5f) + index * (H + GAP); }

    /** Центр кнопки по её номеру сверху вниз — нужен проверке в игре. */
    public static int[] buttonCenter(int width, int height, int index) {
        return new int[]{left(width) + W / 2, top(height, index) + H / 2};
    }

    private static void draw(DrawContext g, List<Item> items, int width, int height) {
        var font = MinecraftClient.getInstance().textRenderer;
        int x = left(width);
        // Большая луна справа, чуть заходит за край.
        int size = Math.round(Math.min(height * 1.02f, width * 0.66f));
        int drift = (int) Math.round(Math.sin(System.nanoTime() / 1e9 * 0.2) * 2);
        Sky.moon(g, width - size + size / 7, (height - size) / 2 + drift, size, 1f);

        float scale = Math.min(3.6f, height / 90f);
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(x, height * 0.5f - 24 * scale);
        g.getMatrices().scale(scale, scale);
        g.drawText(font, Ui.text("moon"), 0, 0, 0xFFE8EDFA, false);
        g.drawText(font, Ui.text("visuals"), 0, 10, 0xFFE8EDFA, false);
        g.getMatrices().popMatrix();

        for (Item item : items) {
            ClickableWidget w = item.widget;
            boolean hover = w.isHovered() || w.isSelected();
            int top = w.getY();
            float on = Anim.to("title." + item.label, hover ? 1f : 0f, 14f, 0f);
            Glass.panel(g, x, top, W, H, H / 2f, Draw.mix(0x3A2A3150, 0x80505A90, on), 1f);
            Sky.moon(g, x + 6, top + 4, 16, 0.35f + 0.65f * on);
            g.getMatrices().pushMatrix();
            g.getMatrices().translate(x + 28 + on * 5, 0);
            g.drawText(font, Ui.text(item.label), 0, top + 8, hover ? 0xFFFFFFFF : 0xFFBAC3E0, false);
            g.getMatrices().popMatrix();
        }
    }
}

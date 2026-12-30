package dev.myclient;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.TranslatableTextContent;

import java.util.ArrayList;
import java.util.List;

/**
 * Главное меню по макету: луна медленно крутится, руки покачиваются, внизу четыре кнопки.
 * Кнопки остаются настоящими кнопками игры, меняются только их вид и место.
 * Все числа — в точках макета 1672×941.
 */
public final class TitleMenu {
    private record Item(ClickableWidget widget, int index) {}

    private static final float W = 1672, H = 941;
    /** Левый край, ширина и размер картинки каждой кнопки. */
    private static final int[][] BUTTONS = {{222, 320}, {571, 293}, {893, 268}, {1191, 258}};
    private static final int BUTTON_Y = 774, BUTTON_H = 86;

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
                int[] r = rect(width, height, index);
                widget.setDimensions(r[2], r[3]);
                widget.setPosition(r[0], r[1]);
                items.add(new Item(widget, index));
            }
            ScreenEvents.beforeRender(screen).register((s, g, mx, my, delta) -> items.forEach(i -> i.widget.setAlpha(0f)));
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> draw(g, items, s.width, s.height));
        });
    }

    private static float unit(int width, int height) { return Math.min(width / W, height / H); }

    private static int[] rect(int width, int height, int index) {
        float u = unit(width, height);
        float left = (width - W * u) / 2, top = (height - H * u) / 2;
        return new int[]{Math.round(left + BUTTONS[index][0] * u), Math.round(top + BUTTON_Y * u),
                Math.round(BUTTONS[index][1] * u), Math.round(BUTTON_H * u)};
    }

    /** Центр кнопки по её номеру слева направо — нужен проверке в игре. */
    public static int[] buttonCenter(int width, int height, int index) {
        int[] r = rect(width, height, index);
        return new int[]{r[0] + r[2] / 2, r[1] + r[3] / 2};
    }

    private static void draw(DrawContext g, List<Item> items, int width, int height) {
        g.fill(0, 0, width, height, 0xFF000000);
        float u = unit(width, height);
        float left = (width - W * u) / 2, top = (height - H * u) / 2;
        double time = System.nanoTime() / 1e9;

        float cx = left + 837.5f * u, cy = top + 450.5f * u;
        Sky.image(g, "glow", cx - 320 * u, cy - 320 * u, 640 * u, 640 * u, 512, 512, 0xFFFFFFFF);
        // Полный оборот за минуту.
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(cx, cy);
        g.getMatrices().rotate((float) (time % 60 / 60 * Math.PI * 2));
        Sky.image(g, "moon", -233 * u, -233 * u, 466 * u, 466 * u, 466, 466, 0xFFFFFFFF);
        g.getMatrices().popMatrix();

        // Руки растут из краёв экрана и чуть заходят за них, чтобы при покачивании не было щели.
        hand(g, "hand_left", 0, top + 330 * u, 530, 210, u, Math.sin(time * 0.9), Math.cos(time * 0.63), false);
        hand(g, "hand_right", width, top + 340 * u, 522, 260, u, Math.sin(time * 0.9 + 2), Math.cos(time * 0.63 + 1), true);

        for (Item item : items) {
            ClickableWidget w = item.widget;
            boolean hover = w.isHovered() || w.isSelected();
            float on = Anim.to("title." + item.index, hover ? 1f : 0f, 14f, 0f);
            float grow = 1 + 0.04f * on;
            float bw = w.getWidth() * grow, bh = w.getHeight() * grow;
            float x = w.getX() - (bw - w.getWidth()) / 2, y = w.getY() - (bh - w.getHeight()) / 2;
            Sky.image(g, "button" + item.index, x, y, bw, bh, BUTTONS[item.index][1], BUTTON_H, 0xFFFFFFFF);
            if (on > 0.02f) Glass.panel(g, x + 2 * u, y + 3 * u, bw - 4 * u, bh - 7 * u, (bh - 7 * u) / 2, 0x22FFFFFF, on);
        }
    }

    private static void hand(DrawContext g, String name, float edge, float y, int w, int h, float u,
                             double swing, double lift, boolean right) {
        float reach = right ? -(float) swing * 9 * u : (float) swing * 9 * u;
        float x = right ? edge - (w - 16) * u + reach : -16 * u + reach;
        float pivotX = right ? edge : 0, pivotY = y + h * u * 0.5f;
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(pivotX, pivotY);
        g.getMatrices().rotate((float) (lift * 0.02) * (right ? -1 : 1));
        g.getMatrices().translate(-pivotX, -pivotY + (float) lift * 5 * u);
        Sky.image(g, name, x, y, w * u, h * u, w, h, 0xFFFFFFFF);
        g.getMatrices().popMatrix();
    }
}

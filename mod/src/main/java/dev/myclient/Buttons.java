package dev.myclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;

/** Вид стеклянных кнопок игры. */
public final class Buttons {
    private Buttons() {}

    public static void draw(DrawContext g, ClickableWidget w) {
        boolean hover = w.active && (w.isHovered() || w.isSelected());
        float on = Anim.to("button." + System.identityHashCode(w), hover ? 1f : 0f, 16f, 0f);
        float alpha = w.getAlpha() * (w.active ? 1f : 0.55f);
        float x = w.getX(), y = w.getY(), bw = w.getWidth(), bh = w.getHeight();
        Glass.panel(g, x, y, bw, bh, 7, alpha);
        if (on > 0.02f) Glass.panel(g, x, y, bw, bh, 7, alpha * on, true);
    }

    public static void slider(DrawContext g, int x, int y, int w, int h, boolean handle, float alpha) {
        Glass.panel(g, x, y, w, h, handle ? 4 : 7, alpha, handle);
    }
}

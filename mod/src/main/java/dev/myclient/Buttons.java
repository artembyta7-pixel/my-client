package dev.myclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;

/** Вид кнопок игры. */
public final class Buttons {
    private Buttons() {}

    public static void draw(DrawContext g, ClickableWidget w) {
        boolean hover = w.active && (w.isHovered() || w.isSelected());
        float on = Anim.to("button." + System.identityHashCode(w), hover ? 1f : 0f, 16f, 0f);
        float alpha = w.getAlpha() * (w.active ? 1f : 0.55f);
        float x = w.getX(), y = w.getY(), bw = w.getWidth(), bh = w.getHeight();
        Glass.panel(g, x, y, bw, bh, bh / 2f, Draw.mix(Glass.BODY, 0xE62E2F33, on), alpha);
    }

    public static void slider(DrawContext g, int x, int y, int w, int h, boolean handle, float alpha) {
        Glass.panel(g, x, y, w, h, Math.min(w, h) / 2f, handle ? 0xFFE8E9EC : Glass.BODY, alpha);
    }
}

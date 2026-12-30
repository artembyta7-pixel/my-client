package dev.myclient;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Картинки из папки gui. */
final class Sky {
    private Sky() {}

    static void image(DrawContext g, String name, float x, float y, float w, float h, int tw, int th, int color) {
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(x, y);
        g.getMatrices().scale(w / tw, h / th);
        g.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("myclient", "textures/gui/" + name + ".png"),
                0, 0, 0f, 0f, tw, th, tw, th, color);
        g.getMatrices().popMatrix();
    }
}

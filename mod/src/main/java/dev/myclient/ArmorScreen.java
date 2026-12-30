package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.texture.NativeImage;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** Наборы брони: слева материал и выбранный комплект, справа все наборы. */
public final class ArmorScreen extends Frame {
    private static final int COLUMNS = 12;
    private static final float LEFT = 132, TOP = 52, CELL = 28;

    private final Screen parent;
    /** Значки выбранного материала из игры и уже перекрашенные. */
    private final Map<Integer, int[]> originals = new HashMap<>(), painted = new HashMap<>();
    private int material = 4, picked;

    public ArmorScreen(Screen parent) {
        super("Наборы брони");
        this.parent = parent;
        picked = Math.max(0, Armor.chosen(material));
    }

    public int[] cellCenter(int i) { return screen(LEFT + (i % COLUMNS) * CELL + 13, TOP + (i / COLUMNS) * CELL + 13); }
    public int[] wearCenter() { return screen(59, 205); }

    private int[] icon(int part, int code) {
        return painted.computeIfAbsent(material * 10000 + code * 10 + part, k -> {
            int[] from = originals.computeIfAbsent(material * 10 + part, o -> {
                String path = "textures/item/" + Armor.MATERIALS[material] + "_" + Armor.PARTS[part] + ".png";
                try (NativeImage image = Pack.original(MinecraftClient.getInstance(), path)) {
                    return image == null ? new int[256] : Armor.pixels(image);
                } catch (IOException e) {
                    return new int[256];
                }
            });
            return Armor.paint(from, 16, 16, code, part == 1);
        });
    }

    private void draw(DrawContext g, int[] p, float x, float y, float scale) {
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(x, y);
        g.getMatrices().scale(scale, scale);
        for (int i = 0; i < p.length; i++) {
            if ((p[i] >>> 24) != 0) g.fill(i % 16, i / 16, i % 16 + 1, i / 16 + 1, p[i]);
        }
        g.getMatrices().popMatrix();
    }

    @Override
    void content(DrawContext g, double mx, double my) {
        button(g, "material", Armor.NAMES[material], 18, 110, 82, 18, false, mx, my);
        for (int part = 0; part < 4; part++) draw(g, icon(part, picked), 26 + (part % 2) * 34, 134 + (part / 2) * 30, 2f);
        button(g, "wear", "Надеть", 18, 196, 82, 18, picked == Armor.chosen(material), mx, my);
        button(g, "plain", "Обычная", 18, 217, 82, 18, false, mx, my);

        String name = Armor.COLORS[picked / Armor.PATTERNS.length] + " · " + Armor.PATTERNS[picked % Armor.PATTERNS.length];
        text(g, name, LEFT + (COLUMNS * CELL - textWidth(name)) / 2, 30, WHITE);
        for (int code = 0; code < Armor.TOTAL; code++) {
            float x = LEFT + (code % COLUMNS) * CELL, y = TOP + (code / COLUMNS) * CELL;
            boolean over = inside(mx, my, x, y, CELL - 2, CELL - 2);
            Draw.round(g, (int) x, (int) y, (int) CELL - 2, (int) CELL - 2, 6,
                    code == picked ? 0x66FFFFFF : over ? 0x40FFFFFF : 0x73000000);
            draw(g, icon(1, code), x + 1, y + 1, 1.5f);
        }
        String hint = "Материал — кнопка слева  ·  Esc — назад";
        small(g, hint, (W - textWidth(hint) * 0.75f) / 2, H + 6, SOFT);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = mouseX(), my = mouseY();
        if (inside(mx, my, 18, 110, 82, 18)) {
            material = Math.floorMod(material + (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? -1 : 1), Armor.NAMES.length);
        }
        for (int code = 0; code < Armor.TOTAL; code++) {
            if (inside(mx, my, LEFT + (code % COLUMNS) * CELL, TOP + (code / COLUMNS) * CELL, CELL - 2, CELL - 2)) picked = code;
        }
        if (inside(mx, my, 18, 196, 82, 18)) {
            Modules.get("armor").enabled = true;
            Armor.wear(material, picked);
        }
        if (inside(mx, my, 18, 217, 82, 18)) {
            Armor.wear(material, -1);
            Modules.get("armor").enabled = !Armor.CHOSEN.isEmpty();
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.getKeycode();
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_RIGHT_SHIFT) close();
        return true;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}

package dev.myclient;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/** Каталог мечей: сверху формы, ниже страницы с вариантами, слева выбранный. */
public final class SwordScreen extends Frame {
    private static final int COLUMNS = 12, ROWS = 6, PAGE = COLUMNS * ROWS;
    private static final int PAGES = (Swords.PER_SHAPE + PAGE - 1) / PAGE;
    private static final float LEFT = 132, TOP = 58, CELL = 28;

    private final Screen parent;
    private final Map<Integer, int[]> pictures = new HashMap<>();
    private int shape, page, picked;

    /** Материал, для которого выбирается меч. */
    private int material = 5;

    public SwordScreen(Screen parent) {
        super("Мечи");
        this.parent = parent;
        picked = Math.max(0, Swords.chosen(material));
        shape = picked / Swords.PER_SHAPE;
        page = picked % Swords.PER_SHAPE / PAGE;
    }

    /** Центры элементов — нужны проверке в игре. */
    public int[] cellCenter(int i) { return screen(LEFT + (i % COLUMNS) * CELL + 13, TOP + (i / COLUMNS) * CELL + 13); }
    public int[] shapeCenter(int i) { return screen(LEFT + (i % 6) * 56 + 27, 14 + (i / 6) * 19 + 8); }
    public int[] wearCenter() { return screen(59, 205); }
    public int[] materialCenter() { return screen(59, 119); }

    private void sword(DrawContext g, int code, float x, float y, float scale) {
        int[] p = pictures.computeIfAbsent(code, Swords::draw);
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(x, y);
        g.getMatrices().scale(scale, scale);
        for (int i = 0; i < p.length; i++) {
            if (p[i] != 0) g.fill(i % 16, i / 16, i % 16 + 1, i / 16 + 1, p[i]);
        }
        g.getMatrices().popMatrix();
    }

    @Override
    void content(DrawContext g, double mx, double my) {
        button(g, "material", Swords.NAMES[material], 18, 110, 82, 18, false, mx, my);
        sword(g, picked, 27, 128, 4f);
        button(g, "wear", "Надеть", 18, 196, 82, 18, picked == Swords.chosen(material), mx, my);
        button(g, "plain", "Обычный", 18, 217, 82, 18, false, mx, my);

        for (int i = 0; i < Swords.SHAPES.length; i++) {
            button(g, "shape" + i, Swords.SHAPES[i], LEFT + (i % 6) * 56, 14 + (i / 6) * 19, 54, 16, i == shape, mx, my);
        }
        for (int i = 0; i < PAGE; i++) {
            int index = page * PAGE + i;
            if (index >= Swords.PER_SHAPE) break;
            int code = shape * Swords.PER_SHAPE + index;
            float x = LEFT + (i % COLUMNS) * CELL, y = TOP + (i / COLUMNS) * CELL;
            boolean over = inside(mx, my, x, y, CELL - 2, CELL - 2);
            Draw.round(g, (int) x, (int) y, (int) CELL - 2, (int) CELL - 2, 6,
                    code == picked ? 0x66FFFFFF : over ? 0x40FFFFFF : 0x73000000);
            sword(g, code, x + 1, y + 1, 1.5f);
        }
        button(g, "back", "‹", LEFT + 100, 232, 24, 15, false, mx, my);
        button(g, "next", "›", LEFT + 214, 232, 24, 15, false, mx, my);
        String label = "Стр. " + (page + 1) + " из " + PAGES;
        text(g, label, LEFT + 169 - textWidth(label) / 2, 236, SOFT);
        String hint = "Материал — кнопка слева  ·  колёсико листает  ·  Esc — назад";
        small(g, hint, (W - textWidth(hint) * 0.75f) / 2, H + 6, SOFT);
    }

    private void turn(int by) { page = Math.floorMod(page + by, PAGES); }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = mouseX(), my = mouseY();
        if (inside(mx, my, 18, 110, 82, 18)) {
            material = Math.floorMod(material + (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? -1 : 1), Swords.NAMES.length);
            return true;
        }
        for (int i = 0; i < Swords.SHAPES.length; i++) {
            if (inside(mx, my, LEFT + (i % 6) * 56, 14 + (i / 6) * 19, 54, 16)) {
                shape = i;
                page = 0;
                return true;
            }
        }
        for (int i = 0; i < PAGE; i++) {
            int index = page * PAGE + i;
            if (index < Swords.PER_SHAPE
                    && inside(mx, my, LEFT + (i % COLUMNS) * CELL, TOP + (i / COLUMNS) * CELL, CELL - 2, CELL - 2)) {
                picked = shape * Swords.PER_SHAPE + index;
                return true;
            }
        }
        if (inside(mx, my, LEFT + 100, 232, 24, 15)) turn(-1);
        if (inside(mx, my, LEFT + 214, 232, 24, 15)) turn(1);
        if (inside(mx, my, 18, 196, 82, 18)) {
            Modules.get("sword").enabled = true;
            Swords.wear(material, picked);
        }
        if (inside(mx, my, 18, 217, 82, 18)) {
            Swords.wear(material, -1);
            Modules.get("sword").enabled = !Swords.CHOSEN.isEmpty();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        turn(vertical > 0 ? -1 : 1);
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

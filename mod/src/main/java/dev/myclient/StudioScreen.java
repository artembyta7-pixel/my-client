package dev.myclient;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/** Студия скинов: слева предметы, посередине холст, справа цвета и готовые раскраски. */
public final class StudioScreen extends Screen {
    private static final int CELL = 11, GRID = CELL * Studio.SIZE;
    private static final int LIST = 108, SIDE = 112, GAP = 8, TOTAL_W = LIST + GRID + SIDE + 2 * GAP, TOTAL_H = 212;
    private static final int WHITE = 0xFFFFFFFF, SOFT = 0xFFC3C8D2, MUTED = 0xFF7C828E;
    private static final String[] TOOLS = {"Кисть", "Ластик", "Заливка"};
    private static final String[] BUTTONS = {"Надеть", "Отменить", "Обычный", "Назад"};
    private static final int[] PALETTE = {
            0xFF000000, 0xFF3A3F4A, 0xFF8A909C, 0xFFFFFFFF, 0xFF7A1024, 0xFFE5384F, 0xFFFF8A4C, 0xFFFFC53D,
            0xFFFFF27A, 0xFF1F7A3D, 0xFF2FD07A, 0xFFB6F06B, 0xFF0F3D8C, 0xFF3D7BFF, 0xFF5CE1FF, 0xFF4B1D8F,
            0xFFA65CFF, 0xFFFF6FC0, 0xFF5A3A1E, 0xFF9A6A3A};

    private final Screen parent;
    private final long born = System.nanoTime();
    private final Deque<int[]> undo = new ArrayDeque<>();
    private int item;
    private int[] pixels;
    private int color = 0xFFE5384F, tool;
    private boolean painting, erasing, changed;

    public StudioScreen(Screen parent) {
        super(Text.literal("Студия скинов"));
        this.parent = parent;
        this.pixels = Studio.current(Studio.ITEMS[0][0]);
    }

    private int left() { return (width - TOTAL_W) / 2; }
    private int top() { return Math.max(14, (height - TOTAL_H) / 2 - 10); }
    private int gridX() { return left() + LIST + GAP; }
    private int sideX() { return gridX() + GRID + GAP; }

    private int[] listRect(int i) { return new int[]{left(), top() + i * 17, LIST, 16}; }
    private int[] toolRect(int i) { return new int[]{gridX() + i * 59, top() + GRID + 6, 58, 16}; }
    private int[] swatch(int i) { return new int[]{sideX() + 4 + (i % 5) * 21, top() + 56 + (i / 5) * 16, 19, 14}; }
    private int[] presetRect(int i) { return new int[]{sideX() + 4 + (i % 4) * 26, top() + 134 + (i / 4) * 18, 24, 16}; }
    private int[] buttonRect(int i) {
        return new int[]{sideX() + (i % 2) * 57, top() + 176 + (i / 2) * 19, 55, 17};
    }

    private static int[] center(int[] r) { return new int[]{r[0] + r[2] / 2, r[1] + r[3] / 2}; }

    /** Центры элементов — нужны проверке в игре. */
    public int[] presetCenter(int i) { return center(presetRect(i)); }
    public int[] buttonCenter(int i) { return center(buttonRect(i)); }
    public int[] cellCenter(int x, int y) {
        return new int[]{gridX() + x * CELL + CELL / 2, top() + y * CELL + CELL / 2};
    }

    private static boolean inside(double mx, double my, int[] r) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    private double mouseX() { return client.mouse.getScaledX(client.getWindow()); }
    private double mouseY() { return client.mouse.getScaledY(client.getWindow()); }

    private void text(DrawContext g, String s, int x, int y, int c) {
        g.drawText(textRenderer, Ui.text(s), x, y, c, false);
    }

    private void centered(DrawContext g, String s, int[] r, int c) {
        text(g, s, r[0] + (r[2] - textRenderer.getWidth(Ui.text(s))) / 2, r[1] + (r[3] - 8) / 2, c);
    }

    private void button(DrawContext g, String key, String label, int[] r, boolean selected, double mx, double my) {
        float on = Anim.to("studio." + key, selected || inside(mx, my, r) ? 1f : 0f, 13f);
        float radius = (float) Modules.num("theme", "radius");
        Panel.panel(g, r[0], r[1], r[2], r[3], radius, 1f);
        if (on > 0.02f) Panel.panel(g, r[0], r[1], r[2], r[3], radius, on * (selected ? 1f : 0.7f), true);
        centered(g, label, r, selected || inside(mx, my, r) ? WHITE : SOFT);
    }

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        float in = Math.min(1f, (System.nanoTime() - born) / 250e6f);
        if (client.world == null) g.fill(0, 0, width, height, 0xFF0B0E18);
        else g.fill(0, 0, width, height, (int) (in * 0xB0) << 24);
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        double mx = mouseX(), my = mouseY();
        if (painting) paint(mx, my, erasing);
        float radius = (float) Modules.num("theme", "radius");
        float in = Math.min(1f, (System.nanoTime() - born) / 250e6f);
        int drop = Math.round((1 - in) * (1 - in) * 14);
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(0, drop);

        text(g, "Студия скинов  ·  ПКМ стирает, колесо берёт цвет", left(), top() - 14, SOFT);
        for (int i = 0; i < Studio.ITEMS.length; i++) {
            int[] r = listRect(i);
            button(g, "item" + i, "", r, i == item, mx, my);
            text(g, Studio.ITEMS[i][1], r[0] + 6, r[1] + 4, i == item ? WHITE : Studio.custom(Studio.ITEMS[i][0]) ? SOFT : MUTED);
        }

        // Холст с шахматным фоном под прозрачными клетками.
        Draw.round(g, gridX() - 3, top() - 3, GRID + 6, GRID + 6, 4, 0xFF131724);
        for (int y = 0; y < Studio.SIZE; y++) {
            for (int x = 0; x < Studio.SIZE; x++) {
                int px = gridX() + x * CELL, py = top() + y * CELL, c = pixels[y * Studio.SIZE + x];
                g.fill(px, py, px + CELL, py + CELL, (x + y) % 2 == 0 ? 0xFF1C2132 : 0xFF232A3E);
                if ((c >>> 24) != 0) g.fill(px, py, px + CELL, py + CELL, c);
            }
        }
        int cx = (int) Math.floor((mx - gridX()) / CELL), cy = (int) Math.floor((my - top()) / CELL);
        if (cx >= 0 && cy >= 0 && cx < Studio.SIZE && cy < Studio.SIZE) {
            g.drawStrokedRectangle(gridX() + cx * CELL, top() + cy * CELL, CELL, CELL, WHITE);
        }
        for (int i = 0; i < TOOLS.length; i++) button(g, "tool" + i, TOOLS[i], toolRect(i), i == tool, mx, my);

        // Предпросмотр и выбранный цвет.
        int sx = sideX();
        Panel.panel(g, sx, top() - 3, SIDE, 176, radius, 1f);
        for (int i = 0; i < pixels.length; i++) {
            if ((pixels[i] >>> 24) == 0) continue;
            int px = sx + 8 + (i % Studio.SIZE) * 3, py = top() + 2 + (i / Studio.SIZE) * 3;
            g.fill(px, py, px + 3, py + 3, pixels[i]);
        }
        Draw.round(g, sx + 68, top() + 8, 36, 36, 6, color);
        for (int i = 0; i < PALETTE.length; i++) {
            int[] r = swatch(i);
            if (PALETTE[i] == color) Draw.round(g, r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, 4, WHITE);
            Draw.round(g, r[0], r[1], r[2], r[3], 3, PALETTE[i]);
        }
        String preset = "Готовые раскраски";
        for (int i = 0; i < Studio.PRESETS.length; i++) {
            int[] r = presetRect(i);
            boolean over = inside(mx, my, r);
            if (over) {
                preset = Studio.PRESETS[i].name();
                Draw.round(g, r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, 6, WHITE);
            }
            Draw.round(g, r[0], r[1], r[2], r[3], 5, Studio.PRESETS[i].swatch());
        }
        text(g, preset, sx + 6, top() + 122, MUTED);
        for (int i = 0; i < BUTTONS.length; i++) {
            button(g, "button" + i, BUTTONS[i], buttonRect(i), i == 0 && changed, mx, my);
        }
        g.getMatrices().popMatrix();
    }

    private void remember() {
        undo.push(pixels.clone());
        if (undo.size() > 40) undo.removeLast();
    }

    private void paint(double mx, double my, boolean erase) {
        int x = (int) Math.floor((mx - gridX()) / CELL), y = (int) Math.floor((my - top()) / CELL);
        if (x < 0 || y < 0 || x >= Studio.SIZE || y >= Studio.SIZE) return;
        int value = erase || tool == 1 ? 0 : color;
        int at = y * Studio.SIZE + x;
        if (pixels[at] != value) {
            pixels[at] = value;
            changed = true;
        }
    }

    private void fill(int x, int y, int from, int to) {
        if (from == to || x < 0 || y < 0 || x >= Studio.SIZE || y >= Studio.SIZE || pixels[y * Studio.SIZE + x] != from) return;
        pixels[y * Studio.SIZE + x] = to;
        fill(x + 1, y, from, to);
        fill(x - 1, y, from, to);
        fill(x, y + 1, from, to);
        fill(x, y - 1, from, to);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = mouseX(), my = mouseY();
        int button = click.button();
        int x = (int) Math.floor((mx - gridX()) / CELL), y = (int) Math.floor((my - top()) / CELL);
        if (x >= 0 && y >= 0 && x < Studio.SIZE && y < Studio.SIZE) {
            int under = pixels[y * Studio.SIZE + x];
            if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
                if ((under >>> 24) != 0) color = under;
                return true;
            }
            remember();
            if (tool == 2 && button == 0) {
                fill(x, y, under, color);
                changed = true;
            } else {
                painting = true;
                erasing = button == 1;
                paint(mx, my, erasing);
            }
            return true;
        }
        for (int i = 0; i < Studio.ITEMS.length; i++) {
            if (!inside(mx, my, listRect(i))) continue;
            item = i;
            pixels = Studio.current(Studio.ITEMS[i][0]);
            undo.clear();
            changed = false;
        }
        for (int i = 0; i < TOOLS.length; i++) if (inside(mx, my, toolRect(i))) tool = i;
        for (int i = 0; i < PALETTE.length; i++) if (inside(mx, my, swatch(i))) color = PALETTE[i];
        for (int i = 0; i < Studio.PRESETS.length; i++) {
            if (!inside(mx, my, presetRect(i))) continue;
            remember();
            pixels = Studio.recolor(Studio.ITEMS[item][0], Studio.PRESETS[i]);
            changed = true;
        }
        for (int i = 0; i < BUTTONS.length; i++) {
            if (!inside(mx, my, buttonRect(i))) continue;
            if (i == 0) {
                Studio.wear(Studio.ITEMS[item][0], pixels);
                changed = false;
            } else if (i == 1 && !undo.isEmpty()) {
                pixels = undo.pop();
                changed = true;
            } else if (i == 2) {
                remember();
                pixels = Studio.original(Studio.ITEMS[item][0]);
                if (Studio.custom(Studio.ITEMS[item][0])) Studio.wear(Studio.ITEMS[item][0], null);
                changed = false;
            } else if (i == 3) {
                close();
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        painting = false;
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

    @Override
    public boolean shouldPause() {
        return false;
    }
}

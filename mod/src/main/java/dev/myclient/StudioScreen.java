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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Студия скинов: вкладки и список слева, холст и готовые наборы посередине, цвета справа. */
public final class StudioScreen extends Screen {
    private static final int LIST = 108, GRID = 192, TALL = 176, SIDE = 112, GAP = 8;
    private static final int TOTAL_W = LIST + GRID + SIDE + 2 * GAP, TOTAL_H = 232;
    private static final int WHITE = 0xFFFFFFFF, SOFT = 0xFFC3C8D2, MUTED = 0xFF7C828E;
    private static final String[] TOOLS = {"Кисть", "Ластик", "Заливка"};
    private static final String[] BUTTONS = {"Надеть", "Отменить", "Обычный", "Назад"};
    private static final String[] MATERIAL_NAMES = {"Алмаз", "Незерит"};
    private static final int[] PALETTE = {
            0xFF000000, 0xFF3A3F4A, 0xFF8A909C, 0xFFFFFFFF, 0xFF7A1024, 0xFFE5384F, 0xFFFF8A4C, 0xFFFFC53D,
            0xFFFFF27A, 0xFF1F7A3D, 0xFF2FD07A, 0xFFB6F06B, 0xFF0F3D8C, 0xFF3D7BFF, 0xFF5CE1FF, 0xFF4B1D8F,
            0xFFA65CFF, 0xFFFF6FC0, 0xFF5A3A1E, 0xFF9A6A3A};

    private final Screen parent;
    private final long born = System.nanoTime();
    private final Deque<int[]> undo = new ArrayDeque<>();
    /** Маленькие картинки готовых вариантов: считаются один раз. */
    private final List<int[]> swordTiles = new java.util.ArrayList<>(), kitTiles = new java.util.ArrayList<>();
    private int group, material;
    private Studio.Item item = Studio.ITEMS[0];
    /** pixels — то, что на холсте; base — от чего считаются готовые раскраски. */
    private int[] pixels, base;
    private int color = 0xFFE5384F, tool;
    private boolean painting, erasing, changed;

    public StudioScreen(Screen parent) {
        super(Text.literal("Студия скинов"));
        this.parent = parent;
        open(Studio.ITEMS[0]);
        for (int i = 0; i < Designs.SWORDS.length; i++) swordTiles.add(Designs.sword(i));
        for (Designs.Kit kit : Designs.KITS) kitTiles.add(Designs.set("diamond", kit).get("diamond_chestplate"));
    }

    private void open(Studio.Item next) {
        item = next;
        pixels = Studio.current(next.id());
        base = pixels.clone();
        undo.clear();
        changed = false;
    }

    private List<Studio.Item> shown() {
        return java.util.Arrays.stream(Studio.ITEMS)
                .filter(i -> i.group() == group && (group != 1 || i.id().startsWith(Studio.MATERIALS[material])))
                .toList();
    }

    private int left() { return (width - TOTAL_W) / 2; }
    private int top() { return Math.max(14, (height - TOTAL_H) / 2 - 4); }
    private int gridX() { return left() + LIST + GAP; }
    private int sideX() { return gridX() + GRID + GAP; }

    private int cell() { return Math.min(GRID / item.w(), TALL / item.h()); }
    private int canvasX() { return gridX() + (GRID - cell() * item.w()) / 2; }
    private int canvasY() { return top() + (TALL - cell() * item.h()) / 2; }

    private int[] tabRect(int i) { return new int[]{left() + (i % 2) * 55, top() + (i / 2) * 17, 53, 15}; }
    private int[] materialRect(int i) { return new int[]{left() + i * 55, top() + 38, 53, 15}; }
    private int[] listRect(int i) { return new int[]{left(), top() + (group == 1 ? 58 : 38) + i * 17, LIST, 16}; }
    private int[] toolRect(int i) { return new int[]{gridX() + i * 65, top() + TALL + 6, 62, 16}; }
    private int[] tileRect(int i) { return new int[]{gridX() + i * 28, top() + TALL + 28, 24, 24}; }
    private int[] swatch(int i) { return new int[]{sideX() + 4 + (i % 5) * 21, top() + 56 + (i / 5) * 16, 19, 14}; }
    private int[] presetRect(int i) { return new int[]{sideX() + 4 + (i % 4) * 26, top() + 134 + (i / 4) * 18, 24, 16}; }
    private int[] buttonRect(int i) {
        return new int[]{sideX() + (i % 2) * 57, top() + 182 + (i / 2) * 20, 55, 17};
    }

    private int tiles() { return group == 0 ? swordTiles.size() : group == 1 ? kitTiles.size() : 0; }

    private static int[] center(int[] r) { return new int[]{r[0] + r[2] / 2, r[1] + r[3] / 2}; }

    /** Центры элементов — нужны проверке в игре. */
    public int[] presetCenter(int i) { return center(presetRect(i)); }
    public int[] buttonCenter(int i) { return center(buttonRect(i)); }
    public int[] tabCenter(int i) { return center(tabRect(i)); }
    public int[] tileCenter(int i) { return center(tileRect(i)); }
    public int[] cellCenter(int x, int y) {
        return new int[]{canvasX() + x * cell() + cell() / 2, canvasY() + y * cell() + cell() / 2};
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

    private static void image(DrawContext g, int[] p, int w, int x, int y, int scale) {
        for (int i = 0; i < p.length; i++) {
            if ((p[i] >>> 24) == 0) continue;
            int px = x + (i % w) * scale, py = y + (i / w) * scale;
            g.fill(px, py, px + scale, py + scale, p[i]);
        }
    }

    /** Кусок картинки брони в нужном месте куколки; mirror — вторая рука или нога. */
    private static void part(DrawContext g, int[] p, int sx, int sy, int w, int h, int x, int y, boolean mirror) {
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                int c = p[(sy + j) * 64 + sx + (mirror ? w - 1 - i : i)];
                if ((c >>> 24) != 0) g.fill(x + i * 2, y + j * 2, x + i * 2 + 2, y + j * 2 + 2, c);
            }
        }
    }

    /** Как броня выглядит спереди на игроке. */
    private void doll(DrawContext g, int x, int y) {
        String m = Studio.MATERIALS[material];
        int[] top = item.id().equals(m + "_layer") ? pixels : Studio.current(m + "_layer");
        int[] legs = item.id().equals(m + "_legs") ? pixels : Studio.current(m + "_legs");
        part(g, legs, 20, 20, 8, 12, x + 8, y + 16, false);
        part(g, legs, 4, 20, 4, 12, x + 8, y + 40, false);
        part(g, legs, 4, 20, 4, 12, x + 16, y + 40, true);
        part(g, top, 4, 20, 4, 12, x + 8, y + 40, false);
        part(g, top, 4, 20, 4, 12, x + 16, y + 40, true);
        part(g, top, 20, 20, 8, 12, x + 8, y + 16, false);
        part(g, top, 44, 20, 4, 12, x, y + 16, false);
        part(g, top, 44, 20, 4, 12, x + 24, y + 16, true);
        part(g, top, 8, 8, 8, 8, x + 8, y, false);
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

        text(g, "Студия скинов  ·  ПКМ стирает, колесо берёт цвет", left(), top() - 12, SOFT);
        for (int i = 0; i < Studio.GROUPS.length; i++) button(g, "tab" + i, Studio.GROUPS[i], tabRect(i), i == group, mx, my);
        if (group == 1) {
            for (int i = 0; i < MATERIAL_NAMES.length; i++) {
                button(g, "material" + i, MATERIAL_NAMES[i], materialRect(i), i == material, mx, my);
            }
        }
        List<Studio.Item> list = shown();
        for (int i = 0; i < list.size(); i++) {
            Studio.Item entry = list.get(i);
            int[] r = listRect(i);
            boolean selected = entry == item;
            button(g, "item" + entry.id(), "", r, selected, mx, my);
            text(g, entry.name(), r[0] + 6, r[1] + 4, selected ? WHITE : Studio.custom(entry.id()) ? SOFT : MUTED);
        }

        // Холст с шахматным фоном под прозрачными клетками.
        int cell = cell(), x0 = canvasX(), y0 = canvasY();
        Draw.round(g, x0 - 3, y0 - 3, item.w() * cell + 6, item.h() * cell + 6, 4, 0xFF131724);
        for (int y = 0; y < item.h(); y++) {
            for (int x = 0; x < item.w(); x++) {
                int px = x0 + x * cell, py = y0 + y * cell, c = pixels[y * item.w() + x];
                g.fill(px, py, px + cell, py + cell, (x + y) % 2 == 0 ? 0xFF1C2132 : 0xFF232A3E);
                if ((c >>> 24) != 0) g.fill(px, py, px + cell, py + cell, c);
            }
        }
        if (item.w() == 64) {
            boolean legs = item.id().endsWith("_legs");
            text(g, legs ? "Развёртка: пояс и ноги" : "Развёртка: шлем сверху слева", x0, y0 - 16, SOFT);
            text(g, legs ? "ноги — слева, пояс — в центре" : "снизу: ботинки, грудь, рукава", x0, y0 + item.h() * cell + 8, MUTED);
        }
        int cx = (int) Math.floor((mx - x0) / cell), cy = (int) Math.floor((my - y0) / cell);
        if (cx >= 0 && cy >= 0 && cx < item.w() && cy < item.h()) {
            g.drawStrokedRectangle(x0 + cx * cell, y0 + cy * cell, cell, cell, WHITE);
        }
        for (int i = 0; i < TOOLS.length; i++) button(g, "tool" + i, TOOLS[i], toolRect(i), i == tool, mx, my);

        // Готовые мечи или комплекты.
        String hint = null;
        for (int i = 0; i < tiles(); i++) {
            int[] r = tileRect(i);
            boolean over = inside(mx, my, r);
            Draw.round(g, r[0], r[1], r[2], r[3], 5, over ? 0xFF3A4468 : 0xFF1C2236);
            image(g, group == 0 ? swordTiles.get(i) : kitTiles.get(i), 16, r[0] + 4, r[1] + 4, 1);
            if (over) hint = group == 0 ? Designs.SWORDS[i] : "Комплект «" + Designs.KITS[i].name() + "»";
        }

        // Предпросмотр и выбранный цвет.
        int sx = sideX();
        Panel.panel(g, sx, top() - 3, SIDE, 182, radius, 1f);
        if (group == 1) doll(g, sx + 20, top());
        else image(g, pixels, item.w(), sx + 8, top() + 2, 3);
        Draw.round(g, sx + 68, top() + 8, 36, 36, 6, color);
        for (int i = 0; i < PALETTE.length; i++) {
            int[] r = swatch(i);
            int shift = group == 1 ? 12 : 0;
            if (PALETTE[i] == color) Draw.round(g, r[0] - 1, r[1] + shift - 1, r[2] + 2, r[3] + 2, 4, WHITE);
            Draw.round(g, r[0], r[1] + shift, r[2], r[3], 3, PALETTE[i]);
        }
        String preset = "Готовые раскраски";
        for (int i = 0; i < Studio.PRESETS.length; i++) {
            int[] r = presetRect(i);
            if (inside(mx, my, r)) {
                preset = Studio.PRESETS[i].name();
                Draw.round(g, r[0] - 1, r[1] + 7, r[2] + 2, r[3] + 2, 6, WHITE);
            }
            Draw.round(g, r[0], r[1] + 8, r[2], r[3], 5, Studio.PRESETS[i].swatch());
        }
        text(g, preset, sx + 6, top() + 130, MUTED);
        for (int i = 0; i < BUTTONS.length; i++) {
            button(g, "button" + i, BUTTONS[i], buttonRect(i), i == 0 && changed, mx, my);
        }
        if (hint != null) text(g, hint, gridX(), top() + TALL + 55, WHITE);
        g.getMatrices().popMatrix();
    }

    private void remember() {
        undo.push(pixels.clone());
        if (undo.size() > 40) undo.removeLast();
    }

    private void paint(double mx, double my, boolean erase) {
        int x = (int) Math.floor((mx - canvasX()) / cell()), y = (int) Math.floor((my - canvasY()) / cell());
        if (x < 0 || y < 0 || x >= item.w() || y >= item.h()) return;
        int value = erase || tool == 1 ? 0 : color;
        int at = y * item.w() + x;
        if (pixels[at] != value) {
            pixels[at] = value;
            base = pixels.clone();
            changed = true;
        }
    }

    private void fill(int x, int y, int from, int to) {
        if (from == to || x < 0 || y < 0 || x >= item.w() || y >= item.h() || pixels[y * item.w() + x] != from) return;
        pixels[y * item.w() + x] = to;
        fill(x + 1, y, from, to);
        fill(x - 1, y, from, to);
        fill(x, y + 1, from, to);
        fill(x, y - 1, from, to);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = mouseX(), my = mouseY();
        int button = click.button();
        int x = (int) Math.floor((mx - canvasX()) / cell()), y = (int) Math.floor((my - canvasY()) / cell());
        if (x >= 0 && y >= 0 && x < item.w() && y < item.h()) {
            int under = pixels[y * item.w() + x];
            if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
                if ((under >>> 24) != 0) color = under;
                return true;
            }
            remember();
            if (tool == 2 && button == 0) {
                fill(x, y, under, color);
                base = pixels.clone();
                changed = true;
            } else {
                painting = true;
                erasing = button == 1;
                paint(mx, my, erasing);
            }
            return true;
        }
        for (int i = 0; i < Studio.GROUPS.length; i++) {
            if (!inside(mx, my, tabRect(i)) || i == group) continue;
            group = i;
            open(shown().get(0));
            return true;
        }
        if (group == 1) {
            for (int i = 0; i < MATERIAL_NAMES.length; i++) {
                if (!inside(mx, my, materialRect(i)) || i == material) continue;
                material = i;
                open(shown().get(0));
                return true;
            }
        }
        List<Studio.Item> list = shown();
        for (int i = 0; i < list.size(); i++) {
            if (inside(mx, my, listRect(i))) {
                open(list.get(i));
                return true;
            }
        }
        for (int i = 0; i < TOOLS.length; i++) if (inside(mx, my, toolRect(i))) tool = i;
        for (int i = 0; i < PALETTE.length; i++) {
            int[] r = swatch(i);
            if (group == 1) r[1] += 12;
            if (inside(mx, my, r)) color = PALETTE[i];
        }
        for (int i = 0; i < Studio.PRESETS.length; i++) {
            int[] r = presetRect(i);
            r[1] += 8;
            if (!inside(mx, my, r)) continue;
            remember();
            pixels = Studio.recolor(item.id(), base, Studio.PRESETS[i]);
            changed = true;
        }
        for (int i = 0; i < tiles(); i++) {
            if (!inside(mx, my, tileRect(i))) continue;
            if (group == 0) {
                // Готовый меч сначала на холсте: можно подправить и нажать «Надеть».
                remember();
                pixels = Designs.sword(i);
                base = pixels.clone();
                changed = true;
            } else {
                // Комплект надевается целиком.
                Map<String, int[]> set = new LinkedHashMap<>(Designs.set(Studio.MATERIALS[material], Designs.KITS[i]));
                Studio.wear(set);
                open(item);
            }
        }
        for (int i = 0; i < BUTTONS.length; i++) {
            if (!inside(mx, my, buttonRect(i))) continue;
            if (i == 0) {
                Studio.wear(item.id(), pixels);
                changed = false;
            } else if (i == 1 && !undo.isEmpty()) {
                pixels = undo.pop();
                base = pixels.clone();
                changed = true;
            } else if (i == 2) {
                remember();
                pixels = Studio.original(item.id());
                base = pixels.clone();
                if (Studio.custom(item.id())) Studio.wear(item.id(), null);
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

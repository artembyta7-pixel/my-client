package dev.myclient;

import dev.myclient.Module.Category;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Чёрно-белое меню: вкладки сверху, карточки в две колонки, ПКМ — настройки. */
public final class MenuScreen extends Screen {
    private static final int CARD = 32, STEP = 36, SETTING = 30;

    private final Screen parent;
    private Category category = Category.EFFECTS;
    private Module opened;
    private Module.Setting dragging;
    private String search = "";
    private float appear, scroll, scrollTarget;
    /** Когда первый раз нажали «Сбросить»: второе нажатие подтверждает. */
    private long resetAsked;
    private long lastFrame = System.nanoTime();
    private final Map<String, Float> anim = new HashMap<>();

    public MenuScreen(Screen parent) {
        super(Text.literal("MY CLIENT"));
        this.parent = parent;
    }

    /** Открыть настройки функции (ПКМ). */
    public void open(Module module) {
        opened = module;
        scroll = scrollTarget = 0;
    }

    private int panelWidth() { return Math.min(400, width - 16); }
    private int left() { return (width - panelWidth()) / 2; }
    private int top() { return 50; }
    private int viewHeight() { return Math.max(40, height - top() - 34); }

    private int tabWidth(Category c) { return textRenderer.getWidth(Ui.text(c.title)) + 14; }

    private int tabX(Category wanted) {
        int total = -3;
        for (Category c : Category.values()) total += tabWidth(c) + 3;
        int x = (width - total) / 2;
        for (Category c : Category.values()) {
            if (c == wanted) break;
            x += tabWidth(c) + 3;
        }
        return x;
    }

    /** Центр вкладки и карточки — нужны проверке в игре. */
    public int[] tabCenter(Category c) { return new int[]{tabX(c) + tabWidth(c) / 2, 33}; }

    public int[] cardCenter(int index) {
        int w = (panelWidth() - 6) / 2;
        return new int[]{left() + (index % 2) * (w + 6) + w / 2, top() + (index / 2) * STEP + CARD / 2};
    }

    /** Кнопки внизу: 0 — выключить всё, 1 — сбросить всё. */
    private int[] bottom(int index) {
        int x = index == 0 ? width / 2 - 75 - 6 - 92 : width / 2 + 75 + 6;
        return new int[]{x, height - 27, 92, 19};
    }

    /** Центр нижней кнопки — нужен проверке в игре. */
    public int[] bottomCenter(int index) {
        int[] b = bottom(index);
        return new int[]{b[0] + b[2] / 2, b[1] + b[3] / 2};
    }

    private boolean askingReset() { return System.currentTimeMillis() - resetAsked < 3000; }

    private List<Module> visible() {
        List<Module> list = new ArrayList<>();
        String q = search.toLowerCase(Locale.ROOT).trim();
        for (Module m : Modules.all()) {
            if (q.isEmpty() ? m.category == category
                    : m.name.toLowerCase(Locale.ROOT).contains(q) || m.description.toLowerCase(Locale.ROOT).contains(q)) {
                list.add(m);
            }
        }
        return list;
    }

    private int contentHeight() {
        return opened != null ? 26 + opened.settings.size() * SETTING : (visible().size() + 1) / 2 * STEP;
    }

    private int fade(int color) {
        int alpha = Math.round((color >>> 24) * appear);
        // Текст с почти нулевой прозрачностью игра рисует непрозрачным, поэтому минимум 4.
        return (Math.max(4, alpha) << 24) | (color & 0xFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void text(DrawContext g, String s, int x, int y, int color) {
        g.drawText(textRenderer, Ui.text(s), x, y, fade(color), false);
    }

    private int widthOf(String s) { return textRenderer.getWidth(Ui.text(s)); }

    private String fit(String s, int max) {
        if (widthOf(s) <= max) return s;
        while (!s.isEmpty() && widthOf(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, fade(0xD9000000));
        Stars.draw(g, width, height, appear);
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        appear += (1f - appear) * Math.min(1f, dt * 12f);
        scrollTarget = Math.max(0, Math.min(scrollTarget, Math.max(0, contentHeight() - viewHeight())));
        scroll += (scrollTarget - scroll) * Math.min(1f, dt * 16f);

        text(g, "MY CLIENT", (width - widthOf("MY CLIENT")) / 2, 10, 0xFFFFFFFF);
        for (Category c : Category.values()) {
            boolean selected = c == category && search.isEmpty();
            int x = tabX(c), w = tabWidth(c);
            boolean hover = inside(mouseX, mouseY, x, 24, w, 18);
            Draw.round(g, x, 24, w, 18, 9, fade(selected ? 0xFFF2F2F4 : hover ? 0x40FFFFFF : 0x18FFFFFF));
            text(g, c.title, x + 7, 29, selected ? 0xFF000000 : 0xFFD0D0D8);
        }

        int lx = left(), lw = panelWidth();
        g.enableScissor(lx, top(), lx + lw, top() + viewHeight());
        if (opened == null) drawCards(g, mouseX, mouseY, dt);
        else drawSettings(g, mouseX, lx, lw);
        g.disableScissor();

        for (int i = 0; i < 2; i++) {
            int[] b = bottom(i);
            boolean hover = inside(mouseX, mouseY, b[0], b[1], b[2], b[3]);
            boolean sure = i == 1 && askingReset();
            Draw.round(g, b[0], b[1], b[2], b[3], 9, fade(sure ? 0xFFD84B5A : hover ? 0x40FFFFFF : 0x22FFFFFF));
            String label = i == 0 ? "Выключить всё" : sure ? "Точно сбросить?" : "Сбросить всё";
            text(g, label, b[0] + (b[2] - widthOf(label)) / 2, b[1] + 6, 0xFFFFFFFF);
        }

        int sw = 150, sx = (width - sw) / 2, sy = height - 27;
        Draw.round(g, sx, sy, sw, 19, 9, fade(0x22FFFFFF));
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        if (search.isEmpty()) text(g, "Поиск функций…", sx + (sw - widthOf("Поиск функций…")) / 2, sy + 6, 0xFF80808C);
        else text(g, fit(search, sw - 24) + (caret ? "|" : ""), sx + 10, sy + 6, 0xFFFFFFFF);
    }

    private void drawCards(DrawContext g, int mx, int my, float dt) {
        List<Module> list = visible();
        if (list.isEmpty()) text(g, "Ничего не найдено", (width - widthOf("Ничего не найдено")) / 2, top() + 8, 0xFF80808C);
        boolean single = client.isInSingleplayer() || client.world == null;
        int w = (panelWidth() - 6) / 2;
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int x = left() + (i % 2) * (w + 6), y = top() + (i / 2) * STEP - Math.round(scroll);
            boolean hover = inside(mx, my, x, y, w, CARD) && inside(mx, my, left(), top(), panelWidth(), viewHeight());
            float on = anim.getOrDefault(m.id, m.enabled ? 1f : 0f);
            on += ((m.enabled ? 1f : 0f) - on) * Math.min(1f, dt * 14f);
            anim.put(m.id, on);
            Draw.round(g, x, y, w, CARD, 9, fade(hover ? 0x30FFFFFF : 0x17FFFFFF));
            Draw.round(g, x, y, w, CARD, 9, fade((Math.round(on * 242) << 24) | 0xF2F2F4));
            boolean dark = on > 0.5f;
            boolean blocked = m.singleOnly && !single;
            text(g, fit(m.name, w - 20), x + 10, y + 7, dark ? 0xFF000000 : 0xFFFFFFFF);
            text(g, fit(blocked ? "На серверах отключено" : m.description, w - 20), x + 10, y + 19,
                    blocked ? 0xFFE05050 : dark ? 0xFF55555E : 0xFF80808C);
        }
    }

    private void drawSettings(DrawContext g, int mx, int lx, int lw) {
        int y = top() - Math.round(scroll);
        Draw.round(g, lx, y, 54, 18, 9, fade(0x22FFFFFF));
        text(g, "‹ Назад", lx + 9, y + 5, 0xFFFFFFFF);
        text(g, fit(opened.name, lw - 90), lx + 64, y + 5, 0xFFFFFFFF);
        if (opened.id.equals("sky")) {
            int rgb = ((int) opened.num("r") << 16) | ((int) opened.num("g") << 8) | (int) opened.num("b");
            Draw.round(g, lx + lw - 20, y - 1, 20, 20, 10, fade(0x80FFFFFF));
            Draw.round(g, lx + lw - 19, y, 18, 18, 9, fade(0xFF000000 | rgb));
        }
        y += 26;
        if (opened.settings.isEmpty()) text(g, "У этой функции нет настроек", lx + 9, y + 4, 0xFF80808C);
        for (Module.Setting s : opened.settings) {
            if (s == dragging) s.set(s.min + (s.max - s.min) * (mx - (lx + 10)) / (lw - 20));
            Draw.round(g, lx, y, lw, SETTING - 3, 9, fade(0x17FFFFFF));
            text(g, s.name, lx + 10, y + 6, 0xFFFFFFFF);
            String value = s.options != null ? "‹ " + s.text() + " ›" : s.text();
            text(g, value, lx + lw - 10 - widthOf(value), y + 6, 0xFFD0D0D8);
            if (s.options == null) {
                int fill = (int) Math.round((lw - 20) * (s.value - s.min) / (s.max - s.min));
                Draw.round(g, lx + 10, y + 19, lw - 20, 3, 1, fade(0x40FFFFFF));
                Draw.round(g, lx + 10, y + 19, fill, 3, 1, fade(0xFFF2F2F4));
                Draw.round(g, lx + 6 + fill, y + 16, 9, 9, 4, fade(0xFFFFFFFF));
            }
            y += SETTING;
        }
    }

    private double mouseX() { return client.mouse.getScaledX(client.getWindow()); }
    private double mouseY() { return client.mouse.getScaledY(client.getWindow()); }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = mouseX(), my = mouseY();
        int button = click.button();
        for (Category c : Category.values()) {
            if (button == 0 && inside(mx, my, tabX(c), 24, tabWidth(c), 18)) {
                category = c;
                search = "";
                open(null);
                return true;
            }
        }
        for (int i = 0; i < 2; i++) {
            int[] b = bottom(i);
            if (button != 0 || !inside(mx, my, b[0], b[1], b[2], b[3])) continue;
            if (i == 0) {
                Modules.disableAll();
            } else if (askingReset()) {
                Modules.reset();
                resetAsked = 0;
            } else {
                resetAsked = System.currentTimeMillis();
            }
            return true;
        }
        int lx = left(), lw = panelWidth();
        if (!inside(mx, my, lx, top(), lw, viewHeight())) return true;
        int y = top() - Math.round(scroll);
        if (opened != null) {
            if (button == 1 || inside(mx, my, lx, y, 54, 18)) {
                open(null);
                return true;
            }
            y += 26;
            for (Module.Setting s : opened.settings) {
                if (button == 0 && inside(mx, my, lx, y, lw, SETTING - 3)) {
                    if (s.options == null) dragging = s;
                    else s.set((s.value + 1) % s.options.length);
                    Modules.save();
                    return true;
                }
                y += SETTING;
            }
            return true;
        }
        List<Module> list = visible();
        int w = (lw - 6) / 2;
        for (int i = 0; i < list.size(); i++) {
            int x = lx + (i % 2) * (w + 6), cy = y + (i / 2) * STEP;
            if (inside(mx, my, x, cy, w, CARD)) {
                Module m = list.get(i);
                if (button == 0) {
                    m.enabled = !m.enabled;
                    Modules.save();
                } else if (button == 1) {
                    open(m);
                }
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) {
            dragging = null;
            Modules.save();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scrollTarget -= (float) (vertical * STEP);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.getKeycode();
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
        } else if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.offsetByCodePoints(search.length(), -1));
            scroll = scrollTarget = 0;
        }
        return true;
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (input.isValidChar() && search.length() < 30) {
            search += input.asString();
            open(null);
        }
        return true;
    }

    @Override
    public void close() {
        Modules.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

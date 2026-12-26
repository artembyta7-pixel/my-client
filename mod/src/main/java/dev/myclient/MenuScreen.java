package dev.myclient;

import dev.myclient.Module.Category;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Стеклянное меню: разделы слева, карточки с переключателями, ПКМ — настройки. */
public final class MenuScreen extends Screen {
    private static final int CARD = 34, STEP = 38, SETTING = 28, SIDE = 96, HEAD = 34;
    private static final int WHITE = 0xFFFFFFFF, SOFT = 0xFFC4D2F5, MUTED = 0xFF93A3CC;

    private final Screen parent;
    private Category category = Category.EFFECTS;
    private Module opened;
    private Module.Setting dragging;
    private String search = "";
    private float scroll, scrollTarget;
    private final long born = System.nanoTime();
    /** Когда первый раз нажали «Сбросить»: второе нажатие подтверждает. */
    private long resetAsked;
    /** Прозрачность появления и сдвиг окна в этом кадре. */
    private float appear;

    public MenuScreen(Screen parent) {
        super(Text.literal("Moon Visuals"));
        this.parent = parent;
        Anim.forget("menu.tab");
        Anim.forget("menu.page");
    }

    /** Открыть настройки функции (ПКМ). */
    public void open(Module module) {
        opened = module;
        scroll = scrollTarget = 0;
        Anim.forget("menu.page");
    }

    private int panelWidth() { return Math.min(416, width - 8); }
    private int panelHeight() { return Math.min(236, height - 4); }
    private int px() { return (width - panelWidth()) / 2; }
    private int py() { return (height - panelHeight()) / 2; }
    private int left() { return px() + SIDE + 6; }
    private int contentWidth() { return panelWidth() - SIDE - 14; }
    private int top() { return py() + HEAD; }
    private int viewHeight() { return panelHeight() - HEAD - 8; }

    private int[] tab(Category c) { return new int[]{px() + 7, py() + HEAD + c.ordinal() * 20, SIDE - 12, 18}; }

    /** Кнопки под разделами: 0 — выключить всё, 1 — сбросить всё. */
    private int[] bottom(int index) {
        return new int[]{px() + 7, py() + panelHeight() - 50 + index * 22, SIDE - 12, 19};
    }

    /** Центры вкладки, карточки и нижней кнопки — нужны проверке в игре. */
    public int[] tabCenter(Category c) { return center(tab(c)); }

    public int[] bottomCenter(int index) { return center(bottom(index)); }

    public int[] cardCenter(int index) { return center(card(index, 0)); }

    private static int[] center(int[] r) { return new int[]{r[0] + r[2] / 2, r[1] + r[3] / 2}; }

    private int[] card(int i, int shift) {
        int w = (contentWidth() - 5) / 2;
        return new int[]{left() + (i % 2) * (w + 5), top() + (i / 2) * STEP - shift, w, CARD};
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
        if (opened == null) return (visible().size() + 1) / 2 * STEP;
        return 24 + opened.settings.size() * SETTING + (opened.id.equals("hands") ? 26 : 0);
    }

    private int fade(int color) {
        int alpha = Math.round((color >>> 24) * appear);
        // Текст с почти нулевой прозрачностью игра рисует непрозрачным, поэтому минимум 4.
        return (Math.max(4, alpha) << 24) | (color & 0xFFFFFF);
    }

    private static boolean inside(double mx, double my, int[] r) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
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
        float in = Math.min(1f, (System.nanoTime() - born) / 250e6f);
        if (client.world == null) {
            g.fill(0, 0, width, height, 0xFF000000);
            Stars.draw(g, width, height, 1f);
        } else {
            g.fill(0, 0, width, height, (int) (in * 0x50) << 24);
            Stars.draw(g, width, height, in * 0.5f);
        }
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        float in = Math.min(1f, (System.nanoTime() - born) / 250e6f);
        appear = 1 - (1 - in) * (1 - in) * (1 - in);
        scrollTarget = Math.max(0, Math.min(scrollTarget, Math.max(0, contentHeight() - viewHeight())));
        scroll = Anim.to("menu.scroll", scrollTarget, 18f);

        float grow = (1 - appear) * 14;
        Glass.panel(g, px() + grow, py() + grow, panelWidth() - grow * 2, panelHeight() - grow * 2, 14, appear);

        Draw.moon(g, px() + 17, py() + 17, 7, fade(0xFF8FC2FF));
        text(g, "Moon Visuals", px() + 29, py() + 13, WHITE);
        g.fill(px() + SIDE, py() + 8, px() + SIDE + 1, py() + panelHeight() - 8, fade(0x20FFFFFF));

        // Синяя подложка плавно переезжает на выбранный раздел.
        float tabY = Anim.to("menu.tab", tab(category)[1], 18f);
        if (search.isEmpty()) {
            Glass.panel(g, tab(category)[0], tabY, tab(category)[2], 18, 8, appear, true);
        }
        for (Category c : Category.values()) {
            int[] r = tab(c);
            float hover = Anim.to("menu.tabhover." + c, inside(mouseX, mouseY, r) ? 1f : 0f, 16f);
            boolean selected = c == category && search.isEmpty();
            text(g, c.title, r[0] + 8 + Math.round(hover * 2), r[1] + 5, selected ? WHITE : SOFT);
        }
        for (int i = 0; i < 2; i++) {
            int[] b = bottom(i);
            boolean sure = i == 1 && askingReset();
            float hover = Anim.to("menu.bottom" + i, inside(mouseX, mouseY, b) ? 1f : 0f, 16f);
            Draw.round(g, b[0], b[1], b[2], b[3], 9, fade(sure ? 0xFFD84B5A : ((0x18 + (int) (hover * 0x28)) << 24) | 0xFFFFFF));
            String label = i == 0 ? "Выключить всё" : sure ? "Точно?" : "Сбросить всё";
            text(g, label, b[0] + (b[2] - widthOf(label)) / 2, b[1] + 6, WHITE);
        }

        // Заголовок раздела и поиск.
        String title = opened != null ? opened.name : search.isEmpty() ? category.title : "Поиск";
        text(g, title, left() + 3, py() + 13, WHITE);
        int sw = 118, sx = left() + contentWidth() - sw, sy = py() + 8;
        Draw.round(g, sx, sy, sw, 18, 9, fade(0x1CFFFFFF));
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        if (search.isEmpty()) text(g, "Поиск функций…", sx + 10, sy + 5, MUTED);
        else text(g, fit(search, sw - 24) + (caret ? "|" : ""), sx + 10, sy + 5, WHITE);

        g.enableScissor(left() - 1, top(), left() + contentWidth() + 1, top() + viewHeight());
        // Новая страница въезжает справа.
        float page = Anim.to("menu.page", 0f, 16f, 18f);
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(page, 0);
        if (opened == null) drawCards(g, mouseX, mouseY);
        else drawSettings(g, mouseX, mouseY);
        g.getMatrices().popMatrix();
        g.disableScissor();
    }

    private void drawCards(DrawContext g, int mx, int my) {
        List<Module> list = visible();
        if (list.isEmpty()) text(g, "Ничего не найдено", left() + 4, top() + 8, MUTED);
        boolean single = client.isInSingleplayer() || client.world == null;
        boolean inView = mx >= left() && my >= top() && my < top() + viewHeight();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int[] r = card(i, Math.round(scroll));
            float on = Anim.to("menu.on." + m.id, m.enabled ? 1f : 0f, 14f);
            float hover = Anim.to("menu.hover." + m.id, inView && inside(mx, my, r) ? 1f : 0f, 16f);
            Draw.round(g, r[0], r[1], r[2], r[3], 9, fade(((0x14 + (int) (hover * 0x20)) << 24) | 0xFFFFFF));
            Draw.round(g, r[0], r[1], r[2], r[3], 9, fade((Math.round(on * 0x90) << 24) | 0x2C6BFF),
                    fade((Math.round(on * 0x50) << 24) | 0x2C93F5));
            boolean blocked = m.singleOnly && !single;
            text(g, fit(m.name, r[2] - 34), r[0] + 8, r[1] + 7, WHITE);
            text(g, fit(blocked ? "На серверах выкл." : m.description, r[2] - 34), r[0] + 8, r[1] + 20,
                    blocked ? 0xFFFF7080 : on > 0.5f ? SOFT : MUTED);
            // Переключатель.
            int sx = r[0] + r[2] - 24, sy = r[1] + 12;
            Draw.round(g, sx, sy, 18, 10, 5, fade(0x40FFFFFF));
            Draw.round(g, sx, sy, 18, 10, 5, fade((Math.round(on * 255) << 24) | 0x4AA8FF));
            g.getMatrices().pushMatrix();
            g.getMatrices().translate(on * 8, 0);
            Draw.round(g, sx + 1, sy + 1, 8, 8, 4, fade(WHITE));
            g.getMatrices().popMatrix();
        }
    }

    private int[] back(int y) { return new int[]{left(), y, 54, 18}; }

    private void drawSettings(DrawContext g, int mx, int my) {
        int lx = left(), lw = contentWidth(), y = top() - Math.round(scroll);
        Draw.round(g, lx, y, 54, 18, 9, fade(0x22FFFFFF));
        text(g, "‹ Назад", lx + 9, y + 5, WHITE);
        if (opened.id.equals("sky")) {
            int rgb = ((int) opened.num("r") << 16) | ((int) opened.num("g") << 8) | (int) opened.num("b");
            Draw.round(g, lx + lw - 20, y - 1, 20, 20, 10, fade(0x80FFFFFF));
            Draw.round(g, lx + lw - 19, y, 18, 18, 9, fade(0xFF000000 | rgb));
        }
        y += 24;
        if (opened.id.equals("hands")) {
            Glass.panel(g, lx, y, lw, 22, 9, appear, true);
            String label = "Настроить мышкой";
            text(g, label, lx + (lw - widthOf(label)) / 2, y + 7, WHITE);
            y += 26;
        }
        if (opened.settings.isEmpty()) text(g, "У этой функции нет настроек", lx + 9, y + 4, MUTED);
        for (Module.Setting s : opened.settings) {
            if (s == dragging) s.set(s.min + (s.max - s.min) * (mx - (lx + 10)) / (lw - 20));
            Draw.round(g, lx, y, lw, SETTING - 3, 8, fade(0x17FFFFFF));
            text(g, s.name, lx + 10, y + 5, WHITE);
            String value = s.options != null ? "‹ " + s.text() + " ›" : s.text();
            text(g, value, lx + lw - 10 - widthOf(value), y + 5, SOFT);
            if (s.options == null) {
                float share = Anim.to("menu.slider." + opened.id + s.key, (float) ((s.value - s.min) / (s.max - s.min)), 22f);
                int fill = Math.round((lw - 20) * share);
                Draw.round(g, lx + 10, y + 18, lw - 20, 3, 1, fade(0x40FFFFFF));
                Draw.round(g, lx + 10, y + 18, fill, 3, 1, fade(0xFF4AA8FF));
                Draw.round(g, lx + 6 + fill, y + 15, 9, 9, 4, fade(WHITE));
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
            if (button == 0 && inside(mx, my, tab(c))) {
                category = c;
                search = "";
                open(null);
                return true;
            }
        }
        for (int i = 0; i < 2; i++) {
            if (button != 0 || !inside(mx, my, bottom(i))) continue;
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
        int lx = left(), lw = contentWidth();
        if (!inside(mx, my, new int[]{lx, top(), lw, viewHeight()})) return true;
        int y = top() - Math.round(scroll);
        if (opened != null) {
            if (button == 1 || inside(mx, my, back(y))) {
                open(null);
                return true;
            }
            y += 24;
            if (opened.id.equals("hands")) {
                if (button == 0 && inside(mx, my, new int[]{lx, y, lw, 22})) {
                    if (client.world != null) client.setScreen(new HandScreen(this));
                    return true;
                }
                y += 26;
            }
            for (Module.Setting s : opened.settings) {
                if (button == 0 && inside(mx, my, new int[]{lx, y, lw, SETTING - 3})) {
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
        for (int i = 0; i < list.size(); i++) {
            if (inside(mx, my, card(i, Math.round(scroll)))) {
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
        client.setScreen(parent instanceof ChatScreen ? null : parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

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

/** Стеклянное меню: разделы слева, функции карточками. ЛКМ включает, ПКМ настройки, колёсико — клавиша. */
public final class MenuScreen extends Screen {
    private static final int W = 470, H = 340, SIDE = 108, CARD = 34, SETTING = 22, GAP = 7;
    private static final int COLUMN = (W - SIDE - GAP * 3) / 2;
    private static final int LIST_TOP = 38, LIST_HEIGHT = H - LIST_TOP - 8;
    private static final int THEMES = Category.values().length, CONFIGS = THEMES + 1;
    private static final int WHITE = 0xFFFFFFFF, SOFT = 0xFFD2D9F0, MUTED = 0xFF8C95B5;
    private static final String[] ACTIONS = {"Выключить всё", "Сбросить всё", "Студия скинов", "Копировать код", "Вставить код"};
    private static final String[] ABOUT = {"Функции выключатся, настройки останутся", "Всё как при первом запуске",
            "Нарисуйте свой меч, тотем или яблоко", "Настройки и скины для друга", "Взять настройки из кода в буфере"};

    /** Карточка функции (module) или действия (action). */
    private record Card(Module module, int action, int x, int y, int height) {}

    /** Раздел, открытый в прошлый раз. */
    private static int page = 0;

    private final Screen parent;
    private final long born = System.nanoTime();
    private final Map<String, Float> open = new HashMap<>();
    private final Map<String, Boolean> expanded = new HashMap<>();
    private long closing, lastFrame = System.nanoTime(), resetAsked, pasteAsked, noticeAt;
    private float scroll, scrollTarget, appear;
    private Module.Setting dragging;
    private int draggingX;
    private Module binding;
    private String search = "", notice = "";

    public MenuScreen(Screen parent) {
        super(Text.literal("Moon Visuals"));
        this.parent = parent;
    }

    // --- размеры: всё рисуется в своих единицах, по два пикселя экрана на единицу, если помещается

    private float factor() {
        float wanted = 2f / (float) client.getWindow().getScaleFactor();
        return Math.min(wanted, Math.min((width - 12f) / W, (height - 12f) / H));
    }

    private float left() { return (width / factor() - W) / 2; }

    private float top() { return (height / factor() - H) / 2; }

    private double mouseX() { return client.mouse.getScaledX(client.getWindow()) / factor() - left(); }

    private double mouseY() { return client.mouse.getScaledY(client.getWindow()) / factor() - top(); }

    private int[] screen(float x, float y) {
        return new int[]{Math.round((left() + x) * factor()), Math.round((top() + y) * factor())};
    }

    // --- что показано

    private List<Module> shown() {
        List<Module> list = new ArrayList<>();
        String q = search.toLowerCase(Locale.ROOT).trim();
        for (Module m : Modules.all()) {
            boolean fits = !q.isEmpty()
                    ? m.name.toLowerCase(Locale.ROOT).contains(q) || m.description.toLowerCase(Locale.ROOT).contains(q)
                    : page == THEMES ? m.id.equals("theme")
                    : page < THEMES && m.category.ordinal() == page && !m.settingsOnly;
            if (fits) list.add(m);
        }
        return list;
    }

    private int settingsHeight(Module m) {
        return m.settings.size() * SETTING + (m.id.equals("shaders") ? 20 : 0) + 4;
    }

    private List<Card> cards() {
        List<Card> list = new ArrayList<>();
        int[] y = {0, 0};
        if (page == CONFIGS && search.isEmpty()) {
            for (int i = 0; i < ACTIONS.length; i++) {
                int c = i % 2;
                list.add(new Card(null, i, c * (COLUMN + GAP), y[c], CARD));
                y[c] += CARD + GAP;
            }
            return list;
        }
        int i = 0;
        for (Module m : shown()) {
            // Колонки по очереди, чтобы карточки не прыгали, когда раскрываются настройки.
            int c = i++ % 2;
            float part = m.settingsOnly ? 1f : open.getOrDefault(m.id, 0f);
            int height = CARD + Math.round(settingsHeight(m) * part);
            list.add(new Card(m, -1, c * (COLUMN + GAP), y[c], height));
            y[c] += height + GAP;
        }
        return list;
    }

    private static int total(List<Card> cards) {
        int end = 0;
        for (Card c : cards) end = Math.max(end, c.y + c.height);
        return end;
    }

    private static int navY(int index) {
        if (index == THEMES) return H - 46;
        if (index == CONFIGS) return H - 25;
        return 40 + index * 21;
    }

    private static String navName(int index) {
        if (index == THEMES) return "Темы";
        if (index == CONFIGS) return "Конфиги и скины";
        return Category.values()[index].title;
    }

    // --- для проверки в игре

    private int[] place(Card c, float dx, float dy) {
        return screen(SIDE + GAP + c.x + dx, LIST_TOP + c.y - Math.round(scroll) + dy);
    }

    private Card find(String id, int action) {
        for (Card c : cards()) {
            if (action >= 0 ? c.action == action : c.module != null && c.module.id.equals(id)) {
                int max = Math.max(0, total(cards()) - LIST_HEIGHT);
                if (c.y - scrollTarget < 0 || c.y + c.height - scrollTarget > LIST_HEIGHT) {
                    scroll = scrollTarget = Math.max(0, Math.min(max, c.y));
                }
                return c;
            }
        }
        throw new IllegalStateException("нет карточки " + id + " " + action);
    }

    public int[] rowCenter(String id) {
        if (search.isEmpty()) {
            int wanted = Modules.get(id).category.ordinal();
            if (page != wanted) show(wanted);
        }
        return place(find(id, -1), 40, 11);
    }

    public int[] graphicsCenter() {
        Card c = find("shaders", -1);
        return place(c, COLUMN / 2f, CARD + c.module.settings.size() * SETTING + 9);
    }

    public int[] bottomCenter(int index) {
        if (page != CONFIGS || !search.isEmpty()) {
            search = "";
            show(CONFIGS);
        }
        return place(find(null, index), COLUMN / 2f, CARD / 2f);
    }

    private void show(int index) {
        page = index;
        scroll = scrollTarget = 0;
        binding = null;
    }

    // --- рисование

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private int fade(int color) {
        // Текст с почти нулевой прозрачностью игра рисует непрозрачным, поэтому минимум 4.
        return (Math.max(4, Math.round((color >>> 24) * appear)) << 24) | (color & 0xFFFFFF);
    }

    private void text(DrawContext g, String s, float x, float y, int color) {
        g.drawText(textRenderer, Ui.text(s), Math.round(x), Math.round(y), fade(color), false);
    }

    private void small(DrawContext g, String s, float x, float y, int color) {
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(x, y);
        g.getMatrices().scale(0.82f, 0.82f);
        g.drawText(textRenderer, Ui.text(s), 0, 0, fade(color), false);
        g.getMatrices().popMatrix();
    }

    private int widthOf(String s) { return textRenderer.getWidth(Ui.text(s)); }

    private String fit(String s, int max) {
        if (widthOf(s) <= max) return s;
        while (!s.isEmpty() && widthOf(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    private void box(DrawContext g, float x, float y, float w, float h, float r, int color) {
        Draw.shade(g, x, y, w, h, r, fade(color), fade(color), true, true);
    }

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        float out = closing == 0 ? 1f : Math.max(0, 1 - (System.nanoTime() - closing) / 180e6f);
        appear = ease((System.nanoTime() - born) / 260e6f) * out;
        if (client.world == null) {
            g.fill(0, 0, width, height, 0xFF0A0D18);
            Sky.stars(g, width, height, 1f);
        }
        // Размытие за стеклом; сила берётся из настроек игры.
        applyBlur(g);
        g.fill(0, 0, width, height, (Math.round(0x58 * appear) << 24) | 0x05070F);
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        if (closing != 0 && System.nanoTime() - closing > 180_000_000L) {
            client.setScreen(parent);
            return;
        }
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        float smooth = 1 - (float) Math.exp(-16 * dt);
        for (Module m : Modules.all()) {
            float target = expanded.getOrDefault(m.id, false) ? 1f : 0f, value = open.getOrDefault(m.id, 0f);
            float next = value + (target - value) * smooth;
            open.put(m.id, Math.abs(target - next) < 0.01f ? target : next);
        }
        List<Card> cards = cards();
        scrollTarget = Math.max(0, Math.min(scrollTarget, Math.max(0, total(cards) - LIST_HEIGHT)));
        scroll += (scrollTarget - scroll) * smooth;
        if (Math.abs(scrollTarget - scroll) < 0.5f) scroll = scrollTarget;

        float f = factor();
        double mx = mouseX(), my = mouseY();
        if (dragging != null) drag(mx);
        g.getMatrices().pushMatrix();
        g.getMatrices().scale(f, f);
        g.getMatrices().translate(left(), top() + (1 - appear) * 12);

        float density = (float) Modules.num("theme", "opacity") / 100f;
        float corner = 6 + (float) Modules.num("theme", "radius");
        Glass.panel(g, 0, 0, W, H, corner, 0xB0111527, appear * density);
        box(g, SIDE - 1, 10, 1, H - 20, 0, 0x1EFFFFFF);

        Sky.moon(g, 10, 9, 20, appear);
        text(g, "moon visuals", 35, 15, WHITE);
        for (int i = 0; i <= CONFIGS; i++) {
            int y = navY(i);
            boolean active = search.isEmpty() && page == i;
            float on = Anim.to("menu.nav." + i, active ? 1f : 0f, 16f, 0f);
            float hover = Anim.to("menu.navhover." + i, inside(mx, my, 6, y, SIDE - 13, 19) ? 1f : 0f, 16f, 0f);
            if (on + hover > 0.02f) {
                Glass.panel(g, 6, y, SIDE - 13, 19, 7,
                        Draw.mix(0x14FFFFFF, 0x66000000 | Modules.rgb("theme"), on), appear * Math.max(on, hover * 0.6f));
            }
            text(g, navName(i), 14, y + 6, active ? WHITE : MUTED);
        }

        float listX = SIDE + GAP, fieldWidth = W - SIDE - GAP * 2;
        box(g, listX, 10, fieldWidth, 21, 8, 0x22FFFFFF);
        text(g, search.isEmpty() ? "Поиск" : search + (System.currentTimeMillis() % 1000 < 500 ? "_" : ""), listX + 9, 17,
                search.isEmpty() ? MUTED : WHITE);

        g.enableScissor(SIDE, LIST_TOP, W, LIST_TOP + LIST_HEIGHT);
        int index = 0;
        for (Card c : cards) {
            float enter = ease((System.nanoTime() - born) / 320e6f - index++ * 0.035f);
            float x = listX + c.x, y = LIST_TOP + c.y - scroll + (1 - enter) * 14;
            if (y + c.height < LIST_TOP || y > LIST_TOP + LIST_HEIGHT) continue;
            boolean over = inside(mx, my, x, y, COLUMN, c.height) && my >= LIST_TOP;
            if (c.action >= 0) action(g, c.action, x, y, over);
            else card(g, c, x, y, over);
        }
        if (cards.isEmpty()) text(g, "Ничего не найдено", listX + 4, LIST_TOP + 6, MUTED);
        g.disableScissor();

        String hint = System.currentTimeMillis() - noticeAt < 3000 ? notice
                : binding != null ? "Нажмите клавишу для «" + binding.name + "». Delete — убрать"
                : "ЛКМ — включить  ·  ПКМ — настройки  ·  колёсико — клавиша";
        text(g, hint, (W - widthOf(hint)) / 2f, H + 6, SOFT);
        g.getMatrices().popMatrix();
    }

    private void card(DrawContext g, Card c, float x, float y, boolean over) {
        Module m = c.module;
        float on = Anim.to("menu.on." + m.id, m.enabled && !m.settingsOnly ? 1f : 0f, 14f, 0f);
        float hover = Anim.to("menu.hover." + m.id, over ? 1f : 0f, 14f, 0f);
        int tint = Modules.rgb("theme");
        int body = Draw.mix(Draw.mix(0x1CFFFFFF, 0x30FFFFFF, hover), 0x46000000 | tint, on);
        Glass.panel(g, x, y, COLUMN, c.height, 9, body, appear);

        boolean blocked = m.singleOnly && client.world != null && !client.isInSingleplayer();
        float right = x + COLUMN - 8;
        if (!m.settingsOnly) {
            right -= 18;
            box(g, right, y + 7, 18, 10, 5, Draw.mix(0x40FFFFFF, 0xFF000000 | tint, on));
            box(g, right + 1.5f + on * 8, y + 8.5f, 7, 7, 3.5f, WHITE);
            right -= 5;
            String key = binding == m ? "…" : m.key > 0 ? Binds.name(m.key) : null;
            if (key != null) {
                int w = widthOf(key) + 8;
                right -= w;
                box(g, right, y + 6, w, 12, 4, 0x30FFFFFF);
                text(g, key, right + 4, y + 8, SOFT);
                right -= 3;
            }
        }
        text(g, fit(m.name, Math.round(right - x - 9)), x + 9, y + 8, blocked ? 0xFFFF7080 : WHITE);
        small(g, fit(m.description, Math.round((COLUMN - 16) / 0.82f)), x + 9, y + 21, MUTED);

        if (c.height <= CARD + 1) return;
        g.enableScissor(Math.round(x), Math.round(y + CARD - 2), Math.round(x + COLUMN), Math.round(y + c.height - 1));
        float at = y + CARD;
        for (Module.Setting s : m.settings) {
            small(g, s.name, x + 9, at, SOFT);
            String value = s.text();
            small(g, value, x + COLUMN - 9 - widthOf(value) * 0.82f, at, WHITE);
            if (s.options != null) {
                for (int i = 0; i < s.options.length; i++) {
                    float w = (COLUMN - 18f) / s.options.length;
                    box(g, x + 9 + i * w, at + 11, w - 1.5f, 3, 1.5f, i == (int) s.value ? 0xFF000000 | tint : 0x30FFFFFF);
                }
            } else {
                float part = (float) ((s.value - s.min) / (s.max - s.min));
                box(g, x + 9, at + 11, COLUMN - 18, 3, 1.5f, 0x30FFFFFF);
                box(g, x + 9, at + 11, Math.max(3, (COLUMN - 18) * part), 3, 1.5f, 0xFF000000 | tint);
                box(g, x + 6 + (COLUMN - 18) * part, at + 9.5f, 6, 6, 3, WHITE);
            }
            at += SETTING;
        }
        if (m.id.equals("shaders")) {
            box(g, x + 9, at + 2, COLUMN - 18, 15, 6, 0x34FFFFFF);
            small(g, "Настройки графики", x + 16, at + 6, WHITE);
        }
        if (m.id.equals("sky")) {
            int rgb = ((int) m.num("r") << 16) | ((int) m.num("g") << 8) | (int) m.num("b");
            box(g, x + 56, y + CARD, 7, 7, 2, 0xFF000000 | rgb);
        }
        g.disableScissor();
    }

    private void action(DrawContext g, int i, float x, float y, boolean over) {
        float hover = Anim.to("menu.action." + i, over ? 1f : 0f, 14f, 0f);
        Glass.panel(g, x, y, COLUMN, CARD, 9, Draw.mix(0x1CFFFFFF, 0x50000000 | Modules.rgb("theme"), hover), appear);
        String name = i == 1 && System.currentTimeMillis() - resetAsked < 3000 ? "Точно сбросить?"
                : i == 4 && System.currentTimeMillis() - pasteAsked < 3000 ? "Заменить всё?" : ACTIONS[i];
        text(g, name, x + 9, y + 8, WHITE);
        small(g, fit(ABOUT[i], Math.round((COLUMN - 16) / 0.82f)), x + 9, y + 21, MUTED);
    }

    // --- управление

    private static boolean inside(double mx, double my, double x, double y, double w, double h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void drag(double mx) {
        double part = Math.max(0, Math.min(1, (mx - draggingX - 9) / (COLUMN - 18)));
        dragging.set(dragging.min + part * (dragging.max - dragging.min));
    }

    private void press(int action) {
        long now = System.currentTimeMillis();
        if (action == 0) {
            Modules.disableAll();
            say("Всё выключено");
        } else if (action == 1) {
            if (now - resetAsked < 3000) {
                Modules.reset();
                resetAsked = 0;
                say("Настройки сброшены");
            } else {
                resetAsked = now;
            }
        } else if (action == 2) {
            client.setScreen(new StudioScreen(this));
        } else if (action == 3) {
            client.keyboard.setClipboard(Studio.export());
            say("Код скопирован — отправьте другу");
        } else if (now - pasteAsked < 3000) {
            pasteAsked = 0;
            say(Studio.load(client.keyboard.getClipboard()) ? "Настройки и скины из кода применены"
                    : "В буфере нет кода Moon Visuals");
        } else {
            pasteAsked = now;
        }
    }

    private void say(String text) {
        notice = text;
        noticeAt = System.currentTimeMillis();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing != 0) return true;
        double mx = mouseX(), my = mouseY();
        int button = click.button();
        // Кнопку мыши тоже можно отменить: клик вместо клавиши ничего не назначает.
        if (binding != null) {
            binding = null;
            return true;
        }
        for (int i = 0; i <= CONFIGS; i++) {
            if (button == 0 && inside(mx, my, 6, navY(i), SIDE - 13, 19)) {
                search = "";
                show(i);
                return true;
            }
        }
        if (mx < SIDE || mx >= W || my < LIST_TOP || my >= LIST_TOP + LIST_HEIGHT) return true;
        for (Card c : cards()) {
            double x = SIDE + GAP + c.x, y = LIST_TOP + c.y - Math.round(scroll);
            if (!inside(mx, my, x, y, COLUMN, c.height)) continue;
            if (c.action >= 0) {
                if (button == 0) press(c.action);
                return true;
            }
            Module m = c.module;
            if (my < y + CARD) {
                if (button == 2 && !m.settingsOnly) {
                    binding = m;
                } else if (button == 1 && !m.settings.isEmpty()) {
                    expanded.put(m.id, !expanded.getOrDefault(m.id, false));
                } else if (button == 0 && !m.settingsOnly) {
                    m.enabled = !m.enabled;
                    Modules.save();
                }
                return true;
            }
            int row = (int) ((my - y - CARD) / SETTING);
            if (row < m.settings.size()) {
                Module.Setting s = m.settings.get(row);
                if (s.options != null) {
                    s.set((s.value + (button == 1 ? s.options.length - 1 : 1)) % s.options.length);
                    if (m.id.equals("critsound")) Combat.playCrit(client);
                    if (m.id.equals("hitsound")) Combat.playHit(client);
                    Modules.save();
                } else if (button == 0) {
                    dragging = s;
                    draggingX = (int) x;
                    drag(mx);
                }
            } else if (m.id.equals("shaders")) {
                m.enabled = true;
                Modules.save();
                Shaders.openSettings(client, this);
            }
            return true;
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
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        scrollTarget -= (float) (vertical * 36);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.getKeycode();
        if (binding != null) {
            // Правый Shift занят самим меню.
            if (key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_RIGHT_SHIFT) {
                binding.key = key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE ? 0 : Math.max(0, key);
                Modules.save();
            }
            binding = null;
        } else if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
        } else if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.offsetByCodePoints(search.length(), -1));
            scroll = scrollTarget = 0;
        }
        return true;
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (binding == null && input.isValidChar() && search.length() < 30) {
            search += input.asString();
            scroll = scrollTarget = 0;
        }
        return true;
    }

    @Override
    public void close() {
        Modules.save();
        // Само окно убирается в render, когда закончится затухание.
        if (closing == 0) closing = System.nanoTime();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

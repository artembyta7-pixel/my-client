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

/** Меню колонками: по окну на раздел. ЛКМ включает, ПКМ плавно раскрывает настройки прямо в колонке. */
public final class MenuScreen extends Screen {
    private static final int COL = 112, GAP = 4, TOP = 36, HEAD = 20, ROW = 17, SETTING = 25;
    private static final int TOTAL = 8 * COL + 7 * GAP;
    private static final int WHITE = 0xFFFFFFFF, SOFT = 0xFFC3C8D2, MUTED = 0xFF7C828E;

    /** Строка колонки: функция, одна её настройка (setting) или кнопка графики (graphics). */
    private record Row(Module module, Module.Setting setting, boolean graphics, int y, int height, int clip) {}

    private final Screen parent;
    private final long born = System.nanoTime();
    private final float[] scroll = new float[Category.values().length];
    private final float[] scrollTarget = new float[Category.values().length];
    /** Насколько раскрыты настройки каждой функции: от 0 до 1. */
    private final java.util.Map<String, Float> open = new java.util.HashMap<>();
    private long closing, lastFrame = System.nanoTime();
    private String opened;
    private Module.Setting dragging;
    private int draggingColumn;
    private String search = "";
    private long resetAsked;
    private float appear;

    public MenuScreen(Screen parent) {
        super(Text.literal("Moon Visuals"));
        this.parent = parent;
    }

    /**
     * Меню целиком уменьшается, если шесть колонок не помещаются. При возможности — до целого числа
     * пикселей на точку, чтобы текст остался чётким.
     */
    private float factor() {
        double gui = client.getWindow().getScaleFactor();
        int pixels = client.getWindow().getFramebufferWidth() / (TOTAL + 8);
        if (pixels >= 2) return (float) (Math.min(gui, pixels) / gui);
        return Math.min(1f, width / (float) (TOTAL + 8));
    }

    private int vw() { return Math.round(width / factor()); }
    private int vh() { return Math.round(height / factor()); }
    private int columnX(int i) { return (vw() - TOTAL) / 2 + i * (COL + GAP); }
    /** Место внизу под хотбар, сердечки и броню игры, чтобы кнопки на них не налезали. */
    private int hudGap() { return client.world == null ? 0 : Math.round(52 / factor()); }
    private int viewHeight() { return vh() - TOP - HEAD - 36 - hudGap(); }

    /** Кнопки внизу: выключить всё, сбросить всё, студия, скопировать и вставить код. */
    private int[] bottom(int index) { return new int[]{vw() / 2 - 242 + index * 98, vh() - hudGap() - 20, 92, 16}; }

    private long askedPaste, noticeAt;
    private String notice = "";

    private String bottomLabel(int index) {
        return switch (index) {
            case 0 -> "Выкл. всё";
            case 1 -> askingReset() ? "Точно?" : "Сбросить";
            case 2 -> "Студия скинов";
            case 3 -> "Копировать код";
            default -> System.currentTimeMillis() - askedPaste < 3000 ? "Заменить всё?" : "Вставить код";
        };
    }

    private void press(int index) {
        if (index == 0) {
            Modules.disableAll();
        } else if (index == 1) {
            if (askingReset()) {
                Modules.reset();
                resetAsked = 0;
            } else {
                resetAsked = System.currentTimeMillis();
            }
        } else if (index == 2) {
            client.setScreen(new StudioScreen(this));
        } else if (index == 3) {
            client.keyboard.setClipboard(Studio.export());
            say("Код скопирован — отправьте другу");
        } else if (System.currentTimeMillis() - askedPaste < 3000) {
            askedPaste = 0;
            say(Studio.load(client.keyboard.getClipboard()) ? "Настройки и скины из кода применены"
                    : "В буфере нет кода Moon Visuals");
        } else {
            askedPaste = System.currentTimeMillis();
        }
    }

    private void say(String text) {
        notice = text;
        noticeAt = System.currentTimeMillis();
    }

    private boolean askingReset() { return System.currentTimeMillis() - resetAsked < 3000; }

    private List<Row> rows(Category category) {
        List<Row> list = new ArrayList<>();
        String q = search.toLowerCase(Locale.ROOT).trim();
        int y = 0;
        for (Module m : Modules.all()) {
            if (m.category != category) continue;
            if (!q.isEmpty() && !m.name.toLowerCase(Locale.ROOT).contains(q)
                    && !m.description.toLowerCase(Locale.ROOT).contains(q)) continue;
            list.add(new Row(m, null, false, y, ROW, Integer.MAX_VALUE));
            y += ROW;
            float part = open.getOrDefault(m.id, 0f);
            if (part <= 0.001f) continue;
            boolean graphics = m.id.equals("shaders");
            int full = m.settings.size() * SETTING + (graphics ? ROW : 0);
            int shown = Math.round(full * part), end = y + shown, at = y;
            if (graphics) {
                list.add(new Row(m, null, true, at, ROW, end));
                at += ROW;
            }
            for (Module.Setting st : m.settings) {
                list.add(new Row(m, st, false, at, SETTING, end));
                at += SETTING;
            }
            y = end;
        }
        return list;
    }

    private static int height(List<Row> rows) {
        if (rows.isEmpty()) return ROW;
        Row last = rows.get(rows.size() - 1);
        return Math.min(last.y + last.height, last.clip);
    }

    private int[] screen(int x, int y) {
        float f = factor();
        return new int[]{Math.round(x * f), Math.round(y * f)};
    }

    private int[] find(String id, boolean graphics) {
        for (Category c : Category.values()) {
            for (Row r : rows(c)) {
                if (r.module.id.equals(id) && r.setting == null && r.graphics == graphics) {
                    return screen(columnX(c.ordinal()) + COL / 2, TOP + HEAD + 2 + r.y - Math.round(scroll[c.ordinal()]) + r.height / 2);
                }
            }
        }
        throw new IllegalStateException("нет строки " + id);
    }

    /** Центры строки функции, кнопки графики и нижней кнопки — нужны проверке в игре. */
    public int[] rowCenter(String id) { return find(id, false); }

    public int[] graphicsCenter() { return find("shaders", true); }

    public int[] bottomCenter(int index) {
        int[] b = bottom(index);
        return screen(b[0] + b[2] / 2, b[1] + b[3] / 2);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private int fade(int color) {
        int alpha = Math.round((color >>> 24) * appear);
        // Текст с почти нулевой прозрачностью игра рисует непрозрачным, поэтому минимум 4.
        return (Math.max(4, alpha) << 24) | (color & 0xFFFFFF);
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

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    /** 1 — меню открыто, по мере закрытия спадает до нуля. */
    private float leaving() {
        return closing == 0 ? 1f : Math.max(0, 1 - (System.nanoTime() - closing) / 160e6f);
    }

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        float in = ease((System.nanoTime() - born) / 300e6f) * leaving();
        if (client.world == null) g.fill(0, 0, width, height, 0xFF0B0E18);
        else g.fill(0, 0, width, height, (int) (in * 0x80) << 24);
    }

    /** Плавное раскрытие настроек и прокрутка — не зависят от частоты кадров. */
    private void advance() {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        float k = 1 - (float) Math.exp(-13 * dt);
        for (Module m : Modules.all()) {
            float goal = m.id.equals(opened) ? 1f : 0f, value = open.getOrDefault(m.id, 0f);
            if (value == goal) continue;
            value += (goal - value) * k;
            open.put(m.id, Math.abs(goal - value) < 0.004f ? goal : value);
        }
        for (int i = 0; i < scroll.length; i++) scroll[i] += (scrollTarget[i] - scroll[i]) * k;
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        if (closing != 0 && leaving() == 0) {
            client.setScreen(parent instanceof ChatScreen ? null : parent);
            return;
        }
        advance();
        float age = (System.nanoTime() - born) / 1e9f, out = leaving();
        float f = factor();
        double mx = mouseX(), my = mouseY();
        float radius = (float) Modules.num("theme", "radius");
        g.getMatrices().pushMatrix();
        g.getMatrices().scale(f, f);

        appear = ease(age / 0.3f) * out;
        String head = search.isEmpty() ? "Начните печатать — поиск" : "Поиск: " + search;
        float hw = Anim.to("menu.search", Math.max(150, widthOf(head) + 24), 16f);
        panel(g, Math.round((vw() - hw) / 2f), 10, Math.round(hw), 17, radius, false);
        text(g, head, (vw() - widthOf(head)) / 2, 15, search.isEmpty() ? MUTED : WHITE);

        String tip = "";
        for (Category c : Category.values()) {
            int i = c.ordinal(), x = columnX(i);
            // Колонки появляются по очереди.
            appear = ease((age - i * 0.03f) / 0.32f) * out;
            if (appear <= 0.02f) continue;
            List<Row> rows = rows(c);
            scrollTarget[i] = Math.max(0, Math.min(scrollTarget[i], Math.max(0, height(rows) - viewHeight())));
            int view = Math.min(viewHeight(), height(rows));
            int drop = Math.round((1 - appear) * 18);
            panel(g, x, TOP - drop, COL, HEAD + view + 4, radius, false);
            int alpha = (int) (255 * appear) << 24;
            screenSpace(g, () -> Draw.shade(g, x * f, (TOP - drop) * f, COL * f, HEAD * f, radius * f,
                    alpha | Modules.deep(), alpha | Modules.light(), true, false));
            text(g, c.title, x + (COL - widthOf(c.title)) / 2, TOP + 6 - drop, WHITE);
            int from = TOP + HEAD + 2 - drop;
            g.enableScissor(x, from, x + COL, from + view);
            if (rows.isEmpty()) text(g, "—", x + COL / 2 - 3, from + 4, MUTED);
            for (Row r : rows) {
                int y = from + r.y - Math.round(scroll[i]);
                int bottom = r.clip == Integer.MAX_VALUE ? y + r.height : from + r.clip - Math.round(scroll[i]);
                if (bottom <= y) continue;
                boolean clipped = r.clip != Integer.MAX_VALUE && y + r.height > bottom;
                if (clipped) g.enableScissor(x, y, x + COL, bottom);
                boolean over = closing == 0 && inside(mx, my, x, y, COL, Math.min(r.height, bottom - y))
                        && my >= from && my < from + view;
                if (r.setting != null) setting(g, r, x, y, mx, i);
                else if (r.graphics) {
                    float hover = Anim.to("menu.graphics", over ? 1f : 0f, 14f);
                    g.fill(x + 3, y, x + COL - 3, y + ROW, fade((int) (hover * 0x30) << 24 | 0xFFFFFF));
                    text(g, "Настройки графики", x + 8, y + 4, 0xFF000000 | Modules.light());
                } else {
                    module(g, r.module, x, y, over);
                    if (over) tip = r.module.description;
                }
                if (clipped) g.disableScissor();
            }
            g.disableScissor();
        }

        appear = ease((age - 0.12f) / 0.3f) * out;
        for (int i = 0; i < 5 && appear > 0.02f; i++) {
            int[] b = bottom(i);
            String label = bottomLabel(i);
            boolean sure = label.endsWith("?");
            boolean over = inside(mx, my, b[0], b[1], b[2], b[3]);
            float hover = Anim.to("menu.bottom." + i, over || sure ? 1f : 0f, 14f);
            panel(g, b[0], b[1], b[2], b[3], radius, false);
            if (hover > 0.02f) {
                float keep = appear;
                appear *= hover;
                panel(g, b[0], b[1], b[2], b[3], radius, true);
                appear = keep;
            }
            text(g, label, b[0] + (b[2] - widthOf(label)) / 2, b[1] + 4, over || sure ? WHITE : SOFT);
        }
        if (System.currentTimeMillis() - noticeAt < 2500) tip = notice;
        float tipShown = Anim.to("menu.tip", tip.isEmpty() ? 0f : 1f, 14f);
        if (!tip.isEmpty()) lastTip = tip;
        if (tipShown > 0.05f && appear > 0.02f) {
            appear *= tipShown;
            text(g, lastTip, (vw() - widthOf(lastTip)) / 2, bottom(0)[1] - 11, SOFT);
        }
        g.getMatrices().popMatrix();
    }

    private String lastTip = "";

    /** Рисует в координатах экрана, минуя уменьшение меню. */
    private void screenSpace(DrawContext g, Runnable draw) {
        var m = g.getMatrices();
        m.pushMatrix();
        m.identity();
        draw.run();
        m.popMatrix();
    }

    /** Панель рисуется в пикселях экрана, поэтому координаты меню переводим сами. */
    private void panel(DrawContext g, int x, int y, int w, int h, float radius, boolean bright) {
        float f = factor();
        var m = g.getMatrices();
        m.pushMatrix();
        m.identity();
        Panel.panel(g, x * f, y * f, w * f, h * f, radius, appear, bright);
        m.popMatrix();
    }

    private void module(DrawContext g, Module m, int x, int y, boolean over) {
        float on = Anim.to("menu.on." + m.id, m.enabled ? 1f : 0f, 12f);
        float hover = Anim.to("menu.hover." + m.id, over ? 1f : 0f, 14f);
        float f = factor();
        if (on > 0.02f) {
            // Заливка выезжает слева направо.
            int deep = fade((int) (on * 0xB0) << 24 | Modules.deep()), light = fade((int) (on * 0x28) << 24 | Modules.light());
            int edge = fade((int) (on * 255) << 24 | Modules.light());
            var matrix = g.getMatrices();
            g.fill(x + 3, y + 1, x + 5, y + ROW - 1, edge);
            int wide = Math.round((COL - 8) * (0.35f + 0.65f * on));
            matrix.pushMatrix();
            matrix.translate(x + 5, y + 1);
            gradient(g, wide, ROW - 2, deep, light);
            matrix.popMatrix();
        }
        if (hover > 0.02f) g.fill(x + 3, y + 1, x + COL - 3, y + ROW - 1, fade((int) (hover * 0x18) << 24 | 0xFFFFFF));
        boolean blocked = m.singleOnly && client.world != null && !client.isInSingleplayer();
        int color = blocked ? 0xFFFF7080 : m.enabled ? WHITE : m.settingsOnly ? SOFT : MUTED;
        int shift = Math.round(Math.max(hover, on) * 2);
        text(g, fit(m.name, COL - 22), x + 8 + shift, y + 5, color);
        if (!m.settings.isEmpty()) text(g, m.id.equals(opened) ? "–" : "+", x + COL - 11, y + 5, MUTED);
    }

    /** Переход слева направо в координатах меню: восемнадцать узких полос. */
    private static void gradient(DrawContext g, int w, int h, int left, int right) {
        for (int i = 0; i < 18; i++) {
            int a = w * i / 18, b = w * (i + 1) / 18;
            if (b > a) g.fill(a, 0, b, h, Draw.mix(left, right, i / 17f));
        }
    }

    private void setting(DrawContext g, Row r, int x, int y, double mx, int column) {
        Module.Setting s = r.setting;
        g.fill(x + 3, y, x + COL - 3, y + SETTING, fade(0x50000000));
        if (s == dragging && column == draggingColumn) {
            s.set(s.min + (s.max - s.min) * (mx - (x + 9)) / (COL - 18));
        }
        text(g, fit(s.name, COL - 14), x + 8, y + 3, MUTED);
        if (s.options != null) {
            text(g, "‹ " + s.text() + " ›", x + 8, y + 13, WHITE);
            if (s.key.equals("color")) {
                int rgb = Modules.rgb(r.module.id);
                Draw.round(g, x + COL - 17, y + 13, 8, 8, 2, fade(0xFF000000 | rgb));
            }
            return;
        }
        String value = s.text();
        text(g, value, x + COL - 8 - widthOf(value), y + 13, WHITE);
        int bar = COL - 22 - widthOf("000"), fill = (int) Math.round(bar * (s.value - s.min) / (s.max - s.min));
        g.fill(x + 8, y + 17, x + 8 + bar, y + 19, fade(0x40FFFFFF));
        g.fill(x + 8, y + 17, x + 8 + fill, y + 19, fade(Modules.accent()));
        g.fill(x + 7 + fill, y + 14, x + 10 + fill, y + 22, fade(WHITE));
        // Цвет неба виден сразу рядом с ползунками.
        if (r.module.id.equals("sky") && s.key.equals("r")) {
            int rgb = ((int) r.module.num("r") << 16) | ((int) r.module.num("g") << 8) | (int) r.module.num("b");
            g.fill(x + COL - 18, y + 2, x + COL - 8, y + 11, fade(0xFF000000 | rgb));
        }
    }

    private double mouseX() { return client.mouse.getScaledX(client.getWindow()) / factor(); }
    private double mouseY() { return client.mouse.getScaledY(client.getWindow()) / factor(); }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing != 0) return true;
        double mx = mouseX(), my = mouseY();
        int button = click.button();
        for (int i = 0; i < 5; i++) {
            int[] b = bottom(i);
            if (button != 0 || !inside(mx, my, b[0], b[1], b[2], b[3])) continue;
            press(i);
            return true;
        }
        for (Category c : Category.values()) {
            int i = c.ordinal(), x = columnX(i);
            if (mx < x || mx >= x + COL || my < TOP + HEAD || my >= TOP + HEAD + viewHeight()) continue;
            for (Row r : rows(c)) {
                int y = TOP + HEAD + 2 + r.y - Math.round(scroll[i]);
                if (my < y || my >= y + r.height || r.y >= r.clip || my - TOP - HEAD - 2 + scroll[i] >= r.clip) continue;
                Module m = r.module;
                if (r.setting != null) {
                    Module.Setting s = r.setting;
                    if (s.options != null) {
                        s.set((s.value + (button == 1 ? s.options.length - 1 : 1)) % s.options.length);
                        if (m.id.equals("critsound")) Combat.playCrit(client);
                    } else if (button == 0) {
                        dragging = s;
                        draggingColumn = i;
                    }
                } else if (r.graphics) {
                    m.enabled = true;
                    Modules.save();
                    Shaders.openSettings(client, this);
                    return true;
                } else if (button == 0 && !m.settingsOnly) {
                    m.enabled = !m.enabled;
                } else if (!m.settings.isEmpty()) {
                    opened = m.id.equals(opened) ? null : m.id;
                }
                Modules.save();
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
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        double mx = mouseX();
        for (int i = 0; i < scroll.length; i++) {
            if (mx >= columnX(i) && mx < columnX(i) + COL) scrollTarget[i] -= (float) (vertical * ROW * 1.5);
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.getKeycode();
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
        } else if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.offsetByCodePoints(search.length(), -1));
        }
        return true;
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (input.isValidChar() && search.length() < 30) search += input.asString();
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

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

/** Меню колонками: по окну на раздел. ЛКМ включает, ПКМ раскрывает настройки прямо в колонке. */
public final class MenuScreen extends Screen {
    private static final int COL = 96, GAP = 4, TOP = 36, HEAD = 18, ROW = 16, SETTING = 25;
    private static final int TOTAL = 6 * COL + 5 * GAP;
    private static final int WHITE = 0xFFFFFFFF, SOFT = 0xFFC3C8D2, MUTED = 0xFF7C828E;

    /** Строка колонки: функция, одна её настройка (setting) или кнопка графики (graphics). */
    private record Row(Module module, Module.Setting setting, boolean graphics, int y, int height) {}

    private final Screen parent;
    private final long born = System.nanoTime();
    private final float[] scroll = new float[Category.values().length];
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
    private int viewHeight() { return vh() - TOP - HEAD - 36; }

    /** Кнопки внизу: 0 — выключить всё, 1 — сбросить всё. */
    private int[] bottom(int index) { return new int[]{vw() / 2 - 82 + index * 84, vh() - 22, 80, 16}; }

    private boolean askingReset() { return System.currentTimeMillis() - resetAsked < 3000; }

    private List<Row> rows(Category category) {
        List<Row> list = new ArrayList<>();
        String q = search.toLowerCase(Locale.ROOT).trim();
        int y = 0;
        for (Module m : Modules.all()) {
            if (m.category != category) continue;
            if (!q.isEmpty() && !m.name.toLowerCase(Locale.ROOT).contains(q)
                    && !m.description.toLowerCase(Locale.ROOT).contains(q)) continue;
            list.add(new Row(m, null, false, y, ROW));
            y += ROW;
            if (!m.id.equals(opened)) continue;
            if (m.id.equals("shaders")) {
                list.add(new Row(m, null, true, y, ROW));
                y += ROW;
            }
            for (Module.Setting s : m.settings) {
                list.add(new Row(m, s, false, y, SETTING));
                y += SETTING;
            }
        }
        return list;
    }

    private static int height(List<Row> rows) {
        return rows.isEmpty() ? ROW : rows.get(rows.size() - 1).y + rows.get(rows.size() - 1).height;
    }

    private int[] screen(int x, int y) {
        float f = factor();
        return new int[]{Math.round(x * f), Math.round(y * f)};
    }

    private int[] find(String id, boolean graphics) {
        for (Category c : Category.values()) {
            for (Row r : rows(c)) {
                if (r.module.id.equals(id) && r.setting == null && r.graphics == graphics) {
                    return screen(columnX(c.ordinal()) + COL / 2, TOP + HEAD + r.y - Math.round(scroll[c.ordinal()]) + r.height / 2);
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

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        float in = Math.min(1f, (System.nanoTime() - born) / 200e6f);
        if (client.world == null) g.fill(0, 0, width, height, 0xFF0B0C0F);
        else g.fill(0, 0, width, height, (int) (in * 0x80) << 24);
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        float in = Math.min(1f, (System.nanoTime() - born) / 200e6f);
        appear = 1 - (1 - in) * (1 - in);
        float f = factor();
        double mx = mouseX() , my = mouseY();
        float radius = (float) Modules.num("style", "radius");
        g.getMatrices().pushMatrix();
        g.getMatrices().scale(f, f);

        String head = search.isEmpty() ? "Начните печатать — поиск" : "Поиск: " + search;
        int hw = Math.max(150, widthOf(head) + 20);
        Panel.panel(g, (vw() - hw) / 2f * f, 10 * f, hw * f, 17 * f, radius, appear);
        text(g, head, (vw() - widthOf(head)) / 2, 15, search.isEmpty() ? MUTED : WHITE);

        String tip = "";
        for (Category c : Category.values()) {
            int i = c.ordinal(), x = columnX(i);
            List<Row> rows = rows(c);
            scroll[i] = Math.max(0, Math.min(scroll[i], Math.max(0, height(rows) - viewHeight())));
            int view = Math.min(viewHeight(), height(rows));
            // Колонки выезжают по очереди.
            int drop = Math.round((1 - appear) * (8 + i * 4));
            panel(g, x, TOP - drop, COL, HEAD + view + 3, radius);
            text(g, c.title, x + (COL - widthOf(c.title)) / 2, TOP + 5 - drop, WHITE);
            g.fill(x + 6, TOP + HEAD - 2 - drop, x + COL - 6, TOP + HEAD - 1 - drop, fade(Modules.accent()));
            g.enableScissor(x, TOP + HEAD - drop, x + COL, TOP + HEAD + view - drop);
            if (rows.isEmpty()) text(g, "—", x + COL / 2 - 3, TOP + HEAD + 4, MUTED);
            for (Row r : rows) {
                int y = TOP + HEAD + r.y - Math.round(scroll[i]) - drop;
                boolean over = inside(mx, my, x, y, COL, r.height) && my >= TOP + HEAD && my < TOP + HEAD + view;
                if (r.setting != null) setting(g, r, x, y, mx, i);
                else if (r.graphics) {
                    if (over) g.fill(x + 3, y, x + COL - 3, y + ROW, fade(0x30FFFFFF));
                    text(g, "Настройки графики", x + 8, y + 4, Modules.accent());
                } else {
                    module(g, r.module, x, y, over);
                    if (over) tip = r.module.description;
                }
            }
            g.disableScissor();
        }

        for (int i = 0; i < 2; i++) {
            int[] b = bottom(i);
            boolean sure = i == 1 && askingReset();
            boolean over = inside(mx, my, b[0], b[1], b[2], b[3]);
            Panel.panel(g, b[0] * f, b[1] * f, b[2] * f, b[3] * f, radius, appear, over || sure);
            String label = i == 0 ? "Выкл. всё" : sure ? "Точно?" : "Сбросить";
            text(g, label, b[0] + (b[2] - widthOf(label)) / 2, b[1] + 4, sure ? 0xFFFF8A96 : over ? WHITE : SOFT);
        }
        if (!tip.isEmpty()) text(g, tip, (vw() - widthOf(tip)) / 2, vh() - 33, SOFT);
        g.getMatrices().popMatrix();
    }

    /** Панель рисуется в пикселях экрана, поэтому координаты меню переводим сами. */
    private void panel(DrawContext g, int x, int y, int w, int h, float radius) {
        float f = factor();
        var m = g.getMatrices();
        m.pushMatrix();
        m.identity();
        Panel.panel(g, x * f, y * f, w * f, h * f, radius, appear);
        m.popMatrix();
    }

    private void module(DrawContext g, Module m, int x, int y, boolean over) {
        float on = Anim.to("menu.on." + m.id, m.enabled ? 1f : 0f, 18f);
        float hover = Anim.to("menu.hover." + m.id, over ? 1f : 0f, 18f);
        if (on > 0.02f) {
            g.fill(x + 3, y + 1, x + COL - 3, y + ROW - 1, fade((int) (on * 0x26) << 24 | (Modules.accent() & 0xFFFFFF)));
            g.fill(x + 3, y + 1, x + 5, y + ROW - 1, fade((int) (on * 255) << 24 | (Modules.accent() & 0xFFFFFF)));
        }
        if (hover > 0.02f) g.fill(x + 3, y + 1, x + COL - 3, y + ROW - 1, fade((int) (hover * 0x18) << 24 | 0xFFFFFF));
        boolean blocked = m.singleOnly && client.world != null && !client.isInSingleplayer();
        int color = blocked ? 0xFFFF7080 : m.enabled ? WHITE : m.settingsOnly ? SOFT : MUTED;
        text(g, fit(m.name, COL - 20), x + 8, y + 4, color);
        if (!m.settings.isEmpty()) text(g, m.id.equals(opened) ? "–" : "+", x + COL - 11, y + 4, MUTED);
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
        double mx = mouseX(), my = mouseY();
        int button = click.button();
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
        for (Category c : Category.values()) {
            int i = c.ordinal(), x = columnX(i);
            if (mx < x || mx >= x + COL || my < TOP + HEAD || my >= TOP + HEAD + viewHeight()) continue;
            for (Row r : rows(c)) {
                int y = TOP + HEAD + r.y - Math.round(scroll[i]);
                if (my < y || my >= y + r.height) continue;
                Module m = r.module;
                if (r.setting != null) {
                    Module.Setting s = r.setting;
                    if (s.options != null) {
                        s.set((s.value + (button == 1 ? s.options.length - 1 : 1)) % s.options.length);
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
            if (mx >= columnX(i) && mx < columnX(i) + COL) scroll[i] -= (float) (vertical * ROW);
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
        client.setScreen(parent instanceof ChatScreen ? null : parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

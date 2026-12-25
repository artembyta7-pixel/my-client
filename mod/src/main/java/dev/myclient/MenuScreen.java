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

/** Меню функций: категории слева, список справа, ПКМ открывает настройки. */
public final class MenuScreen extends Screen {
    private static final int ROW = 28, SIDE = 100, HEAD = 30;

    private final Screen parent;
    private Category category = Category.ENTITIES;
    private Module opened;
    private Module.Setting dragging;
    private String search = "";
    private float appear, scroll, scrollTarget;
    private long lastFrame = System.nanoTime();
    private final Map<String, Float> anim = new HashMap<>();
    private int px, py, pw, ph;

    public MenuScreen(Screen parent) {
        super(Text.literal("MY CLIENT"));
        this.parent = parent;
    }

    /** Открыть настройки функции (ПКМ). */
    public void open(Module module) {
        opened = module;
        scroll = scrollTarget = 0;
    }

    private void layout() {
        pw = Math.min(440, width - 16);
        ph = Math.min(280, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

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

    private int accent() {
        Module m = Modules.get("accent");
        int index = (int) m.num("color");
        if (!m.enabled) return 0xFF000000 | Modules.color(index);
        double t = System.currentTimeMillis() / 1200.0;
        int a = Modules.color((int) t), b = Modules.color((int) t + 1);
        float f = (float) (t - Math.floor(t));
        int result = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int ca = (a >> shift) & 255, cb = (b >> shift) & 255;
            result |= (int) (ca + (cb - ca) * f) << shift;
        }
        return result;
    }

    private int fade(int color) {
        int alpha = Math.round((color >>> 24) * appear);
        // Текст с почти нулевой прозрачностью игра рисует непрозрачным, поэтому минимум 4.
        return (Math.max(4, alpha) << 24) | (color & 0xFFFFFF);
    }

    private float approach(String key, float target, float dt) {
        float v = anim.getOrDefault(key, target);
        v += (target - v) * Math.min(1f, dt * 14f);
        anim.put(key, v);
        return v;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void text(DrawContext g, String s, int x, int y, int color) {
        g.drawTextWithShadow(textRenderer, s, x, y, fade(color));
    }

    private String fit(String s, int max) {
        if (textRenderer.getWidth(s) <= max) return s;
        while (!s.isEmpty() && textRenderer.getWidth(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        g.fillGradient(0, 0, width, height, fade(0x70080A18), fade(0xB0140A28));
    }

    private int listTop() { return py + HEAD + 4; }
    private int listHeight() { return ph - HEAD - 22; }

    private int contentHeight() {
        return opened != null ? 30 + opened.settings.size() * 30 : visible().size() * ROW;
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        layout();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        appear += (1f - appear) * Math.min(1f, dt * 12f);
        scrollTarget = Math.max(0, Math.min(scrollTarget, Math.max(0, contentHeight() - listHeight())));
        scroll += (scrollTarget - scroll) * Math.min(1f, dt * 16f);
        int slide = Math.round((1f - appear) * 14);
        int accent = accent();

        g.getMatrices().pushMatrix();
        g.getMatrices().translate(0f, (float) slide);
        int my = mouseY - slide;

        Draw.round(g, px - 1, py - 1, pw + 2, ph + 2, 13, fade(0x50FFFFFF));
        Draw.round(g, px, py, pw, ph, 12, fade(0xE8141628));
        Draw.round(g, px + 4, py + 4, SIDE - 4, ph - 8, 9, fade(0x22FFFFFF));
        text(g, "MY CLIENT", px + 12, py + 12, accent);

        int cy = py + HEAD + 4;
        for (Category c : Category.values()) {
            boolean selected = c == category && search.isEmpty();
            float hover = approach("cat" + c, selected ? 1f : inside(mouseX, my, px + 8, cy, SIDE - 12, 20) ? 0.45f : 0f, dt);
            Draw.round(g, px + 8, cy, SIDE - 12, 20, 9, fade((Math.round(hover * 150) << 24) | (accent & 0xFFFFFF)));
            text(g, fit(c.title, SIDE - 20), px + 14, cy + 6, selected ? 0xFFFFFFFF : 0xFFB9BCD6);
            cy += 23;
        }

        int lx = px + SIDE + 8, lw = pw - SIDE - 16;
        Draw.round(g, lx, py + 6, lw, 20, 9, fade(0x30FFFFFF));
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        if (search.isEmpty()) text(g, "Поиск функций…", lx + 9, py + 12, 0xFF8D90AD);
        else text(g, fit(search, lw - 24) + (caret ? "_" : ""), lx + 9, py + 12, 0xFFFFFFFF);

        g.enableScissor(lx, listTop(), lx + lw, listTop() + listHeight());
        if (opened == null) drawList(g, mouseX, my, lx, lw, accent, dt);
        else drawSettings(g, mouseX, lx, lw, accent);
        g.disableScissor();

        String hint = opened == null ? "ЛКМ — вкл/выкл   ПКМ — настройки" : "ПКМ — назад к списку";
        text(g, fit(hint, lw), lx + 2, py + ph - 13, 0xFF777A99);
        g.getMatrices().popMatrix();
    }

    private void drawList(DrawContext g, int mx, int my, int lx, int lw, int accent, float dt) {
        List<Module> list = visible();
        if (list.isEmpty()) text(g, "Ничего не найдено", lx + 9, listTop() + 8, 0xFF8D90AD);
        boolean single = client.isInSingleplayer() || client.world == null;
        int y = listTop() - Math.round(scroll);
        for (Module m : list) {
            boolean hover = inside(mx, my, lx, y, lw, ROW - 3) && inside(mx, my, lx, listTop(), lw, listHeight());
            float h = approach("row" + m.id, hover ? 1f : 0f, dt);
            float on = approach("on" + m.id, m.enabled ? 1f : 0f, dt);
            Draw.round(g, lx, y, lw, ROW - 3, 8, fade(((0x1E + Math.round(h * 0x22)) << 24) | 0xFFFFFF));
            text(g, fit(m.name, lw - 50), lx + 9, y + 4, 0xFFFFFFFF);
            String sub = m.singleOnly && !single ? "На серверах отключено" : m.description;
            text(g, fit(sub, lw - 50), lx + 9, y + 14, m.singleOnly && !single ? 0xFFFF8A8A : 0xFF8D90AD);
            int tx = lx + lw - 34, ty = y + 6;
            Draw.round(g, tx, ty, 26, 13, 6, fade(0x50FFFFFF));
            Draw.round(g, tx, ty, 26, 13, 6, fade((Math.round(on * 255) << 24) | (accent & 0xFFFFFF)));
            Draw.round(g, tx + 2 + Math.round(on * 13), ty + 2, 9, 9, 4, fade(0xFFFFFFFF));
            y += ROW;
        }
    }

    private void drawSettings(DrawContext g, int mx, int lx, int lw, int accent) {
        int y = listTop() - Math.round(scroll);
        text(g, "‹ Назад", lx + 4, y + 6, accent);
        text(g, fit(opened.name, lw - 70), lx + 60, y + 6, 0xFFFFFFFF);
        y += 30;
        if (opened.settings.isEmpty()) text(g, "У этой функции нет настроек", lx + 9, y, 0xFF8D90AD);
        for (Module.Setting s : opened.settings) {
            if (s == dragging) s.set(s.min + (s.max - s.min) * (mx - (lx + 9)) / (lw - 18));
            Draw.round(g, lx, y, lw, 27, 8, fade(0x1EFFFFFF));
            text(g, s.name, lx + 9, y + 5, 0xFFFFFFFF);
            String value = s.options != null ? "‹ " + s.text() + " ›" : s.text();
            text(g, value, lx + lw - 9 - textRenderer.getWidth(value), y + 5, accent);
            if (s.options == null) {
                int fill = (int) Math.round((lw - 18) * (s.value - s.min) / (s.max - s.min));
                Draw.round(g, lx + 9, y + 19, lw - 18, 3, 1, fade(0x50FFFFFF));
                Draw.round(g, lx + 9, y + 19, fill, 3, 1, accent);
                Draw.round(g, lx + 5 + fill, y + 16, 9, 9, 4, fade(0xFFFFFFFF));
            }
            y += 30;
        }
    }

    private double mouseX() { return client.mouse.getScaledX(client.getWindow()); }
    private double mouseY() { return client.mouse.getScaledY(client.getWindow()); }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        layout();
        double mx = mouseX(), my = mouseY();
        int button = click.button();
        int cy = py + HEAD + 4;
        for (Category c : Category.values()) {
            if (button == 0 && inside(mx, my, px + 8, cy, SIDE - 12, 20)) {
                category = c;
                search = "";
                open(null);
                return true;
            }
            cy += 23;
        }
        int lx = px + SIDE + 8, lw = pw - SIDE - 16;
        if (!inside(mx, my, lx, listTop(), lw, listHeight())) return true;
        int y = listTop() - Math.round(scroll);
        if (opened != null) {
            if (button == 1 || inside(mx, my, lx, y, 56, 20)) {
                open(null);
                return true;
            }
            y += 30;
            for (Module.Setting s : opened.settings) {
                if (button == 0 && inside(mx, my, lx, y, lw, 27)) {
                    if (s.options == null) dragging = s;
                    else s.set((s.value + 1) % s.options.length);
                    Modules.save();
                    return true;
                }
                y += 30;
            }
            return true;
        }
        for (Module m : visible()) {
            if (inside(mx, my, lx, y, lw, ROW - 3)) {
                if (button == 0) {
                    m.enabled = !m.enabled;
                    Modules.save();
                } else if (button == 1) {
                    open(m);
                }
                return true;
            }
            y += ROW;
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
        scrollTarget -= (float) (vertical * ROW);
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

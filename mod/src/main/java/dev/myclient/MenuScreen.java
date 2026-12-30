package dev.myclient;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Меню на правый Shift: слева разделы, справа карточки функций. */
public final class MenuScreen extends Frame {
    private static final float LEFT = 132, TOP = 16, CARD = 162, GAP = 7, HEAD = 34, ROW = 17, BOTTOM = 250;

    private record Card(Module module, float x, float y, float height, boolean open) {}

    private static Module.Category category = Module.Category.PVP;
    private static final java.util.Set<String> OPEN = new java.util.HashSet<>();

    private final Screen parent;
    private float scroll;
    private Module binding;
    private Module.Setting dragged;
    private float dragX;

    public MenuScreen(Screen parent) {
        super("Moon Visuals");
        this.parent = parent;
    }

    /** Две колонки: новая карточка встаёт в ту, что короче. */
    private List<Card> cards() {
        List<Card> cards = new ArrayList<>();
        float[] column = {TOP - scroll, TOP - scroll};
        for (Module m : Modules.all()) {
            if (m.category != category) continue;
            boolean open = OPEN.contains(m.id) && !m.settings.isEmpty();
            float height = HEAD + (open ? m.settings.size() * ROW + 4 : 0);
            int side = column[0] <= column[1] ? 0 : 1;
            cards.add(new Card(m, LEFT + side * (CARD + GAP), column[side], height, open));
            column[side] += height + GAP;
        }
        return cards;
    }

    /** Центр шапки карточки — нужен проверке в игре. */
    public int[] cardCenter(String id) {
        for (Card c : cards()) if (c.module.id.equals(id)) return screen(c.x + 50, c.y + HEAD / 2);
        throw new IllegalArgumentException(id);
    }

    public boolean visible(String id) {
        for (Card c : cards()) if (c.module.id.equals(id)) return c.y >= TOP - 4 && c.y + HEAD <= BOTTOM;
        return false;
    }

    public int[] categoryCenter(int index) { return screen(59, 127 + index * 23); }

    @Override
    void content(DrawContext g, double mx, double my) {
        Module.Category[] all = Module.Category.values();
        for (int i = 0; i < all.length; i++) {
            button(g, "category" + i, all[i].title, 18, 118 + i * 23, 82, 19, all[i] == category, mx, my);
        }
        if (dragged != null) drag(mx);

        g.enableScissor((int) LEFT - 4, (int) TOP - 4, (int) W - 8, (int) BOTTOM);
        for (Card c : cards()) card(g, c, mx, my);
        g.disableScissor();

        String hint = binding != null ? "Нажмите клавишу для «" + binding.name + "»  (Delete — убрать, Esc — отмена)"
                : "ЛКМ — включить  ·  ПКМ — настройки  ·  колёсико — клавиша";
        small(g, hint, (W - textWidth(hint) * 0.75f) / 2, H + 6, SOFT);
    }

    private void card(DrawContext g, Card c, double mx, double my) {
        Module m = c.module;
        boolean over = inside(mx, my, c.x, c.y, CARD, c.height) && my >= TOP - 4 && my < BOTTOM;
        float lit = Anim.to("card." + m.id, over ? 1f : 0f, 15f);
        float on = Anim.to("on." + m.id, m.enabled ? 1f : 0f, 15f);
        Glass.panel(g, c.x, c.y, CARD, c.height, 11, Draw.mix(0xB3000000, 0xCC1D1E22, Math.max(lit, on * 0.7f)), 1f);
        text(g, m.name, c.x + 10, c.y + 7, Draw.mix(SOFT, WHITE, on));
        small(g, m.description, c.x + 10, c.y + 21, MUTED);
        // Переключатель: белый — включено.
        float sx = c.x + CARD - 30, sy = c.y + 7;
        Draw.round(g, (int) sx, (int) sy, 20, 11, 5, Draw.mix(0xFF2A2B31, 0xFFF4F5F8, on));
        Draw.round(g, (int) (sx + 2 + on * 9), (int) sy + 2, 7, 7, 3, Draw.mix(0xFFB8BBC4, 0xFF0A0B0E, on));
        if (m.key > 0 || binding == m) {
            String key = binding == m ? "..." : Binds.name(m.key);
            float w = textWidth(key) * 0.75f + 8;
            Draw.round(g, (int) (sx - w - 4), (int) sy, (int) w, 11, 4, 0x33FFFFFF);
            small(g, key, sx - w, sy + 2.5f, WHITE);
        }
        if (!c.open) return;
        for (int i = 0; i < m.settings.size(); i++) {
            Module.Setting s = m.settings.get(i);
            float y = c.y + HEAD + i * ROW;
            small(g, s.name, c.x + 10, y + 2, SOFT);
            String value = s.text();
            small(g, value, c.x + CARD - 10 - textWidth(value) * 0.75f, y + 2, WHITE);
            if (s.options != null) continue;
            float share = (float) ((s.value - s.min) / (s.max - s.min));
            Draw.round(g, (int) c.x + 10, (int) y + 11, (int) CARD - 20, 2, 1, 0x40FFFFFF);
            Draw.round(g, (int) c.x + 10, (int) y + 11, Math.max(2, Math.round((CARD - 20) * share)), 2, 1, WHITE);
        }
    }

    private void drag(double mx) {
        double share = Math.max(0, Math.min(1, (mx - dragX) / (CARD - 20)));
        dragged.set(dragged.min + share * (dragged.max - dragged.min));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = mouseX(), my = mouseY();
        int button = click.button();
        if (binding != null) return true;
        Module.Category[] all = Module.Category.values();
        for (int i = 0; i < all.length; i++) {
            if (inside(mx, my, 18, 118 + i * 23, 82, 19)) {
                category = all[i];
                scroll = 0;
                return true;
            }
        }
        if (my < TOP - 4 || my >= BOTTOM) return true;
        for (Card c : cards()) {
            if (!inside(mx, my, c.x, c.y, CARD, c.height)) continue;
            Module m = c.module;
            if (my < c.y + HEAD) {
                Screen catalog = m.id.equals("sword") ? new SwordScreen(this) : m.id.equals("armor") ? new ArmorScreen(this) : null;
                if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) binding = m;
                else if (catalog != null) client.setScreen(catalog);
                else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                    if (!OPEN.remove(m.id)) OPEN.add(m.id);
                } else {
                    m.enabled = !m.enabled;
                    Modules.save();
                }
                return true;
            }
            int row = (int) ((my - c.y - HEAD) / ROW);
            if (!c.open || row < 0 || row >= m.settings.size()) return true;
            Module.Setting s = m.settings.get(row);
            if (s.options != null) {
                int step = button == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? -1 : 1;
                s.value = Math.floorMod((int) s.value + step, s.options.length);
                if (m.id.equals("hitsound") && s.key.equals("sound")) Fight.play(client);
                Modules.save();
            } else {
                dragged = s;
                dragX = c.x + 10;
                drag(mx);
            }
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragged != null) Modules.save();
        dragged = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        float total = 0;
        for (Card c : cards()) total = Math.max(total, c.y + c.height + scroll);
        scroll = (float) Math.max(0, Math.min(scroll - vertical * 16, total - BOTTOM + 4));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.getKeycode();
        if (binding != null) {
            if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) binding.key = 0;
            else if (key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_RIGHT_SHIFT) binding.key = key;
            binding = null;
            Modules.save();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_RIGHT_SHIFT) close();
        return true;
    }

    @Override
    public void close() {
        Modules.save();
        client.setScreen(parent);
    }
}

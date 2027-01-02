package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/**
 * Общая основа окон клиента: панель из макета и свои единицы 480×265,
 * чтобы окно выглядело одинаково при любом размере интерфейса.
 */
abstract class Frame extends Screen {
    static final float W = 480, H = 265;
    static final int WHITE = 0xFFFFFFFF, SOFT = 0xFFD3D5DA, MUTED = 0xFF878A93;

    private final long born = System.nanoTime();

    Frame(String title) { super(Text.literal(title)); }

    /** Размер единицы окна: два пикселя экрана, а если не помещается — меньше. */
    private float unit() {
        float wanted = 2f / (float) Math.max(1, MinecraftClient.getInstance().getWindow().getScaleFactor());
        return Math.min(wanted, Math.min((width - 8) / W, (height - 24) / H));
    }

    private float originX() { return (width - W * unit()) / 2; }
    private float originY() { return (height - H * unit()) / 2 - 6 * unit(); }

    double mouseX() { return (client.mouse.getScaledX(client.getWindow()) - originX()) / unit(); }
    double mouseY() { return (client.mouse.getScaledY(client.getWindow()) - originY()) / unit(); }

    /** Переводит точку окна в координаты экрана — нужно проверке в игре. */
    int[] screen(float x, float y) {
        return new int[]{Math.round(originX() + x * unit()), Math.round(originY() + y * unit())};
    }

    static boolean inside(double mx, double my, double x, double y, double w, double h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    void text(DrawContext g, String s, float x, float y, int color) {
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(x, y);
        g.drawText(textRenderer, Ui.text(s), 0, 0, color, false);
        g.getMatrices().popMatrix();
    }

    /** Мелкий текст: три четверти обычного. */
    void small(DrawContext g, String s, float x, float y, int color) {
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(x, y);
        g.getMatrices().scale(0.75f, 0.75f);
        g.drawText(textRenderer, Ui.text(s), 0, 0, color, false);
        g.getMatrices().popMatrix();
    }

    float textWidth(String s) { return textRenderer.getWidth(Ui.text(s)); }

    void button(DrawContext g, String id, String label, float x, float y, float w, float h, boolean selected, double mx, double my) {
        boolean over = inside(mx, my, x, y, w, h);
        float on = Anim.to(getClass().getSimpleName() + id, selected ? 1f : over ? 0.5f : 0f, 16f);
        Glass.clear(g, x, y, w, h, h / 2, Draw.mix(0x24FFFFFF, 0xE6F4F6FA, selected ? on : on * 0.3f), 1f);
        text(g, label, x + (w - textWidth(label)) / 2, y + (h - 8) / 2, selected ? 0xFF08090C : over ? WHITE : SOFT);
    }

    abstract void content(DrawContext g, double mx, double my);

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        float in = Math.min(1f, (System.nanoTime() - born) / 250e6f);
        if (client.world == null) g.fill(0, 0, width, height, 0xFF000000);
        else {
            applyBlur(g);
            g.fill(0, 0, width, height, (int) (in * 0x50) << 24);
        }
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        float in = Math.min(1f, (System.nanoTime() - born) / 250e6f);
        float rise = (1 - in) * (1 - in) * 14;
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(originX(), originY() + rise);
        g.getMatrices().scale(unit(), unit());
        // Два стеклянных листа: разделы слева, карточки справа.
        Glass.clear(g, 8, 6, 106, H - 12, 24, 0x3CB8C0D0, 1f);
        Glass.clear(g, 122, 6, W - 130, H - 12, 24, 0x3CB8C0D0, 1f);
        Draw.moon(g, 61, 47, 19, 0xFFFFFFFF);
        small(g, "MOON VISUALS", 61 - textWidth("MOON VISUALS") * 0.375f, 78, WHITE);
        content(g, mouseX(), mouseY());
        g.getMatrices().popMatrix();
    }

    @Override
    public boolean shouldPause() { return false; }
}

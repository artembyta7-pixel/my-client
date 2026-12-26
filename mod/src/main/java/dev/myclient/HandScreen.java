package dev.myclient;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Настройка руки прямо в игре: тянете мышкой, рука двигается следом. */
public final class HandScreen extends Screen {
    private final Screen parent;
    private int button = -1;
    private double lastX, lastY;
    /** Точные значения, пока тянем: настройки хранят их с шагом. */
    private double x, y, rx, ry;

    public HandScreen(Screen parent) {
        super(Text.literal("Moon Visuals"));
        this.parent = parent;
        Modules.get("hands").enabled = true;
    }

    private static Module.Setting setting(String key) {
        for (Module.Setting s : Modules.get("hands").settings) if (s.key.equals(key)) return s;
        throw new IllegalStateException(key);
    }

    /** Кнопки: 0 — сбросить, 1 — готово. */
    private int[] buttonRect(int index) {
        return new int[]{width / 2 + (index == 0 ? -96 : 4), height - 58, 92, 20};
    }

    public int[] doneCenter() {
        int[] b = buttonRect(1);
        return new int[]{b[0] + b[2] / 2, b[1] + b[3] / 2};
    }

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        // Мир и руку не затемняем.
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        if (button >= 0) {
            double mx = client.mouse.getScaledX(client.getWindow()), my = client.mouse.getScaledY(client.getWindow());
            double dx = mx - lastX, dy = my - lastY;
            lastX = mx;
            lastY = my;
            if (button == 0) {
                x += dx * 2.4 / width;
                y -= dy * 1.6 / height;
                setting("x").set(x);
                setting("y").set(y);
            } else {
                ry += dx * 0.7;
                rx += dy * 0.7;
                setting("ry").set(ry);
                setting("rx").set(rx);
            }
        }
        String[] lines = {"ЛКМ и тянуть — двигать руку", "ПКМ и тянуть — крутить", "Колёсико — размер, с Shift — ближе и дальше"};
        int w = 0;
        for (String line : lines) w = Math.max(w, textRenderer.getWidth(Ui.text(line)));
        Glass.panel(g, (width - w) / 2f - 12, 10, w + 24, 46, 9, 1f);
        for (int i = 0; i < lines.length; i++) {
            g.drawText(textRenderer, Ui.text(lines[i]), (width - textRenderer.getWidth(Ui.text(lines[i]))) / 2,
                    16 + i * 13, i == 0 ? 0xFFFFFFFF : 0xFFC4D2F5, false);
        }
        for (int i = 0; i < 2; i++) {
            int[] b = buttonRect(i);
            boolean hover = mouseX >= b[0] && mouseX < b[0] + b[2] && mouseY >= b[1] && mouseY < b[1] + b[3];
            float grow = Anim.to("handbutton" + i, hover ? 1.5f : 0f, 18f);
            Glass.panel(g, b[0] - grow, b[1] - grow, b[2] + grow * 2, b[3] + grow * 2, 10, 1f, i == 1);
            Text label = Ui.text(i == 0 ? "Сбросить руку" : "Готово");
            g.drawText(textRenderer, label, b[0] + (b[2] - textRenderer.getWidth(label)) / 2, b[1] + 6, 0xFFFFFFFF, false);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = client.mouse.getScaledX(client.getWindow()), my = client.mouse.getScaledY(client.getWindow());
        for (int i = 0; i < 2; i++) {
            int[] b = buttonRect(i);
            if (mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) {
                if (i == 1) {
                    close();
                } else {
                    for (Module.Setting s : Modules.get("hands").settings) s.value = s.initial;
                    Modules.save();
                }
                return true;
            }
        }
        button = click.button();
        lastX = mx;
        lastY = my;
        x = setting("x").value;
        y = setting("y").value;
        rx = setting("rx").value;
        ry = setting("ry").value;
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        button = -1;
        Modules.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        // С зажатым Shift некоторые системы присылают горизонтальную прокрутку.
        double amount = vertical != 0 ? vertical : horizontal;
        boolean shift = MyClient.keyDown(GLFW.GLFW_KEY_LEFT_SHIFT) || MyClient.keyDown(GLFW.GLFW_KEY_RIGHT_SHIFT);
        Module.Setting s = setting(shift ? "z" : "scale");
        s.set(s.value + amount * 0.05);
        Modules.save();
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.getKeycode() == GLFW.GLFW_KEY_ESCAPE) close();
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

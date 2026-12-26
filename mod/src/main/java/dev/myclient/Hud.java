package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Элементы на экране. Каждый можно перетащить, открыв чат. */
final class Hud {
    private static final long STARTED = System.currentTimeMillis();

    private Hud() {}

    static void render(DrawContext g) {
        MinecraftClient client = MinecraftClient.getInstance();
        Layout.RECTS.clear();
        if (client.player == null || client.options.hudHidden) return;
        Chests.draw(g);
        boolean editing = client.currentScreen instanceof ChatScreen;
        int y = 4;
        for (String id : new String[]{"watermark", "coords", "clock", "session", "biome", "ping", "death", "held"}) {
            if (!Modules.on(id)) continue;
            String text = line(client, id);
            if (text == null) {
                if (!editing) continue;
                text = Modules.get(id).name;
            }
            label(g, id, 4, y, Ui.text(text));
            y += 17;
        }
        if (Modules.on("armor")) armor(g, client, editing, y);
        if (Modules.on("potions")) potions(g, client, editing);
        if (Modules.on("keys")) keys(g, client);
        if (Modules.on("target")) target(g, client, editing);
    }

    private static String line(MinecraftClient client, String id) {
        var p = client.player;
        return switch (id) {
            case "watermark" -> "MY CLIENT  |  " + client.getCurrentFps() + " FPS";
            case "coords" -> {
                String[] facing = {"юг", "запад", "север", "восток"};
                int dir = Math.floorMod(Math.round(p.getYaw() / 90f), 4);
                yield String.format("X %.0f  Y %.0f  Z %.0f  (%s)", p.getX(), p.getY(), p.getZ(), facing[dir]);
            }
            case "clock" -> "Время " + String.format("%02d:%02d", LocalTime.now().getHour(), LocalTime.now().getMinute());
            case "session" -> {
                long seconds = (System.currentTimeMillis() - STARTED) / 1000;
                yield String.format("В игре %d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
            }
            case "biome" -> {
                BlockPos pos = p.getBlockPos();
                String biome = client.world.getBiome(pos).getKey()
                        .map(key -> Text.translatable("biome." + key.getValue().getNamespace() + "." + key.getValue().getPath()).getString())
                        .orElse("?");
                yield biome + "  |  свет " + client.world.getLightLevel(pos);
            }
            case "ping" -> {
                PlayerListEntry entry = client.getNetworkHandler() == null ? null
                        : client.getNetworkHandler().getPlayerListEntry(p.getUuid());
                yield entry == null ? null : "Пинг " + entry.getLatency() + " мс";
            }
            case "death" -> p.getLastDeathPos()
                    .map(d -> "Смерть: " + d.pos().getX() + " " + d.pos().getY() + " " + d.pos().getZ()
                            + (d.dimension() == client.world.getRegistryKey()
                            ? "  (" + (int) Math.sqrt(d.pos().getSquaredDistance(p.getBlockPos())) + " м)" : ""))
                    .orElse(null);
            case "held" -> {
                ItemStack stack = p.getMainHandStack();
                if (stack.isEmpty()) yield null;
                if (stack.getMaxDamage() > 0) {
                    yield "Прочность " + (stack.getMaxDamage() - stack.getDamage()) + " / " + stack.getMaxDamage();
                }
                yield "Всего в инвентаре: " + p.getInventory().count(stack.getItem());
            }
            default -> null;
        };
    }

    private static void label(DrawContext g, String id, int dx, int dy, Text text) {
        MinecraftClient client = MinecraftClient.getInstance();
        int w = client.textRenderer.getWidth(text) + 10;
        int[] at = Layout.place(id, dx, dy, w, 15, g.getScaledWindowWidth(), g.getScaledWindowHeight());
        Draw.round(g, at[0], at[1], w, 15, 5, 0x90000000);
        g.drawTextWithShadow(client.textRenderer, text, at[0] + 5, at[1] + 4, 0xFFFFFFFF);
    }

    private static void armor(DrawContext g, MinecraftClient client, boolean editing, int dy) {
        List<ItemStack> worn = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (!stack.isEmpty()) worn.add(stack);
        }
        if (worn.isEmpty()) {
            if (editing) label(g, "armor", 4, dy, Ui.text("Броня"));
            return;
        }
        int[] at = Layout.place("armor", 4, dy, 56, worn.size() * 20, g.getScaledWindowWidth(), g.getScaledWindowHeight());
        Draw.round(g, at[0], at[1], 56, worn.size() * 20, 6, 0x90000000);
        int y = at[1] + 2;
        for (ItemStack stack : worn) {
            g.drawItem(stack, at[0] + 2, y);
            if (stack.getMaxDamage() > 0) {
                int percent = 100 * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage();
                int color = percent > 50 ? 0xFF5CF08A : percent > 20 ? 0xFFFFD84F : 0xFFFF5C6C;
                g.drawTextWithShadow(client.textRenderer, percent + "%", at[0] + 22, y + 4, color);
            }
            y += 20;
        }
    }

    private static void potions(DrawContext g, MinecraftClient client, boolean editing) {
        List<Text> lines = new ArrayList<>();
        for (var effect : client.player.getStatusEffects()) {
            String time = effect.isInfinite() ? "∞"
                    : String.format("%d:%02d", effect.getDuration() / 1200, effect.getDuration() / 20 % 60);
            lines.add(Text.translatable(effect.getTranslationKey())
                    .append(effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "")
                    .append("  " + time).setStyle(Ui.STYLE));
        }
        if (lines.isEmpty()) {
            if (!editing) return;
            lines.add(Ui.text("Эффекты зелий"));
        }
        int w = 0;
        for (Text line : lines) w = Math.max(w, client.textRenderer.getWidth(line) + 10);
        int[] at = Layout.place("potions", g.getScaledWindowWidth() - w - 4, 4, w, lines.size() * 13 + 4,
                g.getScaledWindowWidth(), g.getScaledWindowHeight());
        Draw.round(g, at[0], at[1], w, lines.size() * 13 + 4, 5, 0x90000000);
        for (int i = 0; i < lines.size(); i++) {
            g.drawTextWithShadow(client.textRenderer, lines.get(i), at[0] + 5, at[1] + 4 + i * 13, 0xFFFFFFFF);
        }
    }

    private static void keys(DrawContext g, MinecraftClient client) {
        int sw = g.getScaledWindowWidth(), sh = g.getScaledWindowHeight();
        int[] at = Layout.place("keys", sw - 68, sh - 92, 64, 86, sw, sh);
        int x = at[0], y = at[1];
        var o = client.options;
        key(g, "W", x + 22, y, 20, o.forwardKey.isPressed());
        key(g, "A", x, y + 22, 20, o.leftKey.isPressed());
        key(g, "S", x + 22, y + 22, 20, o.backKey.isPressed());
        key(g, "D", x + 44, y + 22, 20, o.rightKey.isPressed());
        key(g, "ЛКМ", x, y + 44, 31, o.attackKey.isPressed());
        key(g, "ПКМ", x + 33, y + 44, 31, o.useKey.isPressed());
        key(g, "—", x, y + 66, 64, o.jumpKey.isPressed());
    }

    private static void key(DrawContext g, String label, int x, int y, int w, boolean down) {
        var font = MinecraftClient.getInstance().textRenderer;
        Draw.round(g, x, y, w, 20, 5, down ? 0xF0FFFFFF : 0x90000000);
        g.drawText(font, Ui.text(label), x + (w - font.getWidth(Ui.text(label))) / 2, y + 6,
                down ? 0xFF000000 : 0xFFFFFFFF, false);
    }

    private static void target(DrawContext g, MinecraftClient client, boolean editing) {
        LivingEntity target = client.targetedEntity instanceof LivingEntity living ? living : null;
        if (target == null && !editing) return;
        int sw = g.getScaledWindowWidth(), w = 130;
        int[] at = Layout.place("target", sw / 2 - w / 2, 8, w, 34, sw, g.getScaledWindowHeight());
        int x = at[0], y = at[1];
        Draw.round(g, x, y, w, 34, 8, 0xB0000000);
        if (target == null) {
            g.drawTextWithShadow(client.textRenderer, Ui.text("Цель"), x + 8, y + 13, 0xFFFFFFFF);
            return;
        }
        float share = Math.max(0f, Math.min(1f, target.getHealth() / target.getMaxHealth()));
        g.drawTextWithShadow(client.textRenderer, target.getName(), x + 8, y + 5, 0xFFFFFFFF);
        String info = String.format("%.0f ♥  броня %d", target.getHealth(), target.getArmor());
        g.drawTextWithShadow(client.textRenderer, info, x + 8, y + 16, 0xFFC9C9D0);
        Draw.round(g, x + 8, y + 27, w - 16, 3, 1, 0x60FFFFFF);
        Draw.round(g, x + 8, y + 27, Math.round((w - 16) * share), 3, 1,
                share > 0.5f ? 0xFF5CF08A : share > 0.25f ? 0xFFFFD84F : 0xFFFF5C6C);
    }

    /** Рисует свой прицел. false — пусть игра рисует обычный. */
    static boolean crosshair(DrawContext g) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Modules.on("crosshair") || !client.options.getPerspective().isFirstPerson()) return false;
        if (client.options.hudHidden) return true;
        int x = g.getScaledWindowWidth() / 2, y = g.getScaledWindowHeight() / 2;
        int c = 0xFF000000 | Modules.color((int) Modules.num("crosshair", "color"));
        int size = (int) Modules.num("crosshair", "size"), gap = (int) Modules.num("crosshair", "gap");
        g.fill(x - gap - size, y, x - gap, y + 1, c);
        g.fill(x + gap + 1, y, x + gap + 1 + size, y + 1, c);
        g.fill(x, y - gap - size, x + 1, y - gap, c);
        g.fill(x, y + gap + 1, x + 1, y + gap + 1 + size, c);
        if (Modules.num("crosshair", "dot") == 1) g.fill(x, y, x + 1, y + 1, c);
        return true;
    }
}

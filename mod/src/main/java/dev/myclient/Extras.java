package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Простые удобства: приближение, время суток, подобранные предметы, место смерти. Всё только на экране. */
public final class Extras {
    private Extras() {}

    /** Строка «подобрано»: предмет, сколько и до какого времени показывать. */
    record Pickup(ItemStack stack, int count, long until) {}

    static final List<Pickup> PICKUPS = new ArrayList<>();
    private static Map<Item, Integer> before;
    private static Object owner;

    static Vec3d death;
    static Object deathWorld;
    private static boolean dead;

    /** Во сколько раз сейчас приближено: плавно доезжает, пока клавиша зажата. */
    public static float zoom() {
        MinecraftClient client = MinecraftClient.getInstance();
        Module m = Modules.get("zoom");
        boolean held = m.enabled && m.key > 0 && client.currentScreen == null && MyClient.keyDown(m.key);
        return Anim.to("zoom", held ? (float) m.num("power") : 1f, 12f, 1f);
    }

    /** Время суток, которое видит только игрок; -1 — не менять. */
    public static long time() {
        if (!Modules.on("time")) return -1;
        return new long[]{6000, 12500, 18000, 23200}[(int) Modules.num("time", "type")];
    }

    /** Уведомление о включении или выключении. */
    record Toast(String text, long at) {}

    static final List<Toast> TOASTS = new ArrayList<>();
    private static final Map<String, Boolean> STATES = new HashMap<>();
    private static int deadTicks;

    private static void notices() {
        long now = System.currentTimeMillis();
        TOASTS.removeIf(t -> now - t.at > 2000);
        for (Module m : Modules.all()) {
            Boolean old = STATES.put(m.id, m.enabled);
            if (old == null || old == m.enabled || !Modules.on("notify")) continue;
            TOASTS.add(new Toast(m.name + (m.enabled ? " включено" : " выключено"), now));
            while (TOASTS.size() > 4) TOASTS.remove(0);
        }
    }

    /** «Режим стримера»: свой ник в сообщениях сервера заменяется словом «Стример». */
    static net.minecraft.text.Text hideName(net.minecraft.text.Text message, boolean overlay) {
        var player = MinecraftClient.getInstance().player;
        if (player == null || !Modules.on("streamer")) return message;
        String name = player.getGameProfile().name();
        String text = message.getString();
        return text.contains(name) ? net.minecraft.text.Text.literal(text.replace(name, "Стример")) : message;
    }

    static void tick(MinecraftClient client) {
        notices();
        var player = client.player;
        if (player == null) {
            before = null;
            owner = null;
            PICKUPS.clear();
            death = null;
            return;
        }
        boolean now = player.isDead();
        if (now && !dead) {
            death = player.getEntityPos();
            deathWorld = player.getEntityWorld().getRegistryKey();
        }
        dead = now;
        deadTicks = now ? deadTicks + 1 : 0;
        if (deadTicks == 20 && Modules.on("respawn")) {
            player.requestRespawn();
            client.setScreen(null);
        }

        long time = System.currentTimeMillis();
        PICKUPS.removeIf(p -> p.until < time);
        // Пока открыто окно, предметы перекладываются руками — это не подбор.
        if (client.currentScreen != null || owner != player) {
            before = null;
            owner = player;
            if (client.currentScreen != null) return;
        }
        Map<Item, Integer> counts = new HashMap<>();
        Map<Item, ItemStack> samples = new HashMap<>();
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty()) continue;
            counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
            samples.put(stack.getItem(), stack);
        }
        if (before != null) {
            counts.forEach((item, count) -> {
                int added = count - before.getOrDefault(item, 0);
                if (added <= 0) return;
                PICKUPS.add(new Pickup(samples.get(item).copy(), added, time + 4000));
                while (PICKUPS.size() > 5) PICKUPS.remove(0);
            });
        }
        before = counts;
    }
}

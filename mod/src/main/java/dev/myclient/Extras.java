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

    static void tick(MinecraftClient client) {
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

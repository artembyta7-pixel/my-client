package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Простые удобства: приближение, время суток, подобранные предметы. Всё только на экране. */
public final class Extras {
    private Extras() {}

    /** Строка «подобрано»: предмет, сколько и до какого времени показывать. */
    record Pickup(ItemStack stack, int count, long until) {}

    static final List<Pickup> PICKUPS = new ArrayList<>();
    private static Map<Item, Integer> before;
    private static Object owner;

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

    private static int painted;

    /** «Hit Color»: строки вспышки урона перекрашиваются; альфа — сколько остаётся своего цвета. */
    private static void hitColor(MinecraftClient client) {
        int want = 0xB2FF0000;
        if (Modules.on("hitcolor")) {
            want = new int[]{0x90FFFFFF, 0x992F6BFF, 0x999B4DFF, 0x99FFD83D}[(int) Modules.num("hitcolor", "color")];
        }
        if (painted == want) return;
        var texture = ((dev.myclient.mixin.OverlayTextureAccessor) client.gameRenderer.getOverlayTexture()).myclient$texture();
        var image = texture.getImage();
        if (image == null) return;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) image.setColorArgb(x, y, want);
        }
        texture.upload();
        painted = want;
    }

    static void tick(MinecraftClient client) {
        hitColor(client);
        notices();
        var player = client.player;
        if (player == null) {
            before = null;
            owner = null;
            PICKUPS.clear();
            return;
        }
        boolean now = player.isDead();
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

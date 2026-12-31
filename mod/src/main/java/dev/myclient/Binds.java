package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

import java.util.HashSet;
import java.util.Set;

/** Клавиши функций и свап. Всё срабатывает только по нажатию игрока, само ничего не делает. */
final class Binds {
    private Binds() {}

    private static final Set<String> DOWN = new HashSet<>();
    /** Откуда брали в прошлый раз: для пары из одинаковых предметов берётся следующий. */
    private static int last = -1;

    static String name(int key) {
        return InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString().toUpperCase();
    }

    static void tick(MinecraftClient client) {
        for (Module m : Modules.all()) {
            if (m.key <= 0) continue;
            boolean down = MyClient.keyDown(m.key);
            boolean pressed = down && !DOWN.contains(m.id);
            if (down) DOWN.add(m.id); else DOWN.remove(m.id);
            if (!pressed || client.currentScreen != null) continue;
            if (m.id.equals("swap")) {
                if (m.enabled) swap(client);
            } else if (!m.id.equals("zoom")) {
                m.enabled = !m.enabled;
                Modules.save();
            }
        }
    }

    /** Одно нажатие — одна замена предмета во второй руке. Ищет во всём инвентаре. «Сфера» — это голова. */
    private static void swap(MinecraftClient client) {
        var player = client.player;
        if (player == null || client.interactionManager == null
                || player.currentScreenHandler != player.playerScreenHandler) return;
        int mode = (int) Modules.num("swap", "mode");
        Item first = mode == 0 ? Items.TOTEM_OF_UNDYING : Items.PLAYER_HEAD;
        Item second = mode == 2 ? Items.PLAYER_HEAD : Items.TOTEM_OF_UNDYING;
        Item wanted = player.getOffHandStack().isOf(first) ? second : first;
        PlayerInventory inventory = player.getInventory();
        for (int step = 1; step <= 36; step++) {
            int i = Math.floorMod(last + step, 36);
            ItemStack stack = inventory.getStack(i);
            if (!stack.isOf(wanted)) continue;
            // Номера слотов в окне инвентаря: пояс 36–44, остальное совпадает. 40 — вторая рука.
            client.interactionManager.clickSlot(player.playerScreenHandler.syncId, i < 9 ? 36 + i : i, 40,
                    SlotActionType.SWAP, player);
            last = i;
            return;
        }
    }
}

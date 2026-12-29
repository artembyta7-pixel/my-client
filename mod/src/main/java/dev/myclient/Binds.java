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
            } else if (!m.settingsOnly) {
                m.enabled = !m.enabled;
                Modules.save();
            }
        }
    }

    private static Item item(int choice) {
        return switch (choice) {
            case 1 -> Items.PLAYER_HEAD;
            case 2 -> Items.GOLDEN_APPLE;
            case 3 -> Items.SHIELD;
            default -> Items.TOTEM_OF_UNDYING;
        };
    }

    /** Одно нажатие — одна замена предмета во второй руке, как клавиша F в инвентаре. */
    private static void swap(MinecraftClient client) {
        var player = client.player;
        if (player == null || client.interactionManager == null
                || player.currentScreenHandler != player.playerScreenHandler) return;
        Item first = item((int) Modules.num("swap", "first")), second = item((int) Modules.num("swap", "second"));
        Item wanted = player.getOffHandStack().isOf(first) ? second : first;
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inventory.getStack(i);
            if (!stack.isOf(wanted)) continue;
            // Номера слотов в окне инвентаря: пояс 36–44, остальное совпадает. 40 — вторая рука.
            client.interactionManager.clickSlot(player.playerScreenHandler.syncId, i < 9 ? 36 + i : i, 40,
                    SlotActionType.SWAP, player);
            return;
        }
    }
}

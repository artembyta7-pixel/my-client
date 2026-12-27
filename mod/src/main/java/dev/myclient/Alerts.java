package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;

/** Следит за прочностью брони и предмета в руке. */
final class Alerts {
    /** Что сейчас на исходе, или null. */
    static String text;

    private Alerts() {}

    static void tick(MinecraftClient client) {
        String found = null;
        if (Modules.on("warn")) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
                    EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = client.player.getEquippedStack(slot);
                if (stack.isEmpty() || stack.getMaxDamage() <= 0) continue;
                int percent = 100 * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage();
                if (percent <= Modules.num("warn", "percent")) {
                    found = stack.getName().getString() + ": " + percent + "%";
                    break;
                }
            }
        }
        if (found != null && text == null && Modules.num("warn", "sound") == 1) {
            client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1f));
        }
        text = found;
    }
}

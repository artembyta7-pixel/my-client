package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

import java.util.HashMap;
import java.util.Map;

/** Удары и убийства: только звук и картинка, за игрока ничего не делается. */
final class Fight {
    private Fight() {}

    /** Кого вы недавно ударили и когда. */
    private static final Map<LivingEntity, Long> HITS = new HashMap<>();

    static void attack(MinecraftClient client, Entity entity) {
        if (!(entity instanceof LivingEntity target) || entity instanceof ArmorStandEntity) return;
        HITS.put(target, System.currentTimeMillis());
        HEALTH.putIfAbsent(target, target.getHealth());
        if (Modules.on("sparks")) World3D.sparks(client, target);
        if (Modules.on("hitbubble")) World3D.bubble(client, target);
        if (Modules.on("hitsound") && (Modules.num("hitsound", "who") == 1 || target instanceof PlayerEntity)) play(client);
    }

    /** Снятое здоровье и время, когда это случилось. */
    record Damage(float amount, long at) {}

    static final java.util.List<Damage> DAMAGE = new java.util.ArrayList<>();
    private static final Map<LivingEntity, Float> HEALTH = new HashMap<>();

    static void play(MinecraftClient client) {
        if (client.player == null) return;
        SoundEvent sound = switch ((int) Modules.num("hitsound", "sound")) {
            case 1 -> SoundEvents.BLOCK_NOTE_BLOCK_BELL.value();
            case 2 -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            case 3 -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
            case 4 -> SoundEvents.BLOCK_ANVIL_LAND;
            case 5 -> SoundEvents.BLOCK_GLASS_BREAK;
            case 6 -> SoundEvents.ENTITY_ITEM_PICKUP;
            case 7 -> SoundEvents.ENTITY_SKELETON_HURT;
            case 8 -> SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM.value();
            case 9 -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
            default -> SoundEvents.UI_BUTTON_CLICK.value();
        };
        client.player.playSound(sound, (float) Modules.num("hitsound", "volume") / 100f,
                (float) Modules.num("hitsound", "pitch"));
    }

    static void tick(MinecraftClient client) {
        if (client.world == null) {
            HITS.clear();
            return;
        }
        long now = System.currentTimeMillis();
        DAMAGE.removeIf(d -> now - d.at > 900);
        HEALTH.entrySet().removeIf(e -> {
            LivingEntity target = e.getKey();
            if (target.getEntityWorld() != client.world || !HITS.containsKey(target)) return true;
            float lost = e.getValue() - target.getHealth();
            if (lost > 0.05f) DAMAGE.add(new Damage(lost, now));
            e.setValue(target.getHealth());
            return target.getHealth() <= 0;
        });
        HITS.entrySet().removeIf(e -> {
            LivingEntity target = e.getKey();
            if (target.getEntityWorld() != client.world || now - e.getValue() > 5000) return true;
            // Умер вскоре после вашего удара.
            if (target.getHealth() > 0 && target.deathTime == 0) return false;
            if (Modules.on("kill")) World3D.killed(target);
            return true;
        });
    }
}

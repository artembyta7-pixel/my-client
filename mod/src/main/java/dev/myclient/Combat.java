package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Счётчики боя. Только показывают, что произошло, и ничего не делают за игрока. */
final class Combat {
    static int combo;
    static double reach;
    private static long hitAt;
    private static int hurtBefore;

    private Combat() {}

    static void attack(MinecraftClient client, Entity entity) {
        if (!(entity instanceof LivingEntity target) || client.player == null) return;
        Vec3d eye = client.player.getEyePos();
        Box box = target.getBoundingBox();
        reach = eye.distanceTo(new Vec3d(MathHelper.clamp(eye.x, box.minX, box.maxX),
                MathHelper.clamp(eye.y, box.minY, box.maxY), MathHelper.clamp(eye.z, box.minZ, box.maxZ)));
        // Удар по ещё не остывшей цели урона не наносит и в комбо не идёт.
        if (target.hurtTime == 0) combo++;
        hitAt = System.currentTimeMillis();
        boolean critical = Modules.on("critsound") && crit(client.player);
        if (critical) playCrit(client);
        else if (Modules.on("hitsound")) playHit(client);
    }

    static void playHit(MinecraftClient client) {
        if (client.player == null) return;
        SoundEvent sound = switch ((int) Modules.num("hitsound", "sound")) {
            case 1 -> SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM.value();
            case 2 -> SoundEvents.BLOCK_GLASS_HIT;
            case 3 -> SoundEvents.ENTITY_ITEM_PICKUP;
            default -> SoundEvents.UI_BUTTON_CLICK.value();
        };
        client.player.playSound(sound, (float) Modules.num("hitsound", "volume") / 100f,
                (float) Modules.num("hitsound", "pitch"));
    }

    /** Крит — удар в падении с полной силой. */
    private static boolean crit(net.minecraft.client.network.ClientPlayerEntity p) {
        return p.fallDistance > 0 && !p.isOnGround() && !p.isClimbing() && !p.isTouchingWater() && !p.isSprinting()
                && !p.hasVehicle() && p.getAttackCooldownProgress(0.5f) > 0.9f;
    }

    static void playCrit(MinecraftClient client) {
        if (client.player == null) return;
        SoundEvent sound = switch ((int) Modules.num("critsound", "sound")) {
            case 1 -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            case 2 -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
            case 3 -> SoundEvents.BLOCK_ANVIL_LAND;
            case 4 -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
            default -> SoundEvents.BLOCK_NOTE_BLOCK_BELL.value();
        };
        client.player.playSound(sound, (float) Modules.num("critsound", "volume") / 100f,
                (float) Modules.num("critsound", "pitch"));
    }

    static void tick(MinecraftClient client) {
        int hurt = client.player.hurtTime;
        if (hurt > hurtBefore || System.currentTimeMillis() - hitAt > 3000) combo = 0;
        hurtBefore = hurt;
    }

    /** Был ли удар за последние три секунды. */
    static boolean recent() { return System.currentTimeMillis() - hitAt < 3000; }
}

package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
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
    }

    static void tick(MinecraftClient client) {
        int hurt = client.player.hurtTime;
        if (hurt > hurtBefore || System.currentTimeMillis() - hitAt > 3000) combo = 0;
        hurtBefore = hurt;
    }

    /** Был ли удар за последние три секунды. */
    static boolean recent() { return System.currentTimeMillis() - hitAt < 3000; }
}

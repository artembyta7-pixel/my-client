package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

import java.util.concurrent.ThreadLocalRandom;

/** Визуальные частицы. Только у вас на экране, серверу ничего не отправляется. */
public final class Effects {
    /** Пока true, ограничитель частиц игры наши эффекты не трогает. */
    public static boolean own;

    private static boolean wasOnGround = true;
    private static int ringAge = -1;
    private static double ringX, ringY, ringZ;

    private Effects() {}

    private static double rnd(double from, double to) {
        return ThreadLocalRandom.current().nextDouble(from, to);
    }

    private static void spawn(ClientWorld world, ParticleEffect effect, double x, double y, double z,
                              double vx, double vy, double vz) {
        own = true;
        try {
            world.addImportantParticleClient(effect, x, y, z, vx, vy, vz);
        } finally {
            own = false;
        }
    }

    private static DustParticleEffect dust(String id, float scale) {
        return new DustParticleEffect(Modules.color((int) Modules.num(id, "color")), scale);
    }

    static void tick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        ClientWorld world = client.world;
        if (client.isPaused()) return;
        if (Modules.on("air")) air(world, p);
        jump(world, p);
        if (Modules.on("trail") && p.getVelocity().horizontalLengthSquared() > 0.002) {
            spawn(world, dust("trail", 1f), p.getX() + rnd(-0.15, 0.15), p.getY() + 0.15, p.getZ() + rnd(-0.15, 0.15), 0, 0, 0);
        }
    }

    private static void air(ClientWorld world, ClientPlayerEntity p) {
        int kind = (int) Modules.num("air", "kind");
        int amount = (int) Modules.num("air", "amount");
        // Сердечки крупные, поэтому их заметно меньше.
        if (kind == 2 && ThreadLocalRandom.current().nextInt(4) != 0) return;
        for (int i = 0; i < amount; i++) {
            if (ThreadLocalRandom.current().nextInt(3) != 0) continue;
            double angle = rnd(0, Math.PI * 2), distance = rnd(2, 12);
            double x = p.getX() + Math.cos(angle) * distance, z = p.getZ() + Math.sin(angle) * distance;
            double y = p.getY() + rnd(0, 5);
            ParticleEffect effect = switch (kind) {
                case 1 -> ParticleTypes.SNOWFLAKE;
                case 2 -> ParticleTypes.HEART;
                case 3 -> dust("air", 0.8f);
                default -> ParticleTypes.END_ROD;
            };
            spawn(world, effect, x, y, z, rnd(-0.01, 0.01), kind == 1 ? -0.03 : rnd(-0.005, 0.015), rnd(-0.01, 0.01));
        }
    }

    /** Расширяющееся кольцо там, откуда игрок прыгнул. */
    private static void jump(ClientWorld world, ClientPlayerEntity p) {
        if (Modules.on("jump") && wasOnGround && !p.isOnGround() && p.getVelocity().y > 0) {
            ringAge = 0;
            ringX = p.getX();
            ringY = Math.floor(p.getY() * 16) / 16 + 0.05;
            ringZ = p.getZ();
        }
        wasOnGround = p.isOnGround();
        if (ringAge < 0 || !Modules.on("jump")) return;
        double radius = Modules.num("jump", "size") * (ringAge + 1) / 6.0;
        for (int i = 0; i < 28; i++) {
            double a = Math.PI * 2 * i / 28;
            spawn(world, dust("jump", 0.6f), ringX + Math.cos(a) * radius, ringY, ringZ + Math.sin(a) * radius, 0, 0, 0);
        }
        if (++ringAge >= 6) ringAge = -1;
    }

    static void hit(Entity target) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Modules.on("hit") || client.world == null || !(target instanceof LivingEntity)) return;
        ParticleEffect effect = switch ((int) Modules.num("hit", "kind")) {
            case 1 -> ParticleTypes.CRIT;
            case 2 -> ParticleTypes.HEART;
            default -> ParticleTypes.END_ROD;
        };
        for (int i = 0; i < (int) Modules.num("hit", "amount"); i++) {
            spawn(client.world, effect, target.getX() + rnd(-0.3, 0.3), target.getY() + rnd(0.3, target.getHeight()),
                    target.getZ() + rnd(-0.3, 0.3), rnd(-0.12, 0.12), rnd(-0.05, 0.15), rnd(-0.12, 0.12));
        }
    }
}

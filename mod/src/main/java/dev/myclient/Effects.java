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
        return new DustParticleEffect(Modules.rgb(id), scale);
    }

    static void tick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        ClientWorld world = client.world;
        if (client.isPaused()) return;
        if (Modules.on("air")) air(world, p);
        World3D.tick(p);
    }

    private static void air(ClientWorld world, ClientPlayerEntity p) {
        int kind = (int) Modules.num("air", "kind");
        int amount = (int) Modules.num("air", "amount");
        // Сердечки крупные, поэтому их заметно меньше.
        if (kind == 2 && ThreadLocalRandom.current().nextInt(4) != 0) return;
        for (int i = 0; i < amount; i++) {
            if (ThreadLocalRandom.current().nextInt(3) != 0) continue;
            double angle = rnd(0, Math.PI * 2), distance = rnd(2, Modules.num("air", "radius"));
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

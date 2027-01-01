package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.particle.AnimatedParticle;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.EntityPose;
import net.minecraft.client.particle.Particle;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.block.Blocks;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.world.RaycastContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/** Всё объёмное в мире: белый неон. Скрывается за блоками — сквозь стены ничего не видно. */
public final class World3D {
    /** Убитый: настоящая модель, которая взлетает и распадается. */
    private static final class Ghost {
        final LivingEntity body;
        final Vec3d at;
        final float yaw;
        final int born = ticks;
        boolean burst;

        /** Секунды с удара, по игровым тикам: не зависят от частоты кадров. */
        double age() {
            return (ticks - born + MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false)) / 20.0;
        }

        Ghost(LivingEntity body) {
            this.body = body;
            this.at = body.getEntityPos();
            this.yaw = body.bodyYaw;
        }
    }

    private record Ring(Vec3d at, long born) {}

    private static final double RISE = 1.6;
    private static final double KILL_TIME = 2.1;
    private static final List<Ghost> GHOSTS = new ArrayList<>();
    private static final List<Ring> RINGS = new ArrayList<>();
    private static final ArrayDeque<Vec3d> TRAIL = new ArrayDeque<>();
    /** Насколько разлетелись части модели (по состоянию отрисовки). */
    private static final Map<Object, Float> BURST = new WeakHashMap<>();
    private static final Random RANDOM = new Random();
    private static LivingEntity aimed;
    private static long aimedAt;
    private static boolean wasOnGround = true;
    private static Vec3d lastPos;
    private static int ticks;

    private World3D() {}

    /** Сколько эффектов убийства сейчас на экране — нужно проверке в игре. */
    public static int kills() { return GHOSTS.size(); }

    /** Сколько моделей отрисовано разлетающимися — тоже для проверки. */
    public static int bursts() { return BURST.size(); }

    static LivingEntity aimed() {
        return System.currentTimeMillis() - aimedAt < 900 && aimed != null && aimed.isAlive() ? aimed : null;
    }

    static void killed(LivingEntity target) {
        GHOSTS.add(new Ghost(target));
    }

    /** Обычная отрисовка убитого отключается: вместо неё рисуется взлетающая модель. */
    public static boolean hidden(Entity e) {
        for (Ghost g : GHOSTS) if (g.body == e) return true;
        return false;
    }

    /** Модели убитых, которые нужно добавить в кадр. */
    public static List<LivingEntity> ghosts() {
        GHOSTS.removeIf(g -> g.age() > KILL_TIME);
        List<LivingEntity> list = new ArrayList<>();
        for (Ghost g : GHOSTS) list.add(g.body);
        return list;
    }

    /** Поза взлетающего: вверх, с поворотом, в конце уменьшается и разлетается. */
    public static void pose(LivingEntity e, LivingEntityRenderState state) {
        for (Ghost g : GHOSTS) {
            if (g.body != e) continue;
            double t = g.age();
            double up = 1 - Math.pow(1 - Math.min(1, t / 1.1), 3);
            float burst = (float) Math.max(0, Math.min(1, (t - 0.9) / 1.2));
            state.x = g.at.x;
            state.y = g.at.y + RISE * up;
            state.z = g.at.z;
            state.bodyYaw = g.yaw + (float) (up * 200 + burst * 160);
            state.relativeHeadYaw = 0;
            state.pitch = -35 * (float) up;
            state.deathTime = 0;
            state.hurt = false;
            state.shaking = false;
            state.invisible = false;
            state.invisibleToPlayer = false;
            state.pose = EntityPose.STANDING;
            state.displayName = null;
            state.limbSwingAmplitude = 0;
            state.light = 0xF000F0;
            state.outlineColor = 0xFFFFFFFF;
            state.baseScale *= 1 - burst * 0.65f;
            state.shadowPieces.clear();
            if (burst > 0) BURST.put(state, burst);
            return;
        }
    }

    /** Части модели расходятся в стороны — каждая по своему направлению. */
    public static void burst(Object state, List<ModelPart> parts) {
        Float burst = BURST.get(state);
        if (burst == null) return;
        for (int i = 1; i < parts.size(); i++) {
            ModelPart part = parts.get(i);
            double angle = i * 2.39996;
            float far = burst * burst * 26;
            part.originX += (float) Math.cos(angle) * far;
            part.originZ += (float) Math.sin(angle) * far;
            part.originY += (float) ((i % 5) - 2.6) * far * 0.45f;
            part.pitch += burst * (i % 3 - 1) * 3;
            part.roll += burst * (i % 4 - 1.5f) * 2;
        }
    }

    /** Кого вы сейчас видите под прицелом. Сквозь стены и на невидимок не срабатывает. */
    private static void aim(MinecraftClient client, ClientPlayerEntity p, float tick) {
        double range = 7;
        boolean mobs = true;
        Vec3d from = p.getCameraPosVec(tick), look = p.getRotationVec(tick), to = from.add(look.multiply(range));
        HitResult wall = p.raycast(range, tick, false);
        double best = wall.getType() == HitResult.Type.MISS ? range : wall.getPos().distanceTo(from);
        LivingEntity found = null;
        for (Entity e : client.world.getEntities()) {
            if (e == p || !(e instanceof LivingEntity living) || e instanceof ArmorStandEntity || !living.isAlive()
                    || e.isInvisible() || !mobs && !(e instanceof PlayerEntity)) continue;
            var point = e.getBoundingBox().expand(0.1).raycast(from, to);
            if (point.isEmpty() || point.get().distanceTo(from) >= best) continue;
            best = point.get().distanceTo(from);
            found = living;
        }
        if (found != null) {
            aimed = found;
            aimedAt = System.currentTimeMillis();
        }
    }

    /** Нимб над головой и объёмные ромбы, которые кружат вокруг. */
    private static void tracking(float tick) {
        long since = System.currentTimeMillis() - aimedAt;
        if (aimed == null || !aimed.isAlive() || aimed.isInvisible() || since > 900) return;
        float fade = since < 400 ? 1f : 1f - (since - 400) / 500f;
        Vec3d pos = aimed.getLerpedPos(tick);
        double time = System.nanoTime() / 1e9;
        double width = aimed.getWidth(), height = aimed.getHeight();

        Vec3d halo = pos.add(0, height + 0.32 + Math.sin(time * 2) * 0.04, 0);
        double r = Math.max(0.28, width * 0.5);
        ring(halo, r, fade);
        ring(halo, r * 0.82, fade * 0.8f);
        for (int i = 0; i < 6; i++) {
            double angle = time * 1.4 + Math.PI * 2 * i / 6;
            double y = height * 0.5 + Math.sin(time * 1.9 + i * 2.4) * height * 0.32;
            rhomb(around(pos, width * 0.6 + 0.45, angle, y), 0.17, time * 2.2 + i, fade);
        }
    }

    /** Неоновое кольцо: яркая середина и мягкое свечение вокруг. */
    private static void ring(Vec3d c, double r, float fade) {
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40, b = Math.PI * 2 * (i + 1) / 40;
            neon(around(c, r, a, 0), around(c, r, b, 0), fade, 4f);
        }
    }

    private static void neon(Vec3d a, Vec3d b, float fade, float width) {
        if (fade <= 0.02f) return;
        GizmoDrawing.line(a, b, argb(fade * 0.12f, 0xFFFFFF), width * 4);
        GizmoDrawing.line(a, b, argb(fade * 0.3f, 0xFFFFFF), width * 2.2f);
        GizmoDrawing.line(a, b, argb(fade, 0xFFFFFF), width);
    }

    private static void rhomb(Vec3d c, double size, double turn, float fade) {
        Vec3d top = c.add(0, size, 0), bottom = c.add(0, -size, 0);
        Vec3d[] side = new Vec3d[4];
        for (int i = 0; i < 4; i++) side[i] = around(c, size * 0.6, turn + i * Math.PI / 2, 0);
        for (int i = 0; i < 4; i++) {
            Vec3d a = side[i], b = side[(i + 1) % 4];
            // Грани разной плотности — из-за этого ромб выглядит объёмным.
            quad(top, a, b, b, argb(fade * (i % 2 == 0 ? 0.97f : 0.75f), 0xFFFFFF));
            quad(bottom, b, a, a, argb(fade * (i % 2 == 0 ? 0.7f : 0.88f), 0xFFFFFF));
            neon(top, a, fade, 2.5f);
            neon(bottom, a, fade, 2.5f);
            neon(a, b, fade, 2.5f);
        }
    }

    /** Белая неоновая коническая шляпа над головой. */
    private static void hats(MinecraftClient client, float tick) {
        for (Entity e : client.world.getEntities()) {
            if (!(e instanceof PlayerEntity player) || e.isInvisible() || !player.isAlive()) continue;
            if (e == client.player && client.options.getPerspective().isFirstPerson()) continue;
            Vec3d base = e.getLerpedPos(tick).add(0, player.getStandingEyeHeight() + 0.17, 0);
            Vec3d top = base.add(0, 0.34, 0);
            double r = 0.62;
            for (int i = 0; i < 24; i++) {
                Vec3d a = around(base, r, Math.PI * 2 * i / 24, 0), b = around(base, r, Math.PI * 2 * (i + 1) / 24, 0);
                quad(top, a, b, b, argb(i % 2 == 0 ? 0.62f : 0.5f, 0xFFFFFF));
                neon(a, b, 1f, 2.5f);
                if (i % 6 == 0) neon(top, a, 0.7f, 1.5f);
            }
        }
    }

    private static void rings() {
        long now = System.currentTimeMillis();
        RINGS.removeIf(r -> now - r.born > 700);
        for (Ring r : RINGS) {
            float t = (now - r.born) / 700f;
            ring(r.at, 0.3 + 1.5 * (1 - (1 - t) * (1 - t)), 1 - t);
        }
    }

    private static void trail(MinecraftClient client) {
        if (client.options.getPerspective().isFirstPerson()) return;
        Vec3d previous = null;
        int i = 0;
        for (Vec3d point : TRAIL) {
            if (previous != null) {
                float a = i / (float) TRAIL.size();
                quad(previous.add(0, 0.25, 0), point.add(0, 0.25, 0), point.add(0, 1.0, 0), previous.add(0, 1.0, 0),
                        argb(a * 0.45f, 0xFFFFFF));
                neon(previous.add(0, 1.0, 0), point.add(0, 1.0, 0), a, 2f);
                neon(previous.add(0, 0.25, 0), point.add(0, 0.25, 0), a, 2f);
            }
            previous = point;
            i++;
        }
    }

    /** Видно ли существо целиком: ноги, середина, макушка и бока. Иначе обводка показала бы то, что за стеной. */
    private static boolean clearlyVisible(MinecraftClient client, Entity e) {
        Vec3d from = client.player.getCameraPosVec(1f), at = e.getEntityPos();
        double h = e.getHeight(), half = e.getWidth() * 0.4;
        Vec3d side = new Vec3d(-(at.z - from.z), 0, at.x - from.x).normalize().multiply(half);
        for (Vec3d point : new Vec3d[]{at.add(0, 0.12, 0), at.add(0, h * 0.5, 0), at.add(0, h - 0.08, 0),
                at.add(side).add(0, h * 0.5, 0), at.subtract(side).add(0, h * 0.5, 0)}) {
            HitResult hit = client.world.raycast(new RaycastContext(from, point,
                    RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, client.player));
            if (hit.getType() != HitResult.Type.MISS) return false;
        }
        return true;
    }

    /** Нужна ли этому существу белая обводка по телу. */
    public static boolean outline(Entity e) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Modules.on("esp") || client.player == null || e == client.player) return false;
        if (!(e instanceof LivingEntity living) || !living.isAlive() || e.isInvisible() || e instanceof ArmorStandEntity) return false;
        boolean player = e instanceof PlayerEntity;
        if (player ? Modules.num("esp", "players") != 1 : Modules.num("esp", "mobs") != 1 || !(e instanceof MobEntity)) return false;
        return e.distanceTo(client.player) <= 64 && clearlyVisible(client, e);
    }

    private static void overlay(MinecraftClient client) {
        if (!(client.crosshairTarget instanceof BlockHitResult result) || result.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = result.getBlockPos();
        VoxelShape shape = client.world.getBlockState(pos).getOutlineShape(client.world, pos);
        if (shape.isEmpty()) return;
        float line = (float) Modules.num("overlay", "line");
        Box box = shape.getBoundingBox().offset(pos).expand(0.004);
        GizmoDrawing.box(box, DrawStyle.stroked(0x30FFFFFF, line * 4));
        GizmoDrawing.box(box, DrawStyle.filledAndStroked(0xFFFFFFFF, line, 0x16FFFFFF));
    }

    /** Белая искра. Добавляется напрямую, чтобы настройка «частицы» её не прятала. */
    private static Particle spark(MinecraftClient client, Vec3d at, double vx, double vy, double vz) {
        var particle = client.particleManager.addParticle(ParticleTypes.END_ROD, at.x, at.y, at.z, vx, vy, vz);
        if (particle instanceof AnimatedParticle white) white.setTargetColor(0xFFFFFF);
        // Тонкий полумесяц меньше сплошной искры, поэтому крупнее.
        if (particle != null) particle.scale(1.5f);
        return particle;
    }

    /** Песчинка: крошка самого песка, сыплется вниз. */
    private static void grain(MinecraftClient client, Vec3d at, double spread, double height) {
        Vec3d from = at.add(RANDOM.nextGaussian() * spread, (RANDOM.nextDouble() - 0.5) * height, RANDOM.nextGaussian() * spread);
        var particle = client.particleManager.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.SAND.getDefaultState()), from.x, from.y, from.z, 0, 0, 0);
        if (particle == null) return;
        particle.scale(0.6f);
        particle.setVelocity(RANDOM.nextGaussian() * 0.07, RANDOM.nextGaussian() * 0.07 + 0.04, RANDOM.nextGaussian() * 0.07);
        particle.setMaxAge(24 + RANDOM.nextInt(24));
    }

    static void sparks(MinecraftClient client, LivingEntity target) {
        Vec3d at = target.getEntityPos().add(0, target.getHeight() * 0.6, 0);
        for (int i = 0; i < 8; i++) {
            spark(client, at, RANDOM.nextGaussian() * 0.09, RANDOM.nextGaussian() * 0.09, RANDOM.nextGaussian() * 0.09);
        }
    }

    static void tick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        if (p == null || client.world == null) {
            GHOSTS.clear();
            TRAIL.clear();
            RINGS.clear();
            BURST.clear();
            aimed = null;
            return;
        }
        if (client.isPaused()) return;
        if (Modules.on("particles")) {
            // Редко и по всей округе: один полумесяц за тик в квадрате 64×64, живёт 5–8 секунд.
            {
                Vec3d at = p.getEntityPos().add(RANDOM.nextDouble() * 64 - 32, RANDOM.nextDouble() * 16 - 2, RANDOM.nextDouble() * 64 - 32);
                var particle = spark(client, at, RANDOM.nextGaussian() * 0.008, 0.006, RANDOM.nextGaussian() * 0.008);
                if (particle != null) particle.setMaxAge(100 + RANDOM.nextInt(60));
            }
        }
        boolean ground = p.isOnGround();
        if (Modules.on("rings") && ground != wasOnGround) {
            RINGS.add(new Ring((ground ? p.getEntityPos() : lastPos == null ? p.getEntityPos() : lastPos).add(0, 0.05, 0),
                    System.currentTimeMillis()));
        }
        wasOnGround = ground;
        lastPos = p.getEntityPos();

        if (!Modules.on("trail") || !TRAIL.isEmpty() && TRAIL.peekLast().distanceTo(lastPos) > 8) TRAIL.clear();
        if (Modules.on("trail")) {
            TRAIL.addLast(lastPos);
            while (TRAIL.size() > 14) TRAIL.removeFirst();
        }
        ticks++;

        // Убитые: пока тело распадается, из него сыплются песчинки.
        for (Ghost g : GHOSTS) {
            double t = g.age();
            if (t < 0.9) continue;
            Vec3d at = g.at.add(0, RISE + g.body.getHeight() * 0.5, 0);
            for (int i = 0; i < (g.burst ? 18 : 220); i++) {
                grain(client, at, g.body.getWidth() * 0.35, g.body.getHeight());
            }
            g.burst = true;
        }
    }

    /** Полупрозрачная форма блока из руки там, куда он встанет: ступеньки и плиты — своей формой. */
    private static void preview(MinecraftClient client) {
        if (!(client.crosshairTarget instanceof BlockHitResult result) || result.getType() != HitResult.Type.BLOCK) return;
        for (Hand hand : Hand.values()) {
            ItemStack stack = client.player.getStackInHand(hand);
            if (!(stack.getItem() instanceof BlockItem item)) continue;
            ItemPlacementContext context = new ItemPlacementContext(client.player, hand, stack, result);
            if (!context.canPlace()) return;
            var state = item.getBlock().getPlacementState(context);
            if (state == null) return;
            BlockPos at = context.getBlockPos();
            VoxelShape shape = state.getOutlineShape(client.world, at);
            if (shape.isEmpty()) return;
            int tint = 0xFF000000 | state.getMapColor(client.world, at).color;
            for (Box part : shape.getBoundingBoxes()) {
                GizmoDrawing.box(part.offset(at).contract(0.004),
                        DrawStyle.filledAndStroked(0xE6FFFFFF, 1.6f, (tint & 0xFFFFFF) | 0x80000000));
            }
            return;
        }
    }

    private static Vec3d around(Vec3d c, double radius, double angle, double dy) {
        return new Vec3d(c.x + Math.cos(angle) * radius, c.y + dy, c.z + Math.sin(angle) * radius);
    }

    private static int argb(float alpha, int rgb) {
        return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | rgb;
    }

    /** Рисуется с двух сторон: игра отбрасывает грани, повёрнутые от камеры. */
    private static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color) {
        if ((color >>> 24) <= 2) return;
        GizmoDrawing.quad(a, b, c, d, DrawStyle.filled(color));
        GizmoDrawing.quad(d, c, b, a, DrawStyle.filled(color));
    }

    /** Два крыла за спиной из неоновых линий, медленно машут. */
    private static void wings(ClientPlayerEntity p, float tick) {
        float body = p.lastBodyYaw + (p.bodyYaw - p.lastBodyYaw) * tick;
        double yaw = Math.toRadians(body);
        Vec3d back = new Vec3d(Math.sin(yaw), 0, -Math.cos(yaw)), right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d root = p.getLerpedPos(tick).add(0, p.isSneaking() ? 1.0 : 1.3, 0).add(back.multiply(0.18));
        double flap = 0.45 + Math.sin((p.age + tick) * 0.13) * 0.22;
        // Контур крыла: вбок и вверх (u, v).
        double[][] shape = {{0.05, 0}, {0.35, 0.4}, {0.8, 0.62}, {1.15, 0.55}, {0.92, 0.22}, {1.0, -0.05}, {0.7, -0.08},
                {0.72, -0.36}, {0.42, -0.26}, {0.36, -0.55}, {0.15, -0.28}, {0.05, 0}};
        for (int side = -1; side <= 1; side += 2) {
            Vec3d out = right.multiply(side * Math.cos(flap)).add(back.multiply(Math.sin(flap)));
            Vec3d previous = null;
            for (double[] point : shape) {
                Vec3d next = root.add(out.multiply(point[0])).add(0, point[1], 0);
                if (previous != null) {
                    neon(previous, next, 0.9f, 2f);
                    quad(root, previous, next, root, argb(0.14f, 0xFFFFFF));
                }
                previous = next;
            }
        }
    }

    /** Три наклонных кольца, которые кружатся вокруг игрока. */
    private static void aura(ClientPlayerEntity p, float tick) {
        Vec3d c = p.getLerpedPos(tick);
        double time = (p.age + tick) * 0.09;
        for (int k = 0; k < 3; k++) {
            double start = time + k * Math.PI * 2 / 3, height = 0.9 + Math.sin(time * 0.6 + k * 2) * 0.7;
            for (int i = 0; i < 10; i++) {
                double a = start + i * 0.17, b = a + 0.17;
                neon(around(c, 0.75, a, height + Math.sin(a) * 0.15), around(c, 0.75, b, height + Math.sin(b) * 0.15),
                        i / 10f, 2f);
            }
        }
    }

    private record Bubble(Vec3d at, long born) {}

    private static final List<Bubble> BUBBLES = new ArrayList<>();

    /** Точка удара: то, куда смотрит прицел, иначе середина цели. */
    static void bubble(MinecraftClient client, LivingEntity target) {
        var hit = client.crosshairTarget;
        Vec3d at = hit != null && hit.getType() == net.minecraft.util.hit.HitResult.Type.ENTITY
                ? hit.getPos() : target.getBoundingBox().getCenter();
        BUBBLES.add(new Bubble(at, System.currentTimeMillis()));
    }

    /** Кольцо, повёрнутое к камере: растёт и гаснет. */
    private static void bubbles(MinecraftClient client) {
        long now = System.currentTimeMillis();
        BUBBLES.removeIf(b -> now - b.born() > 450);
        var camera = client.gameRenderer.getCamera();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = new Vec3d(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
        for (Bubble b : BUBBLES) {
            float age = (now - b.born()) / 450f;
            double r = 0.12 + age * 0.55;
            for (int i = 0; i < 24; i++) {
                double from = i * Math.PI / 12, to = from + Math.PI / 12;
                neon(b.at().add(right.multiply(Math.cos(from) * r)).add(up.multiply(Math.sin(from) * r)),
                        b.at().add(right.multiply(Math.cos(to) * r)).add(up.multiply(Math.sin(to) * r)), 1f - age, 2f);
            }
        }
    }

    /** Кольцо, парящее над головой. */
    private static void nimbus(ClientPlayerEntity p, float tick) {
        Vec3d c = p.getLerpedPos(tick);
        double y = p.getHeight() + 0.38 + Math.sin((p.age + tick) * 0.1) * 0.04;
        for (int i = 0; i < 24; i++) {
            neon(around(c, 0.32, i * Math.PI / 12, y), around(c, 0.32, (i + 1) * Math.PI / 12, y), 1f, 2.5f);
        }
    }

    static void draw() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity p = client.player;
        if (p == null || client.world == null) return;
        float tick = client.getRenderTickCounter().getTickProgress(false);
        try (var scope = client.worldRenderer.startDrawingGizmos()) {
            if (Modules.on("tracking") || Modules.on("targethud")) aim(client, p, tick);
            if (Modules.on("tracking")) tracking(tick);
            if (Modules.on("hat")) hats(client, tick);
            if (Modules.on("rings")) rings();
            if (Modules.on("trail")) trail(client);
            if (!client.options.getPerspective().isFirstPerson()) {
                if (Modules.on("wings")) wings(p, tick);
                if (Modules.on("aura")) aura(p, tick);
                if (Modules.on("nimbus")) nimbus(p, tick);
            }
            if (Modules.on("overlay")) overlay(client);
            if (Modules.on("hitbubble")) bubbles(client);
            if (Modules.on("preview")) preview(client);
        }
    }
}

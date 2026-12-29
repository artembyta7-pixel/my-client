package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Всё объёмное в мире. Скрывается за блоками, как обычные предметы. */
public final class World3D {
    private record Ring(Vec3d at, long born) {}
    private record Point(Vec3d at, long born) {}

    private static final List<Ring> RINGS = new ArrayList<>();
    private static final Deque<Point> TRAIL = new ArrayDeque<>();
    private static boolean wasOnGround = true;
    private static LivingEntity hit;
    static long hitAt;
    private static Box overlay;

    private record Moon(Vec3d at, Vec3d speed, long born, long life, double size, double turn, int rgb) {}

    private static final List<Moon> MOONS = new ArrayList<>();

    private World3D() {}

    private static LivingEntity aimed;
    private static long aimedAt;

    /** Кого вы сейчас видите под прицелом. Сквозь стены и на невидимок не срабатывает. */
    private static void aim(MinecraftClient client, ClientPlayerEntity p, float tick) {
        double range = Modules.num("rhombs", "range");
        Vec3d from = p.getCameraPosVec(tick), look = p.getRotationVec(tick), to = from.add(look.multiply(range));
        HitResult wall = p.raycast(range, tick, false);
        double best = wall.getType() == HitResult.Type.MISS ? range : wall.getPos().distanceTo(from);
        LivingEntity found = null;
        for (Entity e : client.world.getEntities()) {
            if (e == p || !(e instanceof LivingEntity living) || e instanceof ArmorStandEntity || !living.isAlive()
                    || e.isInvisible()) continue;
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

    /** Объёмные ромбы, которые кружат вокруг цели. */
    private static void rhombs(float tick) {
        long since = System.currentTimeMillis() - aimedAt;
        if (aimed == null || !aimed.isAlive() || aimed.isInvisible() || since > 600) return;
        float fade = since < 200 ? 1f : 1f - (since - 200) / 400f;
        Vec3d pos = aimed.getLerpedPos(tick);
        double time = System.nanoTime() / 1e9 * Modules.num("rhombs", "speed");
        int count = (int) Modules.num("rhombs", "count");
        double size = Modules.num("rhombs", "size"), radius = aimed.getWidth() * 0.6 + 0.45, height = aimed.getHeight();
        for (int i = 0; i < count; i++) {
            double angle = time * 1.4 + Math.PI * 2 * i / count;
            double y = height * 0.5 + Math.sin(time * 1.9 + i * 2.4) * height * 0.32;
            rhomb(around(pos, radius, angle, y), size, time * 2.2 + i, Modules.rgb("rhombs", i / (float) count), fade);
        }
    }

    private static void rhomb(Vec3d c, double size, double turn, int rgb, float fade) {
        Vec3d top = c.add(0, size, 0), bottom = c.add(0, -size, 0);
        Vec3d[] side = new Vec3d[4];
        for (int i = 0; i < 4; i++) side[i] = around(c, size * 0.6, turn + i * Math.PI / 2, 0);
        int edge = argb(fade * 0.95f, rgb);
        for (int i = 0; i < 4; i++) {
            Vec3d a = side[i], b = side[(i + 1) % 4];
            // Грани разной плотности — из-за этого ромб выглядит объёмным.
            quad(top, a, b, b, argb(fade * (i % 2 == 0 ? 0.62f : 0.4f), rgb));
            quad(bottom, b, a, a, argb(fade * (i % 2 == 0 ? 0.3f : 0.48f), rgb));
            if ((edge >>> 24) <= 2) continue;
            GizmoDrawing.line(top, a, edge, 2f);
            GizmoDrawing.line(bottom, a, edge, 2f);
            GizmoDrawing.line(a, b, edge, 2f);
        }
    }

    /** Добавляет тонкий полумесяц: speed — сдвиг в блоках за секунду. */
    static void moon(Vec3d at, Vec3d speed, long life, double size, int rgb) {
        if (MOONS.size() >= 400) MOONS.remove(0);
        MOONS.add(new Moon(at, speed, System.currentTimeMillis(), life, size, Math.random() * Math.PI * 2, rgb));
    }

    /** Полумесяцы всегда повёрнуты лицом к камере и медленно крутятся. */
    private static void moons(MinecraftClient client) {
        long now = System.currentTimeMillis();
        MOONS.removeIf(m -> now - m.born > m.life);
        double yaw = Math.toRadians(client.gameRenderer.getCamera().getYaw());
        double pitch = Math.toRadians(client.gameRenderer.getCamera().getPitch());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = new Vec3d(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
        for (Moon m : MOONS) {
            double age = (now - m.born) / 1000.0, t = (double) (now - m.born) / m.life;
            float fade = (float) Math.min(1, Math.min(t * 6, (1 - t) * 2.5));
            Vec3d c = m.at.add(m.speed.multiply(age));
            double turn = m.turn + age * 0.9;
            int color = argb(fade, m.rgb);
            for (int i = 0; i < 14; i++) {
                double a = -Math.PI / 2 + Math.PI * i / 14, b = -Math.PI / 2 + Math.PI * (i + 1) / 14;
                quad(edge(c, right, up, m.size, turn, a, 0), edge(c, right, up, m.size, turn, b, 0),
                        edge(c, right, up, m.size, turn, b, 0.26), edge(c, right, up, m.size, turn, a, 0.26), color);
            }
        }
    }

    /** Точка дуги: thick — насколько отступить внутрь, у кончиков отступ сходит на нет. */
    private static Vec3d edge(Vec3d c, Vec3d right, Vec3d up, double r, double turn, double a, double thick) {
        double x = -Math.cos(a) * r + thick * r * Math.cos(a), y = Math.sin(a) * r;
        double cos = Math.cos(turn), sin = Math.sin(turn);
        return c.add(right.multiply(x * cos - y * sin)).add(up.multiply(x * sin + y * cos));
    }

    static void hit(Entity target) {
        hitAt = System.currentTimeMillis();
        if (target instanceof LivingEntity living) hit = living;
    }

    /** Кого ударили за последние три секунды. */
    static LivingEntity hitTarget() {
        if (hit == null || !hit.isAlive() || System.currentTimeMillis() - hitAt > 3000) return null;
        return hit;
    }

    static void tick(ClientPlayerEntity p) {
        if (Modules.on("jump") && wasOnGround && !p.isOnGround() && p.getVelocity().y > 0) {
            RINGS.add(new Ring(new Vec3d(p.getX(), Math.floor(p.getY() * 16) / 16 + 0.03, p.getZ()), System.currentTimeMillis()));
        }
        wasOnGround = p.isOnGround();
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

    private static void box(Box box, int rgb, float line, float fill) {
        GizmoDrawing.box(box, DrawStyle.filledAndStroked(argb(1f, rgb), line, argb(fill, rgb)));
    }

    static void draw() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity p = client.player;
        if (p == null || client.world == null) {
            RINGS.clear();
            TRAIL.clear();
            MOONS.clear();
            aimed = null;
            return;
        }
        float tick = client.getRenderTickCounter().getTickProgress(false);
        try (var scope = client.worldRenderer.startDrawingGizmos()) {
            rings();
            moons(client);
            if (Modules.on("rhombs")) {
                aim(client, p, tick);
                rhombs(tick);
            }
            boolean outside = !client.options.getPerspective().isFirstPerson();
            trail(p.getLerpedPos(tick), outside);
            if (Modules.on("hat") && outside && !p.isInvisible()) hat(p, p.getLerpedPos(tick));
            if (Modules.on("ring") && hitTarget() != null) targetRing(hitTarget(), hitTarget().getLerpedPos(tick));
            if (Modules.on("block")) block(client);
            if (Modules.on("ruler")) ruler(client);
            if (Modules.on("circle") && Tools.center != null) {
                int rgb = Modules.rgb("circle");
                for (BlockPos at : Tools.shape()) box(new Box(Tools.center.add(at)).contract(0.02), rgb, 1.5f, 0.12f);
                box(new Box(Tools.center).contract(0.3), rgb, 2f, 0.5f);
            }
            if (Modules.on("spawn")) {
                for (BlockPos at : Tools.DARK) {
                    Vec3d o = new Vec3d(at.getX(), at.getY() + 0.02, at.getZ());
                    GizmoDrawing.line(o.add(0.2, 0, 0.2), o.add(0.8, 0, 0.8), 0xFFFF4655, 2.5f);
                    GizmoDrawing.line(o.add(0.8, 0, 0.2), o.add(0.2, 0, 0.8), 0xFFFF4655, 2.5f);
                }
            }
            if (Modules.on("marks") && Modules.num("marks", "beam") == 1) {
                int rgb = Modules.rgb("marks");
                for (BlockPos at : Tools.here(client)) {
                    Vec3d o = Vec3d.ofBottomCenter(at);
                    quad(o.add(-0.12, 0, 0), o.add(0.12, 0, 0), o.add(0.12, 48, 0), o.add(-0.12, 48, 0), argb(0.45f, rgb));
                    quad(o.add(0, 0, -0.12), o.add(0, 0, 0.12), o.add(0, 48, 0.12), o.add(0, 48, -0.12), argb(0.45f, rgb));
                }
            }
            if (Modules.on("mobhp")) health(client);
        }
    }

    /** Полоски только над мобами, которых и так видно. Над игроками не рисуются. */
    private static void health(MinecraftClient client) {
        float tick = client.getRenderTickCounter().getTickProgress(false);
        double range = Modules.num("mobhp", "range");
        double yaw = Math.toRadians(client.gameRenderer.getCamera().getYaw());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d near = new Vec3d(Math.sin(yaw), 0, -Math.cos(yaw)).multiply(0.01);
        for (Entity e : client.world.getEntities()) {
            if (!(e instanceof LivingEntity mob) || e instanceof PlayerEntity || e instanceof ArmorStandEntity) continue;
            if (!mob.isAlive() || mob.isInvisible() || mob.distanceTo(client.player) > range || !client.player.canSee(mob)) continue;
            float share = Math.max(0f, Math.min(1f, mob.getHealth() / mob.getMaxHealth()));
            Vec3d middle = mob.getLerpedPos(tick).add(0, mob.getHeight() + 0.35, 0);
            Vec3d left = middle.subtract(right.multiply(0.5)), up = new Vec3d(0, 0.11, 0);
            Vec3d end = left.add(right);
            quad(left, end, end.add(up), left.add(up), 0xC0101216);
            Vec3d a = left.add(near).add(0, 0.015, 0), b = a.add(right.multiply(Math.max(0.02, share)));
            int color = share > 0.5f ? 0xFF4ADE80 : share > 0.25f ? 0xFFFFC94D : 0xFFFF4655;
            quad(a, b, b.add(0, 0.08, 0), a.add(0, 0.08, 0), color);
        }
    }

    private static void ruler(MinecraftClient client) {
        if (Tools.from == null) return;
        int rgb = Modules.rgb("ruler");
        BlockPos end = Tools.to != null ? Tools.to : Tools.looked(client);
        box(new Box(Tools.from).expand(0.004), rgb, 2.5f, 0.25f);
        if (end == null) return;
        box(Box.enclosing(Tools.from, end).expand(0.006), rgb, 2.5f, 0.08f);
        if (Tools.to != null) box(new Box(end).expand(0.004), rgb, 2.5f, 0.25f);
    }

    private static void rings() {
        long now = System.currentTimeMillis();
        float life = (float) Modules.num("jump", "time");
        RINGS.removeIf(r -> now - r.born > life || !Modules.on("jump"));
        for (Ring r : RINGS) {
            float t = (now - r.born) / life;
            double radius = Modules.num("jump", "size") * (1 - Math.pow(1 - t, 3));
            float fade = 1 - t;
            for (int i = 0; i < 64; i++) {
                double a = Math.PI * 2 * i / 64, b = Math.PI * 2 * (i + 1) / 64;
                int rgb = Modules.rgb("jump", i / 64f);
                GizmoDrawing.line(around(r.at, radius, a, 0), around(r.at, radius, b, 0), argb(fade, rgb), 3f);
                // Несколько колец с растущей яркостью дают мягкое свечение внутрь.
                for (int band = 0; band < 6; band++) {
                    double outer = radius * (1 - band * 0.06), inner = radius * (1 - (band + 1) * 0.06);
                    quad(around(r.at, outer, a, 0), around(r.at, outer, b, 0), around(r.at, inner, b, 0),
                            around(r.at, inner, a, 0), argb(fade * (0.85f - band * 0.14f), rgb));
                }
            }
        }
    }

    private static void trail(Vec3d pos, boolean outside) {
        long now = System.currentTimeMillis();
        if (!Modules.on("trail") || !outside) {
            TRAIL.clear();
            return;
        }
        if (TRAIL.isEmpty() || TRAIL.peekLast().at.squaredDistanceTo(pos) > 0.004) TRAIL.addLast(new Point(pos, now));
        while (!TRAIL.isEmpty() && now - TRAIL.peekFirst().born > Modules.num("trail", "time")) TRAIL.removeFirst();
        Point previous = null;
        int i = 0;
        for (Point point : TRAIL) {
            if (previous != null && previous.at.squaredDistanceTo(point.at) < 9) {
                float fade = 1 - (float) ((now - point.born) / Modules.num("trail", "time"));
                double top = Modules.num("trail", "height");
                int rgb = Modules.rgb("trail", i / 40f);
                quad(previous.at.add(0, 0.15, 0), point.at.add(0, 0.15, 0), point.at.add(0, top, 0),
                        previous.at.add(0, top, 0), argb(fade * 0.45f, rgb));
                GizmoDrawing.line(previous.at.add(0, top, 0), point.at.add(0, top, 0), argb(fade, rgb), 2f);
                // Плоская лента под ногами: стоящую сзади камера видит только с ребра.
                Vec3d step = point.at.subtract(previous.at);
                double length = Math.hypot(step.x, step.z);
                if (length > 1e-4) {
                    Vec3d side = new Vec3d(-step.z / length * 0.22 * fade, 0, step.x / length * 0.22 * fade);
                    quad(previous.at.add(side).add(0, 0.06, 0), point.at.add(side).add(0, 0.06, 0),
                            point.at.subtract(side).add(0, 0.06, 0), previous.at.subtract(side).add(0, 0.06, 0),
                            argb(fade * 0.75f, rgb));
                }
            }
            previous = point;
            i++;
        }
    }

    private static void hat(ClientPlayerEntity p, Vec3d pos) {
        Vec3d base = pos.add(0, p.getHeight() - 0.02, 0);
        Vec3d apex = base.add(0, Modules.num("hat", "height"), 0);
        double radius = Modules.num("hat", "size"), spin = System.currentTimeMillis() % 6000 / 6000.0;
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48, b = Math.PI * 2 * (i + 1) / 48;
            int rgb = Modules.rgb("hat", (float) (i / 48.0 + spin));
            Vec3d from = around(base, radius, a, 0), to = around(base, radius, b, 0);
            quad(apex, from, to, apex, argb(0.55f, rgb));
            GizmoDrawing.line(from, to, argb(1f, rgb), 2.5f);
        }
    }

    private static void targetRing(LivingEntity target, Vec3d pos) {
        long period = (long) (1600 / Modules.num("ring", "speed"));
        double time = System.currentTimeMillis() % period / (double) period * Math.PI * 2;
        double height = target.getHeight() * (0.5 - 0.5 * Math.cos(time));
        double direction = Math.sin(time) >= 0 ? -1 : 1;
        double radius = target.getWidth() * 0.85;
        Vec3d c = pos.add(0, height, 0);
        double tail = 0.35 * Math.abs(Math.sin(time));
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48, b = Math.PI * 2 * (i + 1) / 48;
            int rgb = Modules.rgb("ring", i / 48f);
            GizmoDrawing.line(around(c, radius, a, 0), around(c, radius, b, 0), argb(1f, rgb), 3f);
            for (int band = 0; band < 6; band++) {
                double y1 = direction * tail * band / 6, y2 = direction * tail * (band + 1) / 6;
                quad(around(c, radius, a, y1), around(c, radius, b, y1), around(c, radius, b, y2),
                        around(c, radius, a, y2), argb(0.45f * (1 - band / 6f), rgb));
            }
        }
    }

    private static void block(MinecraftClient client) {
        if (!(client.crosshairTarget instanceof BlockHitResult result) || result.getType() != HitResult.Type.BLOCK) {
            overlay = null;
            return;
        }
        VoxelShape shape = client.world.getBlockState(result.getBlockPos()).getOutlineShape(client.world, result.getBlockPos());
        if (shape.isEmpty()) return;
        Box wanted = shape.getBoundingBox().offset(result.getBlockPos()).expand(0.003);
        // Рамка не прыгает, а переезжает с блока на блок.
        if (overlay == null || overlay.getCenter().squaredDistanceTo(wanted.getCenter()) > 16) overlay = wanted;
        double k = Math.min(1, client.getRenderTickCounter().getDynamicDeltaTicks() * 0.7);
        overlay = new Box(
                overlay.minX + (wanted.minX - overlay.minX) * k, overlay.minY + (wanted.minY - overlay.minY) * k,
                overlay.minZ + (wanted.minZ - overlay.minZ) * k, overlay.maxX + (wanted.maxX - overlay.maxX) * k,
                overlay.maxY + (wanted.maxY - overlay.maxY) * k, overlay.maxZ + (wanted.maxZ - overlay.maxZ) * k);
        int rgb = Modules.rgb("block");
        float fill = (float) Modules.num("block", "fill") / 100f;
        box(overlay, rgb, (float) Modules.num("block", "line"), fill);
        if (Modules.num("block", "place") != 1 || !(client.player.getMainHandStack().getItem() instanceof BlockItem)) return;
        // Куда встанет блок из руки.
        BlockPos at = result.getBlockPos();
        if (!client.world.getBlockState(at).isReplaceable()) at = at.offset(result.getSide());
        if (client.world.getBlockState(at).isReplaceable()) box(new Box(at).contract(0.02), 0xFFFFFF, 1.2f, 0.06f);
    }
}

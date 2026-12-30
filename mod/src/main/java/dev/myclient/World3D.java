package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.DrawStyle;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Всё объёмное в мире. Скрывается за блоками, как обычные предметы: сквозь стены ничего не видно. */
public final class World3D {
    /** Кусочек рассыпающегося силуэта: место в теле и куда он разлетится. */
    private record Piece(Vec3d at, Vec3d away) {}
    private record Kill(List<Piece> pieces, double size, long born) {}

    private static final List<Kill> KILLS = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static LivingEntity aimed;
    private static long aimedAt;

    private World3D() {}

    /** Сколько эффектов убийства сейчас на экране — нужно проверке в игре. */
    public static int kills() { return KILLS.size(); }

    static void killed(LivingEntity target) {
        double w = Math.max(0.4, target.getWidth()), h = Math.max(0.5, target.getHeight());
        double step = Math.max(0.12, Math.min(w, h) / 4);
        Vec3d base = target.getEntityPos();
        List<Piece> pieces = new ArrayList<>();
        for (double y = step / 2; y < h && pieces.size() < 260; y += step) {
            // Голова, туловище и ноги разной ширины — получается силуэт, а не ящик.
            double part = y / h, half = w / 2 * (part > 0.74 ? 0.75 : part > 0.38 ? 1.0 : 0.65);
            for (double x = -half + step / 2; x < half; x += step) {
                for (double z = -w / 4 + step / 2; z < w / 4; z += step) {
                    Vec3d away = new Vec3d(RANDOM.nextGaussian(), RANDOM.nextGaussian() * 0.7 + 0.4, RANDOM.nextGaussian());
                    pieces.add(new Piece(base.add(x, y, z), away));
                }
            }
        }
        KILLS.add(new Kill(pieces, step * 0.42, System.currentTimeMillis()));
    }

    /** Силуэт взлетает и рассыпается на искры. */
    private static void drawKills() {
        long now = System.currentTimeMillis();
        KILLS.removeIf(k -> now - k.born > 2200);
        for (Kill k : KILLS) {
            double t = (now - k.born) / 1000.0;
            double rise = 2.6 * (1 - Math.pow(1 - Math.min(1, t / 1.1), 3));
            double burst = Math.max(0, t - 0.8);
            float fade = (float) Math.max(0, Math.min(1, (2.2 - t) / 0.9));
            for (Piece p : k.pieces) {
                Vec3d at = p.at.add(0, rise, 0).add(p.away.multiply(burst * 1.1)).add(0, -burst * burst * 0.9, 0);
                double s = k.size * (burst > 0 ? Math.max(0.25, 1 - burst * 0.6) : 1);
                GizmoDrawing.box(new Box(at.x - s, at.y - s, at.z - s, at.x + s, at.y + s, at.z + s),
                        DrawStyle.filled(argb(fade * 0.8f, 0xF2F5FF)));
            }
        }
    }

    /** Кого вы сейчас видите под прицелом. Сквозь стены и на невидимок не срабатывает. */
    private static void aim(MinecraftClient client, ClientPlayerEntity p, float tick) {
        double range = Modules.num("tracking", "range");
        boolean mobs = Modules.num("tracking", "who") == 1;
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
        double time = System.nanoTime() / 1e9 * Modules.num("tracking", "speed");
        double width = aimed.getWidth(), height = aimed.getHeight();

        Vec3d halo = pos.add(0, height + 0.32 + Math.sin(time * 2) * 0.04, 0);
        double r = Math.max(0.26, width * 0.48);
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40, b = Math.PI * 2 * (i + 1) / 40;
            GizmoDrawing.line(around(halo, r, a, 0), around(halo, r, b, 0), argb(fade, 0xFFFFFF), 5f);
            quad(around(halo, r * 0.8, a, 0), around(halo, r * 0.8, b, 0), around(halo, r, b, 0), around(halo, r, a, 0),
                    argb(fade * 0.7f, 0xF4F7FF));
            quad(around(halo, r, a, 0), around(halo, r, b, 0), around(halo, r * 1.3, b, 0), around(halo, r * 1.3, a, 0),
                    argb(fade * 0.2f, 0xDDE6FF));
        }

        int count = (int) Modules.num("tracking", "count");
        for (int i = 0; i < count; i++) {
            double angle = time * 1.4 + Math.PI * 2 * i / count;
            double y = height * 0.5 + Math.sin(time * 1.9 + i * 2.4) * height * 0.32;
            rhomb(around(pos, width * 0.6 + 0.45, angle, y), 0.15, time * 2.2 + i, 0xEEF2FF, fade);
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
            quad(top, a, b, b, argb(fade * (i % 2 == 0 ? 0.62f : 0.35f), rgb));
            quad(bottom, b, a, a, argb(fade * (i % 2 == 0 ? 0.25f : 0.46f), rgb));
            if ((edge >>> 24) <= 2) continue;
            GizmoDrawing.line(top, a, edge, 2f);
            GizmoDrawing.line(bottom, a, edge, 2f);
            GizmoDrawing.line(a, b, edge, 2f);
        }
    }

    /** Подсветка игроков и мобов, которых и так видно. */
    private static void esp(MinecraftClient client, float tick) {
        boolean players = Modules.num("esp", "players") == 1, mobs = Modules.num("esp", "mobs") == 1;
        int index = 0;
        for (Entity e : client.world.getEntities()) {
            if (e == client.player || !(e instanceof LivingEntity living) || !living.isAlive() || e.isInvisible()) continue;
            boolean player = e instanceof PlayerEntity;
            if (player ? !players : !mobs || !(e instanceof MobEntity)) continue;
            if (e.distanceTo(client.player) > 64 || !client.player.canSee(e)) continue;
            int rgb = Modules.color((int) Modules.num("esp", player ? "playerColor" : "mobColor"), index++ * 0.13f);
            Vec3d at = e.getLerpedPos(tick);
            double half = e.getWidth() / 2 + 0.05;
            Box box = new Box(at.x - half, at.y, at.z - half, at.x + half, at.y + e.getHeight() + 0.05, at.z + half);
            GizmoDrawing.box(box, DrawStyle.filledAndStroked(argb(1f, rgb), 2.5f, argb(0.16f, rgb)));
        }
    }

    private static void overlay(MinecraftClient client) {
        if (!(client.crosshairTarget instanceof BlockHitResult result) || result.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = result.getBlockPos();
        VoxelShape shape = client.world.getBlockState(pos).getOutlineShape(client.world, pos);
        if (shape.isEmpty()) return;
        int rgb = Modules.color((int) Modules.num("overlay", "color"), 0);
        float line = (float) Modules.num("overlay", "line");
        Box box = shape.getBoundingBox().offset(pos).expand(0.004);
        GizmoDrawing.box(box, DrawStyle.filledAndStroked(argb(1f, rgb), line, argb(0.08f, rgb)));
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

    static void draw() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity p = client.player;
        if (p == null || client.world == null) {
            KILLS.clear();
            aimed = null;
            return;
        }
        float tick = client.getRenderTickCounter().getTickProgress(false);
        try (var scope = client.worldRenderer.startDrawingGizmos()) {
            if (Modules.on("tracking")) {
                aim(client, p, tick);
                tracking(tick);
            }
            drawKills();
            if (Modules.on("esp")) esp(client, tick);
            if (Modules.on("overlay")) overlay(client);
            if (Modules.on("preview")) preview(client);
        }
    }
}

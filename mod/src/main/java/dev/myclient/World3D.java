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

/** Всё объёмное в мире. Скрывается за блоками, как обычные предметы. */
public final class World3D {
    private static LivingEntity hit;
    private static long hitAt;
    private static Box overlay;

    private World3D() {}

    static void hit(Entity target) {
        hitAt = System.currentTimeMillis();
        if (target instanceof LivingEntity living) hit = living;
    }

    /** Кого ударили за последние три секунды. */
    static LivingEntity hitTarget() {
        if (hit == null || !hit.isAlive() || System.currentTimeMillis() - hitAt > 3000) return null;
        return hit;
    }

    private static int argb(float alpha, int rgb) {
        return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | rgb;
    }

    /** Рисуется с двух сторон: игра отбрасывает грани, повёрнутые от камеры. */
    private static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color) {
        GizmoDrawing.quad(a, b, c, d, DrawStyle.filled(color));
        GizmoDrawing.quad(d, c, b, a, DrawStyle.filled(color));
    }

    private static void box(Box box, int rgb, float line, float fill) {
        GizmoDrawing.box(box, DrawStyle.filledAndStroked(argb(1f, rgb), line, argb(fill, rgb)));
    }

    static void draw() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity p = client.player;
        if (p == null || client.world == null) return;
        try (var scope = client.worldRenderer.startDrawingGizmos()) {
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

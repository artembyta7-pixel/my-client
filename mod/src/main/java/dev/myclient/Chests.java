package dev.myclient;

import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.ArrayList;
import java.util.List;

/** Подсветка сундуков сквозь стены. Только в одиночной игре. */
public final class Chests {
    private record Found(BlockPos pos, int color) {}

    private static List<Found> found = new ArrayList<>();
    private static int wait;

    private Chests() {}

    /** Сколько контейнеров найдено — для проверки. */
    public static int count() { return found.size(); }

    /** Раз в полсекунды ищет контейнеры в загруженных чанках вокруг игрока. */
    static void tick(MinecraftClient client) {
        if (!Modules.on("chests")) {
            found = new ArrayList<>();
            wait = 0;
            return;
        }
        if (--wait > 0) return;
        wait = 10;
        int radius = (int) Modules.num("chests", "distance");
        BlockPos center = client.player.getBlockPos();
        List<Found> list = new ArrayList<>();
        for (int x = (center.getX() - radius) >> 4; x <= (center.getX() + radius) >> 4; x++) {
            for (int z = (center.getZ() - radius) >> 4; z <= (center.getZ() + radius) >> 4; z++) {
                if (!(client.world.getChunk(x, z, ChunkStatus.FULL, false) instanceof WorldChunk chunk)) continue;
                for (BlockEntity block : chunk.getBlockEntities().values()) {
                    int color = color(block);
                    if (color != 0 && block.getPos().getSquaredDistance(center) <= (double) radius * radius) {
                        list.add(new Found(block.getPos(), color));
                    }
                }
            }
        }
        found = list;
    }

    private static int color(BlockEntity block) {
        if (block instanceof ChestBlockEntity) return 0xFFFFC83C;
        if (block instanceof EnderChestBlockEntity) return 0xFFB45CFF;
        if (block instanceof ShulkerBoxBlockEntity) return 0xFFFF6FB5;
        if (block instanceof BarrelBlockEntity) return 0xFFE08A4A;
        return 0;
    }

    static void draw() {
        if (!Modules.on("chests")) return;
        for (Found f : found) {
            GizmoDrawing.box(new Box(f.pos()).contract(0.06), DrawStyle.stroked(f.color(), 3f)).ignoreOcclusion();
        }
    }
}

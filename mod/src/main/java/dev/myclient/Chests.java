package dev.myclient;

import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;
import org.joml.Quaternionf;
import org.joml.Vector3f;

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

    /** Угол обзора, с которым нарисован кадр; запоминается в GameRendererMixin. */
    public static float fov = 70f;

    private static final int[][] EDGES = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

    /** Сколько рамок попало на экран в последнем кадре — для проверки. */
    private static int drawn;

    public static int drawn() { return drawn; }

    /** Рисует каркас поверх кадра, поэтому стены его не закрывают. */
    static void draw(DrawContext g) {
        drawn = 0;
        if (!Modules.on("chests")) return;
        MinecraftClient client = MinecraftClient.getInstance();
        Camera camera = client.gameRenderer.getCamera();
        Vec3d eye = camera.getCameraPos();
        Quaternionf inverse = new Quaternionf(camera.getRotation()).conjugate();
        int w = g.getScaledWindowWidth(), h = g.getScaledWindowHeight();
        float focus = (float) (h / 2.0 / Math.tan(Math.toRadians(fov) / 2.0));
        float stretch = Modules.on("aspect") ? (float) Modules.num("aspect", "stretch") : 1f;
        for (Found f : found) {
            float[][] corner = new float[8][];
            boolean visible = true;
            for (int i = 0; i < 8 && visible; i++) {
                Vector3f v = new Vector3f(
                        (float) (f.pos().getX() + ((i & 1) == 0 ? 0.06 : 0.94) - eye.x),
                        (float) (f.pos().getY() + ((i & 2) == 0 ? 0.0 : 0.88) - eye.y),
                        (float) (f.pos().getZ() + ((i & 4) == 0 ? 0.06 : 0.94) - eye.z));
                inverse.transform(v);
                // Камера смотрит вдоль -Z; всё, что позади неё, не рисуется.
                if (v.z > -0.1f) visible = false;
                else corner[i] = new float[]{w / 2f + v.x / -v.z * focus * stretch, h / 2f - v.y / -v.z * focus};
            }
            if (!visible) continue;
            float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, minY = Float.MAX_VALUE;
            for (float[] c : corner) {
                minX = Math.min(minX, c[0]);
                maxX = Math.max(maxX, c[0]);
                minY = Math.min(minY, c[1]);
                maxY = Math.max(maxY, c[1]);
            }
            if (maxX < 0 || minX > w || maxY < 0 || minY > h) continue;
            for (int[] e : EDGES) line(g, corner[e[0]], corner[e[1]], f.color());
            String metres = (int) Math.sqrt(f.pos().getSquaredDistance(client.player.getBlockPos())) + " м";
            g.drawTextWithShadow(client.textRenderer, Ui.text(metres),
                    (int) ((minX + maxX) / 2) - client.textRenderer.getWidth(Ui.text(metres)) / 2, (int) maxY + 2, f.color());
            drawn++;
        }
    }

    private static void line(DrawContext g, float[] a, float[] b, int color) {
        float dx = b[0] - a[0], dy = b[1] - a[1];
        int length = Math.round((float) Math.hypot(dx, dy));
        // Очень длинные линии бывают только вплотную к камере.
        if (length <= 0 || length > 4000) return;
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(a[0], a[1]);
        g.getMatrices().rotate((float) Math.atan2(dy, dx));
        g.fill(0, 0, length, 1, color);
        g.getMatrices().popMatrix();
    }
}

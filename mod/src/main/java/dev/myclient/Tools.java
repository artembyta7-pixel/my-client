package dev.myclient;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.LightType;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Инструменты для стройки и выживания: линейка, круг, метки, тёмные блоки. Всё только на вашем экране. */
public final class Tools {
    /** Две точки линейки. */
    public static BlockPos from, to;
    /** Центр круга. */
    public static BlockPos center;
    /** Блоки, на которых могут появиться мобы. */
    public static final List<BlockPos> DARK = new ArrayList<>();
    private static List<BlockPos> shape = List.of();
    private static String shapeKey = "";
    private static final boolean[] HELD = new boolean[3];
    private static JsonObject marks;
    private static int ticks;

    private Tools() {}

    static BlockPos looked(MinecraftClient client) {
        return client.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                ? hit.getBlockPos() : null;
    }

    /** true только в тот тик, когда клавишу нажали. */
    private static boolean pressed(int index, int key) {
        boolean down = MinecraftClient.getInstance().currentScreen == null && MyClient.keyDown(key);
        boolean result = down && !HELD[index];
        HELD[index] = down;
        return result;
    }

    static void tick(MinecraftClient client) {
        if (client.isPaused()) return;
        boolean ruler = pressed(0, GLFW.GLFW_KEY_B), circle = pressed(1, GLFW.GLFW_KEY_V), mark = pressed(2, GLFW.GLFW_KEY_N);
        BlockPos at = looked(client);
        if (ruler && Modules.on("ruler")) {
            if (from != null && to != null) from = to = null;
            else if (at != null && from == null) from = at;
            else if (at != null) to = at;
        }
        if (circle && Modules.on("circle") && at != null) {
            center = at.up().equals(center) ? null : at.up();
        }
        if (mark && Modules.on("marks")) toggleMark(client);
        if (++ticks % 10 == 0) scan(client.world, client.player);
    }

    /** При выходе из мира точки и круг не переносятся в другой. */
    static void forget() {
        from = to = center = null;
        DARK.clear();
    }

    private static void scan(ClientWorld world, ClientPlayerEntity player) {
        DARK.clear();
        if (!Modules.on("spawn")) return;
        int r = (int) Modules.num("spawn", "radius");
        BlockPos base = player.getBlockPos();
        for (BlockPos p : BlockPos.iterate(base.add(-r, -4, -r), base.add(r, 3, r))) {
            if (world.getLightLevel(LightType.BLOCK, p) > 0 || !free(world, p) || !free(world, p.up())) continue;
            if (!world.getBlockState(p.down()).isSideSolidFullSquare(world, p.down(), Direction.UP)) continue;
            DARK.add(p.toImmutable());
        }
    }

    private static boolean free(ClientWorld world, BlockPos p) {
        var state = world.getBlockState(p);
        return state.getCollisionShape(world, p).isEmpty() && state.getFluidState().isEmpty();
    }

    /** Блоки круга или купола относительно центра. Пересчитываются только при смене настроек. */
    public static List<BlockPos> shape() {
        boolean dome = Modules.num("circle", "shape") == 1;
        // Большой купол — это тысячи блоков, поэтому у него радиус меньше.
        int r = Math.min((int) Modules.num("circle", "radius"), dome ? 16 : 24);
        int h = dome ? r + 1 : (int) Modules.num("circle", "height");
        String key = dome + " " + r + " " + h;
        if (key.equals(shapeKey)) return shape;
        List<BlockPos> list = new ArrayList<>();
        for (int y = 0; y < h; y++) {
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    double d = Math.sqrt(x * x + z * z + (dome ? y * y : 0));
                    if (Math.round(d) == r) list.add(new BlockPos(x, y, z));
                }
            }
        }
        shapeKey = key;
        return shape = list;
    }

    /** Размеры между точками линейки: по X, высота, по Z. Пока второй точки нет — до прицела. */
    public static int[] measure() {
        BlockPos end = to != null ? to : looked(MinecraftClient.getInstance());
        if (from == null || end == null) return null;
        return new int[]{Math.abs(end.getX() - from.getX()) + 1, Math.abs(end.getY() - from.getY()) + 1,
                Math.abs(end.getZ() - from.getZ()) + 1};
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("moon-marks.json"); }

    private static String place(MinecraftClient client) {
        String name = client.getServer() != null ? client.getServer().getSaveProperties().getLevelName()
                : client.getCurrentServerEntry() != null ? client.getCurrentServerEntry().address : "?";
        return name + "|" + client.world.getRegistryKey().getValue();
    }

    private static JsonObject marks() {
        if (marks != null) return marks;
        marks = new JsonObject();
        try {
            if (Files.exists(file())) marks = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            MyClient.LOG.warn("Метки не прочитаны", e);
        }
        return marks;
    }

    /** Метки этого мира и измерения. */
    public static List<BlockPos> here(MinecraftClient client) {
        List<BlockPos> list = new ArrayList<>();
        JsonArray saved = marks().getAsJsonArray(place(client));
        if (saved == null) return list;
        for (var e : saved) {
            var p = e.getAsJsonArray();
            list.add(new BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt()));
        }
        return list;
    }

    /** Рядом уже есть метка — убрать её, иначе поставить новую. */
    private static void toggleMark(MinecraftClient client) {
        List<BlockPos> list = here(client);
        BlockPos at = client.player.getBlockPos();
        if (!list.removeIf(p -> p.getSquaredDistance(at) < 36) && list.size() < 9) list.add(at);
        JsonArray array = new JsonArray();
        for (BlockPos p : list) {
            JsonArray one = new JsonArray();
            one.add(p.getX());
            one.add(p.getY());
            one.add(p.getZ());
            array.add(one);
        }
        marks().add(place(client), array);
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), marks.toString());
        } catch (IOException e) {
            MyClient.LOG.warn("Метки не сохранены", e);
        }
    }

    /** «прямо», «правее», «левее» или «назад» относительно взгляда. */
    static String direction(ClientPlayerEntity p, BlockPos at) {
        double dx = at.getX() + 0.5 - p.getX(), dz = at.getZ() + 0.5 - p.getZ();
        float turn = net.minecraft.util.math.MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - p.getYaw());
        return Math.abs(turn) < 25 ? "прямо" : Math.abs(turn) > 155 ? "назад" : turn > 0 ? "правее" : "левее";
    }
}

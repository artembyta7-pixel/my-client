package dev.myclient;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;

/** Свой стиль удара. */
public final class Hands {
    private Hands() {}

    public static boolean customSwing() {
        return Modules.on("swing") && Modules.num("swing", "style") > 0;
    }

    public static void apply(MatrixStack matrices, Hand hand, float swing) {
        if (hand != Hand.MAIN_HAND || !customSwing() || swing <= 0) return;
        // Поворачиваем вокруг точки, где находится рука, а не вокруг камеры.
        float px = 0.56f, py = -0.52f, pz = -0.72f;
        matrices.translate(px, py, pz);
        float wave = (float) Math.sin(swing * Math.PI), quick = (float) Math.sin(Math.sqrt(swing) * Math.PI);
        switch ((int) Modules.num("swing", "style")) {
            case 1 -> {
                matrices.translate(-0.15f * quick, 0.05f * wave, -0.1f * wave);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(35f * quick));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-85f * quick));
            }
            case 2 -> matrices.translate(-0.25f * wave, 0.08f * wave, -0.6f * wave);
            default -> matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-360f * swing));
        }
        matrices.translate(-px, -py, -pz);
    }
}

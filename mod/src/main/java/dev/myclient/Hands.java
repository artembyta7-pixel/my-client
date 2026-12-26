package dev.myclient;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;

/** Положение, поворот и стиль удара рук. */
public final class Hands {
    private Hands() {}

    public static boolean customSwing() {
        return Modules.on("swing") && Modules.num("swing", "style") > 0;
    }

    private static float value(String key, Hand hand) {
        boolean on = Modules.on("hands");
        float target = on ? (float) Modules.num("hands", key) : key.equals("scale") ? 1f : 0f;
        return Anim.to("hand." + key + hand, target, 16f);
    }

    public static void apply(MatrixStack matrices, Hand hand, float swing) {
        // Левая рука зеркально правой.
        float side = hand == Hand.MAIN_HAND ? 1f : -1f;
        float px = 0.56f * side, py = -0.52f, pz = -0.72f;
        float scale = value("scale", hand);
        // Поворачиваем и уменьшаем вокруг точки, где находится рука, а не вокруг камеры.
        matrices.translate(px + value("x", hand) * side, py + value("y", hand), pz - value("z", hand));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(value("rx", hand)));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(value("ry", hand) * side));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(value("rz", hand) * side));
        if (hand == Hand.MAIN_HAND && customSwing() && swing > 0) {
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
        }
        matrices.scale(scale, scale, scale);
        matrices.translate(-px, -py, -pz);
    }
}

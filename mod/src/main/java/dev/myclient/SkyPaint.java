package dev.myclient;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

import java.util.OptionalInt;

/**
 * Свои пять небес. Без шейдеров небо рисуется вместо обычного, до блоков; с шейдерами — после них,
 * только там, где за точкой ничего нет.
 */
public final class SkyPaint {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.of("myclient", "pipeline/moonsky"))
            .withVertexShader(Identifier.ofVanilla("core/screenquad"))
            .withFragmentShader(Identifier.of("myclient", "core/moonsky"))
            .withSampler("DepthSampler")
            .withSampler("DataSampler")
            .withSampler("SceneSampler")
            .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
            .withoutBlend()
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .build();
    /** Цвет горизонта каждого неба: им же красится туман вдали. */
    private static final int[] HORIZON = {0x0B2430, 0xE8805A, 0x111A33, 0x1A0F33, 0x10131C};
    private static final Matrix4f INVERSE = new Matrix4f();
    private static final long START = System.nanoTime();
    private static NativeImageBackedTexture data;
    private static SimpleFramebuffer copy;
    /** Сколько раз небо нарисовано — нужно проверке в игре. */
    public static int painted;

    private SkyPaint() {}

    public static void camera(Matrix4f view, Matrix4f projection) {
        INVERSE.set(projection).mul(view).invert();
    }

    public static int horizon() {
        return HORIZON[(int) Modules.num("sky", "type")];
    }

    /** afterShaders: мир уже нарисован шейдерами и небо нужно положить поверх их неба. */
    public static void draw(boolean afterShaders) {
        if (!Modules.on("sky") || afterShaders != Shaders.inUse()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        Framebuffer main = client.getFramebuffer();
        if (data == null) data = new NativeImageBackedTexture("moon sky data", 19, 1, false);
        float[] matrix = INVERSE.get(new float[16]);
        for (int i = 0; i < 16; i++) put(i, matrix[i]);
        put(16, (System.nanoTime() - START) / 1e9f);
        put(17, (float) Modules.num("sky", "type"));
        put(18, afterShaders ? 1f : 0f);
        data.upload();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        if (afterShaders) {
            // Копия кадра: яркие белые детали (обводка, неон) остаются поверх неба.
            if (copy == null) copy = new SimpleFramebuffer("moon sky copy", main.textureWidth, main.textureHeight, false);
            if (copy.textureWidth != main.textureWidth || copy.textureHeight != main.textureHeight) {
                copy.resize(main.textureWidth, main.textureHeight);
            }
            encoder.copyTextureToTexture(main.getColorAttachment(), copy.getColorAttachment(), 0, 0, 0, 0, 0,
                    main.textureWidth, main.textureHeight);
        }
        var sampler = RenderSystem.getSamplerCache().get(FilterMode.NEAREST);
        try (RenderPass pass = encoder.createRenderPass(() -> "moon sky", main.getColorAttachmentView(), OptionalInt.empty())) {
            pass.setPipeline(PIPELINE);
            pass.bindTexture("DepthSampler", main.getDepthAttachmentView(), sampler);
            pass.bindTexture("DataSampler", data.getGlTextureView(), sampler);
            pass.bindTexture("SceneSampler", afterShaders ? copy.getColorAttachmentView() : data.getGlTextureView(), sampler);
            pass.draw(0, 3);
        }
        painted++;
    }

    /** Дробное число передаётся в шейдер четырьмя байтами одной точки. */
    private static void put(int x, float value) {
        data.getImage().setColorArgb(x, 0, Float.floatToIntBits(value));
    }
}

package dev.myclient;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.myclient.mixin.DrawContextInvoker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

import java.util.OptionalInt;

/** Стеклянные панели: размытая копия мира и свой шейдер поверх неё. */
public final class Glass {
    private static final RenderPipeline BLUR = RenderPipeline.builder()
            .withLocation(Identifier.of("myclient", "pipeline/blur"))
            .withVertexShader(Identifier.ofVanilla("core/screenquad"))
            .withFragmentShader(Identifier.of("myclient", "core/blur"))
            .withSampler("InSampler")
            .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .build();
    private static final RenderPipeline GLASS = RenderPipeline.builder()
            .withLocation(Identifier.of("myclient", "pipeline/glass"))
            .withVertexShader(Identifier.ofVanilla("core/position_tex_color"))
            .withFragmentShader(Identifier.of("myclient", "core/glass"))
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withSampler("Sampler0")
            .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS)
            .withBlend(BlendFunction.TRANSLUCENT)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .build();

    private static SimpleFramebuffer half, quarter, blurred, result, plain;
    /** Стекло рисовали в прошлом кадре — значит, копию мира надо обновлять. */
    private static int wanted = 3;

    private Glass() {}

    private static SimpleFramebuffer sized(SimpleFramebuffer buffer, String name, int w, int h) {
        w = Math.max(1, w);
        h = Math.max(1, h);
        if (buffer == null) return new SimpleFramebuffer(name, w, h, false);
        if (buffer.textureWidth != w || buffer.textureHeight != h) buffer.resize(w, h);
        return buffer;
    }

    private static void pass(GpuTextureView from, Framebuffer to) {
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
                .createRenderPass(() -> "moon blur", to.getColorAttachmentView(), OptionalInt.empty())) {
            pass.setPipeline(BLUR);
            pass.bindTexture("InSampler", from, RenderSystem.getSamplerCache().get(FilterMode.LINEAR));
            pass.draw(0, 3);
        }
    }

    /** Вызывается после того, как мир нарисован, но до интерфейса. */
    public static void capture() {
        if (wanted <= 0 || Modules.boost("opt_blur")) return;
        wanted--;
        Framebuffer main = MinecraftClient.getInstance().getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        half = sized(half, "moon half", w / 2, h / 2);
        quarter = sized(quarter, "moon quarter", w / 4, h / 4);
        blurred = sized(blurred, "moon blurred", w / 4, h / 4);
        result = sized(result, "moon result", w / 4, h / 4);
        pass(main.getColorAttachmentView(), half);
        pass(half.getColorAttachmentView(), quarter);
        pass(quarter.getColorAttachmentView(), blurred);
        pass(blurred.getColorAttachmentView(), result);
    }

    static void panel(DrawContext g, float x, float y, float w, float h, float radius, float opacity) {
        panel(g, x, y, w, h, radius, opacity, false);
    }

    /** bright — синее стекло для включённого и нажатого. Координаты дробные, чтобы движение было плавным. */
    static void panel(DrawContext g, float x, float y, float w, float h, float radius, float opacity, boolean bright) {
        MinecraftClient client = MinecraftClient.getInstance();
        int alpha = Math.round(Math.max(0, Math.min(1, opacity)) * 255);
        if (alpha <= 0 || w <= 0 || h <= 0) return;
        wanted = 3;
        // Вне мира (и без размытия) за стеклом ровный тёмно-синий цвет: кромка и блики остаются.
        SimpleFramebuffer back = result;
        if (client.world == null || result == null || Modules.boost("opt_blur")) {
            if (plain == null) {
                plain = new SimpleFramebuffer("moon plain", 4, 4, false);
                RenderSystem.getDevice().createCommandEncoder().clearColorTexture(plain.getColorAttachment(), 0xFF24345E);
            }
            back = plain;
        }
        int s = (int) client.getWindow().getScaleFactor();
        // Половины сторон кратны четырём пикселям: так они без потерь помещаются в цвет вершины.
        int hw = Math.max(1, Math.min(255, Math.round(w * s / 8f))), hh = Math.max(1, Math.min(255, Math.round(h * s / 8f)));
        int cx = Math.round((x + w / 2) * s), cy = Math.round((y + h / 2) * s);
        int r = Math.min(127, Math.round(radius * s)) + (bright ? 128 : 0);
        int color = (alpha << 24) | (hw << 16) | (hh << 8) | r;
        int px = hw * 4, py = hh * 4;
        g.getMatrices().pushMatrix();
        g.getMatrices().scale(1f / s, 1f / s);
        ((DrawContextInvoker) g).myclient$quad(GLASS, back.getColorAttachmentView(),
                RenderSystem.getSamplerCache().get(FilterMode.LINEAR),
                cx - px, cy - py, cx + px, cy + py, -px, px, -py, py, color);
        g.getMatrices().popMatrix();
    }
}

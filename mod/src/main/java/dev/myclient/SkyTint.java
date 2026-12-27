package dev.myclient;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

import java.util.OptionalInt;

/** «Цвет неба» с шейдерами: они рисуют небо сами, поэтому красим его после них. */
public final class SkyTint {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.of("myclient", "pipeline/skytint"))
            .withVertexShader(Identifier.ofVanilla("core/screenquad"))
            .withFragmentShader(Identifier.of("myclient", "core/skytint"))
            .withSampler("DepthSampler")
            .withSampler("TintSampler")
            .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
            .withBlend(BlendFunction.TRANSLUCENT)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .build();
    private static SimpleFramebuffer color;

    private SkyTint() {}

    public static void apply() {
        if (!Modules.on("sky") || !Shaders.inUse()) return;
        Framebuffer main = MinecraftClient.getInstance().getFramebuffer();
        if (color == null) color = new SimpleFramebuffer("moon sky", 1, 1, false);
        int alpha = (int) Math.round(Modules.num("sky", "strength") * 2.55);
        int rgb = ((int) Modules.num("sky", "r") << 16) | ((int) Modules.num("sky", "g") << 8) | (int) Modules.num("sky", "b");
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.clearColorTexture(color.getColorAttachment(), (alpha << 24) | rgb);
        var sampler = RenderSystem.getSamplerCache().get(FilterMode.NEAREST);
        try (RenderPass pass = encoder.createRenderPass(() -> "moon sky", main.getColorAttachmentView(), OptionalInt.empty())) {
            pass.setPipeline(PIPELINE);
            pass.bindTexture("DepthSampler", main.getDepthAttachmentView(), sampler);
            pass.bindTexture("TintSampler", color.getColorAttachmentView(), sampler);
            pass.draw(0, 3);
        }
    }
}

package dev.myclient;

import dev.myclient.mixin.OverlayTextureAccessor;
import net.minecraft.client.MinecraftClient;

/** Перекрашивает красную вспышку урона. */
final class HitColor {
    private HitColor() {}

    private static final int VANILLA = 0xFF0000;
    private static int applied = VANILLA;

    static void tick(MinecraftClient client) {
        int wanted = Modules.on("hitcolor") ? Modules.rgb("hitcolor") : VANILLA;
        if (wanted == applied) return;
        var texture = ((OverlayTextureAccessor) client.gameRenderer.getOverlayTexture()).myclient$texture();
        var image = texture.getImage();
        if (image == null) return;
        // Верхняя половина картинки — цвет урона, его прозрачность та же, что в игре.
        for (int y = 0; y < 8; y++) for (int x = 0; x < 16; x++) image.setColorArgb(x, y, 0xB2000000 | wanted);
        texture.upload();
        applied = wanted;
    }
}

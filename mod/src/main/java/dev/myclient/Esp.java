package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;

public final class Esp {
    private Esp() {}

    /** Цвет контура или null, если существо не подсвечивается. */
    public static Integer color(Entity entity) {
        MinecraftClient client = MinecraftClient.getInstance();
        // Метод вызывается и на стороне встроенного сервера: там ничего не меняем.
        if (!entity.getEntityWorld().isClient() || entity == client.player) return null;
        String id = null;
        if (entity instanceof PlayerEntity) id = "esp_players";
        else if (entity instanceof ItemEntity) id = "esp_items";
        else if (entity instanceof MobEntity) id = "esp_mobs";
        if (id == null || !Modules.on(id)) return null;
        if (id.equals("esp_mobs") && Modules.num(id, "who") == 1 && !(entity instanceof Monster)) return null;
        return Modules.color((int) Modules.num(id, "color"));
    }
}

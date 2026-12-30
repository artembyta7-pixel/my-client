package dev.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;

import java.util.LinkedHashMap;
import java.util.Map;

/** Буст FPS и спокойный экран: меняют обычные настройки игры и возвращают прежние при выключении. */
public final class Tweaks {
    /** Прежние значения настроек игрока. */
    static final Map<String, String> BACKUP = new LinkedHashMap<>();

    private Tweaks() {}

    static void tick(MinecraftClient client) {
        GameOptions o = client.options;
        boolean fps = Modules.on("fps"), calm = Modules.on("calm"), changed = false;
        changed |= number(fps, "view", o.getViewDistance(), 6);
        changed |= number(fps, "blend", o.getBiomeBlendRadius(), 0);
        changed |= flag(fps, "shadows", o.getEntityShadows());
        changed |= flag(fps, "vsync", o.getEnableVsync());
        changed |= pick(fps, "particles", o.getParticles(), true);
        changed |= pick(fps, "clouds", o.getCloudRenderMode(), false);
        changed |= decimal(fps, "entities", o.getEntityDistanceScaling(), 0.75);
        changed |= flag(calm, "bob", o.getBobView());
        changed |= decimal(calm, "distortion", o.getDistortionEffectScale(), 0.0);
        changed |= decimal(calm, "fov", o.getFovEffectScale(), 0.0);
        if (changed) {
            o.write();
            Modules.save();
        }
    }

    private static boolean number(boolean on, String key, SimpleOption<Integer> option, int low) {
        if (on == BACKUP.containsKey(key)) return false;
        if (on) {
            BACKUP.put(key, Integer.toString(option.getValue()));
            option.setValue(Math.min(low, option.getValue()));
        } else option.setValue(Integer.parseInt(BACKUP.remove(key)));
        return true;
    }

    private static boolean decimal(boolean on, String key, SimpleOption<Double> option, double low) {
        if (on == BACKUP.containsKey(key)) return false;
        if (on) {
            BACKUP.put(key, Double.toString(option.getValue()));
            option.setValue(Math.min(low, option.getValue()));
        } else option.setValue(Double.parseDouble(BACKUP.remove(key)));
        return true;
    }

    private static boolean flag(boolean on, String key, SimpleOption<Boolean> option) {
        if (on == BACKUP.containsKey(key)) return false;
        if (on) {
            BACKUP.put(key, Boolean.toString(option.getValue()));
            option.setValue(false);
        } else option.setValue(Boolean.parseBoolean(BACKUP.remove(key)));
        return true;
    }

    /** Списки вроде «Частицы»: last — самый лёгкий вариант стоит последним, иначе первым. */
    private static <E extends Enum<E>> boolean pick(boolean on, String key, SimpleOption<E> option, boolean last) {
        if (on == BACKUP.containsKey(key)) return false;
        E[] all = option.getValue().getDeclaringClass().getEnumConstants();
        if (on) {
            BACKUP.put(key, Integer.toString(option.getValue().ordinal()));
            option.setValue(all[last ? all.length - 1 : 0]);
        } else option.setValue(all[Integer.parseInt(BACKUP.remove(key))]);
        return true;
    }
}

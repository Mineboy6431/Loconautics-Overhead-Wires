package com.locoelectrics.compat;

import java.lang.reflect.Method;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Rechnet Positionen aus einem Sable-Sub-Level (Zug) in Weltkoordinaten um.
 * Per Reflection, damit der Build keine Sable-Abhaengigkeit braucht. Ist Sable nicht da
 * (oder aendert sich die API), wird die Position unveraendert zurueckgegeben.
 */
public final class SableCompat {
    private static Object helper;
    private static Method projectOut;
    private static boolean failed;

    private SableCompat() {}

    private static void init() {
        if (projectOut != null || failed) return;
        try {
            Class<?> sable = Class.forName("dev.ryanhcode.sable.Sable");
            var field = sable.getField("HELPER");
            helper = field.get(null);
            projectOut = field.getType().getMethod("projectOutOfSubLevel", Level.class, Vec3.class);
        } catch (Throwable t) {
            failed = true;
        }
    }

    public static Vec3 toWorld(Level level, Vec3 pos) {
        init();
        if (projectOut == null) return pos;
        try {
            Object result = projectOut.invoke(helper, level, pos);
            return result instanceof Vec3 v ? v : pos;
        } catch (Throwable t) {
            return pos;
        }
    }
}

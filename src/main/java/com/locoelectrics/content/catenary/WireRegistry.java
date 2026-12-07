package com.locoelectrics.content.catenary;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Serverseitige Liste aller geladenen Leitungshalter pro Level (fuer die Kontaktsuche der Stromabnehmer). */
public final class WireRegistry {
    private static final Map<Level, Set<BlockPos>> HOLDERS = new WeakHashMap<>();

    private WireRegistry() {}

    public static void add(Level level, BlockPos pos) {
        HOLDERS.computeIfAbsent(level, l -> new HashSet<>()).add(pos.immutable());
    }

    public static void remove(Level level, BlockPos pos) {
        Set<BlockPos> set = HOLDERS.get(level);
        if (set != null) set.remove(pos);
    }

    public static Set<BlockPos> holders(Level level) {
        return HOLDERS.getOrDefault(level, Set.of());
    }
}

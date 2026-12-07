package com.locoelectrics.content.catenary;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Alle ueber Drahtverbindungen zusammenhaengenden Halter bilden ein Netz mit gemeinsamem Energievorrat. */
public final class WireNetwork {
    private static final int LIMIT = 256;

    private WireNetwork() {}

    public static List<WireHolderBlockEntity> collect(Level level, BlockPos start) {
        List<WireHolderBlockEntity> result = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && result.size() < LIMIT) {
            BlockPos p = queue.poll();
            if (!level.isLoaded(p)) continue;
            if (!(level.getBlockEntity(p) instanceof WireHolderBlockEntity holder)) continue;
            result.add(holder);
            for (BlockPos next : holder.getConnections()) {
                if (seen.add(next)) queue.add(next);
            }
        }
        return result;
    }

    /** Entnimmt bis zu amount FE aus dem Netz, das den Halter start enthaelt. */
    public static int extract(Level level, BlockPos start, int amount) {
        int total = 0;
        for (WireHolderBlockEntity holder : collect(level, start)) {
            if (total >= amount) break;
            total += holder.extractInternal(amount - total);
        }
        return total;
    }
}

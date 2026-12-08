package com.locoelectrics.content.battery;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Zusammenschluss der Batteriebloecke zu Quadern (Quadrat bis 3x3, Laenge bis 9).
 * Gleiches Prinzip wie beim modularen Motor: bei jeder Aenderung wird die betroffene Menge
 * Bloecke neu aufgeteilt, immer der groesste gueltige, vollstaendig gefuellte Quader zuerst.
 * Die gespeicherte Energie bleibt dabei (anteilig) erhalten.
 */
public final class BatteryGroups {
    private static final int GROUP_LIMIT = 120;

    private static final Comparator<BlockPos> ORDER = Comparator
            .comparingInt((BlockPos p) -> p.getY())
            .thenComparingInt((BlockPos p) -> p.getZ())
            .thenComparingInt((BlockPos p) -> p.getX());

    private static final List<int[]> VALID_DIMS = new ArrayList<>();

    static {
        int max = BatteryStats.MAX_LENGTH;
        for (int x = 1; x <= max; x++)
            for (int y = 1; y <= max; y++)
                for (int z = 1; z <= max; z++)
                    if (isValidBox(x, y, z)) VALID_DIMS.add(new int[] { x, y, z });
        VALID_DIMS.sort((a, b) -> Integer.compare(b[0] * b[1] * b[2], a[0] * a[1] * a[2]));
    }

    private BatteryGroups() {}

    private record Box(BlockPos min, int dx, int dy, int dz) {
        int volume() {
            return dx * dy * dz;
        }

        List<BlockPos> cells() {
            List<BlockPos> list = new ArrayList<>(volume());
            for (int x = 0; x < dx; x++)
                for (int y = 0; y < dy; y++)
                    for (int z = 0; z < dz; z++)
                        list.add(min.offset(x, y, z));
            return list;
        }
    }

    public static boolean isValidBox(int dx, int dy, int dz) {
        int[] d = { dx, dy, dz };
        for (int i = 0; i < 3; i++) {
            int a = d[(i + 1) % 3];
            int b = d[(i + 2) % 3];
            int length = d[i];
            if (a == b && a <= BatteryStats.MAX_SQUARE && length <= BatteryStats.MAX_LENGTH) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ Events

    public static void onPlaced(Level level, BlockPos placed) {
        Set<BlockPos> blocks = new TreeSet<>(ORDER);
        blocks.add(placed.immutable());
        for (Direction d : Direction.values()) {
            BlockPos neighbour = placed.relative(d);
            if (be(level, neighbour) != null) {
                blocks.addAll(collectGroup(level, neighbour, placed));
            }
        }
        regroup(level, blocks, 0);
    }

    /** Aufruf, solange die BlockEntity des entfernten Blocks noch existiert. */
    public static void onRemoved(Level level, BlockPos removed) {
        BatteryBlockEntity removedBe = be(level, removed);
        if (removedBe == null) return;
        BlockPos controller = removedBe.getControllerPos();
        int oldSize = Math.max(1, removedBe.getGroupSize());

        // Der entfernte Block nimmt seinen Energieanteil mit, der Rest wird weiterverteilt.
        int carried = 0;
        BatteryBlockEntity oldController = removedBe.getControllerBE();
        if (oldController != null) {
            long stored = oldController.takeLocalEnergy();
            carried = (int) (stored * (oldSize - 1) / oldSize);
        }

        Set<BlockPos> remaining = new TreeSet<>(ORDER);
        for (Direction d : Direction.values()) {
            BlockPos neighbour = removed.relative(d);
            BatteryBlockEntity nb = be(level, neighbour);
            if (nb != null && controller.equals(nb.getControllerPos()) && !remaining.contains(neighbour)) {
                remaining.addAll(collectGroup(level, neighbour, removed));
            }
        }
        if (!remaining.isEmpty()) regroup(level, remaining, carried);
    }

    // ------------------------------------------------------------------ Logik

    private static BatteryBlockEntity be(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof BatteryBlockEntity b ? b : null;
    }

    private static Set<BlockPos> collectGroup(Level level, BlockPos start, BlockPos exclude) {
        Set<BlockPos> result = new TreeSet<>(ORDER);
        BatteryBlockEntity startBe = be(level, start);
        if (startBe == null) return result;
        BlockPos controller = startBe.getControllerPos();

        Deque<BlockPos> queue = new ArrayDeque<>();
        result.add(start);
        queue.add(start);
        while (!queue.isEmpty() && result.size() <= GROUP_LIMIT) {
            BlockPos p = queue.poll();
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (n.equals(exclude) || result.contains(n)) continue;
                BatteryBlockEntity nb = be(level, n);
                if (nb != null && controller.equals(nb.getControllerPos())) {
                    result.add(n);
                    queue.add(n);
                }
            }
        }
        return result;
    }

    private static void regroup(Level level, Set<BlockPos> blocks, long carriedEnergy) {
        // Energie aller bisherigen Controller einsammeln und nach dem Umbau anteilig verteilen.
        long totalEnergy = carriedEnergy;
        for (BlockPos p : blocks) {
            BatteryBlockEntity b = be(level, p);
            if (b != null) totalEnergy += b.takeLocalEnergy();
        }

        Set<BlockPos> remaining = new TreeSet<>(ORDER);
        remaining.addAll(blocks);
        List<Box> boxes = new ArrayList<>();
        int totalVolume = 0;
        while (!remaining.isEmpty()) {
            Box best = findLargestBox(remaining);
            remaining.removeAll(best.cells());
            apply(level, best);
            boxes.add(best);
            totalVolume += best.volume();
        }

        for (Box box : boxes) {
            BatteryBlockEntity controller = be(level, box.min());
            if (controller != null) {
                long share = totalEnergy * box.volume() / totalVolume;
                controller.setLocalEnergy((int) Math.min(Integer.MAX_VALUE, share));
            }
        }
    }

    private static Box findLargestBox(Set<BlockPos> remaining) {
        Box best = null;
        for (BlockPos p : remaining) {
            for (int[] dim : VALID_DIMS) {
                int volume = dim[0] * dim[1] * dim[2];
                if (volume > remaining.size()) continue;
                if (best != null && volume <= best.volume()) break;
                Box candidate = new Box(p, dim[0], dim[1], dim[2]);
                if (remaining.containsAll(candidate.cells())) {
                    best = candidate;
                    break;
                }
            }
        }
        return best;
    }

    private static void apply(Level level, Box box) {
        List<BlockPos> cells = box.cells();
        for (BlockPos p : cells) {
            BatteryBlockEntity be = be(level, p);
            if (be != null) be.setGroup(box.min(), cells.size(), box.dx(), box.dy(), box.dz());
        }
    }
}

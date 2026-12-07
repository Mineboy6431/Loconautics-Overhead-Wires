package com.locoelectrics.content.modular;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Zusammenschluss der Motorbloecke zu Quadern, aehnlich Create's Item Vault.
 *
 * Gueltig ist jeder Quader, bei dem zwei Kantenlaengen gleich sind (das Quadrat, maximal 3)
 * und die dritte (die Laenge) hoechstens 5 betraegt: von 1x1x1 bis 3x3x5.
 *
 * Bei jeder Aenderung wird die betroffene Menge Bloecke neu aufgeteilt: immer der groesste
 * gueltige, vollstaendig gefuellte Quader zuerst, der Rest bleibt in kleineren Gruppen oder einzeln.
 * Bestehende grosse Gruppen bleiben dadurch erhalten, wenn ein Block unpassend daneben gesetzt wird.
 */
public final class ModularMotorGroups {
    public static final int MAX_SQUARE = 3;
    public static final int MAX_LENGTH = 5;
    private static final int GROUP_LIMIT = 64;

    private static final Comparator<BlockPos> ORDER = Comparator
            .comparingInt((BlockPos p) -> p.getY())
            .thenComparingInt((BlockPos p) -> p.getZ())
            .thenComparingInt((BlockPos p) -> p.getX());

    /** Alle gueltigen Abmessungen, absteigend nach Volumen sortiert. */
    private static final List<int[]> VALID_DIMS = new ArrayList<>();

    static {
        for (int x = 1; x <= MAX_LENGTH; x++)
            for (int y = 1; y <= MAX_LENGTH; y++)
                for (int z = 1; z <= MAX_LENGTH; z++)
                    if (isValidBox(x, y, z)) VALID_DIMS.add(new int[] { x, y, z });
        VALID_DIMS.sort((a, b) -> Integer.compare(b[0] * b[1] * b[2], a[0] * a[1] * a[2]));
    }

    private ModularMotorGroups() {}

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
            if (a == b && a <= MAX_SQUARE && length <= MAX_LENGTH) return true;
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
        regroup(level, blocks);
    }

    /** Aufruf, solange die BlockEntity des entfernten Blocks noch existiert. */
    public static void onRemoved(Level level, BlockPos removed) {
        ModularMotorBlockEntity removedBe = be(level, removed);
        if (removedBe == null) return;
        BlockPos controller = removedBe.getControllerPos();

        Set<BlockPos> remaining = new TreeSet<>(ORDER);
        for (Direction d : Direction.values()) {
            BlockPos neighbour = removed.relative(d);
            ModularMotorBlockEntity nb = be(level, neighbour);
            if (nb != null && controller.equals(nb.getControllerPos()) && !remaining.contains(neighbour)) {
                remaining.addAll(collectGroup(level, neighbour, removed));
            }
        }
        if (!remaining.isEmpty()) regroup(level, remaining);
    }

    // ------------------------------------------------------------------ Logik

    private static ModularMotorBlockEntity be(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof ModularMotorBlockEntity m ? m : null;
    }

    /** Alle Bloecke, die zur selben Gruppe (gleicher Controller) wie start gehoeren. */
    private static Set<BlockPos> collectGroup(Level level, BlockPos start, BlockPos exclude) {
        Set<BlockPos> result = new TreeSet<>(ORDER);
        ModularMotorBlockEntity startBe = be(level, start);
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
                ModularMotorBlockEntity nb = be(level, n);
                if (nb != null && controller.equals(nb.getControllerPos())) {
                    result.add(n);
                    queue.add(n);
                }
            }
        }
        return result;
    }

    private static void regroup(Level level, Set<BlockPos> blocks) {
        Set<BlockPos> remaining = new TreeSet<>(ORDER);
        remaining.addAll(blocks);
        while (!remaining.isEmpty()) {
            Box best = findLargestBox(remaining);
            remaining.removeAll(best.cells());
            apply(level, best);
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

    private static Direction chooseOutput(Box box, Direction own) {
        Axis lengthAxis;
        if (box.dx() == box.dy() && box.dy() == box.dz()) {
            return own; // Wuerfel: bisherige Richtung des Eckblocks behalten
        } else if (box.dx() == box.dy()) {
            lengthAxis = Axis.Z;
        } else if (box.dx() == box.dz()) {
            lengthAxis = Axis.Y;
        } else {
            lengthAxis = Axis.X;
        }
        if (own.getAxis() == lengthAxis) return own;
        return Direction.get(AxisDirection.POSITIVE, lengthAxis);
    }

    private static int coord(int min, int dim, Direction out, Axis axis) {
        if (out.getAxis() == axis) {
            return out.getAxisDirection() == AxisDirection.POSITIVE ? min + dim - 1 : min;
        }
        return min + (dim - 1) / 2;
    }

    private static void apply(Level level, Box box) {
        BlockState cornerState = level.getBlockState(box.min());
        if (!(cornerState.getBlock() instanceof ModularMotorBlock)) return;

        Direction out = chooseOutput(box, cornerState.getValue(BlockStateProperties.FACING));
        BlockPos outPos = new BlockPos(
                coord(box.min().getX(), box.dx(), out, Axis.X),
                coord(box.min().getY(), box.dy(), out, Axis.Y),
                coord(box.min().getZ(), box.dz(), out, Axis.Z));

        List<BlockPos> cells = box.cells();

        // Kinetik-Verbindungen loesen, bevor sich die Wellenseite aendert.
        for (BlockPos p : cells) {
            ModularMotorBlockEntity be = be(level, p);
            if (be != null) be.detachKinetics();
        }

        for (BlockPos p : cells) {
            BlockState state = level.getBlockState(p);
            if (!(state.getBlock() instanceof ModularMotorBlock)) continue;
            BlockState updated = state
                    .setValue(BlockStateProperties.FACING, out)
                    .setValue(ModularMotorBlock.OUTPUT, p.equals(outPos));
            if (updated != state) level.setBlock(p, updated, Block.UPDATE_CLIENTS);
        }

        for (BlockPos p : cells) {
            ModularMotorBlockEntity be = be(level, p);
            if (be != null) be.setGroup(outPos, cells.size());
        }

        for (BlockPos p : cells) {
            ModularMotorBlockEntity be = be(level, p);
            if (be != null) be.attachKinetics();
        }

        ModularMotorBlockEntity controller = be(level, outPos);
        if (controller != null) controller.updateGeneratedRotation();
    }
}

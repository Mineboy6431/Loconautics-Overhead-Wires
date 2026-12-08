package com.locoelectrics.content.battery;

import java.util.ArrayList;
import java.util.List;

import com.locoelectrics.content.motor.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Jeder Block der Gruppe hat eine BlockEntity. Der Controller (Eckblock mit den kleinsten Koordinaten)
 * haelt den Energiepuffer der ganzen Gruppe; alle anderen Bloecke leiten Ein- und Ausgabe dorthin weiter.
 * Jeder Block gibt Energie an angrenzende Abnehmer ab (ausser an andere Batterien).
 */
public class BatteryBlockEntity extends BlockEntity {

    private static class Buffer extends EnergyStorage {
        Buffer(int capacity, int rate) {
            super(capacity, rate, rate);
        }

        /** Entnahme ohne Ratenlimit, fuer die interne Ausgabe. */
        int take(int amount) {
            int taken = Math.min(amount, energy);
            energy -= taken;
            return taken;
        }

        void set(int value) {
            energy = Math.max(0, Math.min(capacity, value));
        }
    }

    private BlockPos controllerPos;
    private int groupSize = 1;
    private int dx = 1;
    private int dy = 1;
    private int dz = 1;
    private Buffer buffer;
    private int cooldown;
    private int shownCharge = -1;

    private final IEnergyStorage proxy = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            Buffer b = target();
            return b == null ? 0 : b.receiveEnergy(toReceive, simulate);
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            Buffer b = target();
            return b == null ? 0 : b.extractEnergy(toExtract, simulate);
        }

        @Override
        public int getEnergyStored() {
            Buffer b = target();
            return b == null ? 0 : b.getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            Buffer b = target();
            return b == null ? 0 : b.getMaxEnergyStored();
        }

        @Override
        public boolean canExtract() {
            return target() != null;
        }

        @Override
        public boolean canReceive() {
            return target() != null;
        }
    };

    public BatteryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BATTERY.get(), pos, state);
        this.controllerPos = pos.immutable();
        this.buffer = newBuffer(1);
    }

    private static Buffer newBuffer(int size) {
        return new Buffer(size * BatteryStats.CAPACITY_PER_BLOCK, size * BatteryStats.TRANSFER_PER_BLOCK);
    }

    public IEnergyStorage getEnergy() { return proxy; }
    public BlockPos getControllerPos() { return controllerPos; }
    public int getGroupSize() { return groupSize; }
    public boolean isController() { return controllerPos.equals(worldPosition); }
    public int getStoredEnergy() { return buffer == null ? 0 : buffer.getEnergyStored(); }
    public int getCapacity() { return buffer == null ? 0 : buffer.getMaxEnergyStored(); }
    public String getDimsText() { return dx + "x" + dy + "x" + dz; }

    private Buffer target() {
        BatteryBlockEntity controller = getControllerBE();
        return controller == null ? null : controller.buffer;
    }

    /** Laedt keine Chunks nach: ist der Controller nicht geladen, wird null geliefert. */
    public BatteryBlockEntity getControllerBE() {
        if (isController()) return this;
        if (level == null || !level.isLoaded(controllerPos)) return null;
        BlockEntity be = level.getBlockEntity(controllerPos);
        if (be instanceof BatteryBlockEntity b && b.isController()) return b;
        return null;
    }

    /** Liest die lokal gespeicherte Energie (nur der Controller hat welche) und setzt sie auf 0. */
    public int takeLocalEnergy() {
        if (buffer == null) return 0;
        int e = buffer.getEnergyStored();
        buffer.set(0);
        return e;
    }

    public void setLocalEnergy(int value) {
        if (buffer != null) {
            buffer.set(value);
            setChanged();
        }
    }

    /** Wird von BatteryGroups gesetzt, wenn sich die Gruppe aendert. */
    public void setGroup(BlockPos controller, int size, int dx, int dy, int dz) {
        this.controllerPos = controller.immutable();
        this.groupSize = size;
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.buffer = isController() ? newBuffer(size) : null;
        this.shownCharge = -1;
        setChanged();
    }

    public void tick() {
        if (level == null || level.isClientSide) return;
        if (--cooldown > 0) return;
        cooldown = BatteryStats.INTERVAL;

        BatteryBlockEntity controller = getControllerBE();
        if (controller == null || controller.buffer == null) return;

        pushOutput(controller.buffer);
        if (isController()) updateCharge();
    }

    /** Gibt Energie an angrenzende Abnehmer ab; andere Batterien werden uebersprungen. */
    private void pushOutput(Buffer source) {
        for (Direction d : Direction.values()) {
            int want = Math.min(BatteryStats.TRANSFER_PER_BLOCK * BatteryStats.INTERVAL, source.getEnergyStored());
            if (want <= 0) return;
            BlockPos n = worldPosition.relative(d);
            if (!level.isLoaded(n)) continue;
            if (level.getBlockState(n).getBlock() instanceof BatteryBlock) continue;
            IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, n, d.getOpposite());
            if (storage == null || !storage.canReceive()) continue;
            int accepted = storage.receiveEnergy(want, true);
            if (accepted <= 0) continue;
            int taken = source.take(accepted);
            storage.receiveEnergy(taken, false);
        }
    }

    private void updateCharge() {
        int cap = buffer.getMaxEnergyStored();
        int stored = buffer.getEnergyStored();
        int charge = stored <= 0 ? 0 : (int) Math.ceil(stored * 4.0 / cap);
        if (charge == shownCharge) return;
        shownCharge = charge;
        for (BlockPos p : cells()) {
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof BatteryBlock && state.getValue(BatteryBlock.CHARGE) != charge) {
                level.setBlock(p, state.setValue(BatteryBlock.CHARGE, charge), Block.UPDATE_CLIENTS);
            }
        }
        setChanged();
    }

    /** Alle Positionen der Gruppe (Controller = Eckblock mit den kleinsten Koordinaten). */
    private List<BlockPos> cells() {
        List<BlockPos> list = new ArrayList<>(groupSize);
        for (int x = 0; x < dx; x++)
            for (int y = 0; y < dy; y++)
                for (int z = 0; z < dz; z++)
                    list.add(worldPosition.offset(x, y, z));
        return list;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("Controller", controllerPos.asLong());
        tag.putInt("GroupSize", groupSize);
        tag.putInt("Dx", dx);
        tag.putInt("Dy", dy);
        tag.putInt("Dz", dz);
        if (buffer != null) tag.putInt("Energy", buffer.getEnergyStored());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        controllerPos = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : worldPosition;
        groupSize = Math.max(1, tag.getInt("GroupSize"));
        dx = Math.max(1, tag.getInt("Dx"));
        dy = Math.max(1, tag.getInt("Dy"));
        dz = Math.max(1, tag.getInt("Dz"));
        if (isController()) {
            Buffer fresh = newBuffer(groupSize);
            fresh.set(tag.getInt("Energy"));
            buffer = fresh;
        } else {
            buffer = null;
        }
    }
}

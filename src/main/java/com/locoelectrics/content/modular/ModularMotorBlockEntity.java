package com.locoelectrics.content.modular;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Jeder Block der Gruppe hat eine BlockEntity. Die BlockEntity des Ausgangsblocks ist der
 * "Controller": sie haelt den FE-Puffer und erzeugt die Rotation. Alle anderen Bloecke
 * leiten FE nur an den Controller weiter.
 */
public class ModularMotorBlockEntity extends GeneratingKineticBlockEntity {

    private static class Buffer extends EnergyStorage {
        Buffer(int capacity, int maxReceive) {
            super(capacity, maxReceive, 0);
        }

        boolean tryConsume(int amount) {
            if (energy < amount) return false;
            energy -= amount;
            return true;
        }

        void load(int value) {
            energy = Math.max(0, Math.min(capacity, value));
        }
    }

    private BlockPos controllerPos;
    private int groupSize = 1;
    private Buffer buffer;
    private boolean running;

    private final IEnergyStorage proxy = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            Buffer b = target();
            return b == null ? 0 : b.receiveEnergy(toReceive, simulate);
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            return 0;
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
            return false;
        }

        @Override
        public boolean canReceive() {
            return target() != null;
        }
    };

    public ModularMotorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.controllerPos = pos.immutable();
        this.buffer = newBuffer(1);
    }

    private static Buffer newBuffer(int size) {
        int perTick = size * ModularMotorStats.FE_PER_BLOCK;
        return new Buffer(perTick * 20, perTick * 4);
    }

    public IEnergyStorage getEnergy() {
        return proxy;
    }

    public BlockPos getControllerPos() {
        return controllerPos;
    }

    public boolean isController() {
        return controllerPos.equals(worldPosition);
    }

    private Buffer target() {
        ModularMotorBlockEntity controller = getControllerBE();
        return controller == null ? null : controller.buffer;
    }

    /** Laedt keine Chunks nach: ist der Controller nicht geladen, wird null geliefert. */
    public ModularMotorBlockEntity getControllerBE() {
        if (isController()) return this;
        if (level == null || !level.isLoaded(controllerPos)) return null;
        BlockEntity be = level.getBlockEntity(controllerPos);
        if (be instanceof ModularMotorBlockEntity m && m.isController()) return m;
        return null;
    }

    /** Wird von ModularMotorGroups gesetzt, wenn sich die Gruppe aendert. */
    public void setGroup(BlockPos controller, int size) {
        this.controllerPos = controller.immutable();
        this.groupSize = size;
        this.running = false;
        if (isController()) {
            Buffer fresh = newBuffer(size);
            if (buffer != null) fresh.load(buffer.getEnergyStored());
            buffer = fresh;
        } else {
            buffer = null;
        }
        notifyUpdate();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || !isController() || buffer == null) return;

        boolean shouldRun = buffer.tryConsume(groupSize * ModularMotorStats.FE_PER_BLOCK);
        if (shouldRun != running) {
            running = shouldRun;
            updateGeneratedRotation();
            notifyUpdate();
        }
    }

    @Override
    public float getGeneratedSpeed() {
        if (!isController() || !running) return 0;
        return convertToDirection(ModularMotorStats.RPM, getBlockState().getValue(BlockStateProperties.FACING));
    }

    @Override
    public float calculateAddedStressCapacity() {
        return isController() && running ? groupSize * ModularMotorStats.SU_PER_BLOCK : 0;
    }

    @Override
    public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putLong("Controller", controllerPos.asLong());
        tag.putInt("GroupSize", groupSize);
        tag.putBoolean("Running", running);
        if (buffer != null) tag.putInt("Energy", buffer.getEnergyStored());
    }

    @Override
    public void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        controllerPos = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : worldPosition;
        groupSize = Math.max(1, tag.getInt("GroupSize"));
        running = tag.getBoolean("Running");
        if (isController()) {
            Buffer fresh = newBuffer(groupSize);
            fresh.load(tag.getInt("Energy"));
            buffer = fresh;
        } else {
            buffer = null;
        }
    }
}

package com.locoelectrics.content.motor;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Elektromotor: verbraucht FE und erzeugt dafuer Rotation (Create-Kinetik).
 * Laeuft nur, solange pro Tick genug FE im Puffer ist.
 */
public class MotorBlockEntity extends GeneratingKineticBlockEntity {

    /** FE-Puffer; nach aussen nur einspeisbar, intern verbrauchbar. */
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

    private final MotorSize size;
    private final Buffer energy;
    private boolean running;

    public MotorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.size = ((MotorBlock) state.getBlock()).getSize();
        this.energy = new Buffer(size.fePerTick() * 20, size.fePerTick() * 4);
    }

    public IEnergyStorage getEnergy() {
        return energy;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;

        boolean shouldRun = energy.tryConsume(size.fePerTick());
        if (shouldRun != running) {
            running = shouldRun;
            updateGeneratedRotation();
            setChanged();
            sendData();
        }
    }

    @Override
    public float getGeneratedSpeed() {
        if (!running) return 0;
        return convertToDirection(size.rpm(), getBlockState().getValue(BlockStateProperties.FACING));
    }

    @Override
    public float calculateAddedStressCapacity() {
        return running ? size.suPerRpm() : 0;
    }

    @Override
    public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putBoolean("Running", running);
    }

    @Override
    public void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        energy.load(tag.getInt("Energy"));
        running = tag.getBoolean("Running");
    }
}

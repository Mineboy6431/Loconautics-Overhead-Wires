package com.locoelectrics.content.catenary;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Energieanschluss der Mastbloecke: leitet eingespeiste FE an den ersten Leitungshalter weiter,
 * der oberhalb am Mast sitzt. So kann man am Fuss des Mastes einspeisen (Kabel, Batterie, Konverter).
 * Der Halter wird bei jedem Aufruf neu gesucht, damit spaetere Umbauten sofort wirken.
 */
public final class MastEnergy implements IEnergyStorage {
    private static final int MAX_HEIGHT = 32;

    private final Level level;
    private final BlockPos pos;

    public MastEnergy(Level level, BlockPos pos) {
        this.level = level;
        this.pos = pos.immutable();
    }

    private IEnergyStorage target() {
        BlockPos p = pos.above();
        for (int i = 0; i < MAX_HEIGHT; i++) {
            if (!level.isLoaded(p)) return null;
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof WireHolderBlock) {
                BlockEntity be = level.getBlockEntity(p);
                return be instanceof WireHolderBlockEntity holder ? holder.getEnergy() : null;
            }
            if (!(state.getBlock() instanceof CatenaryMastBlock)) return null;
            p = p.above();
        }
        return null;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        IEnergyStorage t = target();
        return t == null ? 0 : t.receiveEnergy(toReceive, simulate);
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        return 0;
    }

    @Override
    public int getEnergyStored() {
        IEnergyStorage t = target();
        return t == null ? 0 : t.getEnergyStored();
    }

    @Override
    public int getMaxEnergyStored() {
        IEnergyStorage t = target();
        return t == null ? 0 : t.getMaxEnergyStored();
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        IEnergyStorage t = target();
        return t != null && t.canReceive();
    }
}

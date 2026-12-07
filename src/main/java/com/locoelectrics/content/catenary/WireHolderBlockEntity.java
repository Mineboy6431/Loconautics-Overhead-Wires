package com.locoelectrics.content.catenary;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

import com.locoelectrics.content.motor.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;

public class WireHolderBlockEntity extends BlockEntity {
    private static final int CAPACITY = 200_000;
    private static final int MAX_RECEIVE = 50_000;

    /** Von aussen nur befuellbar; Stromabnehmer entnehmen intern. */
    private static class Buffer extends EnergyStorage {
        Buffer() {
            super(CAPACITY, MAX_RECEIVE, 0);
        }

        int drain(int amount) {
            int taken = Math.min(amount, energy);
            energy -= taken;
            return taken;
        }

        void load(int value) {
            energy = Math.max(0, Math.min(capacity, value));
        }
    }

    private final Set<BlockPos> connections = new LinkedHashSet<>();
    private final Buffer buffer = new Buffer();

    public WireHolderBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public Set<BlockPos> getConnections() {
        return connections;
    }

    public IEnergyStorage getEnergy() {
        return buffer;
    }

    public int extractInternal(int amount) {
        int taken = buffer.drain(amount);
        if (taken > 0) setChanged();
        return taken;
    }

    public void connect(BlockPos other) {
        if (connections.add(other.immutable())) markUpdated();
    }

    public void disconnect(BlockPos other) {
        if (connections.remove(other)) markUpdated();
    }

    /** Loest alle Drahtverbindungen; pro Draht (vom kleineren Positionswert aus) faellt ein Draht-Item. */
    public void removeAllConnections(boolean dropItems) {
        if (level == null) return;
        for (BlockPos other : new ArrayList<>(connections)) {
            if (level.isLoaded(other) && level.getBlockEntity(other) instanceof WireHolderBlockEntity o) {
                o.disconnect(worldPosition);
            }
            if (dropItems && worldPosition.asLong() < other.asLong()) {
                Block.popResource(level, worldPosition, new ItemStack(ModItems.CATENARY_WIRE.get()));
            }
        }
        connections.clear();
        markUpdated();
    }

    private void markUpdated() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) WireRegistry.add(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) WireRegistry.remove(level, worldPosition);
        super.setRemoved();
    }

    @Override
    public AABB getRenderBoundingBox() {
        AABB box = new AABB(worldPosition).inflate(2);
        for (BlockPos p : connections) box = box.minmax(new AABB(p).inflate(2));
        return box;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLongArray("Connections", connections.stream().mapToLong(BlockPos::asLong).toArray());
        tag.putInt("Energy", buffer.getEnergyStored());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        connections.clear();
        for (long l : tag.getLongArray("Connections")) connections.add(BlockPos.of(l));
        buffer.load(tag.getInt("Energy"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

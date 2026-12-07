package com.locoelectrics.content.pantograph;

import java.util.ArrayList;
import java.util.List;

import com.locoelectrics.compat.SableCompat;
import com.locoelectrics.content.catenary.CatenaryGeometry;
import com.locoelectrics.content.catenary.WireHolderBlock;
import com.locoelectrics.content.catenary.WireHolderBlockEntity;
import com.locoelectrics.content.catenary.WireNetwork;
import com.locoelectrics.content.catenary.WireRegistry;
import com.locoelectrics.content.motor.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Faehrt je nach Redstone-Signal aus oder ein (Animation laeuft auf Client und Server gleich ab)
 * und nimmt nur im ausgefahrenen Zustand und bei Kontakt mit dem Fahrdraht Strom ab.
 */
public class PantographBlockEntity extends BlockEntity {
    /** Aus-/Einfahrgeschwindigkeit pro Tick (ca. 0,8 s). */
    private static final float SPEED = 0.04f;
    private static final int CHECK_INTERVAL = 5;
    private static final double CONTACT_DISTANCE = 0.30;
    /** Maximale Uebertragung in FE pro Tick, fuer alle Groessen gleich. */
    public static final int MAX_TRANSFER_PER_TICK = 8192;

    private float extension;
    private float lastExtension;
    private int cooldown;
    private boolean inContact;

    public PantographBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PANTOGRAPH.get(), pos, state);
    }

    public float getExtension() { return extension; }
    public float getLastExtension() { return lastExtension; }
    public boolean isInContact() { return inContact; }

    private PantographSize size() {
        return ((PantographBlock) getBlockState().getBlock()).getSize();
    }

    public void tick() {
        lastExtension = extension;
        boolean raise = !getBlockState().getValue(PantographBlock.POWERED);
        float target = raise ? 1f : 0f;
        if (extension < target) extension = Math.min(target, extension + SPEED);
        else if (extension > target) extension = Math.max(target, extension - SPEED);

        if (level == null || level.isClientSide) return;
        if (extension != lastExtension) setChanged();

        // Eingefahren oder beim Einfahren: kein Strom.
        if (!raise) {
            inContact = false;
            return;
        }
        if (--cooldown > 0) return;
        cooldown = CHECK_INTERVAL;
        transferPower();
    }

    // ------------------------------------------------------------ Geometrie

    private Vec3 localToWorld(double lx, double ly, double lz) {
        Direction f = getBlockState().getValue(PantographBlock.FACING);
        double rad = Math.toRadians(PantographBlock.yaw(f));
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        BlockPos p = worldPosition;
        return new Vec3(
                p.getX() + 0.5 + lx * cos + lz * sin,
                p.getY() + PantographBlock.BASE_HEIGHT + ly,
                p.getZ() + 0.5 - lx * sin + lz * cos);
    }

    // ------------------------------------------------------------ Strom

    private void transferPower() {
        PantographSize size = size();
        PantographSize.Pose pose = size.pose(extension);
        double top = pose.headY() + PantographSize.STRIP_TOP;

        // Die drei Punkte werden einzeln aus einem eventuellen Sub-Level (Zug) in Weltkoordinaten umgerechnet.
        Vec3 end1 = SableCompat.toWorld(level, localToWorld(pose.headX(), top, -size.halfWidth()));
        Vec3 end2 = SableCompat.toWorld(level, localToWorld(pose.headX(), top, size.halfWidth()));

        BlockPos holder = findContactHolder(end1, end2);
        inContact = holder != null;
        if (holder == null) return;

        int want = MAX_TRANSFER_PER_TICK * CHECK_INTERVAL;

        // 1) planen, wieviel die Nachbarbloecke annehmen wuerden
        List<IEnergyStorage> targets = new ArrayList<>();
        List<Integer> planned = new ArrayList<>();
        int remaining = want;
        for (Direction d : Direction.values()) {
            if (remaining <= 0) break;
            IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, worldPosition.relative(d), d.getOpposite());
            if (storage == null || !storage.canReceive()) continue;
            int accepted = storage.receiveEnergy(remaining, true);
            if (accepted <= 0) continue;
            targets.add(storage);
            planned.add(accepted);
            remaining -= accepted;
        }
        int total = want - remaining;
        if (total <= 0) return;

        // 2) aus dem Leitungsnetz entnehmen und verteilen
        int extracted = WireNetwork.extract(level, holder, total);
        for (int i = 0; i < targets.size() && extracted > 0; i++) {
            int give = Math.min(planned.get(i), extracted);
            extracted -= targets.get(i).receiveEnergy(give, false);
        }
    }

    private BlockPos findContactHolder(Vec3 end1, Vec3 end2) {
        AABB headBox = new AABB(end1, end2).inflate(0.5);
        for (BlockPos hp : WireRegistry.holders(level)) {
            if (!level.isLoaded(hp)) continue;
            BlockState hs = level.getBlockState(hp);
            if (!(hs.getBlock() instanceof WireHolderBlock)) continue;
            if (!(level.getBlockEntity(hp) instanceof WireHolderBlockEntity holder)) continue;
            Vec3 a = WireHolderBlock.contactAttach(hp, hs);
            for (BlockPos op : holder.getConnections()) {
                if (hp.asLong() >= op.asLong() || !level.isLoaded(op)) continue;
                BlockState os = level.getBlockState(op);
                if (!(os.getBlock() instanceof WireHolderBlock)) continue;
                Vec3 b = WireHolderBlock.contactAttach(op, os);
                if (!new AABB(a, b).inflate(0.6).intersects(headBox)) continue;

                int n = Math.max(1, (int) Math.ceil(a.distanceTo(b)));
                Vec3 prev = a;
                for (int i = 1; i <= n; i++) {
                    Vec3 cur = CatenaryGeometry.contactAt(a, b, (double) i / n);
                    if (CatenaryGeometry.segmentDistance(end1, end2, prev, cur) <= CONTACT_DISTANCE) return hp;
                    prev = cur;
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------ Speichern / Sync

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(3.5);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Extension", extension);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        extension = tag.getFloat("Extension");
        lastExtension = extension;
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

package com.locoelectrics.content.catenary;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draht-Item: erst auf den ersten Halter, dann auf den zweiten klicken, um sie zu verbinden.
 * Schleichen + Klick auf einen Halter loest dessen Verbindungen.
 */
public class CatenaryWireItem extends Item {
    public static final int MAX_SPAN = 32;
    private static final Map<UUID, BlockPos> PENDING = new HashMap<>();

    public CatenaryWireItem(Properties properties) {
        super(properties);
    }

    private static void say(Player player, String key) {
        player.displayClientMessage(Component.translatable("message.locoelectrics." + key), true);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        Player player = ctx.getPlayer();
        BlockState state = level.getBlockState(pos);
        if (player == null || !(state.getBlock() instanceof WireHolderBlock)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof WireHolderBlockEntity holder)) return InteractionResult.PASS;

        UUID id = player.getUUID();

        if (player.isShiftKeyDown()) {
            holder.removeAllConnections(true);
            PENDING.remove(id);
            say(player, "wire_removed");
            return InteractionResult.SUCCESS;
        }

        BlockPos first = PENDING.get(id);
        if (first == null) {
            PENDING.put(id, pos.immutable());
            say(player, "wire_start");
            return InteractionResult.SUCCESS;
        }
        PENDING.remove(id);
        if (first.equals(pos)) {
            say(player, "wire_cancel");
            return InteractionResult.SUCCESS;
        }
        if (Math.sqrt(first.distSqr(pos)) > MAX_SPAN) {
            say(player, "wire_too_far");
            return InteractionResult.SUCCESS;
        }
        if (!level.isLoaded(first)
                || !(level.getBlockState(first).getBlock() instanceof WireHolderBlock)
                || !(level.getBlockEntity(first) instanceof WireHolderBlockEntity other)) {
            say(player, "wire_cancel");
            return InteractionResult.SUCCESS;
        }
        if (holder.getConnections().contains(first)) {
            say(player, "wire_exists");
            return InteractionResult.SUCCESS;
        }

        holder.connect(first);
        other.connect(pos);
        if (!player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        say(player, "wire_connected");
        return InteractionResult.SUCCESS;
    }
}
